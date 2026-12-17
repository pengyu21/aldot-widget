package io.github.guest01.aldotwidget.data

/**
 * 컬러 피커가 들고 있는 색. 화면(Compose)과 떼어 두어 단위 테스트할 수 있다.
 *
 * 손가락으로 고른 색은 HSV(색상 0~360, 채도·밝기 0~1)로 들고 있다가 저장 값 "#rrggbb"로 바꾼다.
 * 색상 막대를 움직여도 채도·밝기가 그대로 남고, 팔레트 상자를 움직여도 색상이 그대로 남는다.
 */
data class PickerColor(val hue: Float, val saturation: Float, val value: Float) {

    /** 지금 고른 색 (0xRRGGBB) */
    val rgb: Int get() = ColorMath.fromHsv(hue, saturation, value)

    /** 저장 값 꼴 ("#ff6b4a") */
    val hex: String get() = "#" + ColorMath.hex(rgb)

    /** 팔레트 상자에서 고른 자리: 가로 = 채도, 세로 = 밝기 */
    fun atPlain(saturation: Float, value: Float): PickerColor =
        copy(saturation = saturation.coerceIn(0f, 1f), value = value.coerceIn(0f, 1f))

    /** 색상 막대에서 고른 자리 */
    fun atHue(hue: Float): PickerColor = copy(hue = ((hue % 360f) + 360f) % 360f)

    /** 이 색상에서 가장 쨍한 색 (팔레트 상자의 오른쪽 위) */
    val pureHue: Int get() = ColorMath.fromHsv(hue, 1f, 1f)

    companion object {
        /** 저장 값("#rrggbb")에서 피커를 연다. 비었거나 잘못된 값이면 기본 파랑 */
        fun of(value: String?): PickerColor {
            val rgb = WidgetColor.rgb(value) ?: WidgetColor.rgb(ThemeColor.DEFAULT)!!
            val hsv = ColorMath.toHsv(rgb)
            return PickerColor(hsv.hue, hsv.saturation, hsv.value)
        }

        /** 0xRRGGBB에서 */
        fun ofRgb(rgb: Int): PickerColor {
            val hsv = ColorMath.toHsv(rgb)
            return PickerColor(hsv.hue, hsv.saturation, hsv.value)
        }
    }
}
