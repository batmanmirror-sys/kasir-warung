# Audit jalur perubahan data untuk sinkronisasi

Audit dilakukan pada `index.html` (475 baris, revisi yang diperiksa: `6ef25b4b95424624a445eb845105950991e13378`).

## Titik penyimpanan pusat
- `persist()` menyerialisasi seluruh objek `data` ke localStorage key `kasirWarung_v1`, lalu memanggil `render()`.
- Ini titik terbaik untuk mendeteksi perubahan lokal yang sudah lolos penyimpanan.
- Namun, `persist()` saat ini hanya menyimpan snapshot lokal. Ia belum mencatat revision, perangkat asal, atau antrean cloud.
- Kegagalan localStorage mengembalikan objek data ke `lastSaved`; setiap tambahan metadata sinkronisasi tidak boleh membuat jalur rollback ini merusak data kasir.

## Jalur perubahan yang ditemukan

| Data | Jalur perubahan | Perilaku saat ini |
|---|---|---|
| products | tambah melalui form, edit, hapus | tersimpan lewat `persist()` |
| products.stock/cost | stok masuk, stok opname, expired, checkout | stok dan modal diperbarui lalu `persist()` |
| products.price/packages | ubah harga, edit produk | tersimpan lewat `persist()` |
| sales | checkout | invoice dibuat, stok dan catatan pendamping diperbarui dalam satu perubahan lokal |
| stockLogs | stok masuk, stok opname, expired, checkout | catatan dengan ID unik ditambahkan |
| purchases | stok masuk | catatan pembelian dengan ID unik |
| expiredRecords | catat expired | catatan expired dengan ID unik |
| consignments | checkout barang titipan | catatan per invoice dengan ID unik |
| debts | checkout belum lunas, bayar utang | catatan utang diperbarui/ditambah |
| cashEntries | pembayaran utang | catatan penerimaan kas |
| expenses | catat pengeluaran | catatan pengeluaran dengan ID unik |
| settings | gabung backup | kategori digabungkan |
| semua data | gabung backup / pulihkan seluruh data | jalur khusus; gabung menggabungkan sebagian data, pulihkan mengganti snapshot |

## Temuan yang memengaruhi rancangan

1. **Satu perubahan bisnis menyentuh beberapa koleksi.** Checkout sekaligus mengubah stok, membuat stock log, sale, dan mungkin consignments/debts. Sinkronisasi harus mengirimnya sebagai satu batch atomik atau punya mekanisme idempotensi dan pemulihan.
2. **Stok bukan data tambah-saja.** Nilai stok berubah lewat penjualan, pembelian, expired, dan koreksi. Mengambil nilai stok terbaru dari jam perangkat tidak aman untuk konflik dua HP.
3. **Data historis memiliki ID.** purchases, stockLogs, expiredRecords, expenses, debts, consignments, cashEntries memakai ID; sales memakai invoice. Ini dapat menjadi kunci deduplikasi, tetapi perubahan utang perlu versi/operasi karena pembayarannya mengubah record lama.
4. **Edit dan hapus produk perlu tombstone.** Jika produk dihapus dari satu perangkat, perangkat lain tidak boleh menghidupkannya kembali hanya karena snapshot lama masih memilikinya.
5. **Gabung backup punya semantik khusus.** Ia memperbarui stok produk yang cocok, menggabungkan riwayat dan kategori. Jangan menyamakan mekanisme ini dengan sinkronisasi cloud biasa.
6. **Pemulihan penuh adalah operasi destruktif.** Kelak perlu konfirmasi eksplisit dan revision check, bukan auto-sync.
7. **Invoice saat ini berbasis timestamp.** Sebelum dua perangkat bertransaksi bersamaan, ID invoice harus dibuat unik lintas perangkat (misalnya prefix device ID + counter/UUID), bukan hanya potongan timestamp.
8. **Data lama mungkin belum memiliki ID stabil pada semua record.** Migrasi perlu membuat ID hanya sekali dan menyimpannya lokal sebelum mengunggah.

## Urutan implementasi aman

1. Tambahkan identitas perangkat dan revision lokal yang terpisah dari data bisnis; pastikan gagal menulis metadata tidak membatalkan transaksi yang sudah tersimpan.
2. Buat lapisan `commitLocalChange`/outbox dengan ID operasi unik dan uji rollback/kuota. Jangan mengubah semua jalur mutasi sekaligus.
3. Migrasikan invoice dan record lama dengan ID stabil, tanpa mengubah invoice yang sudah tercetak.
4. Implementasikan sinkronisasi batch dan revision server; konflik harus berhenti dan meminta resolusi, bukan memilih snapshot berdasarkan waktu.
5. Baru tambahkan UI status cloud/login setelah adapter teruji.

## Belum dikerjakan
Audit ini belum menambahkan antrean sinkronisasi atau mengaktifkan cloud. Implementasi memerlukan pengujian regresi checkout, pembelian dus/renceng, edit harga, pembayaran utang, backup gabung, dan pemulihan penuh.
