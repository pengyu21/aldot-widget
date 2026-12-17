package io.github.guest01.aldotwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 테마 색 저장 값·프리셋·직접 고른 색의 두 모드 색 규칙 */
class ThemeColorTest {

    @Test
    fun `프리셋은 여덟 가지이고 저장 값은 서로 다르다`() {
        val presets = ThemeColor.Preset.entries
        assertEquals(8, presets.size)
        assertEquals(presets.size, presets.map { it.value }.toSet().size)
        // 기본(파랑)은 예전 1.1.2의 파랑 그대로다 — 아무것도 고르지 않은 사람의 앱·위젯이 바뀌지 않는다
        assertEquals(ThemeColor.Preset.BLUE.value, ThemeColor.DEFAULT)
        assertEquals(0xFF1B64DA, ThemeColor.day(null))
        assertEquals(0xFF7FB0FF, ThemeColor.night(null))
    }

    @Test
    fun `저장 값을 정규 값으로 옮긴다`() {
        // 예전 enum 이름
        assertEquals("#1b64da", ThemeColor.parse("BLUE"))
        assertEquals("#0b7a55", ThemeColor.parse("GREEN"))
        assertEquals("#5b47d6", ThemeColor.parse("PURPLE"))
        assertEquals("#c2410c", ThemeColor.parse("ORANGE"))
        // HEX는 대소문자·# 유무를 가리지 않는다
        assertEquals("#0b7a55", ThemeColor.parse("#0B7A55"))
        assertEquals("#0b7a55", ThemeColor.parse("0b7a55"))
        // 모르는 값·빈 값은 기본
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse("CORAL"))
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse(""))
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse(null))
    }

    @Test
    fun `이름은 프리셋이면 한글 이름, 아니면 HEX`() {
        assertEquals("파랑", ThemeColor.label(null))
        assertEquals("초록", ThemeColor.label("#0b7a55"))
        assertEquals("#7a3ec8", ThemeColor.label("#7a3ec8"))
        assertEquals("네이비", ThemeColor.presetLabel("#24408e"))
        assertNull(ThemeColor.presetLabel("#7a3ec8"))
    }

    @Test
    fun `프리셋의 두 모드 색은 밝은 화면에 진하고 어두운 화면에 밝다`() {
        ThemeColor.Preset.entries.forEach { preset ->
            val day = ColorMath.luminance((ThemeColor.day(preset.value) and 0xFFFFFF).toInt())
            val night = ColorMath.luminance((ThemeColor.night(preset.value) and 0xFFFFFF).toInt())
            assertTrue("${preset.label} day ${day}", day <= 0.45f)
            assertTrue("${preset.label} night ${night}", night >= 0.6f)
            // 흰 글자가 올라가는 바탕으로 쓸 수 있게 충분히 진하다
            assertTrue("${preset.label} day 대비", (1.0f - day) >= 0.55f)
        }
    }

    @Test
    fun `직접 고른 밝은 색은 밝은 화면에서 어둡게, 어두운 화면에서는 그대로`() {
        // 옐로우(#ffd43b)를 테마 색으로: 흰 바탕에 노란 글씨는 안 보이므로 진하게 깎는다
        val day = ThemeColor.day("#ffd43b")
        assertNotEquals(0xFFFFD43B, day)
        assertTrue(ColorMath.luminance((day and 0xFFFFFF).toInt()) <= 0.43f)
        // 색기(노랑)는 남는다: 빨강·초록이 파랑보다 크다
        assertTrue(((day shr 16) and 0xFF) > ((day shr 0) and 0xFF))
        assertTrue(((day shr 8) and 0xFF) > ((day shr 0) and 0xFF))
        // 어두운 화면에서는 노란색이 이미 밝아서 그대로 쓴다
        assertEquals(0xFFFFD43B, ThemeColor.night("#ffd43b"))
    }

    @Test
    fun `직접 고른 어두운 색은 어두운 화면에서 밝게, 밝은 화면에서는 그대로`() {
        val day = ThemeColor.day("#0a0a3c")
        assertEquals(0xFF0A0A3C, day)
        val night = ThemeColor.night("#0a0a3c")
        assertNotEquals(0xFF0A0A3C, night)
        assertTrue(ColorMath.luminance((night and 0xFFFFFF).toInt()) >= 0.65f)
        // 아주 어두운 색도 흰색·검정 같은 극단에서 깨지지 않는다
        assertEquals(0xFF000000L, ThemeColor.day("#000000") and 0xFF000000L)
        assertTrue(ColorMath.luminance((ThemeColor.night("#000000") and 0xFFFFFF).toInt()) >= 0.65f)
        assertEquals(0xFFFFFFFFL, ThemeColor.night("#ffffff"))
        assertTrue(ColorMath.luminance((ThemeColor.day("#ffffff") and 0xFFFFFF).toInt()) <= 0.43f)
    }
}
