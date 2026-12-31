<p align="center">
  <img src="docs/icon.png" width="96" alt="Exory DNS icon">
</p>

<h1 align="center">Exory DNS</h1>

<p align="center">
  No-root DNS changer for Android with DoH, DoT and one-tap ad blocking.
</p>

<p align="center">
  <a href="https://github.com/Exory550/Exory-Dns/actions/workflows/build.yml"><img src="https://github.com/Exory550/Exory-Dns/actions/workflows/build.yml/badge.svg" alt="Build status"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPLv3-blue" alt="GPLv3"></a>
</p>

## Screenshots

<p align="center">
  <img src="docs/screenshots/beranda-terang.png" width="240" alt="Home screen, light theme">
  <img src="docs/screenshots/beranda-gelap.png" width="240" alt="Home screen, dark theme">
  <img src="docs/screenshots/pilih-server.png" width="240" alt="DNS server picker">
  <img src="docs/screenshots/uji-dns.png" width="240" alt="DNS test">
  <img src="docs/screenshots/pengaturan.png" width="240" alt="Settings">
</p>

## Features

- UDP, TCP, DNS over TLS (DoT) and DNS over HTTPS (DoH)
- Cloudflare, Google, Quad9, AdGuard or your own server
- One-tap ad blocking through AdGuard DNS
- Fastest server search and latency display
- DNS test by record type
- Log with search and filters for blocked domains and errors
- Local rules (hosts and DNSMasq) and per-app filter
- Quick Settings tile and activation on boot
- Pause for 5 or 15 minutes with automatic resume
- Daily request and blocked counts (Advanced Mode)
- Automatic on/off by network type (mobile data or Wi-Fi)
- Home screen widget
- Back up and restore settings
- Light and dark themes, English and Indonesian

## Installation

Requires Android 5.0 or newer. Download the APK from [Releases](https://github.com/Exory550/Exory-Dns/releases) and accept the VPN request on first activation.

Exory DNS is also available on [Uptodown](https://exory-dns.en.uptodown.com/android).

The VPN runs locally on your device and is only used to direct DNS. It does not hide your IP address.

### Install and update with Obtainium

1. Install [Obtainium](https://github.com/ImranR98/Obtainium).
2. Tap **Add App** and paste `https://github.com/Exory550/Exory-Dns`
3. Tap **Add**, then **Install**. Obtainium will notify you about new releases.

## Good to know

- UDP and TCP are **not encrypted**. Choose DoT or DoH for privacy.
- DoT, DoH, local rules and the blocked domain log need Advanced Mode (turned on automatically when you pick DoT or DoH on the home screen).
- DNS based blocking cannot remove every ad, for example ads inside YouTube.

## Privacy

- The app includes no advertising or analytics libraries.
- Your DNS queries go to the provider you choose and are handled under that provider's privacy policy.
- The log is kept in memory. A log file is written only when you tap Export. It contains domain names, so check it before sharing.
- Hosts rules are downloaded from the sources you choose.

## Building

Requires JDK 17 and Android SDK 31.

```bash
git clone https://github.com/Exory550/Exory-Dns
cd Exory-Dns
bash ./gradlew assemblePureDebug
```

GitHub Actions also builds every push; the APK is in the `apk` artifact.

## Credits and license

Exory DNS is a fork of [Daedalus](https://github.com/iTXTech/Daedalus) by iTX Technologies, modified since 2026.
Not affiliated with or endorsed by iTX Technologies.
Released under the [GNU General Public License v3.0](LICENSE).

## Development

Much of this app's code was written with the help of Claude, an AI assistant by Anthropic. Changes are tested by the maintainer. It has not had an independent security audit.

## Support the project

If you find this project useful, you can support its development. Thank you!

- [SociaBuzz](https://sociabuzz.com/exory/tribe)
- [Saweria](https://saweria.co/exory)

Donations are voluntary and unlock no extra features.
