package io.github.guest01.aldotwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** 색 계산: HSV 왕복, 채도를 지키는 밝기 조절 */
class ColorMathTest {

    @Test
    fun `HEX와 HSV를 오간다`() {
        listOf(0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0x800080, 0x123456, 0xFFFFFF, 0x000000).forEach { rgb ->
            val hsv = ColorMath.toHsv(rgb)
            assertEquals("$rgb", rgb, ColorMath.fromHsv(hsv))
        }
        assertEquals(0.0f, ColorMath.toHsv(0xFF0000).hue, 0.01f)
        assertEquals(120.0f, ColorMath.toHsv(0x00FF00).hue, 0.01f)
        assertEquals(240.0f, ColorMath.toHsv(0x0000FF).hue, 0.01f)
        assertEquals(0.0f, ColorMath.toHsv(0x808080).saturation, 0.01f)
    }

    @Test
    fun `HEX 문자열은 여섯 자리 소문자`() {
        assertEquals("ff6b4a", ColorMath.hex(0xFF6B4A))
        assertEquals("000000", ColorMath.hex(0x000000))
        assertEquals("ffffff", ColorMath.hex(0xFFFFFF))
        assertEquals("#ff6b4a", ThemeColor.hex(0xFF6B4A))
        assertEquals("#ff6b4a", WidgetColor.hex(0xFF6B4A))
    }

    @Test
    fun `밝은 화면 강조색은 밝기만 낮춘다`() {
        // 목표보다 어두운 색은 그대로 둔다
        assertEquals(0xFF1B64DAL, ColorMath.vividDay(0x1B64DA))
        // 아주 밝은 빨강은 목표 밝기까지만 어두워지고 채도는 그대로
        val day = ColorMath.vividDay(0xFF3D8B)
        val hsv = ColorMath.toHsv((day and 0xFFFFFF).toInt())
        assertEquals(ColorMath.toHsv(0xFF3D8B).saturation, hsv.saturation, 0.02f)
        assertEquals(ColorMath.toHsv(0xFF3D8B).hue, hsv.hue, 0.5f)
        assertEquals(ColorMath.DAY_MAX, ColorMath.luminance((day and 0xFFFFFF).toInt()), 0.04f)
        // 검정은 그대로
        assertEquals(0xFF000000L, ColorMath.vividDay(0x000000))
    }

    @Test
    fun `어두운 화면 강조색은 채도를 지키며 밝힌다`() {
        // 이미 밝은 색은 그대로
        assertEquals(0xFFFFC400L, ColorMath.vividNight(0xFFC400))
        // 어두운 초록: 밝기를 1까지 올려도 모자라면 흰색을 조금만 섞는다 (회색이 되지 않는다)
        val night = ColorMath.vividNight(0x0B7A55)
        val hsv = ColorMath.toHsv((night and 0xFFFFFF).toInt())
        assertEquals(0.66f, ColorMath.luminance((night and 0xFFFFFF).toInt()), 0.01f)
        assertEquals(ColorMath.toHsv(0x0B7A55).hue, hsv.hue, 3f)
        org.junit.Assert.assertTrue("채도 ${hsv.saturation}", hsv.saturation >= 0.4f)
    }

    @Test
    fun `검정은 어두운 화면에서 회색으로 올라간다`() {
        val night = ColorMath.vividNight(0x000000)
        val hsv = ColorMath.toHsv((night and 0xFFFFFF).toInt())
        assertEquals(0.0f, hsv.saturation, 0.01f)
        assertEquals(0.66f, ColorMath.luminance((night and 0xFFFFFF).toInt()), 0.01f)
    }

    @Test
    fun `알파만 바꾼다`() {
        assertEquals(0x80FF6B4AL, ColorMath.withAlpha(0xFFFF6B4AL, 0.5f))
        assertEquals(0x00FF6B4AL, ColorMath.withAlpha(0xFFFF6B4AL, 0f))
    }
}
