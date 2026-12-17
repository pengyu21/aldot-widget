package io.github.guest01.aldotwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** 위젯 배경색·글씨색 저장 값 (#RRGGBB) 다루기 */
class WidgetColorTest {

    @Test
    fun `기본값은 auto`() {
        assertEquals(WidgetColor.AUTO, WidgetColor.parse(null))
        assertEquals(WidgetColor.AUTO, WidgetColor.parse(""))
        assertEquals(WidgetColor.AUTO, WidgetColor.parse("auto"))
        assertTrue(WidgetColor.isAuto(null))
        assertFalse(WidgetColor.isAuto("#1b64da"))
        assertEquals("자동", WidgetColor.label(null))
    }

    @Test
    fun `HEX는 소문자 여섯 자리로 맞춘다`() {
        assertEquals("#1b64da", WidgetColor.normalize("#1B64DA"))
        assertEquals("#1b64da", WidgetColor.normalize(" 1b64da "))
        assertEquals("#1b64da", WidgetColor.normalize("#1B64DA"))
        // 세 자리는 두 번씩 늘려 쓴다
        assertEquals("#11bb66", WidgetColor.normalize("#1b6"))
        assertEquals("#1b64da", WidgetColor.parse("#1B64DA"))
    }

    @Test
    fun `형식이 아니면 auto로 돌아간다`() {
        assertNull(WidgetColor.normalize("#12"))
        assertNull(WidgetColor.normalize("#12345g"))
        assertNull(WidgetColor.normalize("네이비"))
        assertNull(WidgetColor.normalize("#1234567"))
        assertEquals(WidgetColor.AUTO, WidgetColor.parse("네이비"))
        assertEquals(WidgetColor.AUTO, WidgetColor.parse("#12345g"))
    }

    @Test
    fun `HEX를 색 숫자로 바꾼다`() {
        assertEquals(0x1B64DA, WidgetColor.rgb("#1B64DA"))
        assertEquals(0x000000, WidgetColor.rgb("#000000"))
        assertEquals(0xFFFFFF, WidgetColor.rgb("#fff"))
        assertNull(WidgetColor.rgb(null))
        assertNull(WidgetColor.rgb("auto"))
    }

    @Test
    fun `프리셋 이름을 찾는다`() {
        assertEquals("네이비", WidgetColor.presetLabel("#24408E"))
        assertEquals("화이트", WidgetColor.presetLabel("#FFFFFF"))
        assertEquals("차콜", WidgetColor.presetLabel("#1f242c"))
        assertEquals("핑크", WidgetColor.presetLabel("#FF3D8B"))
        // 예전 프리셋 중 지금 목록에 없는 색은 '직접 고른 색'
        assertNull(WidgetColor.presetLabel("#12224A"))
        assertNull(WidgetColor.presetLabel("#123456"))
        assertNull(WidgetColor.presetLabel(null))
        // 프리셋 값 자체가 모두 정규 형식이다
        WidgetColor.presets.forEach { assertEquals(it.value, WidgetColor.parse(it.value)) }
    }

    @Test
    fun `테마 색과 같은 열여섯 색을 쓴다`() {
        assertEquals(ColorPresets.Preset.entries, WidgetColor.presets)
    }
}
