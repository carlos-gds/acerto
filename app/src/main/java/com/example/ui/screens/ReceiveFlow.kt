package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.NoirRoundButton
import com.example.ui.components.PersonAvatarBadge
import com.example.ui.components.StatusBarIcons
import com.example.ui.components.glass.AcertoMotion
import com.example.ui.components.glass.rememberReducedMotion
import com.example.ui.components.glass.shakeOnChange
import com.example.ui.components.noirHeaderBackground
import com.example.ui.theme.AcertoPalette
import com.example.ui.theme.LocalLiquidGlassColors
import com.example.ui.theme.SheetInk
import com.example.util.Calculator
import com.example.util.CurrencyFormatter
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Pessoa que pode pagar: o que deve no mês aberto e no total. */
data class ReceiveTarget(
    val personId: Long,
    val name: String,
    val colorHex: String,
    val avatar: String,
    val monthPending: Double,
    val totalPending: Double
)

private enum class ReceiveStep { PICK, AMOUNT, DONE }

/**
 * Fluxo "Receber", no estilo da referência:
 * grade escura de pessoas → folha branca com teclado-calculadora → deslizar
 * para confirmar → tela verde de sucesso.
 */
@Composable
fun ReceiveFlow(
    targets: List<ReceiveTarget>,
    initialPersonId: Long?,
    monthName: String,
    isPrivacyMode: Boolean,
    onConfirm: (personId: Long, amount: Double) -> Unit,
    onCharge: (personId: Long) -> Unit,
    onClose: () -> Unit
) {
    var step by remember { mutableStateOf(if (initialPersonId != null) ReceiveStep.AMOUNT else ReceiveStep.PICK) }
    var personId by remember { mutableStateOf(initialPersonId) }
    var received by remember { mutableFloatStateOf(0f) }
    val target = targets.firstOrNull { it.personId == personId }
    val reduced = rememberReducedMotion()

    BackHandler {
        when {
            step == ReceiveStep.AMOUNT && initialPersonId == null -> step = ReceiveStep.PICK
            else -> onClose()
        }
    }

    // Fundo: grade escura recua e escurece quando a folha sobe (como na referência)
    val back by animateFloatAsState(
        targetValue = if (step == ReceiveStep.PICK) 0f else 1f,
        animationSpec = tween(if (reduced) 0 else AcertoMotion.SLOW, easing = AcertoMotion.SmoothOut),
        label = "receive_back"
    )

    // tema do app (claro ou escuro) para a folha de baixo; a grade de cima é sempre escura
    val sheetTokens = LocalLiquidGlassColors.current
    Box(Modifier.fillMaxSize().background(Color.Black).testTag("receive_flow")) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val sc = 1f - 0.06f * back
                    scaleX = sc; scaleY = sc
                    translationY = 18f * back * density
                }
                .clip(RoundedCornerShape((28 * back).dp))
        ) {
            androidx.compose.runtime.CompositionLocalProvider(
                com.example.ui.theme.LocalLiquidGlassColors provides com.example.ui.theme.LiquidDarkTokens
            ) {
                PickPerson(
                    targets = targets,
                    isPrivacyMode = isPrivacyMode,
                    sheetTokens = sheetTokens,
                    onPick = { personId = it; step = ReceiveStep.AMOUNT },
                    onClose = onClose
                )
            }
            if (back > 0f) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.45f * back)))
        }

        AnimatedVisibility(
            visible = step != ReceiveStep.PICK && target != null,
            enter = slideInVertically(spring(dampingRatio = 0.86f, stiffness = 380f)) { it } + fadeIn(tween(120)),
            exit = slideOutVertically(tween(AcertoMotion.FAST)) { it } + fadeOut(tween(AcertoMotion.QUICK))
        ) {
            if (target != null) {
                AmountSheet(
                    target = target,
                    monthName = monthName,
                    isPrivacyMode = isPrivacyMode,
                    onBackToPeople = { if (initialPersonId == null) step = ReceiveStep.PICK },
                    onCharge = { onCharge(target.personId) },
                    onConfirmed = { amount ->
                        received = amount.toFloat()
                        onConfirm(target.personId, amount)
                        step = ReceiveStep.DONE
                    }
                )
            }
        }

        AnimatedVisibility(
            visible = step == ReceiveStep.DONE,
            enter = fadeIn(tween(AcertoMotion.FAST)) + scaleIn(tween(AcertoMotion.SLOW, easing = AcertoMotion.SmoothOut), initialScale = 0.92f),
            exit = fadeOut(tween(AcertoMotion.QUICK))
        ) {
            SuccessScreen(
                amount = received.toDouble(),
                name = target?.name.orEmpty(),
                onClose = onClose
            )
        }
    }
}

