package com.example

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.github.takahirom.roborazzi.captureRoboImage
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import com.example.data.model.Expense
import com.example.data.model.ExpenseType
import com.example.data.model.InstallmentItem
import com.example.data.model.Person
import com.example.ui.screens.EditPurchaseFlow
import com.example.ui.screens.EditSplitFlow
import com.example.ui.theme.QuemMeDeveTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Editar compra e conta: abre no resumo, troca valor/parcelas/pessoa e salva deslizando. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class EditFlowTest {
    @get:Rule val rule = createComposeRule()

    private val people = listOf(
        Person(id = 3, name = "Pai", phone = "", colorHex = "#F87171", avatar = "MALE"),
        Person(id = 4, name = "Vó", phone = "", colorHex = "#34D399", avatar = "FEMALE")
    )

    private fun settle() { rule.mainClock.advanceTimeBy(1200); rule.waitForIdle() }

    @Test fun editarCompra() {
        var saved: String? = null
        val item = InstallmentItem(
            id = 10, expenseId = 5, personId = 3, personName = "Pai", expenseTitle = "Feira",
            expenseType = ExpenseType.CARD_PURCHASE, installmentNumber = 2, totalInstallments = 2,
            year = 2026, month = 11, amount = 7500
        )
        rule.setContent {
            QuemMeDeveTheme(darkTheme = true) {
                EditPurchaseFlow(
                    item = item, people = people, onAddPerson = {},
                    onConfirm = { id, title, total, p, n, y, m -> saved = "$id|$title|$total|${p.name}|$n|$y|$m" },
                    onClose = {}
                )
            }
        }
        settle()
        rule.onNodeWithTag("flow_summary").performClick(); settle()
        rule.onNodeWithTag("purchase_installment_3").performClick(); settle()
        rule.onNodeWithTag("edit_next").performClick(); settle()
        rule.onNodeWithTag("edit_person_row").performClick(); settle()
        rule.onNodeWithTag("edit_person_4").performClick(); settle()
        rule.onNodeWithTag("swipe_to_confirm").performTouchInput { swipeRight(durationMillis = 400) }; settle()
        // total 2 × 75,00; primeira parcela um mês antes da 2ª (outubro)
        assertEquals("5|Feira|150.0|Vó|3|2026|10", saved)
    }

    private fun shared(id: Long, personId: Long, name: String, cents: Long, mine: Boolean = false) = InstallmentItem(
        id = id, expenseId = 7, personId = personId, personName = name, expenseTitle = "Claude",
        expenseType = ExpenseType.SHARED_BILL, installmentNumber = 1, totalInstallments = 12,
        year = 2026, month = 11, amount = cents, isMyShare = mine, isPaid = mine
    )

    private fun abrirConta(parts: List<InstallmentItem>, onSaved: (String) -> Unit) {
        rule.setContent {
            QuemMeDeveTheme(darkTheme = true) {
                EditSplitFlow(
                    item = parts.first { !it.isMyShare }, people = people, monthParts = parts, onAddPerson = {},
                    onConfirm = { id, title, total, participants, all ->
                        onSaved("$id|$title|$total|" + participants.joinToString(",") { "${it.personName}=${it.amount}" } + "|$all")
                    },
                    onClose = {}
                )
            }
        }
        settle()
    }

    /** Conta de R$ 118,40 só entre o Pai e a Vó (sem você): aparece e salva certo. */
    @Test fun editarConta_semVoce_duasPessoas() {
        var saved: String? = null
        abrirConta(listOf(shared(20, 3, "Pai", 5920), shared(21, 4, "Vó", 5920))) { saved = it }
        rule.onNodeWithTag("edit_split_row_3", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("edit_split_row_4", useUnmergedTree = true).assertExists()
        rule.onNodeWithTag("edit_split_row_${com.example.data.model.MY_PERSON_ID}", useUnmergedTree = true).assertDoesNotExist()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/edit_conta_sem_voce.png")
        // "Mudar em todos os meses" começa desligado: salva só no mês aberto
        rule.onNodeWithText("Mudar em todos os meses").assertExists()
        rule.onNodeWithTag("swipe_to_confirm").performTouchInput { swipeRight(durationMillis = 400) }; settle()
        assertEquals("7|Claude|118.4|Pai=59.2,Vó=59.2|false", saved)
    }

    /** Divisão personalizada carregada do mês (40 seu, 80 do Pai) e você entrando numa conta de 3. */
    @Test fun editarConta_incluirVoceEmTres() {
        var saved: String? = null
        abrirConta(listOf(shared(20, 3, "Pai", 8000), shared(22, com.example.data.model.MY_PERSON_ID, "Eu", 4000, mine = true))) { saved = it }
        // abre "quem divide", põe a Vó e volta para iguais
        rule.onNodeWithTag("edit_split_who").performClick(); settle()
        rule.onNodeWithTag("edit_split_person_4").performClick(); settle()
        rule.onNodeWithTag("edit_split_equal").performClick(); settle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/edit_conta_quem.png")
        rule.onNodeWithTag("edit_split_who_next").performClick(); settle()
        rule.onNodeWithTag("edit_split_all_months").performClick(); settle()
        rule.onNodeWithTag("swipe_to_confirm").performTouchInput { swipeRight(durationMillis = 400) }; settle()
        assertEquals("7|Claude|120.0|Eu=40.0,Pai=40.0,Vó=40.0|true", saved)
    }
}
