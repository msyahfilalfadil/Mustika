package com.example.mustika.ui.gudang

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.mustika.data.OrderRepository
import com.example.mustika.data.OrderStatus
import com.example.mustika.ui.components.MmaTopBar

// Scanner disimulasikan dengan input manual. Kamera asli (CameraX + ML Kit) bisa ditambah nanti.
@Composable
fun ScanScreen(onBack: () -> Unit, onFound: (String) -> Unit) {
    var query by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    fun search() {
        val order = OrderRepository.find(query)
        if (order == null) {
            error = "Pesanan tidak ditemukan"
        } else {
            onFound(order.orderSn)
        }
    }

    Scaffold(
        topBar = { MmaTopBar(title = "Scan resi / rak", onBack = onBack) }
    ) { inner ->
        Column(
            modifier = Modifier.fillMaxSize().padding(inner).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth().height(200.dp),
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        "Arahkan kamera ke barcode resi atau rak\n(simulasi)",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = {
                    query = it
                    error = null
                },
                label = { Text("Order SN atau nomor resi") },
                singleLine = true,
                isError = error != null,
                supportingText = { error?.let { Text(it) } },
                modifier = Modifier.fillMaxWidth()
            )

            Button(onClick = { search() }, modifier = Modifier.fillMaxWidth()) {
                Text("Cari pesanan")
            }

            OutlinedButton(
                onClick = {
                    OrderRepository.orders
                        .firstOrNull { it.status == OrderStatus.SIAP_DIKEMAS }
                        ?.let { onFound(it.orderSn) }
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Simulasikan scan barcode")
            }

            Text(
                "Contoh resi: SPX-2609-8812",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