/* ---------------- 1. Escolher a pessoa (grade escura) ---------------- */

@Composable
private fun PickPerson(
    targets: List<ReceiveTarget>,
    isPrivacyMode: Boolean,
    sheetTokens: com.example.ui.theme.LiquidGlassColors,
    onPick: (Long) -> Unit,
    onClose: () -> Unit
) {
    StatusBarIcons(lightIcons = true)
    val owing = targets.filter { it.totalPending > 0.001 }.sortedByDescending { it.monthPending }
    Column(Modifier.fillMaxSize().noirHeaderBackground().statusBarsPadding()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 16.dp, top = 12.dp)
        ) {
            Text(
                "Receber de",
                style = MaterialTheme.typography.headlineMedium,
                color = AcertoPalette.TextOnHeader,
                modifier = Modifier.weight(1f)
            )
            NoirRoundButton(icon = Icons.Default.Close, contentDescription = "Fechar", onClick = onClose, modifier = Modifier.testTag("receive_close"))
        }
        if (owing.isEmpty()) {
            Text(
                "Ninguém te deve nada agora. 🎉",
                style = MaterialTheme.typography.bodyLarge,
                color = AcertoPalette.TextOnHeaderMuted,
                modifier = Modifier.padding(24.dp)
            )
            return@Column
        }
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.fillMaxWidth().heightIn(max = 420.dp).padding(horizontal = 12.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 24.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            items(owing, key = { it.personId }) { t ->
                var pressed by remember { mutableStateOf(false) }
                val sc by animateFloatAsState(if (pressed) 0.9f else 1f, spring(dampingRatio = 0.5f, stiffness = 500f), label = "pick_press")
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .graphicsLayer { scaleX = sc; scaleY = sc }
                        .clip(RoundedCornerShape(16.dp))
                        .pointerInput(t.personId) {
                            detectTapGestures(
                                onPress = { pressed = true; tryAwaitRelease(); pressed = false },
                                onTap = { onPick(t.personId) }
                            )
                        }
                        .padding(vertical = 6.dp)
                        .semantics(mergeDescendants = true) { contentDescription = "Receber de ${t.name}" }
                        .testTag("receive_person_${t.personId}")
                ) {
                    PersonAvatarBadge(name = t.name, colorHex = t.colorHex, avatar = t.avatar, size = 72.dp)
                    Spacer(Modifier.height(8.dp))
                    // só o nome: o valor fica na lista de baixo, para não mostrar dois números
                    // sem rótulo para a mesma pessoa
                    Text(t.name, style = MaterialTheme.typography.bodyLarge, color = AcertoPalette.TextOnHeader, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        // Folha de baixo (branca no claro, grafite no escuro): total em aberto de cada um
        androidx.compose.runtime.CompositionLocalProvider(LocalLiquidGlassColors provides sheetTokens) {
        Column(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
                .background(SheetInk.surface)
                .padding(top = 18.dp)
        ) {
            Text(
                "Em aberto no total",
                style = MaterialTheme.typography.titleMedium,
                color = SheetInk.ink,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
            owing.sortedByDescending { it.totalPending }.forEach { t ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Button, onClickLabel = "Receber de ${t.name}") { onPick(t.personId) }
                        .padding(horizontal = 20.dp, vertical = 10.dp)
                ) {
                    PersonAvatarBadge(name = t.name, colorHex = t.colorHex, avatar = t.avatar, size = 40.dp)
                    Spacer(Modifier.width(12.dp))
                    Text(t.name, style = MaterialTheme.typography.bodyLarge, color = SheetInk.ink, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(CurrencyFormatter.format(t.totalPending, isPrivacyMode), style = MaterialTheme.typography.bodyLarge, color = SheetInk.inkMuted)
                }
            }
        }
        }
    }
}

/* ---------------- 2. Valor: folha branca com teclado-calculadora ---------------- */

@Composable
private fun AmountSheet(
    target: ReceiveTarget,
    monthName: String,
    isPrivacyMode: Boolean,
    onBackToPeople: () -> Unit,
    onCharge: () -> Unit,
    onConfirmed: (Double) -> Unit
) {
    StatusBarIcons(lightIcons = true)
    val haptics = LocalHapticFeedback.current
    var expr by remember { mutableStateOf("") }
    var errorTick by remember { mutableIntStateOf(0) }
    var confirmed by remember { mutableStateOf(false) }
    val value = Calculator.evaluate(expr)
    val tooMuch = value != null && value > target.totalPending + 0.004
    val valid = value != null && value > 0.0 && !tooMuch
    val amountColor by animateColorAsState(if (confirmed) SheetInk.confirm else SheetInk.ink, tween(AcertoMotion.FAST), label = "amount_color")

    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp))
            .background(SheetInk.surface)
            .navigationBarsPadding()
            .testTag("receive_amount_sheet")
    ) {
        Box(
            Modifier.align(Alignment.CenterHorizontally).padding(top = 10.dp).width(36.dp).height(4.dp)
                .clip(RoundedCornerShape(2.dp)).background(SheetInk.handle)
        )
        // Receber | Cobrar
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 14.dp)
        ) {
            ModeChip("Receber", selected = true, onClick = {})
            ModeChip("Cobrar", selected = false, onClick = onCharge, modifier = Modifier.testTag("receive_charge_chip"))
        }
        Text(
            "${target.name} · deve ${CurrencyFormatter.format(target.monthPending.takeIf { it > 0.001 } ?: target.totalPending, isPrivacyMode)}" +
                if (target.monthPending > 0.001) " em $monthName" else " no total",
            style = MaterialTheme.typography.bodyMedium,
            color = SheetInk.inkMuted,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .padding(top = 10.dp, start = 24.dp, end = 24.dp)
                .clickable(role = Role.Button, onClick = onBackToPeople)
        )

        // Valor
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.shakeOnChange(errorTick)) {
                ExpressionText(expr = expr, color = amountColor)
                AnimatedVisibility(visible = valid, enter = fadeIn() + scaleIn(initialScale = 0.9f), exit = fadeOut()) {
                    Box(Modifier.padding(start = 10.dp)) {
                        PersonAvatarBadge(name = target.name, colorHex = target.colorHex, avatar = target.avatar, size = 34.dp)
                    }
                }
            }
            ExpressionHistory(
                expr = expr,
                total = value,
                color = SheetInk.inkMuted,
                modifier = Modifier.padding(top = 4.dp).testTag("receive_result")
            )
            Spacer(Modifier.height(10.dp))
            if (tooMuch) {
                Text(
                    "Mais que o total em aberto (${CurrencyFormatter.format(target.totalPending, isPrivacyMode)})",
                    style = MaterialTheme.typography.bodySmall,
                    color = SheetInk.danger
                )
            } else if (!valid) {
                // o valor já está na linha de cima ("deve R$ X em mês"); aqui só a ação de preencher
                val fill = target.monthPending.takeIf { it > 0.001 } ?: target.totalPending
                Text(
                    "Receber tudo",
                    style = MaterialTheme.typography.labelLarge,
                    color = SheetInk.ink,
                    modifier = Modifier
                        .heightIn(min = 40.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(SheetInk.soft)
                        .clickable(role = Role.Button, onClickLabel = "Usar o valor em aberto, ${CurrencyFormatter.format(fill, isPrivacyMode)}") {
                            expr = Calculator.fromAmount(fill)
                        }
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                        .testTag("receive_fill_pending")
                )
            }
            AnimatedVisibility(visible = valid, enter = fadeIn(tween(AcertoMotion.FAST)), exit = fadeOut(tween(AcertoMotion.QUICK))) {
                SwipeToConfirm(
                    label = "Deslize para confirmar",
                    onConfirmed = {
                        confirmed = true
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onConfirmed(value ?: 0.0)
                    },
                    modifier = Modifier.padding(top = 18.dp)
                )
            }
        }

        // Operadores
        OperatorRow(onOp = { op -> expr = Calculator.press(expr, op.toString()) })

        Keypad(
            onKey = { key ->
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                val next = Calculator.press(expr, key)
                if (next == expr && key != "⌫") errorTick++ else expr = next
            },
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)
        )
    }
}

