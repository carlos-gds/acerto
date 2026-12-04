package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToKey
import com.example.data.model.ExpenseType
import com.example.data.model.InstallmentItem
import com.example.data.model.Person
import com.example.ui.screens.PeopleScreen
import com.example.ui.theme.QuemMeDeveTheme
import com.example.util.MonthOrder
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Listas mês a mês: abrem no que está em aberto, com os meses pagos depois. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class MonthListsTest {
    @get:Rule val rule = createComposeRule()

    private data class M(val idx: Int, val paid: Boolean)

    @Test fun ordem_abertosPrimeiro_pagosDepois() {
        val now = MonthOrder.index(2026, 12)
        val list = listOf(
            M(MonthOrder.index(2027, 8), false),
            M(MonthOrder.index(2026, 9), true),
            M(MonthOrder.index(2026, 11), false), // atrasado
            M(now, false),
            M(MonthOrder.index(2026, 10), true),
            M(MonthOrder.index(2027, 1), true) // adiantado: fica com os próximos
        )
        val r = MonthOrder.arrange(list, now, { it.idx }, { it.paid })
        assertEquals(
            listOf(MonthOrder.index(2026, 11), now, MonthOrder.index(2027, 1), MonthOrder.index(2027, 8)),
            r.open.map { it.idx }
        )
        assertEquals(listOf(MonthOrder.index(2026, 10), MonthOrder.index(2026, 9)), r.settled.map { it.idx })
    }

    @Test fun perfil_abreNoAtrasadoEMesAtual() = perfil(1f, "perfil")

    /** Fonte em 130%: o selo cabe ao lado do mês e os valores não cortam. */
    @Test fun perfil_fonteGrande() = perfil(1.3f, "perfil_fonte_grande")

    /** Tema escuro: selos e "falta pagar" continuam legíveis. */
    @Test fun perfil_temaEscuro() = perfil(1f, "perfil_escuro", dark = true)

    private fun perfil(fontScale: Float, shot: String, dark: Boolean = false) {
        val now = MonthOrder.current()
        fun ym(offset: Int) = (now + offset).let { it / 12 to it % 12 + 1 }
        val mae = Person(id = 1, name = "Mãe", phone = "", colorHex = "#A78BFA", avatar = "FEMALE")
        // Geladeira: 12 parcelas de R$ 100, começando 3 meses atrás; as 2 primeiras pagas
        val items = (0 until 12).map { i ->
            val (y, m) = ym(i - 3)
            InstallmentItem(
                id = 100L + i, expenseId = 7, personId = 1, personName = "Mãe", expenseTitle = "Geladeira",
                expenseType = ExpenseType.CARD_PURCHASE, installmentNumber = i + 1, totalInstallments = 12,
                year = y, month = m, amount = 10000, isPaid = i < 2, paidAt = if (i < 2) 1_700_000_000_000L + i else null
            )
        }
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, fontScale)) {
            QuemMeDeveTheme(darkTheme = dark) {
                // 0 = já na aba Pessoas (o padrão 1 deixa as fotos ainda juntas, vindo da Início)
                androidx.compose.runtime.CompositionLocalProvider(com.example.ui.components.LocalTabPosition provides { 0f }) {
                    PeopleScreen(
                        people = listOf(mae), installments = items, history = emptyList(), isPrivacyMode = false,
                        onAddPerson = {}, onEditPeople = {}, onReceive = {}, onCharge = {}, onOpenMonth = { _, _, _ -> }
                    )
                }
            }
            }
        }
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()
        rule.onNodeWithTag("people_tile_1").performClick()
        rule.mainClock.advanceTimeBy(1500); rule.waitForIdle()

        rule.onNodeWithTag("person_profile").performScrollToKey("months_top")
        rule.onNodeWithTag("month_tag_late", useUnmergedTree = true).assertIsDisplayed()
        rule.onNodeWithTag("month_tag_current", useUnmergedTree = true).assertIsDisplayed()
        val late = rule.onNodeWithTag("month_tag_late", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
        val current = rule.onNodeWithTag("month_tag_current", useUnmergedTree = true).fetchSemanticsNode().positionInRoot.y
        assertTrue("atrasado vem antes do mês atual", late < current)
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/${shot}_mes_a_mes.png")

        rule.onNodeWithTag("person_profile").performScrollToKey("months_past")
        rule.onNodeWithTag("months_past_header").assertIsDisplayed()
        rule.onNodeWithTag("person_profile").performScrollToKey("pp_7")
        rule.onNodeWithText("falta pagar").assertIsDisplayed()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/${shot}_compras.png")
    }
}
