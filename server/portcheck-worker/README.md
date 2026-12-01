# Port check Worker

A Cloudflare Worker used by the **Check Port** and **What is my IP** tools. The free plan is enough.

## API

`POST /` with header `X-App-Key: <APP_KEY>` and body `{"host": "example.com", "port": 443}`

```json
{"host": "example.com", "port": 443, "open": true, "ms": 42}
```

`GET /whoami` with the same header returns the caller's public IP and the location/ISP data
Cloudflare attaches to the request. Nothing is stored.

Errors come back as `{"error": "..."}`: `unauthorized`, `rate_limited`, `invalid_host`,
`invalid_port`, `port_not_allowed` (port 25), `private_address`.

## Deploy

1. Cloudflare dashboard → **Workers & Pages → Create → Start with Hello World** → Deploy.
2. **Edit code**, replace everything with [`worker.js`](worker.js), Deploy.
3. **Settings → Variables and Secrets → Add**: type *Secret*, name `APP_KEY`, a long random value.
4. Put the Worker address and the same key into the app's `local.properties` (see the main README).

## Limits

- The key ships inside the APK, so it only stops casual abuse.
- The rate limit (30 requests per minute per IP) is kept per Worker instance.
- Cloudflare does not let Workers connect to addresses on its own network, so sites behind
  Cloudflare may show as closed.