/** + − × ÷ acima do teclado. */
@Composable
internal fun OperatorRow(onOp: (Char) -> Unit, tagPrefix: String = "receive_op_") {
    val haptics = LocalHapticFeedback.current
    Row(
        horizontalArrangement = Arrangement.SpaceEvenly,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp, vertical = 6.dp)
    ) {
        listOf(Calculator.PLUS, Calculator.MINUS, Calculator.TIMES, Calculator.DIVIDE).forEach { op ->
            Box(
                Modifier.size(50.dp).clip(CircleShape)
                    .clickable(role = Role.Button, onClickLabel = "Operador $op") {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOp(op)
                    }
                    .testTag("$tagPrefix$op"),
                contentAlignment = Alignment.Center
            ) { Text(op.toString(), fontSize = 28.sp, color = SheetInk.keyIcon) }
        }
    }
}

@Composable
internal fun ModeChip(text: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .heightIn(min = 40.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(if (selected) SheetInk.soft else Color.Transparent)
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium),
            color = if (selected) SheetInk.ink else SheetInk.faint
        )
    }
}

/**
 * Visor grande: só o número que está sendo digitado ("+ R$ 7,16", "× 2"), para
 * nunca estourar a tela. A conta inteira fica na linha pequena ([ExpressionHistory]).
 */
