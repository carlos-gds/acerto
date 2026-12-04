package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import com.example.data.model.Expense
import com.example.data.model.ExpenseType
import com.example.data.model.Person
import com.example.ui.components.AppTab
import com.example.ui.components.LiquidBottomBar
import com.example.ui.screens.CardStackScreen
import com.example.ui.screens.SwipeToConfirm
import com.example.ui.theme.QuemMeDeveTheme
import com.example.ui.viewmodel.CardPurchaseProgress
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Nomes visíveis: abas da barra, botões dos cartões e o trilho de salvar. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class NavLabelsTest {
    @get:Rule val rule = createComposeRule()

    private fun settle() { rule.mainClock.advanceTimeBy(1500); rule.waitForIdle() }

    @Test fun barra_mostraONomeDasAbas() {
        var tab = AppTab.HOME
        rule.setContent {
            QuemMeDeveTheme(darkTheme = false) {
                Box(Modifier.fillMaxSize().background(Color.White), contentAlignment = Alignment.BottomCenter) {
                    LiquidBottomBar(selectedTab = AppTab.HOME, onTabSelected = { tab = it }, modifier = Modifier.padding(bottom = 24.dp))
                }
            }
        }
        settle()
        listOf("Pessoas", "Início", "Cartão").forEach { rule.onNodeWithText(it).assertIsDisplayed() }
        rule.onNodeWithText("Cartão").performClick()
        assertEquals(AppTab.CARD, tab)
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/barra_nomes.png")
    }

    @Test fun cartoes_botoesComNome() {
        val people = listOf(
            Person(id = 1, name = "Mãe", phone = "", colorHex = "#A78BFA", avatar = "FEMALE"),
            Person(id = 2, name = "Vó", phone = "", colorHex = "#34D399", avatar = "FEMALE")
        )
        fun p(id: Long, person: Long, name: String, title: String) = CardPurchaseProgress(
            expense = Expense(id = id, title = title, totalAmount = 120000, type = ExpenseType.CARD_PURCHASE, totalInstallments = 12, startYear = 2026, startMonth = 11, personId = person),
            personName = name, personColor = "", paidInstallmentsCount = 1, totalInstallmentsCount = 12,
            remainingInstallmentsCount = 11, installmentAmount = 100.0, remainingAmount = 1100.0, progress = 1f / 12
        )
        rule.setContent {
            QuemMeDeveTheme(darkTheme = true) {
                CardStackScreen(
                    purchases = listOf(p(1, 1, "Mãe", "Geladeira"), p(2, 2, "Vó", "Airfryer")),
                    totalCount = 2, isPrivacyMode = false, searchBar = {}, onAddPurchase = {}, onDelete = {},
                    people = people, monthDue = mapOf(1L to 100.0, 2L to 100.0), monthName = "dezembro"
                )
            }
        }
        settle()
        rule.onNodeWithTag("card_receive_1").assertIsDisplayed()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/cartoes_botoes.png")
    }

    @Test fun trilho_arrastarETocarConfirmam() {
        var count = 0
        rule.setContent {
            QuemMeDeveTheme(darkTheme = false) {
                Column(Modifier.fillMaxSize().background(Color.White).padding(24.dp)) {
                    SwipeToConfirm(label = "Deslize para salvar", onConfirmed = { count++ })
                }
            }
        }
        settle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/trilho_salvar.png")
        rule.onNodeWithTag("swipe_to_confirm").performTouchInput { swipeRight(durationMillis = 400) }
        settle()
        assertEquals(1, count)
    }
    /** Tela de sucesso: visto grande, valor e quem pagou cabem, inclusive com fonte em 130%. */
    @Test fun sucesso_valorEQuemPagou() = sucesso(1f, "sucesso")
    @Test fun sucesso_fonteGrande() = sucesso(1.3f, "sucesso_fonte_grande")

    /** Celular baixo (360×640): o visto encolhe e não encosta no valor. */
    @Config(qualifiers = "w360dp-h640dp-xhdpi", sdk = [36])
    @Test fun sucesso_celularBaixo() = sucesso(1.3f, "sucesso_celular_baixo")

    private fun sucesso(scale: Float, shot: String) {
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, scale)) {
                QuemMeDeveTheme(darkTheme = false) {
                    com.example.ui.screens.SuccessScreen(amount = 12345.67, name = "Maria Eduarda", onClose = {})
                }
            }
        }
        // espera o visto e o texto terminarem de entrar (a tela fecha sozinha só pelo onClose)
        rule.mainClock.advanceTimeBy(1600); rule.waitForIdle()
        rule.onNodeWithTag("receive_success").assertIsDisplayed()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/$shot.png")
    }

    /** Fonte do sistema em 130%: nomes da barra e botões dos cartões não podem cortar. */
    @Test fun fonteGrande_barraECartoes() {
        val people = listOf(Person(id = 1, name = "Mãe", phone = "", colorHex = "#A78BFA", avatar = "FEMALE"))
        val purchase = CardPurchaseProgress(
            expense = Expense(id = 1, title = "Geladeira", totalAmount = 120000, type = ExpenseType.CARD_PURCHASE, totalInstallments = 12, startYear = 2026, startMonth = 11, personId = 1),
            personName = "Mãe", personColor = "", paidInstallmentsCount = 1, totalInstallmentsCount = 12,
            remainingInstallmentsCount = 11, installmentAmount = 100.0, remainingAmount = 1100.0, progress = 1f / 12
        )
        rule.setContent {
            val d = androidx.compose.ui.platform.LocalDensity.current
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalDensity provides androidx.compose.ui.unit.Density(d.density, 1.3f)) {
                QuemMeDeveTheme(darkTheme = true) {
                    Box(Modifier.fillMaxSize()) {
                        CardStackScreen(
                            purchases = listOf(purchase), totalCount = 1, isPrivacyMode = false, searchBar = {}, onAddPurchase = {}, onDelete = {},
                            people = people, monthDue = mapOf(1L to 100.0), monthName = "dezembro"
                        )
                        LiquidBottomBar(selectedTab = AppTab.CARD, onTabSelected = {}, modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp))
                    }
                }
            }
        }
        settle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/fonte_grande.png")
    }
}
