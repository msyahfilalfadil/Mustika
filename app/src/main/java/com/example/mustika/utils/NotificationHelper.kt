package com.example.mustika.utils

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.mustika.data.SettingsRepository
import kotlinx.coroutines.flow.first

object NotificationHelper {
    const val CHANNEL_ORDER = "channel_order"
    const val CHANNEL_RETURN = "channel_return"
    const val CHANNEL_STOCK = "channel_stock"

    fun createNotificationChannels(context: Context) {
        val nameOrder = "Pesanan Baru"
        val descOrder = "Notifikasi pesanan masuk dari marketplace"
        val channelOrder = NotificationChannel(CHANNEL_ORDER, nameOrder, NotificationManager.IMPORTANCE_HIGH).apply {
            description = descOrder
        }

        val nameReturn = "Retur Masuk"
        val descReturn = "Notifikasi pengajuan retur dari pembeli"
        val channelReturn = NotificationChannel(CHANNEL_RETURN, nameReturn, NotificationManager.IMPORTANCE_HIGH).apply {
            description = descReturn
        }

        val nameStock = "Stok Menipis"
        val descStock = "Peringatan otomatis stok gudang menipis"
        val channelStock = NotificationChannel(CHANNEL_STOCK, nameStock, NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = descStock
        }

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.createNotificationChannel(channelOrder)
        notificationManager.createNotificationChannel(channelReturn)
        notificationManager.createNotificationChannel(channelStock)
    }

    @SuppressLint("MissingPermission")
    suspend fun sendNotification(context: Context, channelId: String, title: String, message: String, notificationId: Int) {
        val repo = SettingsRepository(context)
        val shouldSend = when (channelId) {
            CHANNEL_ORDER -> repo.notifOrderFlow.first()
            CHANNEL_RETURN -> repo.notifReturnFlow.first()
            CHANNEL_STOCK -> repo.notifStockFlow.first()
            else -> true
        }

        if (!shouldSend) return

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                return
            }
        }

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        with(NotificationManagerCompat.from(context)) {
            notify(notificationId, builder.build())
        }
    }

    suspend fun sendTestNotification(context: Context, type: String) {
        createNotificationChannels(context)
        when (type) {
            "order" -> sendNotification(context, CHANNEL_ORDER, "📦 Tes Pesanan Baru", "Pesanan #SPX-2409-8812 berhasil disimulasikan.", 101)
            "return" -> sendNotification(context, CHANNEL_RETURN, "🔄 Tes Retur Masuk", "Pengajuan retur baru diterima untuk diverifikasi.", 102)
            "stock" -> sendNotification(context, CHANNEL_STOCK, "⚠️ Tes Stok Menipis", "Stok produk Yummy Bites tersisa 3 pcs di Rak A-04.", 103)
        }
    }
}