@Composable
internal fun ExpressionText(expr: String, color: Color, tag: String = "receive_amount") {
    val term = Calculator.currentTerm(expr)
    // valores longos encolhem para caber numa linha
    val size = when {
        term.text.length > 12 -> 44.sp
        else -> 54.sp
    }
    val big = MaterialTheme.typography.displaySmall.copy(fontSize = size, lineHeight = size * 1.12f, letterSpacing = (-1.5).sp, fontWeight = FontWeight.Bold)
    val placeholder = SheetInk.placeholder
    val numberColor = if (term.isEmpty) placeholder else color
    Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.testTag(tag).semantics { contentDescription = "R$ ${Calculator.display(expr)}" }) {
        if (term.op != null) {
            Text(
                "${term.op} ",
                style = big.copy(fontSize = size * 0.72f, fontWeight = FontWeight.Medium),
                color = SheetInk.faint,
                modifier = Modifier.padding(bottom = 4.dp)
            )
        }
        if (!term.isFactor) {
            Text("R$ ", style = big.copy(fontSize = size * 0.6f), color = numberColor, modifier = Modifier.padding(bottom = 6.dp))
        }
        // valor digitado troca na hora: animar a cada tecla atrasa quem digita rápido
        Text(text = term.text, style = big, color = numberColor)
    }
}

/**
 * Linha pequena com a conta inteira e o total: "10,00 + 10,24 + 7,16 = R$ 27,40".
 * Se não couber, os primeiros valores saem e a linha começa com "…".
 */
