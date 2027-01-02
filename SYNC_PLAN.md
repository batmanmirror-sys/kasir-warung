# Rancangan sinkronisasi Kasir Warung

Status: persiapan teknis; sinkronisasi cloud belum aktif.

## Prinsip keselamatan
- Penyimpanan lokal `kasirWarung_v1` tetap dipertahankan sebagai cache/offline.
- Tidak ada login atau koneksi cloud otomatis sebelum konfigurasi Firebase sah tersedia.
- Pada koneksi pertama, jangan pernah menimpa data lokal atau cloud secara diam-diam. Tawarkan pilihan eksplisit: jadikan data HP ini data awal akun, atau unduh data akun ke HP ini.
- Setiap kegagalan jaringan, izin, validasi, atau konflik harus mempertahankan data lokal.
- Sinkronisasi tidak boleh menyatakan berhasil sebelum server mengonfirmasi seluruh perubahan.

## Identitas data
- Produk: `products[].id`
- Transaksi: `sales[].invoice`
- Catatan lain: `id` pada `expiredRecords`, `purchases`, `stockLogs`, `expenses`, `debts`, `consignments`, dan `cashEntries`.
- Pengaturan: satu dokumen pengaturan per akun.

## Model cloud yang dituju
Di bawah `users/{uid}/warung/`:
- `meta/state`: schema version, revision global, waktu sinkron terakhir, dan identitas perangkat terakhir yang menulis.
- Koleksi `products`, `sales`, `expiredRecords`, `purchases`, `stockLogs`, `expenses`, `debts`, `consignments`, dan `cashEntries`: satu dokumen per record dengan ID stabil.
- `settings/current`: pengaturan warung.

Data transaksi dan catatan historis bersifat tambah-saja. Penghapusan atau perubahan data historis harus berupa operasi eksplisit, bukan akibat data lokal yang belum lengkap.

## Konflik dan stok
- Setiap batch sinkronisasi membaca revision server dan membandingkannya sebelum menulis. Jika revision berubah, batalkan batch dan tarik perubahan terbaru; jangan menimpa diam-diam.
- Perubahan stok harus direpresentasikan sebagai operasi bertanda ID unik (penjualan, pembelian, expired, atau koreksi stok), agar operasi yang sama tidak diterapkan dua kali.
- Koreksi stok fisik memerlukan konflik eksplisit jika dua perangkat mengubah stok sejak revision yang sama.
- Jangan menggabungkan angka stok dengan aturan "angka terakhir menang" berdasarkan jam perangkat.

## Status pengerjaan

- [x] Audit jalur perubahan data lokal.
- [x] Tambahkan identitas perangkat dan revisi lokal.
- [x] Tambahkan antrean perubahan lokal (outbox) dan penanda rebuild.
- [x] Tampilkan status kesiapan sinkronisasi pada menu Cadangan.
- [x] Migrasikan ID stabil untuk record lama dan siapkan rebuild snapshot penuh bertahap di perangkat (belum diunggah ke cloud).
- [x] Tambahkan manifest SHA-256, hitungan per koleksi, validasi struktur, dan tombol pemeriksaan integritas snapshot lokal.
- [ ] Implementasikan adapter Firestore, autentikasi, dan transaksi revision server.
- [ ] Tambahkan pilihan impor awal yang aman serta login akun warung bersama.
- [ ] Uji konflik dua perangkat dan seluruh alur transaksi sebelum rilis.

## Tahapan implementasi
1. Audit dan pemetaan seluruh jalur perubahan data lokal.
2. Tambahkan identitas perangkat, revision lokal, antrean operasi, dan status sinkron tanpa mengubah perilaku kasir offline.
3. Implementasikan adapter Firestore dan transaksi revision.
4. Tambahkan pilihan impor awal yang aman dan login satu akun warung untuk dua HP.
5. Uji konflik dua perangkat, offline/online, transaksi ganda, pembelian kemasan, pengubahan harga, serta pemulihan backup sebelum fitur dinyatakan siap.

## Yang masih diperlukan
Proyek Firebase milik pengguna dan konfigurasi web Firebase yang sah. File `firestore.rules` yang ada sudah membatasi akses ke UID pemilik, tetapi aturan itu sendiri tidak membuat proyek, akun, atau koneksi cloud.


## Akuntansi aset persediaan (implementasi lokal)

- [x] Simpan nilai persediaan tersisa per produk pada `products[].stockValue` agar pembulatan modal rata-rata tidak menghilangkan atau menciptakan nilai aset.
- [x] Simpan HPP aktual per baris penjualan pada `sales[].items[].costTotal` dan gunakan pada laporan laba.
- [x] Sesuaikan nilai persediaan untuk pembelian, penjualan, barang expired, opname, dan koreksi pembelian.
- [x] Pertahankan fallback untuk data lama yang belum memiliki field nilai persediaan/HPP presisi.
- [ ] Lakukan uji integrasi browser/perangkat dan regresi dengan data uji sebelum mengaktifkan sinkronisasi cloud.
