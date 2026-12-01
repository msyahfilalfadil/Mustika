-- SQL Dump & Migrasi Database MySQL XAMPP Aplikasi PT Mustika Makmur Abadi (mma_ops)
CREATE DATABASE IF NOT EXISTS mma_ops;
USE mma_ops;

-- 1. Tabel Users (Memastikan Peran OWNER)
CREATE TABLE IF NOT EXISTS users (
    id VARCHAR(10) PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    email VARCHAR(100) NOT NULL UNIQUE,
    role VARCHAR(50) NOT NULL,
    pin VARCHAR(50) NOT NULL,
    is_active TINYINT(1) DEFAULT 1,
    last_login VARCHAR(50) DEFAULT 'Hari ini'
);

INSERT INTO users (id, name, email, role, pin) VALUES
('U01', 'Pak Owner Demo', 'owner@mustika.test', 'OWNER', 'password'),
('U02', 'Budi Gudang Demo', 'gudang@mustika.test', 'ADMIN_GUDANG', 'password'),
('U03', 'Siti Marketplace Demo', 'marketplace@mustika.test', 'MARKETPLACE', 'password'),
('U04', 'Admin Menu Toko', 'menu@mustika.test', 'STORE_MENU', 'password'),
('U05', 'Andi Pembeli', 'pembeli@mustika.test', 'CUSTOMER', 'password')
ON DUPLICATE KEY UPDATE role=VALUES(role), name=VALUES(name);

-- 2. Tabel Products (Foto dirapikan menjadi foto VARCHAR(255) NULL)
CREATE TABLE IF NOT EXISTS products (
    id VARCHAR(10) PRIMARY KEY,
    nama VARCHAR(150) NOT NULL,
    sku VARCHAR(100) NOT NULL UNIQUE,
    kategori VARCHAR(50) NOT NULL,
    harga INT NOT NULL,
    stok INT NOT NULL,
    rak VARCHAR(50) DEFAULT 'Rak A-01',
    deskripsi TEXT,
    foto VARCHAR(255) DEFAULT NULL,
    tampil TINYINT(1) DEFAULT 1,
    dihapus TINYINT(1) DEFAULT 0
);

INSERT INTO products (id, nama, sku, kategori, harga, stok, rak, deskripsi, foto, tampil, dihapus) VALUES
('P01', 'Yummy Bites Meal Potato & Cheese (Step 1)', 'YB-MEAL-POTCHEESE-1', 'Step 1', 32000, 45, 'Rak A-01', 'Bubur MPASI siap santap resep rumahan untuk tahap awal Si Kecil usia 6 bulan.', NULL, 1, 0),
('P02', 'Yummy Bites Meal Chicken Risotto with Cheese', 'YB-MEAL-CHIXRISOTTO-3', 'Step 3', 35000, 38, 'Rak A-02', 'Risotto ayam dan keju bertekstur lebih kaya untuk usia 10 bulan ke atas.', NULL, 1, 0),
('P07', 'Koshikari 5 Kg', 'BJ-KOSHI-5KG', 'Beras Premium', 175000, 30, 'Rak B-01', 'Beras jepang Koshihikari bertekstur pulen legit istimewa.', NULL, 1, 0)
ON DUPLICATE KEY UPDATE nama=VALUES(nama);

-- 3. Tabel Orders (Ditambahkan diproses_oleh, dikirim_pada, selesai_dikemas_pada)
CREATE TABLE IF NOT EXISTS orders (
    order_sn VARCHAR(50) PRIMARY KEY,
    customer_name VARCHAR(100) NOT NULL,
    courier VARCHAR(50) NOT NULL,
    tracking_number VARCHAR(100) NOT NULL,
    rack_location VARCHAR(50) NOT NULL,
    status VARCHAR(50) NOT NULL,
    marketplace_status VARCHAR(50) DEFAULT 'READY_TO_SHIP',
    order_date DATETIME DEFAULT CURRENT_TIMESTAMP,
    diproses_oleh VARCHAR(10) DEFAULT NULL,
    dikirim_pada DATETIME DEFAULT NULL,
    selesai_dikemas_pada DATETIME DEFAULT NULL,
    FOREIGN KEY (diproses_oleh) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
);

INSERT INTO orders (order_sn, customer_name, courier, tracking_number, rack_location, status, diproses_oleh) VALUES
('2410269ABC01', 'Dewi Lestari (Surabaya)', 'SPX Standard', 'SPXID029182910', 'RAK-A1', 'perlu_validasi', 'U02'),
('2410269ABC02', 'Ahmad Faiz (Sidoarjo)', 'J&T Express', 'JT9283749201', 'RAK-B2', 'diterima', 'U02'),
('2410269ABC05', 'Hendra Wijaya (Jakarta)', 'SPX Standard', 'SPXID918204918', 'RAK-D1', 'dikirim', 'U02')
ON DUPLICATE KEY UPDATE status=VALUES(status);

-- 4. Tabel warehouse_process_logs Baru
CREATE TABLE IF NOT EXISTS warehouse_process_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id VARCHAR(50) DEFAULT NULL,
    user_id VARCHAR(10) DEFAULT NULL,
    from_status VARCHAR(50) DEFAULT NULL,
    to_status VARCHAR(50) NOT NULL,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(order_sn) ON DELETE SET NULL ON UPDATE CASCADE,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL ON UPDATE CASCADE
);

-- 5. Tabel reconciliation_records Baru
CREATE TABLE IF NOT EXISTS reconciliation_records (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id VARCHAR(50) NOT NULL,
    match_status VARCHAR(50) NOT NULL DEFAULT 'SESUAI',
    checked_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (order_id) REFERENCES orders(order_sn) ON DELETE CASCADE ON UPDATE CASCADE
);