@Composable
internal fun ExpressionHistory(expr: String, total: Double?, color: Color, modifier: Modifier = Modifier) {
    if (!expr.any { Calculator.isOp(it) }) return
    // o sinal recém-apertado já aparece no número grande; aqui ele sairia solto ("8,80 + =")
    val parts = Calculator.historyParts(expr).let { p -> if (p.size > 1 && p.last().length == 1 && Calculator.isOp(p.last()[0])) p.dropLast(1) else p }
    val suffix = if (Calculator.hasOperator(expr) && total != null) " = ${CurrencyFormatter.format(total)}" else ""
    val style = MaterialTheme.typography.titleMedium
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val full = parts.joinToString(" ") + suffix
    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = full },
        contentAlignment = Alignment.Center
    ) {
        val maxPx = constraints.maxWidth
        val text = remember(parts, suffix, maxPx) {
            var from = 0
            var s = parts.joinToString(" ") + suffix
            while (from < parts.size - 1 && measurer.measure(s, style).size.width > maxPx) {
                from++
                s = "… " + parts.drop(from).joinToString(" ") + suffix
            }
            s
        }
        Text(
            text,
            style = style,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Clip,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Teclado numérico como na referência: ao encostar, uma pílula cinza-escura
 * aparece na tecla (o número fica branco) e desliza de tecla em tecla
 * conforme você digita; ao soltar, ela some devagar.
 */
@Composable
internal fun Keypad(onKey: (String) -> Unit, modifier: Modifier = Modifier, tagPrefix: String = "receive_key_") {
    val keys = listOf("1", "2", "3", "4", "5", "6", "7", "8", "9", Calculator.DOUBLE_ZERO, "0", "⌫")
    val reduced = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val positions = remember { mutableMapOf<String, Offset>() }
    var keySize by remember { mutableStateOf(IntSize.Zero) }
    val hx = remember { Animatable(0f) }
    val hy = remember { Animatable(0f) }
    val ha = remember { Animatable(0f) }
    var litKey by remember { mutableStateOf<String?>(null) }
    var hideJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    val density = LocalDensity.current

    fun light(key: String) {
        val target = positions[key] ?: return
        hideJob?.cancel()
        litKey = key
        scope.launch {
            if (reduced || ha.value < 0.05f) {
                hx.snapTo(target.x); hy.snapTo(target.y)
            } else {
                launch { hx.animateTo(target.x, spring(dampingRatio = 0.82f, stiffness = 1100f)) }
                launch { hy.animateTo(target.y, spring(dampingRatio = 0.82f, stiffness = 1100f)) }
            }
            ha.animateTo(1f, tween(if (reduced) 0 else 70))
        }
    }
    fun release() {
        hideJob?.cancel()
        hideJob = scope.launch {
            delay(140)
            litKey = null
            ha.animateTo(0f, tween(if (reduced) 0 else 260, easing = AcertoMotion.SmoothOut))
        }
    }

    Box(modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(SheetInk.keypad).padding(8.dp)) {
        // pílula escura que desliza entre as teclas
        Box(
            Modifier
                .offset { IntOffset(hx.value.roundToInt(), hy.value.roundToInt()) }
                .size(with(density) { keySize.width.toDp() }, with(density) { keySize.height.toDp() })
                .graphicsLayer { alpha = ha.value }
                .clip(RoundedCornerShape(24.dp))
                .background(SheetInk.keyLit)
        )
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            keys.chunked(3).forEach { row ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    row.forEach { key ->
                        val interaction = remember { MutableInteractionSource() }
                        LaunchedEffect(interaction) {
                            interaction.interactions.collect { i ->
                                when (i) {
                                    is androidx.compose.foundation.interaction.PressInteraction.Press -> light(key)
                                    is androidx.compose.foundation.interaction.PressInteraction.Release,
                                    is androidx.compose.foundation.interaction.PressInteraction.Cancel -> release()
                                }
                            }
                        }
                        val lit = litKey == key
                        val fg by animateColorAsState(if (lit) SheetInk.keyLitText else SheetInk.keyText, tween(if (lit) 60 else 220), label = "key_fg")
                        val keyBg by animateColorAsState(if (lit) Color.Transparent else SheetInk.key, tween(if (lit) 60 else 220), label = "key_bg")
                        Box(
                            Modifier
                                .weight(1f)
                                .height(60.dp)
                                .onGloballyPositioned { c ->
                                    val p = c.positionInParent()
                                    val parent = c.parentLayoutCoordinates?.positionInParent() ?: Offset.Zero
                                    positions[key] = Offset(p.x, p.y + parent.y)
                                    keySize = c.size
                                }
                                .clip(RoundedCornerShape(24.dp))
                                .background(keyBg)
                                .clickable(
                                    interactionSource = interaction,
                                    indication = null,
                                    role = Role.Button,
                                    onClickLabel = when (key) { "⌫" -> "Apagar"; Calculator.DOUBLE_ZERO -> "Dois zeros"; else -> key }
                                ) {
                                    // toque rápido (sem "press" visível): acende mesmo assim
                                    if (litKey != key) { light(key); release() }
                                    onKey(key)
                                }
                                .testTag("$tagPrefix$key"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (key == "⌫") {
                                Icon(Icons.AutoMirrored.Filled.Backspace, contentDescription = null, tint = if (lit) SheetInk.keyLitText else SheetInk.keyIcon, modifier = Modifier.size(24.dp))
                            } else {
                                Text(key, fontSize = 26.sp, fontWeight = FontWeight.Medium, color = fg)
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Trilho de confirmar: pílula escura com uma alça branca à esquerda. Arrastar a
 * alça até o fim confirma; tocar no trilho também confirma (acessibilidade e quem
 * não percebe o gesto). Mesmo formato do botão "Continuar", para ninguém achar
 * que está desabilitado.
 */
@Composable
fun SwipeToConfirm(label: String, onConfirmed: () -> Unit, modifier: Modifier = Modifier) {
    val scope = rememberCoroutineScope()
    val reduced = rememberReducedMotion()
    val x = remember { Animatable(0f) }
    var done by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val ink = SheetInk.ink
    val onInk = SheetInk.onInk
    // a alça dá um empurrãozinho para a direita, mostrando o gesto. Só 2 vezes:
    // repetir para sempre vira distração em quem já entendeu e só está conferindo o valor.
    val nudge = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        var shown = 0
        if (!reduced) while (shown < 2) {
            delay(1400)
            if (x.value > 0f || done) continue
            nudge.animateTo(1f, tween(360, easing = AcertoMotion.SmoothOut))
            nudge.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 380f))
            shown++
        }
    }
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(64.dp)
            .clip(RoundedCornerShape(32.dp))
            .background(ink)
            .testTag("swipe_to_confirm")
    ) {
        val pad = 6.dp
        val thumb = 52.dp
        val limit = with(density) { (maxWidth - thumb - pad * 2).toPx() }.coerceAtLeast(1f)
        val progress = (x.value / limit).coerceIn(0f, 1f)
        fun confirm() {
            if (done) return
            done = true
            scope.launch {
                if (!reduced) x.animateTo(limit, tween(AcertoMotion.FAST, easing = AcertoMotion.SmoothOut)) else x.snapTo(limit)
                onConfirmed()
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .draggable(
                    state = rememberDraggableState { delta -> if (!done) scope.launch { x.snapTo((x.value + delta).coerceIn(0f, limit)) } },
                    orientation = Orientation.Horizontal,
                    onDragStopped = {
                        if (done) return@draggable
                        if (x.value >= limit * 0.8f) confirm()
                        else x.animateTo(0f, spring(dampingRatio = 0.6f, stiffness = 400f))
                    }
                )
                .semantics { contentDescription = label }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClickLabel = label
                ) { confirm() }
        ) {
            Text(
                if (done) "Pronto" else label,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = onInk.copy(alpha = 1f - progress * 0.7f),
                maxLines = 1,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(start = thumb + pad, end = 16.dp)
            )
            Box(
                Modifier
                    .padding(pad)
                    .offset { IntOffset((x.value + nudge.value * 10f * density.density).roundToInt(), 0) }
                    .size(thumb)
                    .clip(CircleShape)
                    .background(onInk),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = ink, modifier = Modifier.size(24.dp))
            }
        }
    }
}

/* ---------------- 3. Sucesso (verde-limão) ---------------- */

@Composable
internal fun SuccessScreen(amount: Double, name: String, onClose: () -> Unit, subtitle: String = "Recebido de $name") {
    StatusBarIcons(lightIcons = false)
    val reduced = rememberReducedMotion()
    val draw = remember { Animatable(if (reduced) 1f else 0f) }
    val textIn = remember { Animatable(if (reduced) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!reduced) {
            launch { draw.animateTo(1f, tween(AcertoMotion.VERY_SLOW, delayMillis = 120, easing = AcertoMotion.SmoothOut)) }
            launch { textIn.animateTo(1f, tween(AcertoMotion.SLOW, delayMillis = 260, easing = AcertoMotion.SmoothOut)) }
        }
        // fica um instante e fecha sozinho (a tela some com fade, quem chamou anima a saída)
        delay(if (reduced) 1200L else 1700L)
        onClose()
    }
    // O visto é a peça: grande, desenhado de ponta a ponta. Embaixo, o valor no
    // mesmo traço do topo da Início (reais grandes, centavos menores) e quem pagou.
    val amountText = CurrencyFormatter.format(amount)
    val reais = amountText.substringBeforeLast(',')
    val screenDensity = LocalDensity.current
    androidx.compose.foundation.layout.BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(AcertoPalette.Lime)
            .testTag("receive_success")
            .semantics(mergeDescendants = true) { contentDescription = "$amountText. $subtitle" }
    ) {
        // em celular baixo o visto encolhe para não encostar no valor
        val checkSize = minOf(maxWidth - 56.dp, maxHeight * 0.42f)
        // valor o maior possível sem quebrar linha: reais (~0,5 em por caractere, com folga) + centavos menores
        val units = reais.length * 0.52f + 3 * 0.52f * 0.55f + 0.3f
        // dp → sp pela escala do sistema (o Android aumenta menos as letras grandes)
        val bigSize = with(screenDensity) { minOf((maxWidth - 56.dp) / units, 68.sp.toDp()).toSp() }
        Canvas(
            Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(top = maxHeight * 0.08f)
                .size(checkSize)
        ) {
            val side = size.minDimension
            val path = Path().apply {
                moveTo(side * 0.12f, side * 0.54f)
                lineTo(side * 0.40f, side * 0.80f)
                lineTo(side * 0.90f, side * 0.22f)
            }
            val measure = androidx.compose.ui.graphics.PathMeasure().apply { setPath(path, false) }
            val partial = Path()
            measure.getSegment(0f, measure.length * draw.value, partial, true)
            drawPath(partial, AcertoPalette.OnLime, style = Stroke(width = side * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        Column(
            Modifier
                .align(Alignment.BottomStart)
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 40.dp)
                .graphicsLayer {
                    alpha = textIn.value
                    translationY = (1f - textIn.value) * 16f * density
                }
        ) {
            com.example.ui.components.SplitMoney(
                text = amountText,
                big = MaterialTheme.typography.displayLarge.copy(fontSize = bigSize, fontWeight = FontWeight.Bold, letterSpacing = (-1.5).sp),
                color = AcertoPalette.OnLime,
                centsColor = AcertoPalette.OnLime.copy(alpha = 0.62f)
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium),
                color = AcertoPalette.OnLime.copy(alpha = 0.82f),
                maxLines = 2,
                modifier = Modifier.padding(top = 2.dp)
            )
        }
    }
}
