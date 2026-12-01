import { connect } from "cloudflare:sockets";

const CONNECT_TIMEOUT_MS = 4000;
const RATE_LIMIT = 30;
const BLOCKED_PORTS = new Set([25]);

const DOMAIN_RE = /^(?!-)[A-Za-z0-9-]+(\.[A-Za-z0-9-]+)*\.[A-Za-z]{2,}$/;
const IPV4_RE = /^((25[0-5]|2[0-4]\d|[01]?\d\d?)\.){3}(25[0-5]|2[0-4]\d|[01]?\d\d?)$/;

const hits = new Map();

function json(body, status = 200) {
  return new Response(JSON.stringify(body), {
    status,
    headers: { "Content-Type": "application/json" },
  });
}

function isPrivateIpv4(ip) {
  const [a, b] = ip.split(".").map(Number);
  return (
    a === 0 || a === 10 || a === 127 ||
    (a === 100 && b >= 64 && b <= 127) ||
    (a === 169 && b === 254) ||
    (a === 172 && b >= 16 && b <= 31) ||
    (a === 192 && b === 168) ||
    a >= 224
  );
}

function isRateLimited(ip) {
  const now = Date.now();
  const windowStart = now - 60_000;
  const list = (hits.get(ip) || []).filter((t) => t > windowStart);
  list.push(now);
  hits.set(ip, list);
  if (hits.size > 10_000) hits.clear();
  return list.length > RATE_LIMIT;
}

function whoami(request, ip) {
  const cf = request.cf || {};
  return {
    ip,
    version: ip.includes(":") ? 6 : 4,
    country: cf.country || null,
    region: cf.region || null,
    city: cf.city || null,
    timezone: cf.timezone || null,
    asn: cf.asn || null,
    isp: cf.asOrganization || null,
  };
}

export default {
  async fetch(request, env) {
    const path = new URL(request.url).pathname;
    const isWhoami = path === "/whoami";
    if (request.method !== (isWhoami ? "GET" : "POST")) return json({ error: "method_not_allowed" }, 405);

    if (env.APP_KEY && request.headers.get("X-App-Key") !== env.APP_KEY) {
      return json({ error: "unauthorized" }, 401);
    }

    const clientIp = request.headers.get("CF-Connecting-IP") || "unknown";
    if (isRateLimited(clientIp)) return json({ error: "rate_limited" }, 429);

    if (isWhoami) return json(whoami(request, clientIp));

    let body;
    try {
      body = await request.json();
    } catch {
      return json({ error: "invalid_json" }, 400);
    }

    const host = String(body.host || "").trim().toLowerCase();
    const port = Number(body.port);

    if (!(IPV4_RE.test(host) || DOMAIN_RE.test(host))) return json({ error: "invalid_host" }, 400);
    if (!Number.isInteger(port) || port < 1 || port > 65535) return json({ error: "invalid_port" }, 400);
    if (BLOCKED_PORTS.has(port)) return json({ error: "port_not_allowed" }, 400);
    if (IPV4_RE.test(host) && isPrivateIpv4(host)) return json({ error: "private_address" }, 400);
    if (host === "localhost" || host.endsWith(".local") || host.endsWith(".internal")) {
      return json({ error: "private_address" }, 400);
    }

    const started = Date.now();
    let socket;
    try {
      socket = connect({ hostname: host, port });
      const timeout = new Promise((_, reject) =>
        setTimeout(() => reject(new Error("timeout")), CONNECT_TIMEOUT_MS)
      );
      await Promise.race([socket.opened, timeout]);
      return json({ host, port, open: true, ms: Date.now() - started });
    } catch (e) {
      return json({ host, port, open: false, reason: String(e && e.message || e) });
    } finally {
      try { socket && socket.close(); } catch {}
    }
  },
};
