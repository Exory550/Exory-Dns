<p align="center">
  <img src="docs/icon.png" width="96" alt="Ikon Exory DNS">
</p>

<h1 align="center">Exory DNS</h1>

<p align="center">
  Pengubah DNS untuk Android tanpa root, dengan DoH, DoT, dan blokir iklan satu ketuk.<br>
  <i>No-root DNS changer for Android with DoH, DoT and one-tap ad blocking.</i>
</p>

<p align="center">
  <a href="https://github.com/Exory550/Exory-Dns/actions/workflows/build.yml"><img src="https://github.com/Exory550/Exory-Dns/actions/workflows/build.yml/badge.svg" alt="Status build"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/lisensi-GPLv3-blue" alt="GPLv3"></a>
</p>

## Tampilan

<p align="center">
  <img src="docs/screenshots/beranda-terang.png" width="240" alt="Beranda mode terang">
  <img src="docs/screenshots/beranda-gelap.png" width="240" alt="Beranda mode gelap">
  <img src="docs/screenshots/pilih-server.png" width="240" alt="Pilihan server DNS">
  <img src="docs/screenshots/uji-dns.png" width="240" alt="Uji DNS">
  <img src="docs/screenshots/pengaturan.png" width="240" alt="Pengaturan">
</p>

## Fitur

- Protokol UDP, TCP, DNS over TLS (DoT), dan DNS over HTTPS (DoH)
- Server Cloudflare, Google, Quad9, AdGuard, atau server buatan sendiri
- Blokir iklan satu ketuk lewat AdGuard DNS
- Cari server tercepat dan tampilkan latensi
- Uji DNS per jenis record
- Log dengan pencarian serta filter domain diblokir dan error
- Aturan lokal (hosts dan DNSMasq) dan filter per aplikasi
- Tile Quick Settings dan aktif otomatis saat HP menyala
- Tema terang dan gelap, bahasa Indonesia dan Inggris

## Pemasangan

Butuh Android 5.0 atau lebih baru. Unduh APK dari [Releases](https://github.com/Exory550/Exory-Dns/releases), lalu izinkan permintaan VPN saat pertama kali diaktifkan.

VPN ini bersifat lokal di HP dan dipakai untuk mengarahkan DNS. Alamat IP kamu tidak disembunyikan.

## Catatan

- UDP dan TCP **tidak terenkripsi**. Pilih DoT atau DoH untuk privasi.
- DoT, DoH, aturan lokal, dan catatan domain diblokir memerlukan Mode Lanjutan (otomatis aktif saat memilih DoT atau DoH dari Beranda).
- Blokir iklan berbasis DNS tidak dapat menghapus semua iklan, misalnya iklan di dalam YouTube.

## Privasi

- Aplikasi ini tidak menyertakan pustaka iklan atau analitik.
- Kueri DNS kamu dikirim ke penyedia yang kamu pilih, dan diproses menurut kebijakan privasi penyedia tersebut.
- Log disimpan di memori HP. Berkas log hanya dibuat jika kamu menekan Ekspor. Log berisi nama domain, jadi periksa dulu sebelum membagikannya.
- Aturan hosts diunduh dari sumber yang kamu pilih.

## Build sendiri

Butuh JDK 17 dan Android SDK 31.

```bash
git clone https://github.com/Exory550/Exory-Dns
cd Exory-Dns
bash ./gradlew assemblePureDebug
```

Setiap push juga di-build oleh GitHub Actions; APK-nya ada di artifact `apk`.

## Kredit dan lisensi

Exory DNS adalah fork dari [Daedalus](https://github.com/iTXTech/Daedalus) oleh iTX Technologies, yang dimodifikasi sejak 2026.
Dirilis di bawah [GNU General Public License v3.0](LICENSE).
