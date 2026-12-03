# MMA Ops: aplikasi pemantauan PT Mustika Makmur Abadi

Aplikasi Android (Kotlin, Jetpack Compose) untuk memantau pesanan Shopee dan membaca laporan gudang.
Aturannya sama dengan aplikasi web PT Mustika. Bedanya, aplikasi ini hanya untuk **melihat**. Satu-satunya data yang bisa diubah adalah akun staf, dan itu hanya oleh Admin.

Data disimpan di **database SQLite lokal** di ponsel. Tidak ada API dan tidak perlu internet.

## Role dan menu

| Role | Menu | Bisa mengubah |
|---|---|---|
| Admin | Ringkasan, Pesanan, Rekonsiliasi, Laporan gudang, Akun | Akun staf: tambah, ubah, nonaktifkan, hapus |
| Admin Gudang | Pesanan, Laporan gudang, Barang keluar | Tidak ada |
| Admin Marketplace | Pesanan (status Shopee), Pengembalian, Produk | Tidak ada |

## Menjalankan

1. Buka folder ini di Android Studio, lalu jalankan konfigurasi `app`.
2. Saat pertama dibuka, aplikasi membuat database dan mengisi data contoh. Tanggal pesanannya dihitung mundur dari hari itu.
3. Masuk dengan salah satu akun contoh. Password ketiganya `password`:
   - `admin@mustika.test`
   - `gudang@mustika.test`
   - `marketplace@mustika.test`

Untuk mengulang data contoh dari awal, hapus data aplikasi lewat Pengaturan Android → Aplikasi → MMA Ops → Penyimpanan → Hapus data.

Test bisa dijalankan tanpa emulator:

```bash
./gradlew :app:testDebugUnitTest
```

Isi test:
- aturan rekonsiliasi dan laporan gudang;
- hash password;
- database SQLite sungguhan dengan data contoh, lewat Robolectric;
- membuka setiap tab untuk ketiga role. Screenshot-nya tersimpan di `app/build/screenshots/`.

## Struktur kode

```
app/src/main/java/com/example/mustika/
├── MainActivity.kt           keluar otomatis setelah 15 menit tidak disentuh
├── navigation/               rute + pembatasan layar per role
├── data/
│   ├── db/MustikaDatabase.kt skema SQLite (SQLiteOpenHelper)
│   ├── db/SeedData.kt        data contoh
│   ├── UserRepository.kt     login, kunci akun, CRUD akun
│   ├── OrderRepository.kt    query pesanan, laporan, barang keluar (hanya baca)
│   ├── ReconciliationRules.kt aturan rekonsiliasi (sama dengan web)
│   ├── WarehouseReport.kt    pencocokan laporan gudang vs Shopee (sama dengan web)
│   └── PasswordHasher.kt     PBKDF2-SHA256 dengan salt
└── ui/                       layar Compose per fitur
```

## Database

Nama tabel dan kolom mengikuti database web.

| Tabel | Isi |
|---|---|
| `users` | Akun staf: nama, email unik, `password_hash`, role, status aktif, percobaan gagal, waktu terkunci, login terakhir |
| `products` | SKU, nama, kategori |
| `orders` | Pesanan Shopee: `shopee_order_sn`, pembeli (disamarkan), kurir, resi, `marketplace_status`, `warehouse_status`, `warehouse_shipped_at` |
| `order_items` | Barang per pesanan (SKU, jumlah) |
| `warehouse_logs` | Riwayat perubahan status gudang |
| `warehouse_shipment_lines` | Laporan gudang harian: barang yang benar-benar keluar per pesanan dan SKU |
| `order_returns` | Pengajuan pengembalian dari pembeli |

Status rekonsiliasi tidak disimpan di tabel. Status ini dihitung setiap kali layar dibuka, dengan aturan yang sama dengan `RunReconciliationJob` di web:

| Status | Arti |
|---|---|
| **Sesuai** | Shopee dan gudang cocok, atau pesanan batal dan barang tidak keluar |
| **Gudang Belum Mencatat** | Shopee sudah mengirim, tapi gudang belum menandai Dikirim |
| **Bermasalah** | Pesanan batal tapi barang keluar, atau sudah lebih dari 3 hari dikirim gudang tanpa diambil kurir |
| **Belum Dicek** | Pesanan masih berjalan |

## Keamanan

- **Password:** disimpan sebagai hash PBKDF2 dengan salt, tidak pernah dalam bentuk teks asli.
- **Kunci akun:** setelah 5 kali salah password, akun dikunci 15 menit.
- **Keluar otomatis:** sesi login hanya ada di memori. Sesi berakhir saat aplikasi ditutup atau setelah 15 menit tidak disentuh.
- **Batasan Admin:** Admin tidak bisa menghapus, menonaktifkan, atau mengganti role akunnya sendiri. Dengan begitu selalu ada Admin yang bisa masuk.
- **Backup Android dimatikan:** isi database tidak ikut tersalin ke backup.
