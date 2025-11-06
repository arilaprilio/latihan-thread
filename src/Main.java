import java.sql.*; // Import library untuk koneksi database MySQL

// =========================
// KELAS KONEKSI DATABASE
// =========================
class DBConnection {
    // URL koneksi ke database MySQL (localhost:3306/ecommerce)
    private static final String URL = "jdbc:mysql://localhost:3306/ecommerce?useSSL=false&serverTimezone=UTC";
    // Username untuk login ke database
    private static final String USER = "anon";
    // Password untuk login ke database
    private static final String PASS = "anon";

    // Static block: dijalankan sekali saat class pertama kali dimuat
    static {
        try {
            // Load driver MySQL JDBC agar Java bisa berkomunikasi dengan MySQL
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    // Method untuk mendapatkan koneksi ke database
    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}

// =========================
// KELAS MODEL PRODUK
// =========================
// Class ini merepresentasikan data produk dari database
class Product {
    // Atribut produk
    private int id;          // ID produk
    private String name;     // Nama produk
    private int stock;       // Jumlah stok tersedia
    private double price;    // Harga per unit

    // Constructor untuk membuat objek Product
    public Product(int id, String name, int stock, double price) {
        this.id = id;
        this.name = name;
        this.stock = stock;
        this.price = price;
    }

    // Getter methods untuk mengakses data private
    public int getId() { return id; }
    public String getName() { return name; }
    public int getStock() { return stock; }
    public double getPrice() { return price; }
}

// =========================
// KELAS DAO PRODUK
// =========================
// DAO (Data Access Object) - class untuk operasi database
class ProductDAO {

    // Method untuk mengambil data produk dari database berdasarkan ID
    // synchronized: memastikan hanya 1 thread yang bisa akses method ini pada waktu bersamaan
    public synchronized Product getProduct(int id) throws SQLException {
        // try-with-resources: otomatis menutup koneksi dan statement setelah selesai
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM products WHERE id = ?")) {
            ps.setInt(1, id); // Set parameter ID ke query SQL
            ResultSet rs = ps.executeQuery(); // Eksekusi query SELECT
            if (rs.next()) { // Jika data ditemukan
                // Buat objek Product dari hasil query
                return new Product(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("stock"),
                        rs.getDouble("price")
                );
            }
        }
        return null; // Return null jika produk tidak ditemukan
    }

    // Method untuk mengurangi stok produk di database
    // synchronized: mencegah race condition saat banyak thread mengakses stok bersamaan
    public synchronized boolean reduceStock(int id, int qty) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            ps.setInt(1, qty);  // Jumlah yang akan dikurangi
            ps.setInt(2, id);   // ID produk
            ps.setInt(3, qty);  // Kondisi: stok harus >= qty yang diminta
            int affected = ps.executeUpdate(); // Eksekusi UPDATE
            return affected > 0; // Return true jika ada baris yang ter-update
        }
    }

    // Method untuk menambahkan data transaksi ke tabel transactions
    public void addTransaction(String customer, int productId, int qty, double total) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO transactions (customer_name, product_id, quantity, total_price) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, customer);   // Nama customer
            ps.setInt(2, productId);     // ID produk yang dibeli
            ps.setInt(3, qty);           // Jumlah yang dibeli
            ps.setDouble(4, total);      // Total harga
            ps.executeUpdate();          // Eksekusi INSERT
        }
    }
}

// =========================
// THREAD PENJUALAN
// =========================
// Class untuk menjalankan proses penjualan secara paralel (multithreading)
class SaleThread extends Thread {
    // Data pelanggan dan transaksi
    private String customer;   // Nama pelanggan
    private int productId;     // ID produk yang dibeli
    private int quantity;      // Jumlah yang dibeli
    private ProductDAO dao = new ProductDAO(); // Object untuk akses database

    // Constructor: inisialisasi data transaksi
    public SaleThread(String customer, int productId, int quantity) {
        this.customer = customer;
        this.productId = productId;
        this.quantity = quantity;
    }

    // Method run(): kode yang akan dijalankan oleh thread
    @Override
    public void run() {
        try {
            // 1. Ambil data produk dari database
            Product p = dao.getProduct(productId);
            if (p == null) {
                System.out.println(customer + ": Produk tidak ditemukan!");
                return; // Keluar jika produk tidak ada
            }

            // 2. Synchronized block: hanya 1 thread yang bisa masuk pada satu waktu
            //    Ini penting untuk mencegah overselling (stok minus)
            synchronized (dao) {
                // 3. Coba kurangi stok di database
                boolean success = dao.reduceStock(productId, quantity);
                
                if (success) { // Jika stok mencukupi dan berhasil dikurangi
                    // 4. Hitung total harga
                    double total = p.getPrice() * quantity;
                    
                    // 5. Simpan transaksi ke database
                    dao.addTransaction(customer, productId, quantity, total);

                    // 6. Format angka menjadi format Rupiah (contoh: 18.000.000)
                    //    %,.0f = format dengan pemisah ribuan (,) tanpa desimal
                    //    .replace(',', '.') = ubah koma jadi titik (format Indonesia)
                    String formattedPrice = String.format("%,.0f", total).replace(',', '.');

                    // 7. Tampilkan pesan sukses
                    System.out.println(customer + " berhasil membeli " + quantity + " " + p.getName()
                            + " total Rp" + formattedPrice);
                } else {
                    // Jika stok tidak mencukupi
                    System.out.println(customer + ": Stok " + p.getName() + " tidak mencukupi.");
                }
            }

            // 8. Simulasi jeda waktu transaksi (0.5 detik)
            Thread.sleep(500);
        } catch (Exception e) {
            // Tangani error yang mungkin terjadi
            System.out.println(customer + ": Terjadi error → " + e.getMessage());
        }
    }
}

// =========================
// MAIN PROGRAM
// =========================
public class Main {
    public static void main(String[] args) {
        System.out.println("=== SIMULASI PENJUALAN E-COMMERCE (MULTITHREAD + JDBC) ===");

        // Membuat beberapa thread untuk simulasi pelanggan yang berbelanja bersamaan
        // Format: new SaleThread(nama_customer, id_produk, jumlah_beli)
        SaleThread t1 = new SaleThread("Andi", 1, 2);   // Andi beli produk ID 1 sebanyak 2
        SaleThread t2 = new SaleThread("Budi", 1, 1);   // Budi beli produk ID 1 sebanyak 1
        SaleThread t3 = new SaleThread("Citra", 2, 3);  // Citra beli produk ID 2 sebanyak 3
        SaleThread t4 = new SaleThread("Dewi", 3, 1);   // Dewi beli produk ID 3 sebanyak 1

        // Menjalankan semua thread secara paralel (bersamaan)
        // start() akan memanggil method run() di setiap thread
        t1.start();
        t2.start();
        t3.start();
        t4.start();

        // Tunggu semua thread selesai sebelum program berakhir
        // join() memaksa main thread menunggu sampai thread tersebut selesai
        try {
            t1.join(); // Tunggu t1 selesai
            t2.join(); // Tunggu t2 selesai
            t3.join(); // Tunggu t3 selesai
            t4.join(); // Tunggu t4 selesai
        } catch (InterruptedException e) {
            // Handle jika ada thread yang diinterrupt
            e.printStackTrace();
        }

        // Semua transaksi selesai
        System.out.println("=== TRANSAKSI SELESAI ===");
    }
}
