package com.workoutbuilder.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val Pill = RoundedCornerShape(percent = 50)

@Composable
fun ScreenHeader(title: String, subtitle: String?, action: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 12.dp),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = C.Text)
            if (subtitle != null) Text(subtitle, fontSize = 14.sp, color = C.Muted)
        }
        action?.invoke()
    }
}

@Composable
fun BackRow(label: String, onBack: () -> Unit, trailing: (@Composable () -> Unit)? = null) {
    Row(
        Modifier.fillMaxWidth().padding(start = 6.dp, end = 12.dp, top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            Modifier
                .height(44.dp)
                .clip(RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onBack)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(AppIcons.ChevronLeft, contentDescription = null, tint = C.Muted, modifier = Modifier.size(20.dp))
            Text(label, fontSize = 15.sp, color = C.Muted)
        }
        trailing?.invoke()
    }
}

@Composable
fun PillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 44.dp,
) {
    Row(
        modifier
            .height(height)
            .clip(Pill)
            .background(C.Surface2)
            .border(1.dp, C.ButtonBorder, Pill)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) Icon(icon, contentDescription = null, tint = C.Text, modifier = Modifier.size(16.dp))
        Text(text, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
    }
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    height: Dp = 48.dp,
    fontSize: TextUnit = 16.sp,
    radius: Dp = 14.dp,
    padding: PaddingValues = PaddingValues(horizontal = 18.dp),
) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(radius))
            .background(C.Text)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(padding),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = fontSize, fontWeight = FontWeight.SemiBold, color = C.Bg)
    }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, height: Dp = 48.dp) {
    Box(
        modifier
            .height(height)
            .clip(RoundedCornerShape(14.dp))
            .border(1.dp, C.Border2, RoundedCornerShape(14.dp))
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = C.Text)
    }
}

@Composable
fun SquareIconButton(
    onClick: () -> Unit,
    contentDescription: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    Box(
        modifier
            .size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(C.Surface2)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
fun InputField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "",
    keyboardType: KeyboardType = KeyboardType.Text,
    capitalization: KeyboardCapitalization = KeyboardCapitalization.None,
    textStyle: TextStyle = TextStyle(fontFamily = OpenSans, fontSize = 16.sp, color = C.Text),
    radius: Dp = 10.dp,
    background: Color = C.Surface2,
) {
    BasicTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        textStyle = textStyle,
        singleLine = true,
        cursorBrush = SolidColor(C.Text),
        keyboardOptions = KeyboardOptions(keyboardType = keyboardType, capitalization = capitalization),
        decorationBox = { inner ->
            Box(
                Modifier
                    .clip(RoundedCornerShape(radius))
                    .background(background)
                    .border(1.dp, C.Border2, RoundedCornerShape(radius))
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(placeholder, style = textStyle.copy(color = C.Muted2))
                }
                inner()
            }
        },
    )
}

/** Dashed outline, used for "Add" bubbles and the "New category" button. */
fun Modifier.dashedBorder(color: Color, radius: Dp, width: Dp = 1.dp): Modifier = drawBehind {
    val r = minOf(radius.toPx(), size.minDimension / 2)
    drawRoundRect(
        color = color,
        cornerRadius = CornerRadius(r, r),
        style = Stroke(
            width = width.toPx(),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8.dp.toPx(), 6.dp.toPx())),
        ),
    )
}

@Composable
fun ToggleChip(text: String, on: Boolean, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .height(34.dp)
            .clip(Pill)
            .background(if (on) color else Color.Transparent)
            .border(1.dp, if (on) color else C.Border2, Pill)
            .clickable(role = Role.Switch, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (on) C.Bg else C.Text2)
    }
}

/** Simple line chart. Draws dots too when [dots] is true. */
@Composable
fun Sparkline(values: List<Double>, color: Color, modifier: Modifier, pad: Dp = 5.dp, dots: Boolean = false) {
    Canvas(modifier) {
        if (values.isEmpty()) return@Canvas
        val p = pad.toPx()
        val min = values.min()
        val max = values.max()
        val pts = values.mapIndexed { i, v ->
            val x = if (values.size == 1) size.width / 2 else p + i * (size.width - 2 * p) / (values.size - 1)
            val y = if (max == min) size.height / 2 else p + (size.height - 2 * p) * (1f - ((v - min) / (max - min)).toFloat())
            Offset(x, y)
        }
        if (pts.size > 1) {
            val path = Path().apply {
                pts.forEachIndexed { i, o -> if (i == 0) moveTo(o.x, o.y) else lineTo(o.x, o.y) }
            }
            drawPath(path, color, style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        if (dots || pts.size == 1) pts.forEach { drawCircle(color, radius = 4.5.dp.toPx(), center = it) }
    }
}
