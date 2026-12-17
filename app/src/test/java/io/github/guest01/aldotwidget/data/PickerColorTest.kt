package io.github.guest01.aldotwidget.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** 컬러 피커가 들고 있는 색 (HSV ↔ 저장 값) */
class PickerColorTest {

    @Test
    fun `저장 값에서 열면 그 색으로 시작한다`() {
        val picked = PickerColor.of("#ff6b4a")
        assertEquals("#ff6b4a", picked.hex)
        assertEquals(0xFF6B4A, picked.rgb)
        // 손대지 않으면 저장 값이 그대로 돌아온다
        assertEquals("#ff6b4a", picked.hex)
    }

    @Test
    fun `비었거나 잘못된 값이면 기본 파랑`() {
        assertEquals(ThemeColor.DEFAULT, PickerColor.of(null).hex)
        assertEquals(ThemeColor.DEFAULT, PickerColor.of("auto").hex)
        assertEquals(ThemeColor.DEFAULT, PickerColor.of("#12").hex)
    }

    @Test
    fun `팔레트에서 고르면 채도와 밝기만 바뀐다`() {
        val picked = PickerColor.of("#ff6b4a").atPlain(saturation = 0.5f, value = 0.5f)
        val hsv = ColorMath.toHsv(picked.rgb)
        assertEquals(ColorMath.toHsv(0xFF6B4A).hue, hsv.hue, 2f)
        assertEquals(0.5f, hsv.saturation, 0.02f)
        assertEquals(0.5f, hsv.value, 0.02f)
    }

    @Test
    fun `색상 막대는 채도와 밝기를 그대로 둔다`() {
        val picked = PickerColor.of("#ff6b4a").atHue(200f)
        val hsv = ColorMath.toHsv(picked.rgb)
        assertEquals(200f, hsv.hue, 1f)
        assertEquals(ColorMath.toHsv(0xFF6B4A).saturation, hsv.saturation, 0.02f)
        assertEquals(ColorMath.toHsv(0xFF6B4A).value, hsv.value, 0.02f)
    }

    @Test
    fun `색상은 0에서 360 사이로 돈다`() {
        assertEquals(10f, PickerColor.of("#ff0000").atHue(-350f).hue, 0.01f)
        assertEquals(0f, PickerColor.of("#ff0000").atHue(360f).hue, 0.01f)
    }

    @Test
    fun `그 색상에서 가장 쨍한 색은 팔레트 오른쪽 위`() {
        val coral = PickerColor.of("#ff6b4a")
        val pure = ColorMath.toHsv(coral.pureHue)
        assertEquals(1f, pure.saturation, 0.01f)
        assertEquals(1f, pure.value, 0.01f)
        assertEquals(ColorMath.toHsv(0xFF6B4A).hue, pure.hue, 1f)
        val purple = ColorMath.toHsv(PickerColor.of("#8b5cf6").pureHue)
        assertEquals(1f, purple.saturation, 0.01f)
        assertTrue(purple.hue in 250f..270f)
    }
}
