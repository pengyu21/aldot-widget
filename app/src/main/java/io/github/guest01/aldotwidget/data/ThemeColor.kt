package io.github.guest01.aldotwidget.data

/**
 * 테마 색. 앱과 홈 화면 위젯이 함께 쓰는 강조색이다 (앱의 버튼·막대·글자, 위젯의 고리 그래프·막대).
 *
 * "auto"가 없고 늘 색 하나를 고른다 (기본: 파랑). 저장 값은 위젯 배경색·글씨색과 같은 "#rrggbb" 꼴이다.
 * 예전 버전은 enum 이름("BLUE" 등)을 저장했으므로, 그 이름도 지금 색으로 옮겨 읽는다.
 *
 * day: 밝은 화면의 강조색이자 버튼 바탕(흰 글자가 읽히는 진한 색).
 * night: 어두운 화면에서 글자·막대에 쓰는 같은 계열의 밝은 색.
 * 프리셋은 대비를 시안에서 확인한 값이고, 직접 고른 색은 밝기를 맞춰(day는 어둡게, night는 밝게) 만든다.
 */
object ThemeColor {

    /** 기본(파랑). 아무것도 고르지 않은 사람의 앱·위젯은 예전과 똑같다 */
    const val DEFAULT = "#1b64da"

    /** 밝은 화면 강조색의 목표 밝기. 이보다 밝은 색은 어둡게 깎아 흰 배경·흰 글자와 대비를 맞춘다 */
    private const val DAY_LUMINANCE = 0.42f

    /** 어두운 화면 강조색의 목표 밝기. 이보다 어두운 색은 밝게 올린다 */
    private const val NIGHT_LUMINANCE = 0.66f

    /** 설정 화면의 색 동그라미와 저장 값이 같은 목록을 쓴다 */
    enum class Preset(val value: String, val label: String, val day: Long, val night: Long) {
        BLUE("#1b64da", "파랑", 0xFF1B64DA, 0xFF7FB0FF),
        GREEN("#0b7a55", "초록", 0xFF0B7A55, 0xFF5FD3A6),
        TEAL("#0b6b73", "청록", 0xFF0B6B73, 0xFF63D3D8),
        PURPLE("#5b47d6", "보라", 0xFF5B47D6, 0xFFA99BFF),
        PINK("#c2255c", "핑크", 0xFFC2255C, 0xFFFF9EC4),
        ORANGE("#c2410c", "주황", 0xFFC2410C, 0xFFFF9F70),
        NAVY("#24408e", "네이비", 0xFF24408E, 0xFF8FB0FF),
        GOLD("#a26200", "골드", 0xFFA26200, 0xFFFFC46B);

        companion object {
            /** 저장 값으로 이 프리셋을 찾는다. 없으면 null */
            fun of(value: String?): Preset? = entries.firstOrNull { it.value == normalize(value) }
        }
    }

    /**
     * 저장 값 → 정규 값.
     * 예전 버전이 저장한 enum 이름("BLUE")이면 그 색으로, "#1B64DA"·"1b64da" 같은 HEX면 그 색으로 옮긴다.
     * 비었거나 알아볼 수 없으면 기본(파랑).
     */
    fun parse(value: String?): String {
        val raw = value?.trim().orEmpty()
        Preset.entries.firstOrNull { it.name == raw.uppercase() }?.let { return it.value }
        return WidgetColor.normalize(raw) ?: DEFAULT
    }

    fun normalize(value: String?): String? = WidgetColor.normalize(value)

    /** 프리셋 중 하나면 그 이름("네이비"), 아니면 null */
    fun presetLabel(value: String?): String? = Preset.of(parse(value))?.label

    /** 화면에 보여 줄 이름. 프리셋이면 그 이름, 아니면 "#rrggbb" */
    fun label(value: String?): String = presetLabel(value) ?: parse(value)

    /** 밝은 화면 강조색 (0xFFRRGGBB) */
    fun day(value: String?): Long = Preset.of(parse(value))?.day ?: Custom(parse(value)).day

    /** 어두운 화면 강조색 (0xFFRRGGBB) */
    fun night(value: String?): Long = Preset.of(parse(value))?.night ?: Custom(parse(value)).night

    /** 프리셋에 없는 직접 고른 색의 두 모드 색 */
    private class Custom(hex: String) {
        private val rgb = WidgetColor.rgb(hex) ?: WidgetColor.rgb(DEFAULT)!!
        val day: Long = ColorMath.darkenTo(rgb, DAY_LUMINANCE)
        val night: Long = ColorMath.lightenTo(rgb, NIGHT_LUMINANCE)
    }
}
