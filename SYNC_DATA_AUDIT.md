# Audit jalur perubahan data untuk sinkronisasi

Audit awal dilakukan pada `index.html`; bagian implementasi lokal di bawah diperbarui mengikuti fondasi sinkronisasi terbaru.

## Titik penyimpanan pusat
- `persist()` menyerialisasi seluruh objek `data` ke localStorage key `kasirWarung_v1`, lalu memanggil `render()`.
- Ini titik terbaik untuk mendeteksi perubahan lokal yang sudah lolos penyimpanan.
- `persist()` kini tetap menyimpan snapshot bisnis lokal terlebih dahulu, lalu menaikkan revisi lokal, membandingkan snapshot sebelum/sesudah, dan menyimpan perubahan ke antrean lokal terpisah.
- Metadata sinkronisasi disimpan pada `kasirWarung_sync_meta_v1`; antrean perubahan disimpan pada `kasirWarung_sync_outbox_v1`. Keduanya terpisah dari data bisnis `kasirWarung_v1`.
- Jika penyimpanan data bisnis gagal, objek data dikembalikan ke `lastSaved`. Jika antrean gagal disimpan, transaksi lokal yang sudah tersimpan tetap dipertahankan dan metadata menandai antrean perlu dibangun ulang.
- Antrean menggabungkan perubahan terbaru berdasarkan `collection:id` dan dibatasi 2.000 entri. Perubahan data belum dikirim ke server.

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

## Fondasi lokal yang sudah ditambahkan

- ID perangkat persisten dibuat sekali dan disimpan di metadata lokal.
- Revisi lokal bertambah pada setiap `persist()` yang berhasil.
- Metadata menyimpan `pending`, `needsInitialReview`, `lastCommittedAt`, `lastCloudRevision`, dan `outboxNeedsRebuild`.
- Perubahan koleksi dicatat sebagai `upsert` atau `delete`; penjualan menggunakan `invoice` sebagai ID, koleksi lain memakai `id`, dan pengaturan memakai kunci tunggal `settings:main`.
- ID record baru dan invoice baru menyertakan identitas perangkat untuk mengurangi tabrakan antar-HP. Invoice lama tidak diubah.
- Menu Cadangan menampilkan identitas perangkat, revisi lokal, jumlah antrean, dan peringatan jika perlu rebuild atau review data awal.

## Belum dikerjakan

- Tidak ada adapter Firestore, autentikasi, pengiriman antrean, transaksi revision server, atau resolusi konflik. Jadi **sinkronisasi cloud belum aktif**.
- Antrean lokal saat ini adalah fondasi, bukan mekanisme backup cloud. Tidak ada perubahan yang otomatis berpindah ke HP lain.
- Saat aplikasi dimuat, record lama tanpa ID stabil atau dengan ID duplikat dimigrasikan satu kali dan disimpan kembali ke data lokal. Invoice lama yang sudah ada tidak diubah; invoice yang kosong/duplikat diberi ID baru.
- Tombol **Siapkan ulang data sinkronisasi** membangun snapshot penuh dalam batch 100 catatan dengan penyimpanan sementara. Antrean lama baru diganti setelah snapshot selesai ditulis; jika kuota gagal, antrean lama dipertahankan.
- Snapshot penuh diberi penanda `fullSnapshotRequired` dan `needsInitialReview`; ini tetap tidak mengunggah atau menggabungkan data ke cloud.
- Snapshot lokal disertai manifest SHA-256, jumlah total dan jumlah per koleksi. Tombol pemeriksaan menghitung ulang hash, memvalidasi struktur, dan mendeteksi kunci ganda atau perubahan isi.
- Snapshot dibangun dari salinan data yang dibekukan pada awal proses. Revisi lokal diperiksa lagi sebelum hasil dipasang; jika ada transaksi/perubahan selama proses, snapshot ditolak agar tidak mencampur dua revisi.
- Jika ada perubahan baru setelah snapshot penuh dibuat, manifest lama dibuang agar pemeriksaan tidak keliru menyatakan antrean baru tetap valid; snapshot harus dibangun ulang.
- Snapshot lokal masih tunduk pada kapasitas localStorage perangkat. Jika ruang tidak cukup, proses dibatalkan dengan aman; belum ada dukungan snapshot ke server atau upload bertahap.
- Sebelum cloud diaktifkan, perlu menguji regresi checkout, pembelian dus/renceng, edit harga, pembayaran utang, backup gabung, pemulihan penuh, dan dua perangkat yang mengubah data secara bersamaan.


## Pencatatan nilai aset stok yang presisi

- Produk milik warung menyimpan `stockValue`: total modal persediaan yang masih melekat pada stok tersisa. Nilai ini adalah bilangan rupiah bulat dan menjadi sumber utama perhitungan aset persediaan; untuk data lama tanpa field ini, aplikasi melakukan fallback awal dari stok × modal rata-rata.
- Item penjualan baru menyimpan `costTotal`: total HPP yang dialokasikan dari nilai persediaan aktual saat checkout. Laporan laba memakai nilai ini, bukan mengalikan modal rata-rata yang sudah dibulatkan dengan kuantitas.
- Pembelian menambah `stockValue` dengan total modal pembelian; penjualan dan barang expired menguranginya berdasarkan alokasi HPP. Opname dan koreksi pembelian juga menyesuaikan nilai tersebut.
- `stockValue` dan `costTotal` ikut terbawa dalam objek produk/transaksi pada backup dan snapshot sinkronisasi. Validasi backup memeriksa keduanya bila tersedia.
- Contoh uji alokasi: nilai stok Rp100 untuk 3 unit, dijual satu per satu, menghasilkan HPP Rp33, Rp34, Rp33; jumlahnya tepat Rp100 dan nilai stok akhir Rp0.
- Batas verifikasi saat ini: pemeriksaan sintaks JavaScript dan uji alokasi aritmetika sudah dilakukan. Uji integrasi browser/perangkat dan regresi transaksi nyata belum dilakukan.
