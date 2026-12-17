package io.github.guest01.aldotwidget.widget

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.unit.Dp
import kotlin.math.min

/**
 * 좁은 위젯 칸에서 글자가 `…`로 잘리지 않도록, 칸 폭에 다 들어가는 가장 큰 글자 크기를 고른다.
 *
 * 위젯(Glance)의 글자는 실제로는 RemoteViews의 TextView가 그리므로, 같은 글꼴(Paint)로 잰 폭이
 * TextView가 쓰는 폭과 같다. 글자 크기는 위젯 글자 크기 규칙(UsageWidget의 widgetSp)과 같은 값으로 잰다 —
 * 폰 글자 크기를 키워도 위젯은 115%까지만 커진다.
 */
internal object WidgetFit {

    /** 글자 오른쪽에 늘 남겨 두는 여백. 재는 값과 실제로 그릴 때의 반올림 차이를 흡수한다 */
    private const val SAFETY_DP = 2f

    /** 위젯 글자 크기가 커지는 상한 (UsageWidget.MAX_FONT_SCALE과 같은 값) */
    private const val MAX_FONT_SCALE = 1.15f

    /** 후보 중 폭에 들어가는 가장 큰 크기. 다 안 들어가면 가장 작은 후보 (그래도 잘리면 그때는 말줄임) */
    fun sp(
        context: Context,
        text: String,
        maxWidth: Dp,
        candidates: List<Int>,
        bold: Boolean = false,
    ): Int = candidates.firstOrNull { widthDp(context, text, it, bold) + SAFETY_DP <= maxWidth.value } ?: candidates.last()

    /**
     * 큰 숫자와 단위를 따로 그리는 줄용. "100.7 GB"처럼 둘을 붙여 잰 폭이 칸 폭에 들어가는
     * 숫자 크기를 고른다 (단위 크기는 고정).
     */
    fun numberSp(
        context: Context,
        number: String,
        unit: String,
        unitSp: Int,
        maxWidth: Dp,
        candidates: List<Int>,
    ): Int = candidates.firstOrNull { sp ->
        val unitPart = if (unit.isEmpty()) 0f else widthDp(context, " $unit", unitSp, bold = true)
        widthDp(context, number, sp, bold = true) + unitPart + SAFETY_DP <= maxWidth.value
    } ?: candidates.last()

    /** 글자 폭(dp). 위젯이 실제로 그릴 때의 픽셀 크기로 잰다 */
    fun widthDp(context: Context, text: String, sp: Int, bold: Boolean = false): Float {
        val metrics = context.resources.displayMetrics
        val fontScale = min(context.resources.configuration.fontScale, MAX_FONT_SCALE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
            textSize = sp * metrics.density * fontScale
        }
        return paint.measureText(text) / metrics.density
    }
}
