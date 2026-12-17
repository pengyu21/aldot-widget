package io.github.guest01.aldotwidget.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.guest01.aldotwidget.data.ThemeColor

/**
 * 테마 색 동그라미들 (첫 실행 안내의 위젯 단계). 설정의 '테마 색' 줄은 이름·직접 입력까지 있는
 * ThemeColorSetting을 쓴다.
 *
 * 동그라미는 지금 화면(밝게·어둡게)에서 실제로 막대·글자에 쓰일 색으로 보인다.
 * 프리셋 8색을 늘어놓고, 프리셋에 없는 직접 고른 색이면 그 색도 하나 더 보여 준다.
 * 고른 색에는 바깥 고리를 둘러서 색만으로 구분하지 않게 한다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ThemeColorPicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val dark = AldotTheme.colors.isDark
    val current = ThemeColor.parse(selected)
    val custom = current.takeIf { ThemeColor.presetLabel(it) == null }
    FlowRow(
        modifier.selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        ThemeColor.Preset.entries.forEach { color ->
            Circle(
                label = color.label,
                fill = Color(if (dark) color.night else color.day),
                on = color.value == current,
                onClick = { onSelect(color.value) },
            )
        }
        if (custom != null) {
            Circle(
                label = "직접 고른 색 $custom",
                fill = Color(if (dark) ThemeColor.night(custom) else ThemeColor.day(custom)),
                on = true,
                onClick = {},
            )
        }
    }
}

/** 색 동그라미 하나. 누르는 자리는 40dp, 보이는 원은 28dp */
@Composable
private fun Circle(label: String, fill: Color, on: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .size(40.dp)
            .clip(CircleShape)
            .selectable(selected = on, onClick = onClick, role = Role.RadioButton)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(30.dp)
                .then(if (on) Modifier.border(2.dp, fill, CircleShape) else Modifier)
                .padding(4.dp)
                .clip(CircleShape)
                .background(fill),
        )
    }
}
