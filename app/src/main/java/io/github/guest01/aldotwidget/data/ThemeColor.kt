package io.github.guest01.aldotwidget.data

/**
 * 테마 색. 앱과 홈 화면 위젯이 함께 쓰는 강조색이다 (앱의 버튼·막대·글자, 위젯의 고리 그래프·막대).
 *
 * "auto"가 없고 늘 색 하나를 고른다 (기본: 파랑). 저장 값은 위젯 배경색·글씨색과 같은 "#rrggbb" 꼴이다.
 * 예전 버전은 enum 이름("BLUE" 등)을 저장했으므로, 그 이름도 지금 색으로 옮겨 읽는다.
 *
 * 고른 색은 **채도·색상을 지킨 채 밝기만** 화면에 맞게 옮긴다 ([ColorMath.vividDay]·[ColorMath.vividNight]).
 * 흰 배경에 노란 고리가 사라지는 정도만 최소한으로 막고, 쨍한 색은 쨍한 그대로 위젯 고리·강조색에 나온다.
 */
object ThemeColor {

    /** 기본(파랑). 아무것도 고르지 않은 사람의 앱·위젯은 예전과 똑같다 */
    const val DEFAULT = "#1b64da"

    /** 1.1.2까지 enum 이름으로 저장한 색. 지금 목록에 없는 이름은 그때 색을 그대로 쓴다 */
    private val LEGACY_NAMES = mapOf(
        "TEAL" to "#0b6b73",
        "GOLD" to "#a26200",
    )

    /**
     * 저장 값 → 정규 값.
     * 예전 버전이 저장한 enum 이름("BLUE")이면 그 색으로, "#1B64DA"·"1b64da" 같은 HEX면 그 색으로 옮긴다.
     * 비었거나 알아볼 수 없으면 기본(파랑).
     */
    fun parse(value: String?): String {
        val raw = value?.trim().orEmpty()
        if (raw.isEmpty()) return DEFAULT
        val name = raw.uppercase()
        ColorPresets.Preset.entries.firstOrNull { it.name == name }?.let { return it.value }
        LEGACY_NAMES[name]?.let { return it }
        return WidgetColor.normalize(raw) ?: DEFAULT
    }

    fun normalize(value: String?): String? = WidgetColor.normalize(value)

    /** 프리셋 중 하나면 그 이름("네이비"), 아니면 null */
    fun presetLabel(value: String?): String? = ColorPresets.Preset.of(parse(value))?.label

    /** 화면에 보여 줄 이름. 프리셋이면 그 이름, 아니면 "#rrggbb" */
    fun label(value: String?): String = presetLabel(value) ?: parse(value)

    /** 밝은 화면 강조색 (0xFFRRGGBB). 고른 색의 채도를 지키고 밝기만 낮춘다 */
    fun day(value: String?): Long = ColorMath.vividDay(rgbOf(value))

    /** 어두운 화면 강조색 (0xFFRRGGBB). 고른 색의 채도를 지키고 밝기만 올린다 */
    fun night(value: String?): Long = ColorMath.vividNight(rgbOf(value))

    /**
     * 고리 그래프·색 동그라미에 쓰는 색 (0xFFRRGGBB).
     * 글씨보다 밝기를 덜 누르므로 고른 색이 쨍하게 살아난다 (흰 바탕에 사라지는 노랑류만 살짝 누른다).
     */
    fun graph(value: String?): Long = ColorMath.vividGraph(rgbOf(value))

    /** 0xRRGGBB */
    fun rgb(value: String?): Int = rgbOf(value)

    /** 화면에 보여 줄 HEX ("#ff6b4a") */
    fun hex(rgb: Int): String = "#" + ColorMath.hex(rgb)

    private fun rgbOf(value: String?): Int = WidgetColor.rgb(parse(value)) ?: WidgetColor.rgb(DEFAULT)!!
}
