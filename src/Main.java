import java.sql.*;

// =========================
// KELAS KONEKSI DATABASE
// =========================
class DBConnection {
    private static final String URL = "jdbc:mysql://localhost:3306/ecommerce?useSSL=false&serverTimezone=UTC";
    private static final String USER = "anon";
    private static final String PASS = "anon";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            e.printStackTrace();
        }
    }

    public static Connection getConnection() throws SQLException {
        return DriverManager.getConnection(URL, USER, PASS);
    }
}

// =========================
// KELAS MODEL PRODUK
// =========================
class Product {
    private int id;
    private String name;
    private int stock;
    private double price;

    public Product(int id, String name, int stock, double price) {
        this.id = id;
        this.name = name;
        this.stock = stock;
        this.price = price;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public int getStock() { return stock; }
    public double getPrice() { return price; }
}

// =========================
// KELAS DAO PRODUK
// =========================
class ProductDAO {

    // Mengambil produk dari database
    public synchronized Product getProduct(int id) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement("SELECT * FROM products WHERE id = ?")) {
            ps.setInt(1, id);
            ResultSet rs = ps.executeQuery();
            if (rs.next()) {
                return new Product(
                        rs.getInt("id"),
                        rs.getString("name"),
                        rs.getInt("stock"),
                        rs.getDouble("price")
                );
            }
        }
        return null;
    }

    // Mengurangi stok produk
    public synchronized boolean reduceStock(int id, int qty) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "UPDATE products SET stock = stock - ? WHERE id = ? AND stock >= ?")) {
            ps.setInt(1, qty);
            ps.setInt(2, id);
            ps.setInt(3, qty);
            int affected = ps.executeUpdate();
            return affected > 0;
        }
    }

    // Menambahkan transaksi ke tabel
    public void addTransaction(String customer, int productId, int qty, double total) throws SQLException {
        try (Connection c = DBConnection.getConnection();
             PreparedStatement ps = c.prepareStatement(
                     "INSERT INTO transactions (customer_name, product_id, quantity, total_price) VALUES (?, ?, ?, ?)")) {
            ps.setString(1, customer);
            ps.setInt(2, productId);
            ps.setInt(3, qty);
            ps.setDouble(4, total);
            ps.executeUpdate();
        }
    }
}

// =========================
// THREAD PENJUALAN
// =========================
class SaleThread extends Thread {
    private String customer;
    private int productId;
    private int quantity;
    private ProductDAO dao = new ProductDAO();

    public SaleThread(String customer, int productId, int quantity) {
        this.customer = customer;
        this.productId = productId;
        this.quantity = quantity;
    }

    @Override
    public void run() {
        try {
            Product p = dao.getProduct(productId);
            if (p == null) {
                System.out.println(customer + ": Produk tidak ditemukan!");
                return;
            }

            synchronized (dao) {
                boolean success = dao.reduceStock(productId, quantity);
                if (success) {
                    double total = p.getPrice() * quantity;
                    dao.addTransaction(customer, productId, quantity, total);

                    // Format angka menjadi format Rupiah
                    String formattedPrice = String.format("%,.0f", total).replace(',', '.');

                    System.out.println(customer + " berhasil membeli " + quantity + " " + p.getName()
                            + " total Rp" + formattedPrice);
                } else {
                    System.out.println(customer + ": Stok " + p.getName() + " tidak mencukupi.");
                }
            }

            Thread.sleep(500); // jeda simulasi
        } catch (Exception e) {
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

        // Membuat beberapa pelanggan yang berbelanja bersamaan
        SaleThread t1 = new SaleThread("Andi", 1, 2);
        SaleThread t2 = new SaleThread("Budi", 1, 1);
        SaleThread t3 = new SaleThread("Citra", 2, 3);
        SaleThread t4 = new SaleThread("Dewi", 3, 1);

        // Menjalankan thread (paralel)
        t1.start();
        t2.start();
        t3.start();
        t4.start();

        // Tunggu semua thread selesai
        try {
            t1.join();
            t2.join();
            t3.join();
            t4.join();
        } catch (InterruptedException e) {
            e.printStackTrace();
        }

        System.out.println("=== TRANSAKSI SELESAI ===");
    }
}
