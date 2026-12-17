package io.github.guest01.aldotwidget.data

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 색 계산. 안드로이드에 의존하지 않아 단위 테스트할 수 있다.
 * 위젯 팔레트(WidgetPalette), 테마 색(ThemeColor), 컬러 피커가 같은 규칙을 쓰도록 한곳에 모았다.
 *
 * 강조색은 "고른 색의 색기(색상)와 채도를 지키고 밝기만 옮긴다". 예전에는 검정·흰색과 섞어서
 * 쨍한 색을 고르면 파스텔처럼 뿌옇게 죽었다. 지금은 HSV의 V만 옮기므로 주황은 주황,
 * 청록은 청록 그대로 남고, 흰 바탕에 안 보이는 경우에만 밝기를 낮춘다.
 */
internal object ColorMath {

    /** 색상(H) 0~360, 채도(S)·밝기(V) 0~1 */
    data class Hsv(val hue: Float, val saturation: Float, val value: Float)

    /**
     * 밝은 화면 강조색의 최대 밝기.
     * 강조색은 흰 글자가 올라가는 버튼 바탕이자 흰 바탕 위의 글씨라, 이보다 밝으면 흰색과 동화된다.
     */
    const val DAY_MAX = 0.45f

    /**
     * 고리 그래프·색 동그라미처럼 **글자가 아닌 색면**의 최대 밝기.
     * 글씨보다 훨씬 넉넉하게 두어 고른 색이 쨍하게 살아나고, 흰 바탕에 겨우 사라지는 노랑류만 살짝 누른다.
     */
    const val GRAPH_MAX = 0.68f

    /** 어두운 화면 강조색의 목표 밝기. 어두운 바탕(≈0.13) 위에서 읽히려면 이만큼은 밝아야 한다 */
    const val NIGHT_TARGET = 0.66f

    /** 고리·동그라미에 쓰는 색. 밝기만 [GRAPH_MAX]까지만 낮춘다 (채도는 그대로) */
    fun vividGraph(rgb: Int): Long {
        val l = luminance(rgb)
        if (l <= GRAPH_MAX || l <= 0f) return 0xFF000000L or rgb.toLong()
        return packScaled(rgb, GRAPH_MAX / l)
    }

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

    /** 0xFFRRGGBB */
    fun pack(r: Int, g: Int, b: Int): Long =
        0xFF000000L or (r.coerceIn(0, 255).toLong() shl 16) or (g.coerceIn(0, 255).toLong() shl 8) or b.coerceIn(0, 255).toLong()

    /** 0xRRGGBB → "rrggbb" */
    fun hex(rgb: Int): String = "%06x".format(rgb and 0xFFFFFF)

    /** 0xRRGGBB → HSV */
    fun toHsv(rgb: Int): Hsv {
        val r = ((rgb shr 16) and 0xFF) / 255f
        val g = ((rgb shr 8) and 0xFF) / 255f
        val b = (rgb and 0xFF) / 255f
        val hi = max(r, max(g, b))
        val lo = min(r, min(g, b))
        val d = hi - lo
        val hue = when {
            d == 0f -> 0f
            hi == r -> 60f * (((g - b) / d) % 6f + if (g < b) 6f else 0f)
            hi == g -> 60f * (((b - r) / d) + 2f)
            else -> 60f * (((r - g) / d) + 4f)
        }
        return Hsv(hue = ((hue % 360f) + 360f) % 360f, saturation = if (hi == 0f) 0f else d / hi, value = hi)
    }

    /** HSV → 0xRRGGBB */
    fun fromHsv(hsv: Hsv): Int = fromHsv(hsv.hue, hsv.saturation, hsv.value)

    fun fromHsv(hue: Float, saturation: Float, value: Float): Int {
        val h = ((hue % 360f) + 360f) % 360f
        val s = saturation.coerceIn(0f, 1f)
        val v = value.coerceIn(0f, 1f)
        val c = v * s
        val x = c * (1f - abs((h / 60f) % 2f - 1f))
        val m = v - c
        val (r, g, b) = when {
            h < 60f -> Triple(c, x, 0f)
            h < 120f -> Triple(x, c, 0f)
            h < 180f -> Triple(0f, c, x)
            h < 240f -> Triple(0f, x, c)
            h < 300f -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun channel(f: Float) = ((f + m) * 255).roundToInt().coerceIn(0, 255)
        return (channel(r) shl 16) or (channel(g) shl 8) or channel(b)
    }

    /**
     * 밝은 화면 강조색. 목표 밝기보다 밝으면 **채도·색상은 그대로 두고 밝기(V)만** 낮춘다.
     * 채널을 같은 비율로 곱하는 것이라 HSV의 H·S가 그대로 남는다 (주황은 주황, 핑크는 핑크).
     */
    fun vividDay(rgb: Int): Long {
        val l = luminance(rgb)
        if (l <= DAY_MAX || l <= 0f) return 0xFF000000L or rgb.toLong()
        return packScaled(rgb, DAY_MAX / l)
    }

    /**
     * 어두운 화면 강조색. 어두우면 **채도를 지킨 채 밝기(V)를 1까지 올리고**,
     * 그래도 목표 밝기에 못 미치는 아주 어두운 색(네이비·검정)만 흰색을 최소한 섞는다.
     */
    fun vividNight(rgb: Int): Long {
        val l = luminance(rgb)
        if (l >= NIGHT_TARGET) return 0xFF000000L or rgb.toLong()
        val maxC = max((rgb shr 16) and 0xFF, max((rgb shr 8) and 0xFF, rgb and 0xFF))
        if (maxC == 0) {
            // 검정은 색기가 없어서 회색으로만 올릴 수 있다
            val gray = (NIGHT_TARGET * 255).roundToInt().coerceIn(0, 255)
            return pack(gray, gray, gray)
        }
        val upToFull = 255f / maxC
        if (l * upToFull >= NIGHT_TARGET) return packScaled(rgb, NIGHT_TARGET / l)
        // 밝기를 1로 올린 색에서 흰색을 필요한 만큼만 섞는다 (채도가 최소로만 줄어든다)
        val full = scaled(rgb, upToFull)
        val l1 = luminance(full)
        val k = ((NIGHT_TARGET - l1) / (1f - l1)).coerceIn(0f, 1f)
        return pack(mix((full shr 16) and 0xFF, 255, k), mix((full shr 8) and 0xFF, 255, k), mix(full and 0xFF, 255, k))
    }

    private fun packScaled(rgb: Int, k: Float): Long {
        val c = scaled(rgb, k)
        return 0xFF000000L or c.toLong()
    }

    /** 채널을 같은 비율로 곱한다 (HSV의 H·S는 그대로, V만 k배) */
    private fun scaled(rgb: Int, k: Float): Int =
        (mix((rgb shr 16) and 0xFF, 0, 1f - k) shl 16) or
            (mix((rgb shr 8) and 0xFF, 0, 1f - k) shl 8) or
            mix(rgb and 0xFF, 0, 1f - k)

    private fun mix(from: Int, to: Int, k: Float): Int = (from + (to - from) * k).roundToInt().coerceIn(0, 255)
}
