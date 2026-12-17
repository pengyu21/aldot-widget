package io.github.guest01.aldotwidget.data

import kotlin.math.roundToInt

/**
 * 색 계산. 안드로이드에 의존하지 않아 단위 테스트할 수 있다.
 * 위젯 팔레트(WidgetPalette)와 테마 색(ThemeColor)이 같은 규칙을 쓰도록 한곳에 모았다.
 */
internal object ColorMath {

    /** 0~1. 밝은 색일수록 1에 가깝다 (사람 눈에 민감한 초록에 가중치를 준 단순 휘도) */
    fun luminance(rgb: Int): Float {
        val r = (rgb shr 16) and 0xFF
        val g = (rgb shr 8) and 0xFF
        val b = rgb and 0xFF
        return (0.2126f * r + 0.7152f * g + 0.0722f * b) / 255f
    }

    /** 알파만 바꾼다 (RGB는 그대로) */
    fun withAlpha(color: Long, alpha: Float): Long {
        val a = (alpha.coerceIn(0f, 1f) * 255).roundToInt().toLong() shl 24
        return a or (color and 0x00FFFFFFL)
    }

    /**
     * 목표 밝기보다 밝으면 검정 쪽으로 섞어 어둡게 한다 (색기는 그대로).
     * 밝은 화면에서 글자로 읽히고 흰 글자가 올라가는 바탕색으로 쓰는 값. 결과는 0xFFRRGGBB.
     */
    fun darkenTo(rgb: Int, target: Float): Long {
        val l = luminance(rgb)
        if (l <= target || l == 0f) return 0xFF000000L or rgb.toLong()
        val k = 1f - target / l
        return pack(mix((rgb shr 16) and 0xFF, 0, k), mix((rgb shr 8) and 0xFF, 0, k), mix(rgb and 0xFF, 0, k))
    }

    /** 목표 밝기보다 어두우면 흰색 쪽으로 섞어 밝게 한다 (어두운 화면의 글자·막대 색) */
    fun lightenTo(rgb: Int, target: Float): Long {
        val l = luminance(rgb)
        if (l >= target || l == 1f) return 0xFF000000L or rgb.toLong()
        val k = (target - l) / (1f - l)
        return pack(mix((rgb shr 16) and 0xFF, 255, k), mix((rgb shr 8) and 0xFF, 255, k), mix(rgb and 0xFF, 255, k))
    }

    /** 0xFFRRGGBB */
    fun pack(r: Int, g: Int, b: Int): Long =
        0xFF000000L or (r.coerceIn(0, 255).toLong() shl 16) or (g.coerceIn(0, 255).toLong() shl 8) or b.coerceIn(0, 255).toLong()

    private fun mix(from: Int, to: Int, k: Float): Int = (from + (to - from) * k).roundToInt().coerceIn(0, 255)
}
