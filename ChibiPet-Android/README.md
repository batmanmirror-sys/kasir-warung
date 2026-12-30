# Chibi Pet Android — versi 0.1

Fondasi awal aplikasi Android Chibi Pet.

## Yang sudah ada
- Karakter chibi digambar langsung dengan Canvas (tanpa gambar eksternal).
- Overlay yang dapat tampil di atas aplikasi lain setelah izin diberikan.
- Karakter dapat digeser dengan jari.
- Sentuhan menampilkan respons sederhana.

## Build APK tanpa komputer
1. Unggah seluruh isi ZIP ini ke sebuah branch/repository GitHub.
2. Buka tab **Actions**.
3. Pilih workflow **Build Chibi Pet APK** lalu tekan **Run workflow** (atau tunggu workflow berjalan setelah push).
4. Setelah selesai, buka hasil workflow dan unduh artifact `ChibiPet-debug-apk`.
5. Ekstrak ZIP artifact lalu instal APK di Android.

## Batasan versi 0.1
Belum ada AI, mikrofon, memori percakapan, Accessibility Service, atau kendali aplikasi.
Fitur-fitur tersebut akan dibuat bertahap setelah fondasi overlay berhasil diuji.

## Rencana keamanan untuk kendali Android
Versi kendali perangkat nanti akan menggunakan daftar aplikasi yang diizinkan (allowlist), blokir aplikasi keuangan, dan konfirmasi sebelum tindakan sensitif. Jangan menganggap blokir berdasarkan nama aplikasi saja sudah cukup; paket aplikasi perlu diverifikasi dan pengujian keamanan dilakukan sebelum fitur kendali diaktifkan.
