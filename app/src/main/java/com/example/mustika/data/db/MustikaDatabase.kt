package com.example.mustika.data.db

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * The local SQLite database. Table and column names follow the web app so both
 * can be described with one data model. Sample data is written once, on first launch.
 */
class MustikaDatabase(context: Context) : SQLiteOpenHelper(context, NAME, null, VERSION) {

    override fun onConfigure(db: SQLiteDatabase) {
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        SCHEMA.forEach(db::execSQL)
        SeedData.insert(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        TABLES.reversed().forEach { db.execSQL("DROP TABLE IF EXISTS $it") }
        onCreate(db)
    }

    companion object {
        const val NAME = "mustika.db"
        const val VERSION = 1

        private val TABLES = listOf(
            "users", "products", "orders", "order_items", "warehouse_logs", "warehouse_shipment_lines", "order_returns",
        )

        val SCHEMA = listOf(
            """
            CREATE TABLE users (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL,
                email TEXT NOT NULL UNIQUE COLLATE NOCASE,
                password_hash TEXT NOT NULL,
                role TEXT NOT NULL CHECK (role IN ('admin', 'admin_gudang', 'admin_marketplace')),
                is_active INTEGER NOT NULL DEFAULT 1,
                failed_attempts INTEGER NOT NULL DEFAULT 0,
                locked_until TEXT,
                last_login_at TEXT,
                created_at TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE products (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                sku TEXT NOT NULL UNIQUE,
                name TEXT NOT NULL,
                category TEXT NOT NULL,
                is_active INTEGER NOT NULL DEFAULT 1
            )
            """,
            """
            CREATE TABLE orders (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shopee_order_sn TEXT NOT NULL UNIQUE,
                buyer_name TEXT NOT NULL,
                courier TEXT NOT NULL,
                tracking_number TEXT,
                marketplace_status TEXT NOT NULL,
                warehouse_status TEXT CHECK (warehouse_status IN ('diterima', 'dikemas', 'siap_kirim', 'dikirim')),
                warehouse_shipped_at TEXT,
                order_placed_at TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE order_items (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                order_id INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                sku TEXT NOT NULL,
                item_name TEXT NOT NULL,
                quantity INTEGER NOT NULL CHECK (quantity > 0)
            )
            """,
            """
            CREATE TABLE warehouse_logs (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                order_id INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                user_name TEXT NOT NULL,
                from_status TEXT,
                to_status TEXT NOT NULL,
                note TEXT,
                created_at TEXT NOT NULL
            )
            """,
            """
            CREATE TABLE warehouse_shipment_lines (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                shipped_on TEXT NOT NULL,
                order_sn TEXT NOT NULL,
                sku TEXT NOT NULL,
                item_name TEXT,
                quantity INTEGER NOT NULL,
                note TEXT
            )
            """,
            """
            CREATE TABLE order_returns (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                order_id INTEGER NOT NULL REFERENCES orders(id) ON DELETE CASCADE,
                shopee_return_sn TEXT NOT NULL UNIQUE,
                reason TEXT NOT NULL,
                status TEXT NOT NULL,
                requested_at TEXT NOT NULL
            )
            """,
            "CREATE INDEX order_items_order_id ON order_items(order_id)",
            "CREATE INDEX warehouse_logs_order_id ON warehouse_logs(order_id)",
            "CREATE INDEX shipment_lines_shipped_on ON warehouse_shipment_lines(shipped_on)",
            "CREATE INDEX shipment_lines_order_sn ON warehouse_shipment_lines(order_sn)",
        ).map { it.trimIndent() }
    }
}
