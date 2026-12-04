package com.example

import com.example.ui.screens.paidLabel
import org.junit.Assert.assertEquals
import org.junit.Test

/** Bloco "Recebido" da Início: conta quem já pagou, não quantas pessoas devem. */
class PaidLabelTest {
    @Test fun umDeQuatro() = assertEquals("Recebido · 1 de 4 pagou", paidLabel(1, 4))
    @Test fun nenhum() = assertEquals("Recebido · 0 de 4 pagaram", paidLabel(0, 4))
    @Test fun alguns() = assertEquals("Recebido · 2 de 3 pagaram", paidLabel(2, 3))
    @Test fun todos() = assertEquals("Recebido · todos pagaram", paidLabel(3, 3))
    @Test fun umaPessoaSo() = assertEquals("Recebido", paidLabel(0, 1))
}
