package com.example.mustika.data

import com.google.gson.JsonObject
import retrofit2.Response
import retrofit2.http.*

data class ApiProductResponse(
    val data: List<ApiProductItem>?
)

data class ApiProductItem(
    val id: String,
    val nama: String?,
    val sku: String?,
    val kategori: String?,
    val deskripsi: String?,
    val harga: Int?,
    val stok: Int?,
    val rak: String?,
    val foto: String?,
    val foto_url: String?,
    val tampil: Int?,
    val dihapus: Int?
)

data class UploadResponse(
    val path: String?,
    val error: String?
)

interface ApiService {
    @GET("products.php")
    suspend fun getProducts(): Response<ApiProductResponse>

    @POST("products.php")
    suspend fun addProduct(@Body body: JsonObject): Response<JsonObject>

    @PUT("products.php")
    suspend fun updateProduct(@Query("id") id: String, @Body body: JsonObject): Response<JsonObject>

    @DELETE("products.php")
    suspend fun deleteProduct(@Query("id") id: String): Response<JsonObject>

    @Multipart
    @POST("upload.php")
    suspend fun uploadImage(@Part file: okhttp3.MultipartBody.Part): Response<UploadResponse>
}
