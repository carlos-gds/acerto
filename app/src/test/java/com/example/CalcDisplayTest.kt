package com.example

import androidx.compose.ui.test.assertContentDescriptionContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import com.example.data.model.Person
import com.example.ui.screens.NewPurchaseFlow
import com.example.ui.theme.QuemMeDeveTheme
import com.example.util.Calculator
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Visor do teclado: número atual grande e a conta inteira numa linha pequena. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi", sdk = [36])
class CalcDisplayTest {
    @get:Rule val rule = createComposeRule()

    private fun type(vararg keys: String) = keys.fold("") { e, k -> Calculator.press(e, k) }

    @Test fun numeroAtual() {
        val e = type("1", "0", "00", "+", "1", "0", "2", "4", "×", "2")
        assertEquals(Calculator.Term('×', "2", isFactor = true, isEmpty = false), Calculator.currentTerm(e))
        val t = Calculator.currentTerm(type("5", "00", "+"))
        assertEquals('+', t.op); assertEquals("0,00", t.text); assertTrue(t.isEmpty); assertFalse(t.isFactor)
        assertEquals(Calculator.Term(null, "0,00", isFactor = false, isEmpty = true), Calculator.currentTerm(""))
        assertEquals(listOf("10,00", "+ 10,24", "× 2"), Calculator.historyParts(e))
        assertEquals(listOf("5,00", "+"), Calculator.historyParts(type("5", "00", "+")))
    }

    @Test fun variosValoresNaoSomemNaEsquerda() {
        val people = listOf(Person(id = 1, name = "Mãe", phone = "", colorHex = "#A78BFA", avatar = "FEMALE"))
        rule.setContent {
            QuemMeDeveTheme(darkTheme = true) {
                NewPurchaseFlow(
                    people = people, currentYear = 2026, currentMonth = 11, onAddPerson = {},
                    onConfirm = { _, _, _, _, _, _, _, _ -> }, onClose = {}
                )
            }
        }
        rule.mainClock.advanceTimeBy(1200); rule.waitForIdle()
        rule.onNodeWithTag("purchase_person_1").performClick()
        rule.mainClock.advanceTimeBy(1200); rule.waitForIdle()
        fun key(k: String) = rule.onNodeWithTag("purchase_key_$k").performClick()
        fun op(o: Char) = rule.onNodeWithTag("purchase_op_$o").performClick()
        listOf("1", "0", "00").forEach(::key); op('+')
        listOf("1", "0", "2", "4").forEach(::key); op('+')
        listOf("1", "2", "3", "9").forEach(::key); op('+')
        listOf("7", "1", "6").forEach(::key); op('+')
        listOf("2", "5", "9", "0").forEach(::key); op('+')
        listOf("4", "3", "1", "5").forEach(::key); op('+')
        listOf("8", "8", "0").forEach(::key)
        rule.mainClock.advanceTimeBy(800); rule.waitForIdle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/calc_varios_valores.png")

        // a conta inteira continua acessível e o total confere
        rule.onNodeWithTag("purchase_result").assertContentDescriptionContains("10,00 + 10,24", substring = true)
        rule.onNodeWithTag("purchase_result").assertContentDescriptionContains("117,64", substring = true)

        op('+'); rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/calc_depois_do_sinal.png")
        key("2"); op('×'); key("3")
        rule.mainClock.advanceTimeBy(600); rule.waitForIdle()
        rule.onRoot().captureRoboImage(filePath = "src/test/screenshots/calc_vezes.png")
        rule.onNodeWithTag("purchase_result").assertContentDescriptionContains("117,70", substring = true)
    }
}
