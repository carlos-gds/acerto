package com.example.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Cores das folhas de digitar valor (Receber, Compra, Dividir, Fatura, Editar):
 * no claro, a folha branca de sempre; no escuro, a folha grafite da Início.
 * Antes essas folhas ficavam brancas mesmo no tema escuro.
 */
/**
 * Tema escolhido no app. Diferente de [LocalLiquidGlassColors], que algumas telas
 * trocam por tokens escuros fixos (o cabeçalho é sempre escuro).
 */
val LocalAppDarkTheme = staticCompositionLocalOf { false }

object SheetInk {
    private val dark: Boolean @Composable @ReadOnlyComposable get() = LocalAppDarkTheme.current

    val surface: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF26292C) else Color.White
    /** Texto principal e fundo das coisas "cheias" (chip escolhido, trilho de confirmar). */
    val ink: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFFF2F2F2) else Color(0xFF16181A)
    /** Texto e ícone sobre [ink]. */
    val onInk: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF16181A) else Color.White
    val inkMuted: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF9A9EA1) else Color(0xFF63666B)
    /** Texto apagado: aba não escolhida, sinal da conta. */
    val faint: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF8E9396) else Color(0xFF9A9DA1)
    /** Fundo de chip e botão redondo sobre a folha. */
    val soft: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF303437) else Color(0xFFF2F2F3)
    val line: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF3A3E42) else Color(0xFFE4E4E7)
    /** "0,00" antes de digitar. */
    val placeholder: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF4E5256) else Color(0xFFD0D0D3)
    /** Dica dentro de campo de texto vazio. */
    val hint: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF6E7276) else Color(0xFFB8BABD)
    val handle: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0x40FFFFFF) else Color(0x22000000)

    // teclado
    val keypad: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF1F2224) else Color(0xFFF7F7F8)
    val key: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF303437) else Color.White
    val keyText: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFFE6E7E8) else Color(0xFF3A3D40)
    val keyIcon: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF9A9EA1) else Color(0xFF6E7175)
    /** Pílula que acende na tecla apertada, e o número em cima dela. */
    val keyLit: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFFEDEDED) else Color(0xFF6F7175)
    val keyLitText: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF16181A) else Color.White

    // estados
    val ok: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF4ADE80) else Color(0xFF15803D)
    val warn: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFFFBBF24) else Color(0xFFB45309)
    val danger: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFFF87171) else Color(0xFFDC2626)
    /** Valor ficando verde ao confirmar. */
    val confirm: Color @Composable @ReadOnlyComposable get() = if (dark) Color(0xFF4ADE80) else Color(0xFF16A34A)
}

/** Tokens do tema escolhido, para devolver às folhas dentro de telas com cabeçalho escuro. */
@Composable
@ReadOnlyComposable
fun appLiquidTokens(): LiquidGlassColors = if (LocalAppDarkTheme.current) LiquidDarkTokens else LiquidLightTokens
