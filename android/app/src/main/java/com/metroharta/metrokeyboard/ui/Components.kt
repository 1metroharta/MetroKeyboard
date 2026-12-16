package com.metroharta.metrokeyboard.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.metroharta.metrokeyboard.data.KeyboardLayout
import com.metroharta.metrokeyboard.data.ThemeSpec
import java.text.NumberFormat
import java.util.Locale

fun String.toColor(): Color = try {
    Color(android.graphics.Color.parseColor(this))
} catch (_: Exception) {
    Color.Gray
}

fun contentColor(theme: ThemeSpec): Color =
    if (theme.isDark) Color(0xFFF4F6FF) else Color(0xFF14162B)

fun mutedColor(theme: ThemeSpec): Color = contentColor(theme).copy(alpha = 0.62f)

fun cardColor(theme: ThemeSpec): Color =
    if (theme.isDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.74f)

fun borderColor(theme: ThemeSpec): Color =
    if (theme.isDark) Color.White.copy(alpha = 0.10f) else Color.White.copy(alpha = 0.95f)

fun formatCount(value: Long): String =
    NumberFormat.getIntegerInstance(Locale("ru", "RU")).format(value).replace('\u00A0', ' ')

/** Full-screen animated-looking gradient backdrop with soft orbs and small ornaments. */
@Composable
fun ThemeBackground(theme: ThemeSpec, modifier: Modifier = Modifier) {
    val start = theme.backgroundStart.toColor()
    val end = theme.backgroundEnd.toColor()
    val accent = theme.backgroundAccent.toColor()
    val accent2 = theme.accent.toColor()
    val dark = theme.isDark

    Box(modifier.background(Brush.linearGradient(listOf(start, end)))) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            fun orb(cx: Float, cy: Float, radius: Float, color: Color, alpha: Float) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(color.copy(alpha = alpha), color.copy(alpha = 0f)),
                        center = Offset(cx, cy),
                        radius = radius,
                    ),
                    radius = radius,
                    center = Offset(cx, cy),
                )
            }

            orb(w * 0.08f, h * 0.08f, w * 0.72f, accent, if (dark) 0.34f else 0.22f)
            orb(w * 0.98f, h * 0.30f, w * 0.60f, accent2, if (dark) 0.16f else 0.14f)
            orb(w * 0.12f, h * 0.86f, w * 0.66f, accent, if (dark) 0.15f else 0.10f)
            orb(w * 0.86f, h * 0.96f, w * 0.50f, accent2, if (dark) 0.12f else 0.10f)

            drawCircle(
                color = accent.copy(alpha = if (dark) 0.20f else 0.24f),
                radius = w * 0.33f,
                center = Offset(w * 0.94f, h * 0.10f),
                style = Stroke(width = 1.5.dp.toPx()),
            )
            drawCircle(
                color = accent2.copy(alpha = if (dark) 0.14f else 0.20f),
                radius = w * 0.22f,
                center = Offset(w * 0.94f, h * 0.10f),
                style = Stroke(width = 1.dp.toPx()),
            )

            when (theme.ornament) {
                "grid", "circuit" -> {
                    val line = accent.copy(alpha = if (dark) 0.07f else 0.10f)
                    for (i in 1..7) {
                        val x = w * i / 8f
                        drawLine(line, Offset(x, 0f), Offset(x, h), strokeWidth = 1.dp.toPx())
                    }
                    for (i in 1..13) {
                        val y = h * i / 14f
                        drawLine(line, Offset(0f, y), Offset(w, y), strokeWidth = 1.dp.toPx())
                    }
                }
                "stars", "galaxy" -> {
                    val stars = listOf(
                        0.10f to 0.12f, 0.26f to 0.07f, 0.44f to 0.16f, 0.63f to 0.05f, 0.81f to 0.14f,
                        0.92f to 0.24f, 0.07f to 0.32f, 0.34f to 0.28f, 0.55f to 0.36f, 0.73f to 0.31f,
                        0.18f to 0.47f, 0.88f to 0.45f, 0.05f to 0.62f, 0.42f to 0.58f, 0.67f to 0.53f,
                        0.95f to 0.61f, 0.23f to 0.74f, 0.51f to 0.78f, 0.79f to 0.72f, 0.12f to 0.91f,
                        0.38f to 0.90f, 0.64f to 0.93f, 0.90f to 0.88f,
                    )
                    stars.forEachIndexed { index, (fx, fy) ->
                        drawCircle(
                            color = Color.White.copy(alpha = if (index % 3 == 0) 0.55f else 0.28f),
                            radius = if (index % 4 == 0) 2.2.dp.toPx() else 1.3.dp.toPx(),
                            center = Offset(w * fx, h * fy),
                        )
                    }
                }
                "waves" -> {
                    val line = accent.copy(alpha = if (dark) 0.13f else 0.18f)
                    for (i in 0..4) {
                        val path = androidx.compose.ui.graphics.Path()
                        val baseY = h * (0.62f + i * 0.075f)
                        path.moveTo(0f, baseY)
                        var x = 0f
                        val step = w / 8f
                        var up = true
                        while (x < w) {
                            path.quadraticBezierTo(x + step / 2f, baseY + if (up) -26f else 26f, x + step, baseY)
                            x += step
                            up = !up
                        }
                        drawPath(path, line, style = Stroke(width = 1.4.dp.toPx()))
                    }
                }
            }
        }
    }
}

