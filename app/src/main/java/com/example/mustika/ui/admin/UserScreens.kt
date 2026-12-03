package com.example.mustika.ui.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.mustika.data.AppData
import com.example.mustika.data.Role
import com.example.mustika.data.Session
import com.example.mustika.data.UserRepository
import com.example.mustika.ui.components.Badge
import com.example.mustika.ui.components.EmptyState
import com.example.mustika.ui.components.Loading
import com.example.mustika.ui.components.Tone
import com.example.mustika.ui.components.formatted
import com.example.mustika.ui.components.rememberQuery
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Staff accounts. The only screen in the app that changes data, and only the Admin sees it. */
@Composable
fun UserListScreen(onCreate: () -> Unit, onEdit: (Long) -> Unit, modifier: Modifier = Modifier) {
    val users by rememberQuery { AppData.users.all() }
    val me = Session.user?.id

    Box(modifier.fillMaxSize()) {
        val list = users
        when {
            list == null -> Loading()
            list.isEmpty() -> EmptyState("Belum ada akun", "Tambahkan akun untuk staf gudang dan marketplace.")
            else -> LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(list, key = { it.id }) { user ->
                    Card(onClick = { onEdit(user.id) }, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    user.name + if (user.id == me) " (Anda)" else "",
                                    style = MaterialTheme.typography.titleSmall,
                                    modifier = Modifier.weight(1f),
                                )
                                Badge(user.role.label, Tone.INFO)
                            }
                            Text(user.email, style = MaterialTheme.typography.bodySmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                if (!user.isActive) Badge("Nonaktif", Tone.DANGER)
                                Text(
                                    user.lastLoginAt?.let { "Terakhir masuk ${it.formatted()}" } ?: "Belum pernah masuk",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = onCreate,
            icon = { Icon(Icons.Default.Add, contentDescription = null) },
            text = { Text("Tambah akun") },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        )
    }
}

/** Create a staff account ([userId] null) or edit one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserFormScreen(userId: Long?, onDone: () -> Unit) {
    val actingId = Session.user?.id ?: return
    val isNew = userId == null
    val isSelf = userId == actingId

    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var role by rememberSaveable { mutableStateOf(Role.GUDANG) }
    var isActive by rememberSaveable { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    var loaded by rememberSaveable { mutableStateOf(isNew) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(userId) {
        if (userId != null && !loaded) {
            val user = withContext(Dispatchers.IO) { AppData.users.find(userId) }
            if (user == null) {
                onDone()
                return@LaunchedEffect
            }
            name = user.name
            email = user.email
            role = user.role
            isActive = user.isActive
            loaded = true
        }
    }

    fun run(action: () -> String?) {
        busy = true
        error = null
        scope.launch {
            val message = withContext(Dispatchers.IO) { action() }
            withContext(Dispatchers.Main.immediate) {
                busy = false
                if (message == null) onDone() else error = message
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "Tambah akun" else "Ubah akun") },
                navigationIcon = {
                    IconButton(onClick = onDone) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Kembali") }
                },
            )
        },
    ) { padding ->
        if (!loaded) {
            Loading(Modifier.padding(padding))
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            OutlinedTextField(name, { name = it }, label = { Text("Nama") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            OutlinedTextField(
                email, { email = it },
                label = { Text("Email") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                password, { password = it },
                label = { Text(if (isNew) "Password" else "Password baru") },
                supportingText = {
                    Text(
                        if (isNew) "Minimal ${UserRepository.MIN_PASSWORD_LENGTH} karakter."
                        else "Kosongkan bila password tidak diganti.",
                    )
                },
                singleLine = true,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                modifier = Modifier.fillMaxWidth(),
            )

            Text("Peran", style = MaterialTheme.typography.titleSmall)
            Column(Modifier.selectableGroup()) {
                Role.entries.forEach { option ->
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = role == option,
                                enabled = !isSelf,
                                role = SemanticsRole.RadioButton,
                                onClick = { role = option },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RadioButton(selected = role == option, onClick = null, enabled = !isSelf)
                        Column(Modifier.padding(start = 8.dp)) {
                            Text(option.label, style = MaterialTheme.typography.bodyMedium)
                            Text(roleDescription(option), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            if (!isNew) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Akun aktif", style = MaterialTheme.typography.bodyMedium)
                        Text(
                            "Akun nonaktif tidak bisa masuk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = isActive, onCheckedChange = { isActive = it }, enabled = !isSelf)
                }
            }

            if (isSelf) {
                Text(
                    "Peran dan status akun Anda sendiri tidak bisa diubah, supaya selalu ada Admin yang bisa masuk.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }

            Button(
                onClick = {
                    run {
                        if (userId == null) AppData.users.create(name, email, role, password)
                        else AppData.users.update(userId, name, email, role, isActive, password, actingId)
                            // Keep the name shown in the top bar current after editing your own account.
                            .also { if (it == null && isSelf) AppData.users.find(actingId)?.let(Session::signIn) }
                    }
                },
                enabled = !busy,
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (isNew) "Simpan akun" else "Simpan perubahan") }

            if (!isNew && !isSelf) {
                OutlinedButton(
                    onClick = { confirmDelete = true },
                    enabled = !busy,
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Hapus akun", color = MaterialTheme.colorScheme.error) }
            }
        }
    }

    if (confirmDelete && userId != null) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Hapus akun $name?") },
            text = { Text("Akun ini tidak bisa masuk lagi dan tidak bisa dikembalikan. Untuk menghentikan akses sementara, nonaktifkan saja.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmDelete = false
                    run { AppData.users.delete(userId, actingId) }
                }) { Text("Hapus", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Batal") } },
        )
    }
}

private fun roleDescription(role: Role): String = when (role) {
    Role.ADMIN -> "Melihat semua laporan dan mengelola akun."
    Role.GUDANG -> "Memantau pesanan, laporan gudang, dan barang keluar."
    Role.MARKETPLACE -> "Memantau pesanan Shopee, pengembalian, dan produk."
}
