# E-Commerce Simulation using Thread and JDBC

## Identitas

**Nama:** L Aprilio Apriziano

**NIM:** F1D02310068

**Kelas:** A

---

## Deskripsi Tugas

Setiap pelanggan dijalankan sebagai **Thread** yang melakukan transaksi pembelian produk secara paralel (simultan).  
Program juga menggunakan **JDBC** untuk berkomunikasi dengan database MySQL yang menyimpan data **produk** dan **transaksi**.

---

## Fitur Utama
- Menggunakan **class Thread**.
- Menggunakan **JDBC MySQL** untuk operasi database `connect`, `select`, `update`, `insert`.
- Menggunakan **sinkronisasi (`synchronized`)** agar stok produk tidak berkurang ganda.
- Simulasi beberapa pelanggan yang membeli produk secara bersamaan.

---

## Struktur Database

Gunakan MySQL dengan database bernama `ecommerce`.

```sql
CREATE DATABASE ecommerce;
USE ecommerce;

CREATE TABLE products (
  id INT PRIMARY KEY AUTO_INCREMENT,
  name VARCHAR(100),
  price DOUBLE,
  stock INT
);

CREATE TABLE transactions (
  id INT PRIMARY KEY AUTO_INCREMENT,
  customer_name VARCHAR(100),
  product_id INT,
  quantity INT,
  total_price DOUBLE,
  created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO products (name, price, stock) VALUES
('Laptop', 9000000, 5),
('Mouse', 150000, 10),
('Keyboard', 250000, 7);
````

---

## Alur Program

1. Program membuat 4 thread pelanggan (`SaleThread`):

   * Andi membeli 2 Laptop
   * Budi membeli 1 Laptop
   * Citra membeli 3 Mouse
   * Dewi membeli 1 Keyboard
2. Semua thread berjalan **bersamaan**.
3. Masing-masing thread mengakses database, mengurangi stok, dan mencatat transaksi.
4. Menggunakan `synchronized` agar stok tidak minus akibat akses bersamaan.
5. Setelah semua selesai (`join()`), program menampilkan pesan transaksi selesai.

---

## Screenshot Program 

![Console Output](SS.png)