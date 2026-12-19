package com.ledstudio.app

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToInt

/** Flat, opaque palette shared by the app's controls and screen background. */
object MattePalette {
    val background = Color(0xFF08090B)
    val surface = Color(0xFF131518)
    val raised = Color(0xFF1B1E22)
    val pressed = Color(0xFF252930)
    val border = Color(0xFF30343A)
    val track = Color(0xFF343940)
    val text = Color(0xFFF1F2F4)
    val secondary = Color(0xFFA6AAB2)
    val accent = Color(0xFF9A8CFF)
}

val LocalAccent = compositionLocalOf { MattePalette.accent }

/** Solid slider thumb without gradients, shine, or glow. */
internal fun DrawScope.drawMatteSliderThumb(center: Offset, width: Float, height: Float, pressed: Boolean) {
    val w = width.coerceAtMost(size.width)
    val h = height.coerceAtMost(size.height)
    val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)
    val rectSize = Size(w, h)
    val radius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
    drawRoundRect(if (pressed) MattePalette.accent else MattePalette.raised, topLeft, rectSize, radius)
    drawRoundRect(MattePalette.border, topLeft, rectSize, radius, style = Stroke(width = 1.dp.toPx()))
}

@Composable
fun Modifier.tap(onClick: () -> Unit): Modifier =
    this.clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClick)

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(22.dp),
    strong: Boolean = false,
    pad: Dp = 18.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier.fillMaxWidth().clip(shape)
            .background(if (strong) MattePalette.raised else MattePalette.surface)
            .border(1.dp, MattePalette.border, shape)
    ) {
        Column(Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
}

@Composable
fun GlassButton(text: String, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.97f else 1f,
        spring(dampingRatio = 0.72f, stiffness = 520f),
        label = "matte-button-press"
    )
    val fill by animateColorAsState(
        when {
            primary && pressed -> Color(0xFF8274E8)
            primary -> MattePalette.accent
            pressed -> MattePalette.pressed
            else -> MattePalette.raised
        },
        label = "matte-button-fill"
    )
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier.defaultMinSize(minHeight = 48.dp)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(fill)
            .border(1.dp, if (primary) fill else MattePalette.border, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
            color = if (primary) Color(0xFF0D0D12) else MattePalette.text)
    }
}

@Composable
fun GlassSwitch(checked: Boolean, onChange: (Boolean) -> Unit) {
    val x by animateDpAsState(if (checked) 20.dp else 0.dp,
        spring(dampingRatio = 0.72f, stiffness = 520f), label = "matte-switch-position")
    val track by animateColorAsState(
        if (checked) MattePalette.accent else MattePalette.track,
        label = "matte-switch-track"
    )
    Box(
        Modifier.size(width = 54.dp, height = 48.dp)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier.size(width = 50.dp, height = 30.dp)
                .clip(CircleShape)
                .background(track)
                .border(1.dp, MattePalette.border, CircleShape)
                .padding(3.dp)
        ) {
            Box(
                Modifier.offset(x = x).size(22.dp).clip(CircleShape)
                    .background(if (checked) Color(0xFF101114) else MattePalette.text)
                    .align(Alignment.CenterStart)
            )
        }
    }
}

