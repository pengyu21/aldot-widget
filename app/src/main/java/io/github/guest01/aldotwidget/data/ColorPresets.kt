package io.github.guest01.aldotwidget.data

/**
 * 설정 화면에 늘어놓는 색 목록 (테마 색·위젯 배경색·위젯 글씨색이 함께 쓴다).
 *
 * 예전 여덟 색은 탁한 색(짙은 청록·갈색 골드 등)이라 "파스텔톤뿐이라 고르기 애매하다"는 말을 들었다.
 * 그래서 원색에 가까운 선명한 열두 색(무지개 순서)과 모노톤 네 색으로 넓혔다.
 * 강조색으로 쓸 때의 밝은/어두운 화면 색은 [ColorMath]가 고른 색의 채도를 지킨 채 계산한다.
 */
object ColorPresets {

    /** 설정 화면에서 묶어 보여 줄 때 쓰는 이름 */
    enum class Group(val label: String) {
        VIVID("선명한 색"),
        MONO("모노톤"),
    }

    enum class Preset(val value: String, val label: String, val group: Group) {
        // 무지개 순서의 선명한 색
        RED("#f5222d", "레드", Group.VIVID),
        CORAL("#ff6b4a", "코랄", Group.VIVID),
        ORANGE("#ff8a00", "오렌지", Group.VIVID),
        AMBER("#ffc400", "앰버", Group.VIVID),
        LIME("#84cc16", "라임", Group.VIVID),
        GREEN("#12b76a", "그린", Group.VIVID),
        MINT("#14b8a6", "민트", Group.VIVID),
        SKY("#0ea5e9", "스카이", Group.VIVID),
        BLUE("#1b64da", "파랑", Group.VIVID),
        PURPLE("#8b5cf6", "퍼플", Group.VIVID),
        PINK("#ff3d8b", "핑크", Group.VIVID),
        NAVY("#24408e", "네이비", Group.VIVID),
        // 모노톤
        WHITE("#ffffff", "화이트", Group.MONO),
        GRAY("#8b95a1", "그레이", Group.MONO),
        CHARCOAL("#1f242c", "차콜", Group.MONO),
        BLACK("#000000", "블랙", Group.MONO);

        /** 0xRRGGBB */
        val rgb: Int get() = WidgetColor.rgb(value) ?: 0

        /** 그 색 그대로 (0xFFRRGGBB) — 위젯 배경·글씨처럼 밝기를 건드리지 않는 곳에 쓴다 */
        val argb: Long get() = 0xFF000000L or rgb.toLong()

        /** 밝은 화면 강조색 (채도를 지키고 밝기만 낮춘 색) */
        val day: Long get() = ColorMath.vividDay(rgb)

        /** 어두운 화면 강조색 (채도를 지키고 밝기만 올린 색) */
        val night: Long get() = ColorMath.vividNight(rgb)

        /** 고리 그래프·색 동그라미에 쓰는 색 (글자보다 쨍하게) */
        val graph: Long get() = ColorMath.vividGraph(rgb)

        companion object {
            /** 저장 값("#rrggbb")으로 프리셋을 찾는다. 없으면 null */
            fun of(value: String?): Preset? = entries.firstOrNull { it.value == WidgetColor.normalize(value) }

            /** 저장 값이 없을 때(기본 파랑)를 포함해 늘 하나를 고른다 */
            fun ofOrDefault(value: String?): Preset = of(value) ?: BLUE
        }
    }
}
