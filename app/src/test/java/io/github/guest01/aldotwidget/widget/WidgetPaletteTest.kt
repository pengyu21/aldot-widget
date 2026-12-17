package io.github.guest01.aldotwidget.widget

import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.data.WidgetOpacity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/** 설정에서 고른 배경색·글씨색·불투명도가 위젯 색으로 바뀌는 규칙 */
class WidgetPaletteTest {

    private fun of(bg: String = WidgetColor.AUTO, text: String = WidgetColor.AUTO, opacity: WidgetOpacity = WidgetOpacity.OPAQUE) =
        WidgetPalette.of(bg, text, opacity)

    @Test
    fun `둘 다 자동이면 예전과 같은 색`() {
        val colors = of()
        assertEquals(WidgetPalette.CARD_DAY, colors.bgDay)
        assertEquals(WidgetPalette.CARD_NIGHT, colors.bgNight)
        assertEquals(WidgetPalette.TEXT_DAY, colors.textDay)
        assertEquals(WidgetPalette.TEXT_NIGHT, colors.textNight)
        assertEquals(WidgetPalette.SUB_DAY, colors.subDay)
        assertEquals(WidgetPalette.TRACK_DAY, colors.trackDay)
        assertEquals(WidgetPalette.ERROR_DAY, colors.errorDay)
    }

    @Test
    fun `불투명도는 배경 알파로 곱해진다`() {
        assertEquals(0xFF000000L, of(opacity = WidgetOpacity.OPAQUE).bgDay and 0xFF000000L)
        assertEquals(0xBF000000L, of(opacity = WidgetOpacity.SEVENTY_FIVE).bgDay and 0xFF000000L)
        assertEquals(0x80000000L, of(opacity = WidgetOpacity.FIFTY).bgDay and 0xFF000000L)
        assertEquals(0x40000000L, of(opacity = WidgetOpacity.TWENTY_FIVE).bgDay and 0xFF000000L)
        // 직접 고른 색도 같은 규칙
        val custom = of(bg = "#000000", opacity = WidgetOpacity.FIFTY)
        assertEquals(0x80000000L, custom.bgDay)
        assertEquals(0x80000000L, custom.bgNight)
    }

    @Test
    fun `배경색을 고르면 밝게 어둡게 모두 그 색`() {
        val colors = of(bg = "#12224A")
        assertEquals(0xFF12224AL, colors.bgDay)
        assertEquals(0xFF12224AL, colors.bgNight)
        // 글씨색은 자동이지만 어두운 배경이라 밝은 글씨를 골랐다 (아래 시험)
        assertEquals(WidgetPalette.TEXT_NIGHT, colors.textDay)
        assertEquals(WidgetPalette.TEXT_NIGHT, colors.textNight)
    }

    @Test
    fun `어두운 배경에 자동 글씨색이면 밝은 글씨를 고른다`() {
        // 검은 배경 + 밝은 화면(day) 글씨는 아무것도 안 보인다 → 밝은 쪽으로
        val black = of(bg = "#000000")
        assertEquals(WidgetPalette.TEXT_NIGHT, black.textDay)
        assertEquals(WidgetPalette.TEXT_NIGHT, black.textNight)
        assertEquals(WidgetPalette.SUB_NIGHT, black.subDay)
        val navy = of(bg = "#12224a")
        assertEquals(WidgetPalette.TEXT_NIGHT, navy.textDay)
        // 밝은 배경(화이트·옐로우)에는 어두운 글씨
        val white = of(bg = "#ffffff")
        assertEquals(WidgetPalette.TEXT_DAY, white.textDay)
        val yellow = of(bg = "#ffd43b")
        assertEquals(WidgetPalette.TEXT_DAY, yellow.textDay)
    }

    @Test
    fun `글씨색을 고르면 보조 글씨와 바탕선은 그 색의 옅은 값`() {
        val colors = of(text = "#FFD43B")
        assertEquals(0xFFFFD43BL, colors.textDay)
        assertEquals(0xFFFFD43BL, colors.textNight)
        // 0.72 → 알파 184(B8)
        assertEquals(0xB8FFD43BL, colors.subDay)
        // 0.18 → 알파 46(2E)
        assertEquals(0x2EFFD43BL, colors.trackDay)
        // 새로고침 아이콘은 보조 글씨색
        assertEquals(colors.subDay, colors.iconDay)
        assertNotEquals(colors.textDay, colors.subDay)
    }

    @Test
    fun `글씨색을 고르면 배경이 자동이어도 두 모드 모두 그 색`() {
        val colors = of(text = "#1b64da")
        assertEquals(0xFF1B64DAL, colors.textDay)
        assertEquals(0xFF1B64DAL, colors.textNight)
        // 배경은 폰 설정을 따른다
        assertEquals(WidgetPalette.CARD_DAY, colors.bgDay)
        assertEquals(WidgetPalette.CARD_NIGHT, colors.bgNight)
        // 오류 글씨는 빨강 그대로
        assertEquals(WidgetPalette.ERROR_DAY, colors.errorDay)
    }
}
