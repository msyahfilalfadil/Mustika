package com.example.mustika.data.network

import retrofit2.Call
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class ApiResponse<T>(
    val status: String,
    val message: String,
    val data: T?
)

interface ApiService {
    @GET("api.php?action=get_orders")
    fun getOrders(): Call<ApiResponse<List<Any>>>

    @GET("api.php?action=update_status")
    fun updateOrderStatus(
        @Query("order_sn") orderSn: String,
        @Query("status") status: String
    ): Call<ApiResponse<String>>
}

object RetrofitClient {
    // 10.0.2.2 adalah IP localhost PC jika diakses dari Emulator Android
    private const val BASE_URL = "http://10.0.2.2/mustika_api/"

    val instance: ApiService by lazy {
        Retrofit.Builder()
            .baseUrl(BASE_URL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(ApiService::class.java)
    }
}
