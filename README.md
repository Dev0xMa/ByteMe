# ByteMe

A small network toolbox for Android: no ads, no analytics, no account.
Open it, pick a tool, get an answer.

## Tools

| Group | Tool | What it does |
|---|---|---|
| My network | What is my IP | Public IP, ISP and ASN, approximate location, local IP |
| | Wi-Fi Info | SSID, BSSID, signal, link speed, band and channel, IP, mask, gateway, DNS |
| | Scan Network | Finds devices on the current Wi-Fi, with names from mDNS, NetBIOS or reverse DNS, and MAC addresses where the network gives them |
| Connection tests | Ping | ICMP ping with timeout and count, average time and packet loss, colour-coded times |
| | Traceroute | Hop-by-hop route, three timings per hop, unreachable hops marked |
| | Check Port | Tests a TCP port from the internet side (needs your own Worker, see below) |
| | Port Scanner | Slow, shuffled TCP scan of a port range, deliberately gentle so networks don't flag it |
| Lookups | DNS Lookup | A, AAAA, MX, TXT, CNAME and NS records |
| | Whois | RDAP through the IANA bootstrap registry, classic port 43 as a fallback |
| | HTTP Headers | Redirect chain, status, protocol, TLS version, security header checklist, all headers |
| Tools | IP Calculator | Network, broadcast, usable range, mask and host count |

Also:

- Light and dark theme.
- English and Turkish, chosen in Settings rather than taken from the phone language.
- Recent queries and favourites on every target field.
- Screens that show your IP refresh themselves when the phone switches networks.

## Build

You need Android Studio, or JDK 17 with the Android SDK. Min SDK 24, target SDK 36.

```sh
./gradlew assembleDebug        # debug APK
./gradlew testDebugUnitTest    # unit tests
./gradlew assembleRelease      # release APK (sign it with your own key)
```

## Check Port and What is my IP

A phone can't test its own ports from the outside, so these two tools use a tiny server:
a free Cloudflare Worker in [`server/portcheck-worker`](server/portcheck-worker).
Deploy it to your own Cloudflare account, then put its address and key in `local.properties`
(this file is never committed):

```properties
portcheck.url=https://<your-worker>.<your-account>.workers.dev
portcheck.key=<the APP_KEY secret you set on the Worker>
```

Without these lines the app still builds and runs. The two tools then say they aren't configured,
and the public IP card on the home screen is hidden.

## Privacy

- Nothing is collected, stored on a server or sent to third parties.
- Query history and favourites stay on the phone (app storage) and can be cleared from the field's menu.
- The only server the app talks to on its own is the Worker you deploy yourself.
  Other requests go where you point them (the host you ping, the site whose headers you read)
  or to standard public services (IANA and RDAP registries, whois servers, DNS resolvers).

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`: the network tools.
- `ACCESS_FINE_LOCATION` and `ACCESS_COARSE_LOCATION`: asked only on the Wi-Fi Info screen,
  because Android shows the Wi-Fi network name (SSID) only with location permission.
  Location isn't used for anything else.

## Project layout

```
app/src/main/java/app/byteme/
  dnslookup/  httpheaders/  ipscanner/  myip/  ping/  tracert/  whois/  wifiinfo/   one package per tool
  history/                 recent queries and favourites
  customextensions/        insets, network change watcher, small UI helpers
  settings/                theme and language
app/src/test/              unit tests for the parsers and helpers
server/portcheck-worker/   the Cloudflare Worker
```

## Contributing

Issues and pull requests are welcome. Please keep it simple:

- one tool or fix per pull request;
- add or update a unit test when you touch a parser;
- `./gradlew testDebugUnitTest` should pass.

## Credits

- Icons: [Font Awesome Free](https://fontawesome.com) (fonts under SIL OFL 1.1, icons under CC BY 4.0).
- [dnsjava](https://github.com/dnsjava/dnsjava), [OkHttp](https://square.github.io/okhttp/),
  [synaptic-tools traceroute](https://central.sonatype.com/artifact/com.synaptic-tools/traceroute).

## License

[MIT](LICENSE)
