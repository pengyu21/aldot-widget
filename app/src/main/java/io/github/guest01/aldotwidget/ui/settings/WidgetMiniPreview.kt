package io.github.guest01.aldotwidget.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.data.WidgetOpacity
import io.github.guest01.aldotwidget.ui.theme.AldotTheme
import io.github.guest01.aldotwidget.widget.WidgetPalette
import kotlin.math.roundToInt

/**
 * 홈 화면 2×1 위젯을 설정 화면 안에서 작게 보여 주는 미리보기 카드.
 *
 * 색을 고를 때마다 바로 바뀌어서, 위젯을 홈에 놓아 보지 않아도 어떻게 보일지 알 수 있다.
 * 실제 위젯(Glance)의 치수·줄 구성을 그대로 옮겨 그린 것이라, 색만 여기서 확인하면 된다.
 */
@Composable
internal fun WidgetMiniPreview(
    themeColor: String,
    bgColor: String,
    textColor: String,
    opacity: WidgetOpacity = WidgetOpacity.OPAQUE,
    modifier: Modifier = Modifier,
    label: String? = null,
) {
    val colors = AldotTheme.colors
    val dark = colors.isDark
    val palette = WidgetPalette.of(bgColor, textColor, opacity)
    Column(modifier.fillMaxWidth()) {
        if (label != null) {
            Text(
                label, fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted,
                modifier = Modifier.padding(bottom = 6.dp),
            )
        }
        MiniWidgetCard(
            bg = Color(if (dark) palette.bgNight else palette.bgDay),
            ink = Color(if (dark) palette.textNight else palette.textDay),
            sub = Color(if (dark) palette.subNight else palette.subDay),
            accent = Color(if (dark) ThemeColor.night(themeColor) else ThemeColor.graph(themeColor)),
        )
    }
}

/**
 * 미리보기 카드 한 장 (2×1 위젯과 같은 줄 구성: 고리 · 데이터 · 남은 용량 · 테더링 · 시각).
 * 컬러 피커는 색 후보를, 설정 화면은 지금 설정을 넣어 그린다.
 */
@Composable
internal fun MiniWidgetCard(
    bg: Color,
    ink: Color,
    sub: Color,
    accent: Color,
    modifier: Modifier = Modifier,
    ratio: Float = 0.59f,
    ring: Dp = 58.dp,
    number: String = "81.6",
    unit: String = "GB",
    tethering: String? = "테더링 15.5GB",
    status: String = "20:08 기준",
) {
    val shape = RoundedCornerShape(20.dp)
    // 흰 카드가 흰 바탕에 묻히지 않게 얇은 테두리를 두른다 (실제 위젯은 런처가 그림자를 준다)
    Box(modifier.fillMaxWidth().height(94.dp).clip(shape).background(bg).border(1.dp, Color(0x14000000), shape)) {
        Row(
            Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            MiniRing(ratio = ratio, size = ring, track = sub.copy(alpha = 0.18f), accent = accent) {
                Text(
                    "${(ratio * 100).roundToInt()}%",
                    fontSize = 12.sp, lineHeight = 14.sp, fontWeight = FontWeight.Bold, color = ink,
                )
            }
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f).fillMaxHeight()) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "데이터", fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Medium,
                        color = sub, modifier = Modifier.weight(1f),
                    )
                    Icon(
                        painterResource(R.drawable.ic_refresh), contentDescription = null,
                        tint = sub, modifier = Modifier.size(14.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(number, fontSize = 17.sp, lineHeight = 19.sp, fontWeight = FontWeight.Bold, color = ink)
                    Text(" $unit", fontSize = 11.sp, lineHeight = 13.sp, fontWeight = FontWeight.Bold, color = ink)
                }
                Spacer(Modifier.weight(1f))
                if (tethering != null) {
                    Text(tethering, fontSize = 10.sp, lineHeight = 12.sp, color = sub, maxLines = 1)
                    Spacer(Modifier.weight(1f))
                }
                Text(status, fontSize = 9.sp, lineHeight = 11.sp, color = sub, maxLines = 1)
            }
        }
    }
}

/** 위젯과 같은 모양의 원형 게이지 (바탕 고리 + 남은 비율 고리) */
@Composable
internal fun MiniRing(
    ratio: Float,
    size: Dp,
    track: Color,
    accent: Color,
    stroke: Dp = 6.dp,
    content: @Composable () -> Unit,
) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = stroke.toPx()
            val topLeft = Offset(w / 2, w / 2)
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(
                color = track, startAngle = -90f, sweepAngle = 360f, useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(width = w, cap = StrokeCap.Butt),
            )
            drawArc(
                color = accent, startAngle = -90f, sweepAngle = 360f * ratio.coerceIn(0f, 1f), useCenter = false,
                topLeft = topLeft, size = arcSize, style = Stroke(width = w, cap = StrokeCap.Round),
            )
        }
        content()
    }
}

/** 색 후보 하나로 2×1 위젯이 어떻게 보일지 (컬러 피커의 미리보기) */
@Composable
internal fun MiniWidgetPreviewFor(
    candidate: Int,
    target: PreviewTarget,
    themeColor: String,
    bgColor: String,
    textColor: String,
    opacity: WidgetOpacity = WidgetOpacity.OPAQUE,
) {
    val dark = AldotTheme.colors.isDark
    val palette = WidgetPalette.of(bgColor, textColor, opacity)
    val autoBg = Color(if (dark) palette.bgNight else palette.bgDay)
    val autoInk = Color(if (dark) palette.textNight else palette.textDay)
    val autoSub = Color(if (dark) palette.subNight else palette.subDay)
    val accent = Color(if (dark) ThemeColor.night(themeColor) else ThemeColor.graph(themeColor))
    when (target) {
        // 테마 색이면 고리 그래프가 그 색으로 (위젯과 같은 쨍한 색)
        PreviewTarget.THEME -> MiniWidgetCard(
            bg = autoBg, ink = autoInk, sub = autoSub,
            accent = Color(if (dark) ThemeColor.night(ThemeColor.hex(candidate)) else ThemeColor.graph(ThemeColor.hex(candidate))),
        )
        // 배경색이면 카드 바탕이 그 색. 글씨는 그 바탕에서 읽히는 쪽(위젯과 같은 규칙)
        PreviewTarget.WIDGET_BG -> {
            val ink = if (WidgetPalette.luminance(candidate) < 0.5f) {
                Color(WidgetPalette.TEXT_NIGHT)
            } else {
                Color(WidgetPalette.TEXT_DAY)
            }
            MiniWidgetCard(bg = argb(candidate), ink = ink, sub = ink.copy(alpha = WidgetPalette.SUB_ALPHA), accent = accent)
        }
        // 글씨색이면 글씨·보조 글씨가 그 색
        PreviewTarget.WIDGET_TEXT ->
            MiniWidgetCard(
                bg = autoBg, ink = argb(candidate), sub = argb(candidate).copy(alpha = WidgetPalette.SUB_ALPHA), accent = accent,
            )
    }
}

/** 컬러 피커가 어느 설정을 바꾸는 중인지 (미리보기 모양이 달라진다) */
internal enum class PreviewTarget { THEME, WIDGET_BG, WIDGET_TEXT }
