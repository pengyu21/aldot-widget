package io.github.guest01.aldotwidget.widget

import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.data.WidgetOpacity
import kotlin.math.roundToInt

/**
 * 위젯에 실제로 칠할 색 (0xAARRGGBB). 안드로이드에 의존하지 않아 단위 테스트할 수 있다.
 *
 * auto는 폰의 밝게/어둡게에 따라 두 값이 다르고, 직접 고른 색은 두 값이 같다.
 * 보조 글씨는 주 글씨와 같은 색에 알파만 낮춰서, 어떤 배경을 골라도 글자끼리 어울린다.
 */
internal data class WidgetColorSet(
    val bgDay: Long,
    val bgNight: Long,
    val textDay: Long,
    val textNight: Long,
    val subDay: Long,
    val subNight: Long,
    val trackDay: Long,
    val trackNight: Long,
    val errorDay: Long,
    val errorNight: Long,
) {
    /** 새로고침 아이콘은 보조 글씨와 같은 색이다 */
    val iconDay: Long get() = subDay
    val iconNight: Long get() = subNight
}

/** 기본(자동) 색. 예전 위젯과 같은 값이라, 아무것도 고르지 않은 사람의 위젯은 그대로다 */
internal object WidgetPalette {

    const val CARD_DAY = 0xFFFFFFFFL
    const val CARD_NIGHT = 0xFF1F242CL
    const val TEXT_DAY = 0xFF191F28L
    const val TEXT_NIGHT = 0xFFF2F4F6L
    const val SUB_DAY = 0xFF4E5968L
    const val SUB_NIGHT = 0xFFB0B8C1L
    const val TRACK_DAY = 0xFFE5E8EBL
    const val TRACK_NIGHT = 0xFF3A414BL
    const val ERROR_DAY = 0xFFB42318L
    const val ERROR_NIGHT = 0xFFFF8A80L

    /** 보조 글씨 = 주 글씨 알파 0.72 */
    const val SUB_ALPHA = 0.72f

    private const val RGB_MASK = 0xFFFFFFL

    /** 고리 바탕·막대 바탕 = 글씨색 알파 0.18 (직접 고른 색에서도 배경과 구분된다) */
    const val TRACK_ALPHA = 0.18f

    /**
     * @param bgColor 저장된 배경색 ("auto" 또는 "#rrggbb")
     * @param textColor 저장된 글씨색 ("auto" 또는 "#rrggbb")
     * @param opacity 카드 불투명도. 배경색 알파에 곱한다 (100%면 255)
     */
    fun of(bgColor: String, textColor: String, opacity: WidgetOpacity): WidgetColorSet {
        val alpha = (opacity.alpha * 255).roundToInt().toLong() shl 24
        val bg = WidgetColor.rgb(bgColor)
        // CARD_DAY(0xFFFFFFFF)는 Long으로 쓰면 앞 8자리가 0이라 알파까지 채워진다. 색 부분만 따로 쓴다
        val bgDay = if (bg == null) alpha or (CARD_DAY and RGB_MASK) else alpha or bg.toLong()
        val bgNight = if (bg == null) alpha or (CARD_NIGHT and RGB_MASK) else alpha or bg.toLong()

        // 글씨색을 직접 골랐으면 그 색 하나로. 보조 글씨·바탕선은 같은 색의 옅은 값
        val text = WidgetColor.rgb(textColor)
        if (text != null) {
            val ink = 0xFF000000L or text.toLong()
            val sub = withAlpha(ink, SUB_ALPHA)
            val track = withAlpha(ink, TRACK_ALPHA)
            return WidgetColorSet(bgDay, bgNight, ink, ink, sub, sub, track, track, ERROR_DAY, ERROR_NIGHT)
        }
        // 글씨색 자동 + 배경색을 직접 고른 경우: 그 배경에서 읽히는 쪽을 골라 준다
        // (검은 배경에 밝은 화면용 검은 글씨가 나오면 아무것도 안 보인다)
        if (bg != null) {
            return if (luminance(bg) < 0.5f) {
                WidgetColorSet(bgDay, bgNight, TEXT_NIGHT, TEXT_NIGHT, SUB_NIGHT, SUB_NIGHT, TRACK_NIGHT, TRACK_NIGHT, ERROR_DAY, ERROR_NIGHT)
            } else {
                WidgetColorSet(bgDay, bgNight, TEXT_DAY, TEXT_DAY, SUB_DAY, SUB_DAY, TRACK_DAY, TRACK_DAY, ERROR_DAY, ERROR_NIGHT)
            }
        }
        // 둘 다 자동: 예전과 똑같이 폰의 밝게/어둡게를 따른다
        return WidgetColorSet(
            bgDay, bgNight,
            TEXT_DAY, TEXT_NIGHT,
            SUB_DAY, SUB_NIGHT,
            TRACK_DAY, TRACK_NIGHT,
            ERROR_DAY, ERROR_NIGHT,
        )
    }

    /** 알파만 바꾼다 (RGB는 그대로) */
    fun withAlpha(color: Long, alpha: Float): Long {
        val a = (alpha.coerceIn(0f, 1f) * 255).roundToInt().toLong() shl 24
        return a or (color and 0x00FFFFFFL)
    }

    /** 0~1. 밝은 색일수록 1에 가깝다 (사람 눈에 민감한 초록에 가중치를 준 단순 휘도) */
    fun luminance(rgb: Int): Float {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        return (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
    }
}
