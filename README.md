# Sistem Penjualan Minimarket (Java OOP + MySQL)

Latihan pemrograman berfokus pada objek: **antarmuka**, **implementasi polimorfisme**, dan **koneksi JDBC ke MySQL**.

## Struktur Kelas

| Kelas | Keterangan |
|---|---|
| `Transaksi` (antarmuka) | Kontrak `prosesTransaksi()` |
| `Barang` | Data barang + `kurangiStok()` / `tambahStok()` |
| `PenjualanReguler` | Implementasi transaksi tanpa diskon |
| `PenjualanMember` | Implementasi transaksi dengan diskon member 10% |
| `KoneksiDB` | `getConnection()` ke basis data `db_minimarket` |
| `ItemTransaksi`, `TransaksiHelper` | Pendukung: keranjang, struk, simpan ke DB |
| `Main` | Input barang, transaksi (member + paket bundling), cetak struk |

## Cara Menjalankan

1. Impor `database/db_minimarket.sql` ke MySQL.
2. Download [MySQL Connector/J](https://dev.mysql.com/downloads/connector/j/) dan taruh file `.jar` di folder `lib/`.
3. Sesuaikan pengguna/kata sandi `src/KoneksiDB.java` bila perlu.
4. Kompilasi & jalankan:

```bash
javac -d out src/*.java

# Linux / macOS
java -cp "out:lib/*" Main

# Windows
java -cp "out;lib/*" Main
```

> Jika MySQL belum aktif, program tetap berjalan (tanpa penyimpanan ke database).

## Contoh Output

```
=== INPUT DATA BARANG ===
ID Barang : BRG001
Nama Barang : Aqua 600ml
Harga : 3000
Stok : 50
Data barang berhasil disimpan!
Tambah barang lagi? (Y/T): T

=== TRANSAKSI PENJUALAN ===
Kode Member (kosongkan jika non-member): MBR001
Pilih Paket Bundling? (Y/T): Y
ID Barang yang dibeli : BRG001
Jumlah : 5
Tambah item lagi? (Y/T): T

--- KERANJANG ---
Aqua 600ml        5 x      3,000 =     15,000

===== STRUK MINIMARKET =====
Aqua 600ml        5 x 3,000 = 15,000
----------------------------
Jenis  : Member MBR001 (diskon 10%) + Bundling (diskon 5%)
TOTAL  : Rp 12,825
============================
Transaksi tersimpan ke database.
```
