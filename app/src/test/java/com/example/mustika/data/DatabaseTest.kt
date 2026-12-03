package com.example.mustika.data

import org.robolectric.RuntimeEnvironment
import com.example.mustika.data.db.MustikaDatabase
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.time.LocalDate

/** Runs the real SQLite schema, sample data and repositories on the JVM. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DatabaseTest {
    private lateinit var database: MustikaDatabase
    private lateinit var users: UserRepository
    private lateinit var orders: OrderRepository

    @Before
    fun setUp() {
        database = MustikaDatabase(RuntimeEnvironment.getApplication())
        users = UserRepository(database)
        orders = OrderRepository(database)
    }

    @After
    fun tearDown() = database.close()

    @Test
    fun `sample accounts can sign in with the demo password`() {
        listOf("admin@mustika.test" to Role.ADMIN, "gudang@mustika.test" to Role.GUDANG, "marketplace@mustika.test" to Role.MARKETPLACE)
            .forEach { (email, role) ->
                val result = users.authenticate(email, "password")
                assertTrue(result is LoginResult.Success)
                assertEquals(role, (result as LoginResult.Success).user.role)
                assertNotNull(result.user.lastLoginAt)
            }
        assertEquals(LoginResult.InvalidCredentials, users.authenticate("admin@mustika.test", "salah"))
        assertEquals(LoginResult.InvalidCredentials, users.authenticate("tidakada@mustika.test", "password"))
    }

    @Test
    fun `five wrong passwords lock the account`() {
        repeat(UserRepository.MAX_FAILED_ATTEMPTS - 1) {
            assertEquals(LoginResult.InvalidCredentials, users.authenticate("gudang@mustika.test", "salah"))
        }
        assertTrue(users.authenticate("gudang@mustika.test", "salah") is LoginResult.Locked)
        assertTrue(users.authenticate("gudang@mustika.test", "password") is LoginResult.Locked)
    }

    @Test
    fun `admin manages accounts`() {
        val admin = (users.authenticate("admin@mustika.test", "password") as LoginResult.Success).user

        assertNull(users.create("Rina", "rina@mustika.test", Role.MARKETPLACE, "rahasia123"))
        assertEquals("Email ini sudah dipakai akun lain.", users.create("Rina 2", "RINA@mustika.test", Role.GUDANG, "rahasia123"))
        assertEquals("Password minimal 8 karakter.", users.create("Dodi", "dodi@mustika.test", Role.GUDANG, "pendek"))

        val rina = users.all().first { it.email == "rina@mustika.test" }
        assertNull(users.update(rina.id, "Rina S", rina.email, Role.GUDANG, isActive = false, newPassword = "", actingUserId = admin.id))
        assertEquals(LoginResult.Inactive, users.authenticate("rina@mustika.test", "rahasia123"))
        assertEquals(Role.GUDANG, users.find(rina.id)!!.role)

        assertTrue(users.update(admin.id, admin.name, admin.email, Role.GUDANG, true, "", admin.id) != null)
        assertTrue(users.delete(admin.id, admin.id) != null)

        assertNull(users.delete(rina.id, admin.id))
        assertNull(users.find(rina.id))
    }

    @Test
    fun `sample orders cover every reconciliation status`() {
        val all = orders.orders()
        assertEquals(21, all.size)
        val statuses = all.map { ReconciliationRules.statusFor(it) }.toSet()
        assertEquals(ReconciliationStatus.entries.toSet(), statuses)

        val notHandled = orders.orders(warehouse = OrderRepository.WarehouseFilter.NotHandled)
        assertTrue(notHandled.all { it.warehouseStatus == null })
        assertEquals(1, orders.orders(search = all.first().orderSn).size)

        val detail = orders.detail(all.first { it.warehouseStatus == WarehouseStatus.DIKIRIM }.orderSn)!!
        assertEquals(WarehouseStatus.entries.toList(), detail.logs.map { it.toStatus })
        assertTrue(detail.items.isNotEmpty())
        assertEquals(1, orders.returns().size)
        assertEquals(16, orders.products().size)
    }

    @Test
    fun `sample warehouse reports show each kind of difference`() {
        val dates = orders.reportDates()
        assertEquals(listOf(LocalDate.now().minusDays(1), LocalDate.now().minusDays(2)), dates)

        val older = orders.warehouseReport(dates[1])
        assertEquals(1, older.count(WarehouseReport.Result.GANTI_VARIAN))
        assertEquals(1, older.count(WarehouseReport.Result.PESANAN_BATAL))

        val yesterday = orders.warehouseReport(dates[0])
        assertEquals(1, yesterday.count(WarehouseReport.Result.JUMLAH_BEDA))
        assertEquals(1, yesterday.count(WarehouseReport.Result.TIDAK_ADA_DI_SHOPEE))
        assertEquals(3, yesterday.count(WarehouseReport.Result.COCOK))

        assertTrue(orders.goodsOut(LocalDate.now().minusDays(29), LocalDate.now()).sumOf { it.quantity } > 0)
    }
}
