package com.example.mustika.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.google.gson.GsonBuilder
import com.google.gson.JsonDeserializer
import com.google.gson.JsonPrimitive
import com.google.gson.JsonSerializer
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.time.LocalDateTime

val Context.appPersistenceDataStore by preferencesDataStore(name = "mma_persistence")

object PersistenceManager {
    private val GSON = GsonBuilder()
        .registerTypeAdapter(LocalDateTime::class.java, JsonDeserializer { json, _, _ ->
            try {
                if (json == null || json.isJsonNull) LocalDateTime.now()
                else LocalDateTime.parse(json.asString)
            } catch (e: Exception) { LocalDateTime.now() }
        })
        .registerTypeAdapter(LocalDateTime::class.java, JsonSerializer { src: LocalDateTime, _, _ ->
            JsonPrimitive(src.toString())
        })
        .registerTypeAdapter(Product::class.java, JsonDeserializer { json, _, _ ->
            val obj = json.asJsonObject
            Product(
                id = obj.get("id")?.asString ?: "P01",
                name = obj.get("name")?.asString?.ifBlank { "Produk" } ?: "Produk",
                sku = obj.get("sku")?.asString?.ifBlank { "SKU-001" } ?: "SKU-001",
                category = obj.get("category")?.asString?.ifBlank { "Umum" } ?: "Umum",
                price = obj.get("price")?.asInt ?: 10000,
                stock = obj.get("stock")?.asInt ?: 10,
                weight = obj.get("weight")?.asInt ?: 100,
                description = obj.get("description")?.asString?.ifBlank { "Deskripsi produk" } ?: "Deskripsi produk",
                isActive = obj.get("isActive")?.asBoolean ?: true,
                imageUrl = obj.get("imageUrl")?.asString,
                rating = obj.get("rating")?.asDouble ?: 4.8,
                soldCount = obj.get("soldCount")?.asInt ?: 120,
                ageLabel = obj.get("ageLabel")?.asString?.ifBlank { "6+ bulan" } ?: "6+ bulan"
            )
        })
        .create()

    private val KEY_ORDERS = stringPreferencesKey("persisted_orders")
    private val KEY_PRODUCTS = stringPreferencesKey("persisted_products")
    private val KEY_RETURNS = stringPreferencesKey("persisted_returns")
    private val KEY_LOGS = stringPreferencesKey("persisted_logs")
    private val KEY_USERS = stringPreferencesKey("persisted_users")
    private val KEY_ADDRESSES = stringPreferencesKey("persisted_addresses")
    private val KEY_WISHLIST = stringPreferencesKey("persisted_wishlist")
    private val KEY_SEARCH_HISTORY = stringPreferencesKey("persisted_search_history")
    private val KEY_NOTIFICATIONS = stringPreferencesKey("persisted_notifications")

    fun saveData(
        context: Context,
        orders: List<Order>,
        products: List<Product>,
        returns: List<OrderReturn>,
        logs: List<WarehouseLog>,
        users: List<User>,
        addresses: List<Address>,
        wishlist: List<String>,
        searchHistory: List<String>,
        notifications: List<BuyerNotification>
    ) {
        val ordersJson = GSON.toJson(orders)
        val productsJson = GSON.toJson(products)
        val returnsJson = GSON.toJson(returns)
        val logsJson = GSON.toJson(logs)
        val usersJson = GSON.toJson(users)
        val addressesJson = GSON.toJson(addresses)
        val wishlistJson = GSON.toJson(wishlist)
        val searchJson = GSON.toJson(searchHistory)
        val notifJson = GSON.toJson(notifications)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                context.appPersistenceDataStore.edit { prefs ->
                    prefs[KEY_ORDERS] = ordersJson
                    prefs[KEY_PRODUCTS] = productsJson
                    prefs[KEY_RETURNS] = returnsJson
                    prefs[KEY_LOGS] = logsJson
                    prefs[KEY_USERS] = usersJson
                    prefs[KEY_ADDRESSES] = addressesJson
                    prefs[KEY_WISHLIST] = wishlistJson
                    prefs[KEY_SEARCH_HISTORY] = searchJson
                    prefs[KEY_NOTIFICATIONS] = notifJson
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    fun loadOrders(context: Context): List<Order>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_ORDERS] } ?: return null
        return try {
            val type = object : TypeToken<List<Order>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadProducts(context: Context): List<Product>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_PRODUCTS] } ?: return null
        return try {
            val type = object : TypeToken<List<Product>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadReturns(context: Context): List<OrderReturn>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_RETURNS] } ?: return null
        return try {
            val type = object : TypeToken<List<OrderReturn>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadLogs(context: Context): List<WarehouseLog>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_LOGS] } ?: return null
        return try {
            val type = object : TypeToken<List<WarehouseLog>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadUsers(context: Context): List<User>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_USERS] } ?: return null
        return try {
            val type = object : TypeToken<List<User>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadAddresses(context: Context): List<Address>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_ADDRESSES] } ?: return null
        return try {
            val type = object : TypeToken<List<Address>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadWishlist(context: Context): List<String>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_WISHLIST] } ?: return null
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadSearchHistory(context: Context): List<String>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_SEARCH_HISTORY] } ?: return null
        return try {
            val type = object : TypeToken<List<String>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }

    fun loadNotifications(context: Context): List<BuyerNotification>? {
        val json = runBlocking(Dispatchers.IO) { context.appPersistenceDataStore.data.first()[KEY_NOTIFICATIONS] } ?: return null
        return try {
            val type = object : TypeToken<List<BuyerNotification>>() {}.type
            GSON.fromJson(json, type)
        } catch (e: Exception) { null }
    }
}
