# Catatan perubahan

## 1.0.0-beta.1

Rilis percobaan pertama, fork dari Daedalus.

### Ditambahkan
- Beranda baru dengan tombol power, latensi, dan pilihan protokol
- Blokir iklan satu ketuk dan cari server tercepat
- Log dengan pencarian dan filter
- Pilihan bahasa Indonesia atau Inggris
- Uji DNS untuk server DoH

### Diubah
- Nama, ikon, dan tema Exory DNS
- Satu pilihan per penyedia; server cadangan terisi otomatis
- Navigasi dengan tombol kembali di halaman selain Beranda

### Diperbaiki
- DoT memakai port 853 dan memeriksa sertifikat server
- Tombol power tidak diperbarui setelah ganti tema atau bahasa

### Dihapus
- Google DoH JSON (diganti DoH RFC8484)
- Terjemahan Mandarin yang tidak lengkap
