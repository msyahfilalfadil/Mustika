package com.example.mustika.data

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.mustika.data.db.MustikaDatabase

/** One database and its repositories for the whole app, created in MainActivity. */
object AppData {
    private lateinit var database: MustikaDatabase
    lateinit var users: UserRepository
        private set
    lateinit var orders: OrderRepository
        private set

    fun init(context: Context) {
        if (::database.isInitialized) return
        database = MustikaDatabase(context.applicationContext)
        users = UserRepository(database)
        orders = OrderRepository(database)
    }
}

/** The signed-in staff member. Kept in memory only, so closing the app signs out. */
object Session {
    var user by mutableStateOf<User?>(null)
        private set

    fun signIn(user: User) {
        this.user = user
    }

    fun signOut() {
        user = null
    }
}
