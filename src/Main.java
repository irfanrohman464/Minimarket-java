import java.sql.*;
import java.text.NumberFormat;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.Scanner;

public class Main {
    static Scanner input = new Scanner(System.in);
    static NumberFormat angka = NumberFormat.getNumberInstance(Locale.forLanguageTag("id-ID"));

    static String rupiah(double nilai) {
        return "Rp " + angka.format(nilai);
    }

    public static void main(String[] args) {
        Connection conn = KoneksiDB.getConnection();
        if (conn == null) return;

        try {
            Barang barang = inputBarang(conn);
            prosesPenjualan(conn, barang);
        } catch (Exception e) {
            System.out.println("Terjadi kesalahan: " + e.getMessage());
        }
    }

    // 1. Input data barang (stok awal)
    static Barang inputBarang(Connection conn) throws SQLException {
        System.out.println("=== INPUT DATA BARANG ===");
        System.out.print("ID Barang   : ");
        String id = input.nextLine();
        System.out.print("Nama Barang : ");
        String nama = input.nextLine();
        System.out.print("Harga       : ");
        double harga = Double.parseDouble(input.nextLine());
        System.out.print("Stok        : ");
        int stok = Integer.parseInt(input.nextLine());

        Barang barang = new Barang(id, nama, harga, stok);

        String sql = "INSERT INTO barang (id_barang, nama_barang, harga, stok) VALUES (?, ?, ?, ?) "
                   + "ON DUPLICATE KEY UPDATE nama_barang = VALUES(nama_barang), "
                   + "harga = VALUES(harga), stok = VALUES(stok)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, barang.getIdBarang());
            ps.setString(2, barang.getNamaBarang());
            ps.setDouble(3, barang.getHarga());
            ps.setInt(4, barang.getStok());
            ps.executeUpdate();
        }

        System.out.println("Data barang berhasil disimpan!");
        System.out.println();
        return barang;
    }

    // 2. Transaksi penjualan
    static void prosesPenjualan(Connection conn, Barang barang) throws SQLException {
        System.out.println("=== TRANSAKSI PENJUALAN ===");
        System.out.print("Kode Member (kosong jika non-member): ");
        String kodeMember = input.nextLine().trim();
        boolean isMember = !kodeMember.isEmpty();

        // Polymorphism: tipe Transaksi, objeknya Reguler atau Member
        Transaksi transaksi = isMember ? new PenjualanMember() : new PenjualanReguler();
        transaksi.prosesTransaksi();

        int jumlah;
        double total;
        System.out.print("Pilih Paket Bundling? (Y/T): ");
        String bundling = input.nextLine().trim();

        if (bundling.equalsIgnoreCase("Y")) {
            System.out.println("Pilih Paket: 1. Hemat Sehat (Aqua + Roti) - Rp 8.000");
            jumlah = 1;
            total = 8000;
        } else {
            System.out.print("Jumlah Beli   : ");
            jumlah = Integer.parseInt(input.nextLine());
            total = barang.getHarga() * jumlah;
        }

        barang.kurangiStok(jumlah);

        double diskon = isMember ? total * 0.10 : 0;
        double bayar = total - diskon;

        System.out.println("Total Belanja : " + rupiah(total));
        System.out.println("Diskon Member : " + rupiah(diskon));
        System.out.println("Total Bayar   : " + rupiah(bayar));
        System.out.print("Metode Bayar  : ");
        String metode = input.nextLine();

        // Simpan ke tabel transaksi
        String kode = buatKodeTransaksi(conn);
        LocalDateTime sekarang = LocalDateTime.now();
        int idTransaksi;

        String sqlTransaksi = "INSERT INTO transaksi (kode_transaksi, tanggal, total, diskon, "
                            + "total_bayar, metode_pembayaran, status_member) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlTransaksi, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, kode);
            ps.setTimestamp(2, Timestamp.valueOf(sekarang));
            ps.setDouble(3, total);
            ps.setDouble(4, diskon);
            ps.setDouble(5, bayar);
            ps.setString(6, metode);
            ps.setString(7, isMember ? "MEMBER" : "REGULER");
            ps.executeUpdate();

            ResultSet rs = ps.getGeneratedKeys();
            rs.next();
            idTransaksi = rs.getInt(1);
        }

        // Simpan ke tabel detail_transaksi
        String sqlDetail = "INSERT INTO detail_transaksi (id_transaksi, id_barang, jumlah, harga, subtotal) "
                         + "VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sqlDetail)) {
            ps.setInt(1, idTransaksi);
            ps.setString(2, barang.getIdBarang());
            ps.setInt(3, jumlah);
            ps.setDouble(4, total / jumlah);
            ps.setDouble(5, total);
            ps.executeUpdate();
        }

        // Update stok barang
        try (PreparedStatement ps = conn.prepareStatement("UPDATE barang SET stok = ? WHERE id_barang = ?")) {
            ps.setInt(1, barang.getStok());
            ps.setString(2, barang.getIdBarang());
            ps.executeUpdate();
        }

        // Cetak struk
        DateTimeFormatter format = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss");
        System.out.println();
        System.out.println("=== STRUK TRANSAKSI ===");
        System.out.println("No. Transaksi : " + kode);
        System.out.println("Tanggal       : " + sekarang.format(format));
        System.out.println("Item          : " + barang.getNamaBarang() + " x " + jumlah);
        System.out.println("Total         : " + rupiah(total));
        System.out.println("Diskon        : " + rupiah(diskon));
        System.out.println("Bayar         : " + rupiah(bayar));
        System.out.println("Terima Kasih...");
    }

    // Membuat kode transaksi otomatis: TRS001, TRS002, dst.
    static String buatKodeTransaksi(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM transaksi")) {
            rs.next();
            return String.format("TRS%03d", rs.getInt(1) + 1);
        }
    }
}