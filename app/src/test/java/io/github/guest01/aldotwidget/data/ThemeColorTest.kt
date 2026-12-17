package io.github.guest01.aldotwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 테마 색 저장 값·프리셋·직접 고른 색의 두 모드 색 규칙 */
class ThemeColorTest {

    @Test
    fun `프리셋은 열여섯 가지이고 저장 값은 서로 다르다`() {
        val presets = ColorPresets.Preset.entries
        assertEquals(16, presets.size)
        assertEquals(presets.size, presets.map { it.value }.toSet().size)
        // 선명한 색 12 + 모노톤 4
        assertEquals(12, presets.count { it.group == ColorPresets.Group.VIVID })
        assertEquals(4, presets.count { it.group == ColorPresets.Group.MONO })
        // 기본(파랑)은 예전 1.1.3의 파랑 그대로다 — 아무것도 고르지 않은 사람의 앱·위젯 색이 바뀌지 않는다
        assertEquals(ColorPresets.Preset.BLUE.value, ThemeColor.DEFAULT)
        assertEquals(0xFF1B64DA, ThemeColor.day(null))
    }

    @Test
    fun `예전 여덟 색 중 남은 이름은 지금 색으로, 없어진 이름은 그때 색으로 읽는다`() {
        // 예전 enum 이름
        assertEquals("#1b64da", ThemeColor.parse("BLUE"))
        assertEquals("#12b76a", ThemeColor.parse("GREEN"))
        assertEquals("#8b5cf6", ThemeColor.parse("PURPLE"))
        assertEquals("#ff8a00", ThemeColor.parse("ORANGE"))
        // 지금 목록에 없는 이름은 그때 쓰던 색을 그대로 (직접 고른 색으로)
        assertEquals("#0b6b73", ThemeColor.parse("TEAL"))
        assertEquals("#a26200", ThemeColor.parse("GOLD"))
        // HEX는 대소문자·# 유무를 가리지 않는다
        assertEquals("#0b7a55", ThemeColor.parse("#0B7A55"))
        assertEquals("#0b7a55", ThemeColor.parse("0b7a55"))
        // 모르는 값·빈 값은 기본
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse("MAGENTA"))
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse(""))
        assertEquals(ThemeColor.DEFAULT, ThemeColor.parse(null))
    }

    @Test
    fun `이름은 프리셋이면 한글 이름, 아니면 HEX`() {
        assertEquals("파랑", ThemeColor.label(null))
        assertEquals("그린", ThemeColor.label("#12b76a"))
        assertEquals("#7a3ec8", ThemeColor.label("#7a3ec8"))
        assertEquals("네이비", ThemeColor.presetLabel("#24408e"))
        assertNull(ThemeColor.presetLabel("#7a3ec8"))
    }

    @Test
    fun `프리셋의 두 모드 색은 밝은 화면에 진하고 어두운 화면에 밝다`() {
        ColorPresets.Preset.entries.forEach { preset ->
            val day = ColorMath.luminance((ThemeColor.day(preset.value) and 0xFFFFFF).toInt())
            val night = ColorMath.luminance((ThemeColor.night(preset.value) and 0xFFFFFF).toInt())
            assertTrue("${preset.label} day $day", day <= ColorMath.DAY_MAX + 0.01f)
            assertTrue("${preset.label} night $night", night >= 0.6f)
            // 흰 글자가 올라가는 바탕으로 쓸 수 있게 충분히 진하다
            assertTrue("${preset.label} day 대비", (1.0f - day) >= 0.54f)
        }
    }

    @Test
    fun `고른 색의 색감(색상·채도)은 그대로 두고 밝기만 옮긴다`() {
        // 예전에는 검정·흰색과 섞어서 코랄이 흐린 살구색, 청록이 뿌연 회청록이 됐다
        val vivid = listOf("#ff6b4a", "#ff8a00", "#f5222d", "#ff3d8b", "#12b76a", "#0ea5e9", "#8b5cf6")
        vivid.forEach { hex ->
            val original = ColorMath.toHsv(WidgetColor.rgb(hex)!!)
            val day = ColorMath.toHsv((ThemeColor.day(hex) and 0xFFFFFF).toInt())
            val night = ColorMath.toHsv((ThemeColor.night(hex) and 0xFFFFFF).toInt())
            assertEquals("$hex 낮 색상", original.hue, day.hue, 1.5f)
            assertEquals("$hex 낮 채도", original.saturation, day.saturation, 0.02f)
            assertEquals("$hex 밤 색상", original.hue, night.hue, 1.5f)
            assertTrue("$hex 밤 채도 ${night.saturation}", night.saturation >= original.saturation * 0.5f)
        }
    }

    @Test
    fun `어두운 색은 밝은 화면에서 그대로, 밝은 색은 어두운 화면에서 그대로`() {
        // 밝은 화면 목표보다 어두운 초록은 깎지 않는다
        assertEquals(0xFF0B7A55L, ThemeColor.day("#0b7a55"))
        // 어두운 화면 목표보다 밝은 앰버는 올리지 않는다
        assertEquals(0xFFFFC400L, ThemeColor.night("#ffc400"))
    }

    @Test
    fun `직접 고른 아주 밝은 색은 밝은 화면에서 밝기만 낮춘다`() {
        // 옐로우(#ffd43b)를 테마 색으로: 흰 바탕에 노란 글씨는 안 보이므로 진하게 만든다
        val day = ThemeColor.day("#ffd43b")
        assertNotEquals(0xFFFFD43BL, day)
        assertTrue(ColorMath.luminance((day and 0xFFFFFF).toInt()) <= ColorMath.DAY_MAX + 0.01f)
        // 색기(노랑)는 남는다: 빨강·초록이 파랑보다 크다
        assertTrue(((day shr 16) and 0xFF) > (day and 0xFF))
        assertTrue(((day shr 8) and 0xFF) > (day and 0xFF))
        // 채도는 끝까지 지킨다 (예전처럼 회색으로 흐려지지 않는다)
        val original = ColorMath.toHsv(0xFFD43B).saturation
        assertEquals(original, ColorMath.toHsv((day and 0xFFFFFF).toInt()).saturation, 0.02f)
        // 어두운 화면에서는 노란색이 이미 밝아서 그대로 쓴다
        assertEquals(0xFFFFD43BL, ThemeColor.night("#ffd43b"))
    }

    @Test
    fun `직접 고른 어두운 색은 어두운 화면에서 밝게, 밝은 화면에서는 그대로`() {
        val day = ThemeColor.day("#0a0a3c")
        assertEquals(0xFF0A0A3CL, day)
        val night = ThemeColor.night("#0a0a3c")
        assertNotEquals(0xFF0A0A3CL, night)
        assertTrue(ColorMath.luminance((night and 0xFFFFFF).toInt()) >= 0.6f)
        // 아주 어두운 색도 흰색·검정 같은 극단에서 깨지지 않는다
        assertEquals(0xFF000000L, ThemeColor.day("#000000"))
        assertTrue(ColorMath.luminance((ThemeColor.night("#000000") and 0xFFFFFF).toInt()) >= 0.6f)
        assertEquals(0xFFFFFFFFL, ThemeColor.night("#ffffff"))
        assertTrue(ColorMath.luminance((ThemeColor.day("#ffffff") and 0xFFFFFF).toInt()) <= ColorMath.DAY_MAX + 0.01f)
    }

    @Test
    fun `파랑 기본값은 어두운 화면에서도 파랑으로 남는다`() {
        val night = ThemeColor.night(null)
        val hsv = ColorMath.toHsv((night and 0xFFFFFF).toInt())
        // 파랑 계열(색상 200~230도), 밝고 또렷하다
        assertTrue("색상 ${hsv.hue}", hsv.hue in 200f..235f)
        assertTrue("밝기 ${hsv.value}", hsv.value >= 0.9f)
    }
}
