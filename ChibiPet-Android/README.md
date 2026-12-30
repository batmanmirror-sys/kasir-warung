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

## Respons terhadap musik dan media (fondasi awal)
- Chibi Pet dapat membaca status pemutaran media Android dan judul lagu yang disediakan sesi media.
- Saat media diputar, karakter mulai bergoyang dan menampilkan balon percakapan; saat berhenti, animasi dihentikan.
- Pengguna harus mengaktifkan **Akses notifikasi** secara manual dari tombol di aplikasi. Izin ini dapat dicabut kapan saja melalui pengaturan Android.
- Fitur ini tidak merekam atau mendengarkan audio. Tidak semua aplikasi/video menyediakan metadata atau status media yang sama.
- Reaksi terhadap isi visual video YouTube, ekspresi yang lebih kaya, dan sinkronisasi gerakan mengikuti beat musik belum tersedia; itu tahap pengembangan berikutnya.

## Batasan versi saat ini
Belum ada AI, mikrofon, memori percakapan, Accessibility Service, atau kendali aplikasi. Fondasi reaksi media masih perlu diuji pada perangkat nyata dan berbagai pemutar media.

## Rencana keamanan untuk kendali Android
Versi kendali perangkat nanti akan menggunakan daftar aplikasi yang diizinkan (allowlist), blokir aplikasi keuangan, dan konfirmasi sebelum tindakan sensitif. Jangan menganggap blokir berdasarkan nama aplikasi saja sudah cukup; paket aplikasi perlu diverifikasi dan pengujian keamanan dilakukan sebelum fitur kendali diaktifkan.
