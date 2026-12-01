package com.example.mustika.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.google.gson.JsonObject
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import java.io.File
import java.io.FileOutputStream
import java.net.SocketTimeoutException
import java.net.UnknownHostException

object ProductRemoteRepository {

    suspend fun fetchProducts(context: Context): Result<List<Product>> {
        return try {
            val api = ApiClient.getInstance(context)
            val response = api.getProducts()
            if (response.isSuccessful) {
                val body = response.body()
                val items = body?.data.orEmpty()
                val products = items.map { item ->
                    Product(
                        id = item.id,
                        name = item.nama ?: "Produk",
                        sku = item.sku ?: "SKU-${item.id}",
                        category = item.kategori ?: "Umum",
                        price = item.harga ?: 10000,
                        stock = item.stok ?: 0,
                        weight = 100,
                        description = item.deskripsi.orEmpty(),
                        isActive = item.tampil == 1,
                        imageUrl = item.foto_url?.ifBlank { null } ?: item.foto?.ifBlank { null },
                        rackLocation = item.rak ?: "Rak A-01",
                        isArchived = item.dihapus == 1
                    )
                }
                Result.success(products)
            } else {
                Result.failure(Exception("Gagal memuat produk dari server (Kode: ${response.code()})"))
            }
        } catch (e: SocketTimeoutException) {
            Result.failure(Exception("Tidak dapat terhubung ke server. Waktu habis (Timeout). Pastikan HP dan laptop satu WiFi dan XAMPP menyala."))
        } catch (e: UnknownHostException) {
            Result.failure(Exception("Tidak dapat terhubung ke server. Periksa alamat server XAMPP Anda."))
        } catch (e: Exception) {
            Result.failure(Exception("Terjadi kesalahan: ${e.localizedMessage}"))
        }
    }

    suspend fun addProduct(context: Context, product: Product): Result<String> {
        return try {
            val api = ApiClient.getInstance(context)
            val body = JsonObject().apply {
                addProperty("nama", product.name)
                addProperty("sku", product.sku)
                addProperty("kategori", product.category)
                addProperty("deskripsi", product.description)
                addProperty("harga", product.price)
                addProperty("stok", product.stock)
                addProperty("rak", product.rackLocation)
                addProperty("foto", product.imageUrl.orEmpty())
                addProperty("tampil", if (product.isActive) 1 else 0)
            }
            val response = api.addProduct(body)
            if (response.isSuccessful) {
                Result.success("Berhasil")
            } else {
                val errorBody = response.errorBody()?.string().orEmpty()
                if (response.code() == 409) {
                    Result.failure(Exception("SKU sudah dipakai produk lain"))
                } else {
                    Result.failure(Exception(errorBody.ifBlank { "Gagal menambah produk" }))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke server: ${e.localizedMessage}"))
        }
    }

    suspend fun updateProduct(context: Context, id: String, product: Product): Result<String> {
        return try {
            val api = ApiClient.getInstance(context)
            val body = JsonObject().apply {
                addProperty("nama", product.name)
                addProperty("sku", product.sku)
                addProperty("kategori", product.category)
                addProperty("deskripsi", product.description)
                addProperty("harga", product.price)
                addProperty("stok", product.stock)
                addProperty("rak", product.rackLocation)
                addProperty("foto", product.imageUrl.orEmpty())
                addProperty("tampil", if (product.isActive) 1 else 0)
            }
            val response = api.updateProduct(id, body)
            if (response.isSuccessful) {
                Result.success("Berhasil")
            } else {
                val errorBody = response.errorBody()?.string().orEmpty()
                if (response.code() == 409) {
                    Result.failure(Exception("SKU sudah dipakai produk lain"))
                } else {
                    Result.failure(Exception(errorBody.ifBlank { "Gagal mengubah produk" }))
                }
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke server: ${e.localizedMessage}"))
        }
    }

    suspend fun deleteProduct(context: Context, id: String): Result<String> {
        return try {
            val api = ApiClient.getInstance(context)
            val response = api.deleteProduct(id)
            if (response.isSuccessful) {
                Result.success("Berhasil")
            } else {
                Result.failure(Exception("Gagal menghapus produk"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Gagal terhubung ke server: ${e.localizedMessage}"))
        }
    }

    suspend fun uploadImage(context: Context, imageUri: Uri): Result<String> {
        return try {
            val compressedFile = compressImage(context, imageUri) ?: return Result.failure(Exception("Gagal memproses gambar"))
            val requestFile = compressedFile.asRequestBody("image/jpeg".toMediaTypeOrNull())
            val body = MultipartBody.Part.createFormData("foto", compressedFile.name, requestFile)

            val api = ApiClient.getInstance(context)
            val response = api.uploadImage(body)
            if (response.isSuccessful) {
                val res = response.body()
                if (res?.path != null) {
                    Result.success(res.path)
                } else {
                    Result.failure(Exception(res?.error ?: "Gagal mengunggah foto"))
                }
            } else {
                Result.failure(Exception("Gagal mengunggah foto ke server"))
            }
        } catch (e: Exception) {
            Result.failure(Exception("Error upload foto: ${e.localizedMessage}"))
        }
    }

    private fun compressImage(context: Context, uri: Uri): File? {
        return try {
            val inputStream = context.contentResolver.openInputStream(uri) ?: return null
            val originalBitmap = BitmapFactory.decodeStream(inputStream)
            inputStream.close()

            val maxWidth = 1280
            val maxHeight = 1280
            var width = originalBitmap.width
            var height = originalBitmap.height

            if (width > maxWidth || height > maxHeight) {
                val ratio = width.toFloat() / height.toFloat()
                if (ratio > 1) {
                    width = maxWidth
                    height = (maxWidth / ratio).toInt()
                } else {
                    height = maxHeight
                    width = (maxHeight * ratio).toInt()
                }
            }

            val resizedBitmap = Bitmap.createScaledBitmap(originalBitmap, width, height, true)
            val file = File(context.cacheDir, "compressed_${System.currentTimeMillis()}.jpg")
            val outputStream = FileOutputStream(file)
            resizedBitmap.compress(Bitmap.CompressFormat.JPEG, 80, outputStream)
            outputStream.flush()
            outputStream.close()
            file
        } catch (e: Exception) {
            null
        }
    }
}