@Composable
fun GlassSlider(
    value: Float,
    onChange: (Float) -> Unit,
    range: ClosedFloatingPointRange<Float>,
    modifier: Modifier = Modifier,
    step: Float = 0f,
    rainbow: Boolean = false,
    onFinish: () -> Unit = {}
) {
    val accent = LocalAccent.current
    val dens = LocalDensity.current
    val changeU by rememberUpdatedState(onChange)
    val finishU by rememberUpdatedState(onFinish)
    var wPx by remember { mutableFloatStateOf(1f) }
    var drag by remember { mutableStateOf(false) }
    val thumbDp by animateFloatAsState(if (drag) 32f else 28f,
        spring(dampingRatio = 0.72f, stiffness = 520f), label = "matte-slider-thumb")
    val targetFraction = ((value - range.start) / (range.endInclusive - range.start)).coerceIn(0f, 1f)
    val sliderFraction by animateFloatAsState(
        targetFraction,
        animationSpec = spring(dampingRatio = 0.82f, stiffness = 560f),
        label = "matte-slider-position"
    )
    val maxThumbPx = with(dens) { 38.dp.toPx() }
    val rainbowBrush = remember {
        Brush.horizontalGradient(listOf(
            Color(0xFFE05252), Color(0xFFE8A84A), Color(0xFFE4D95A),
            Color(0xFF66B978), Color(0xFF4CA6D9), Color(0xFF8168D9), Color(0xFFE0529A)
        ))
    }
    fun setFromX(x: Float) {
        val usable = (wPx - maxThumbPx).coerceAtLeast(1f)
        val fraction = ((x - maxThumbPx / 2f) / usable).coerceIn(0f, 1f)
        var next = range.start + fraction * (range.endInclusive - range.start)
        if (step > 0f) next = (next / step).roundToInt() * step
        changeU(next.coerceIn(range.start, range.endInclusive))
    }

    Box(
        modifier.fillMaxWidth().height(48.dp)
            .onSizeChanged { wPx = it.width.toFloat() }
            .pointerInput(range, step) { detectTapGestures { setFromX(it.x); finishU() } }
            .pointerInput(range, step) {
                detectDragGestures(
                    onDragStart = { drag = true; setFromX(it.x) },
                    onDragEnd = { drag = false; finishU() },
                    onDragCancel = { drag = false }
                ) { change, _ -> change.consume(); setFromX(change.position.x) }
            }
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val thumbRadius = maxThumbPx / 2f
            val cx = thumbRadius + sliderFraction * (size.width - 2f * thumbRadius)
            val cy = size.height / 2f
            val trackHeight = 6.dp.toPx()
            val trackTop = cy - trackHeight / 2f
            val trackSize = Size(size.width, trackHeight)
            val trackCorner = CornerRadius(trackHeight / 2f, trackHeight / 2f)
            drawRoundRect(MattePalette.track, Offset(0f, trackTop), trackSize, trackCorner)
            if (rainbow) {
                drawRoundRect(rainbowBrush, Offset(0f, trackTop), trackSize, trackCorner)
            } else {
                val progressWidth = cx.coerceAtLeast(0f)
                drawRoundRect(accent, Offset(0f, trackTop), Size(progressWidth, trackHeight), trackCorner)
            }
            val thumbHeight = thumbDp.dp.toPx()
            drawMatteSliderThumb(Offset(cx, cy), 24.dp.toPx(), thumbHeight, pressed = drag)
        }
    }
}

@Composable
fun SliderRow(
    label: String, valueText: String, value: Float, range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit, step: Float = 0f, rainbow: Boolean = false, onFinish: () -> Unit = {}
) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, Modifier.weight(1f), fontSize = 15.sp, color = MattePalette.text)
            Text(valueText, fontSize = 14.sp, color = MattePalette.secondary)
        }
        GlassSlider(value, onChange, range, step = step, rainbow = rainbow, onFinish = onFinish)
    }
}

@Composable
fun SwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), fontSize = 15.sp, color = MattePalette.text)
        GlassSwitch(checked, onChange)
    }
}

@Composable
fun Label(t: String) =
    Text(t.uppercase(), fontSize = 11.sp, letterSpacing = 1.4.sp, fontWeight = FontWeight.SemiBold, color = MattePalette.secondary)

@Composable
fun Body(t: String, alpha: Float = 0.8f) = Text(t, fontSize = 15.sp, color = MattePalette.secondary.copy(alpha = alpha.coerceAtLeast(0.82f)))

private data class TabItem(val glyph: String, val title: String)
private val tabItems = listOf(TabItem("♪", "Music"), TabItem("✦", "Scenes"), TabItem("⚙", "Settings"))

@Composable
fun GlassTabBar(selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(18.dp)
    Row(
        modifier.fillMaxWidth().height(68.dp).clip(shape)
            .background(MattePalette.surface)
            .border(1.dp, MattePalette.border, shape),
        verticalAlignment = Alignment.CenterVertically
    ) {
        tabItems.forEachIndexed { index, item ->
            val isSelected = index == selected
            Column(
                Modifier.weight(1f).fillMaxHeight()
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(index) })
                    .padding(vertical = 6.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(Modifier.width(28.dp).height(3.dp).clip(RoundedCornerShape(2.dp))
                    .background(if (isSelected) LocalAccent.current else Color.Transparent))
                Spacer(Modifier.height(4.dp))
                Text(item.glyph, fontSize = 18.sp,
                    color = if (isSelected) MattePalette.accent else MattePalette.secondary)
                Text(item.title, fontSize = 11.sp,
                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isSelected) MattePalette.text else MattePalette.secondary)
            }
        }
    }
}
