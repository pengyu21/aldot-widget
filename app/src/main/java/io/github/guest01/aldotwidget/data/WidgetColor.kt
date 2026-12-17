package io.github.guest01.aldotwidget.data

/**
 * 위젯 배경색·글씨색 설정 값.
 *
 * "auto"(기본)면 폰의 밝게/어둡게 설정을 따라서 예전과 똑같이 그린다.
 * 직접 고른 색은 "#rrggbb" 소문자로 저장하고, 그 색을 그대로 쓴다.
 */
object WidgetColor {

    const val AUTO = "auto"

    /** 설정 화면의 동그라미와 저장 값이 같은 목록을 쓴다. 배경색·글씨색 모두 이 목록을 보여 준다 */
    enum class Preset(val value: String, val label: String) {
        WHITE("#ffffff", "화이트"),
        DARK("#1f242c", "다크"),
        BLACK("#000000", "블랙"),
        NAVY("#12224a", "네이비"),
        BLUE("#1b64da", "블루"),
        MINT("#2bbf9a", "민트"),
        YELLOW("#ffd43b", "옐로우"),
        CORAL("#ff7a66", "코랄"),
    }

    /** 저장 값 → 정규 값. 비었거나, 모르는 이름이거나, 형식이 틀리면 auto */
    fun parse(value: String?): String = normalize(value) ?: AUTO

    fun isAuto(value: String?): Boolean = parse(value) == AUTO

    /**
     * "#1B64DA", "1b64da", "#1B6" 같은 입력을 "#1b64da"로 바꾼다 (세 자리는 두 번씩 늘려 쓴다).
     * HEX가 아니면 null.
     */
    fun normalize(value: String?): String? {
        val raw = value?.trim()?.removePrefix("#")?.trim() ?: return null
        if (raw.length != 6 && raw.length != 3) return null
        if (!raw.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }) return null
        val full = if (raw.length == 3) raw.map { "$it$it" }.joinToString("") else raw
        return "#" + full.lowercase()
    }

    /** "#rrggbb" → 0xRRGGBB (알파 없음). auto나 잘못된 값이면 null */
    fun rgb(value: String?): Int? = normalize(value)?.drop(1)?.toIntOrNull(16)

    /** 화면에 보여 줄 이름. auto면 "자동", 색이면 "#rrggbb" */
    fun label(value: String?): String = parse(value).let { if (it == AUTO) "자동" else it }

    /** 프리셋 중 하나면 그 이름("네이비"), 아니면 null */
    fun presetLabel(value: String?): String? = Preset.entries.firstOrNull { it.value == parse(value) }?.label
}
