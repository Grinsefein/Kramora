# Andora v2.0.0 — Network Intelligence (Native Android)

Andora **v2.0.0** is a native **Android (Kotlin & Jetpack Compose)** LAN network scanner, Wi-Fi analyzer, security auditor, uptime monitor, and diagnostic toolkit rewritten from the original Flutter project (`Grinsefein/andora`, last Flutter release `v1.25.1`).

## Included Features
- **LAN Device Scanner** — Parallel `/24` TCP & ICMP sweep with throttled progress updates, gateway-first probing, offline OUI vendor lookup (`assets/data/oui.json`), hostname resolution, search filtering, and custom device aliases.
- **Wi-Fi Analyzer & Live Signal Chart** — Connected AP details, semicircular RSSI gauge, channel occupancy breakdown, and real-time Canvas RSSI chart with cached drawing objects and configurable sampling range.
- **Port Scanner (Two-Pass)** — Flexible `PortSpec` parser (`22,80,443,8000-8100`), quick presets, concurrent burst pass plus quiet verification pass for ambiguous/filtered ports, banner grabbing, TLS/SSL detection, and OS inference.
- **Defensive Security Audit** — Evaluates open ports and banners for insecure protocols and configurations with actionable German recommendations plus CSV/JSON export.
- **UPnP / SSDP & Passive mDNS Discovery** — Multicast `M-SEARCH` with UPnP XML enrichment and `NsdManager` DNS-SD service discovery.
- **Monitoring & Snapshots** — Per-host reachability checks (TCP connect probes with reachability fallback), uptime percentages, latency sparklines, and snapshot diff alerts.
- **Wake-on-LAN & Diagnostics Terminal** — Magic Packet sender with saved targets, plus `PING` (with TCP fallback), `TRACEROUTE`, and RFC 1035 UDP `DNS` lookup (`A`/`AAAA`/`PTR`/`MX`/`NS`/`TXT`/`CNAME`).
- **GitHub Auto-Updater (`Grinsefein/andora`)** — Supports fine-grained Personal Access Tokens stored strictly on-device, includes a 3-step **Token Diagnostics** check (`/user` → `/repos` → `/releases`), falls back from `/releases/latest` to `/releases` (including prereleases) and `/tags` to explain HTTP 404 errors, strips `Authorization` headers across CDN redirects when downloading APKs, and hands verified APKs to the Android package installer via `FileProvider`.
- **Logs, Notes & Material 3 Expressive UI** — Live app debug logs with JSON export, local bug notes, approachable **Nunito** + **DM Sans** typography (monospace kept strictly for the diagnostic terminal and logs), Material 3 Expressive dark/light/dynamic theming, and responsive phone/tablet navigation (`NavigationBar` / `NavigationRail`).

## Omitted Modules
Active offensive/spoofing tools (ARP/DNS/DHCP spoofing, TCP reset injection, root packet capture/isolation, and precompiled offensive binaries) were intentionally omitted during the native Android rewrite.