@Composable
fun ScreenHeader(
    overline: String,
    title: String,
    subtitle: String,
    theme: ThemeSpec,
    modifier: Modifier = Modifier,
) {
    Column(modifier) {
        Text(
            text = overline,
            color = theme.accent.toColor(),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            text = title,
            color = contentColor(theme),
            fontSize = 28.sp,
            fontWeight = FontWeight.ExtraBold,
            lineHeight = 33.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            color = mutedColor(theme),
            fontSize = 14.sp,
            lineHeight = 20.sp,
        )
    }
}

@Composable
fun Pill(
    text: String,
    background: Color,
    foreground: Color,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(background)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
    }
}

@Composable
fun GradientButton(
    text: String,
    theme: ThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val background = if (enabled) theme.accent.toColor() else mutedColor(theme).copy(alpha = 0.16f)
    val foreground = if (enabled) theme.accentText.toColor() else mutedColor(theme)
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = foreground,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
fun GhostButton(
    text: String,
    theme: ThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(cardColor(theme))
            .border(1.dp, borderColor(theme), RoundedCornerShape(15.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = contentColor(theme),
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
fun ProgressBar(
    progress: Float,
    theme: ThemeSpec,
    modifier: Modifier = Modifier,
    height: Dp = 6.dp,
) {
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(50))
            .background(contentColor(theme).copy(alpha = 0.12f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .clip(RoundedCornerShape(50))
                .background(theme.accent.toColor()),
        )
    }
}

/** Small decorative keyboard rendered in the theme's real colors. */
@Composable
fun KeyboardPreview(
    theme: ThemeSpec,
    layout: KeyboardLayout?,
    modifier: Modifier = Modifier,
    maxRows: Int = 4,
) {
    val rows = (layout?.rows ?: listOf("qwertyuiop", "asdfghjkl", "zxcvbnm"))
        .take(maxRows)
        .map { it.take(10) }
    val hasCase = layout?.hasCase ?: true
    val keyBackground = theme.keyBackground.toColor()
    val keyText = theme.keyText.toColor()

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(theme.keyboardBackground.toColor())
            .padding(7.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            rows.forEach { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    row.forEach { ch ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(6.dp))
                                .background(keyBackground),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = if (hasCase) ch.uppercaseChar().toString() else ch.toString(),
                                color = keyText,
                                fontSize = if (rows.size >= 4) 9.sp else 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                    }
                    // Keep short rows aligned with the 10-key grid.
                    repeat((10 - row.length).coerceAtLeast(0)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

/** Row of tiny keycaps for layout cards. */
@Composable
fun KeycapStrip(
    characters: String,
    theme: ThemeSpec,
    modifier: Modifier = Modifier,
    maxKeys: Int = 8,
) {
    Row(modifier = modifier, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        characters.take(maxKeys).forEach { ch ->
            Box(
                modifier = Modifier
                    .width(22.dp)
                    .height(26.dp)
                    .clip(RoundedCornerShape(7.dp))
                    .background(theme.keyBackground.toColor()),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = if (ch.isLetter()) ch.uppercaseChar().toString() else ch.toString(),
                    color = theme.keyText.toColor(),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}

