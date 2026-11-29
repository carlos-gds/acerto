package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.db.AppDatabase
import com.example.data.model.BillParticipantShare
import com.example.data.model.InstallmentItem
import com.example.data.model.MY_PERSON_ID
import com.example.data.repository.FinanceRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Editar conta dividida com várias pessoas: valores, quem entra/sai e pagamentos preservados. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class SharedBillEditTest {
    private lateinit var db: AppDatabase
    private lateinit var repo: FinanceRepository
    private var mae = 0L
    private var vo = 0L

    @Before
    fun setUp() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java).build()
        repo = FinanceRepository(db.personDao(), db.expenseDao(), db.installmentDao(), db)
        runBlocking {
            mae = repo.insertPerson("Mãe")
            vo = repo.insertPerson("Vó")
        }
    }

    @After
    fun tearDown() = db.close()

    private fun me(v: Double) = BillParticipantShare(MY_PERSON_ID, "Eu", v, isMyShare = true)
    private fun mae(v: Double) = BillParticipantShare(mae, "Mãe", v, isMyShare = false)
    private fun vo(v: Double) = BillParticipantShare(vo, "Vó", v, isMyShare = false)

    /** Conta de R$ 120 entre você, a Mãe e a Vó, 3 meses a partir de nov/2026. */
    private fun conta(): Long = runBlocking {
        repo.addSharedBillWithParticipants("Luz", 120.0, listOf(me(40.0), mae(40.0), vo(40.0)), 2026, 11, isRecurring = true, recurrenceMonthsCount = 3)
    }

    private fun items(id: Long): List<InstallmentItem> = runBlocking { db.installmentDao().getInstallmentListByExpenseId(id) }

    /** "Mãe" → centavos em aberto/pagos no mês. */
    private fun mes(id: Long, month: Int): Map<String, String> = items(id).filter { it.month == month }
        .groupBy { if (it.isMyShare) "Eu" else it.personName }
        .mapValues { (_, l) -> "pago=" + l.filter { it.isPaid }.sumOf { it.amount } + " aberto=" + l.filter { !it.isPaid }.sumOf { it.amount } }

    @Test fun todosOsMeses_saiVoce_pagamentoDaMaeFica() {
        val id = conta()
        runBlocking {
            // a Mãe já pagou os R$ 40 de novembro
            val nov = items(id).first { it.personId == mae && it.month == 11 }
            repo.setInstallmentPaid(nov.id, true)
            repo.updateSharedBillParticipants(id, "Luz nova", 120.0, listOf(mae(60.0), vo(60.0)), updateAllMonths = true, year = 2026, month = 11)
        }
        // novembro: a Mãe tinha pago 40, agora deve 60 → 40 pago + 20 em aberto
        assertEquals(mapOf("Mãe" to "pago=4000 aberto=2000", "Vó" to "pago=0 aberto=6000"), mes(id, 11))
        assertEquals(mapOf("Mãe" to "pago=0 aberto=6000", "Vó" to "pago=0 aberto=6000"), mes(id, 12))
        assertTrue(items(id).all { it.expenseTitle == "Luz nova" })
        val exp = runBlocking { repo.getExpenseById(id) }!!
        assertEquals(12000L, exp.totalAmount)
        assertEquals(0L, exp.myShareAmount)
        assertEquals(12000L, exp.otherShareAmount)
        assertEquals(mae, exp.personId)
    }

    @Test fun soUmMes_valorIgualNaoMexeNoPagamento() {
        val id = conta()
        runBlocking {
            val dez = items(id).first { it.personId == vo && it.month == 12 }
            repo.setInstallmentPaid(dez.id, true)
            // só dezembro: a Vó continua com 40 (paga), a Mãe passa a 80 e você sai
            repo.updateSharedBillParticipants(id, "Luz", 120.0, listOf(mae(80.0), vo(40.0)), updateAllMonths = false, year = 2026, month = 12)
        }
        assertEquals(mapOf("Mãe" to "pago=0 aberto=8000", "Vó" to "pago=4000 aberto=0"), mes(id, 12))
        // os outros meses ficam como estavam
        assertEquals(mapOf("Eu" to "pago=4000 aberto=0", "Mãe" to "pago=0 aberto=4000", "Vó" to "pago=0 aberto=4000"), mes(id, 11))
        assertEquals(mapOf("Eu" to "pago=4000 aberto=0", "Mãe" to "pago=0 aberto=4000", "Vó" to "pago=0 aberto=4000"), mes(id, 1))
        assertEquals(4000L, runBlocking { repo.getExpenseById(id) }!!.myShareAmount)
    }

    @Test fun pagoAMaisViraPagoNoValorNovo() {
        val id = conta()
        runBlocking {
            items(id).filter { it.personId == vo }.forEach { repo.setInstallmentPaid(it.id, true) }
            repo.updateSharedBillParticipants(id, "Luz", 90.0, listOf(me(30.0), mae(30.0), vo(30.0)), updateAllMonths = true, year = 2026, month = 11)
        }
        assertEquals(mapOf("Eu" to "pago=3000 aberto=0", "Mãe" to "pago=0 aberto=3000", "Vó" to "pago=3000 aberto=0"), mes(id, 11))
    }
}
