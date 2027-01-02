# Kasir Warung

Aplikasi kasir sederhana berbasis web untuk warung. Bisa dibuka dari browser HP Android melalui GitHub Pages.

**Aplikasi uji:** https://batmanmirror-sys.github.io/kasir-warung/

## Fitur yang tersedia
- Kasir, keranjang, pembayaran tunai, QRIS, dan campuran.
- Produk, barcode, kategori, stok, modal, dan harga jual.
- Kemasan umum untuk pembelian/penjualan (contoh renceng dan dus).
- Harga khusus berdasarkan jumlah barang.
- Riwayat transaksi dan cetak struk.
- Stok masuk, stok opname/koreksi dengan catatan penyebab, dan riwayat perubahan stok yang menampilkan stok sebelum serta sesudah koreksi.
- Catatan barang expired dan kerugian modal.
- Pengeluaran, piutang pelanggan, dan barang titipan.
- Ekspor riwayat CSV.
- Backup JSON, pemulihan penuh, dan penggabungan backup berurutan.

## Pemindaian barcode
Untuk versi uji ini, gunakan **Buka kamera & scan barcode**. Tombol tersebut meminta kamera bawaan HP mengambil foto barcode, lalu aplikasi mencoba membaca kodenya. Jika barcode belum terdaftar, kode akan dimasukkan ke formulir produk. Live scan browser tidak dijadikan alur utama karena izin kamera browser pada beberapa HP belum berfungsi.

Barcode tidak otomatis mencari nama atau harga produk dari internet. Produk perlu didaftarkan terlebih dahulu; setelah itu barcode dapat dipakai untuk transaksi.

## Penyimpanan dan backup
- Data utama disimpan di penyimpanan browser pada perangkat yang digunakan.
- Data tidak otomatis tersinkron ke HP lain.
- Unduh backup JSON secara berkala dan sebelum pindah perangkat atau membersihkan data browser.
- Untuk pindah HP secara bergantian, impor backup terakhir terlebih dahulu sebelum membuat backup berikutnya.
- Jangan menghapus data situs/browser sebelum memastikan file backup tersedia.

## Rencana sinkronisasi antar-HP
Sinkronisasi cloud belum aktif. Rancangan teknis dan aturan keselamatan data dicatat di [SYNC_PLAN.md](./SYNC_PLAN.md). Data lokal tetap menjadi sumber data aktif sampai koneksi cloud benar-benar dikonfigurasi dan diuji.

## Catatan versi uji
Aplikasi ini masih perlu diuji dengan transaksi nyata bernilai kecil terlebih dahulu. Periksa penambahan produk, stok masuk, penjualan, pembayaran sebagian, barang expired, pengeluaran, serta backup dan pemulihan sebelum dipakai sebagai catatan utama warung.

- Validasi edit produk: tanggal expired dan batas stok minimum diperiksa, input dibatalkan tidak mengubah data, serta harga khusus dan kemasan dicek agar tidak duplikat atau melampaui angka aman.
- Keranjang dengan harga bertingkat menghitung ulang harga sesuai jumlah terbaru saat kuantitas dikurangi; transaksi kredit juga wajib memiliki nama pelanggan dan bisa dibatalkan tanpa mengosongkan keranjang.