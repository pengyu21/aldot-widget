package io.github.guest01.aldotwidget.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.guest01.aldotwidget.data.ColorPresets
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.ui.settings.argb
import io.github.guest01.aldotwidget.ui.settings.ColorChip

/**
 * 테마 색 동그라미들 (첫 실행 안내의 위젯 단계). 설정의 '테마 색' 줄은 이름·컬러 피커까지 있는
 * ThemeColorSetting을 쓴다.
 *
 * 동그라미는 지금 화면(밝게·어둡게)에서 실제로 막대·글자에 쓰일 색으로 보인다.
 * 선명한 색 프리셋 16색을 두 줄로 늘어놓고, 프리셋에 없는 직접 고른 색이면 그 색도 하나 더 보여 준다.
 * 고른 색에는 바깥 고리를 둘러서 색만으로 구분하지 않게 한다.
 */
@Composable
fun ThemeColorPicker(selected: String, onSelect: (String) -> Unit, modifier: Modifier = Modifier) {
    val current = ThemeColor.parse(selected)
    val custom = current.takeIf { ThemeColor.presetLabel(it) == null }
    // 고른 색 그대로 보여 준다 (쨍한 색이 파스텔처럼 보이지 않게)
    fun swatch(hex: String) = argb(WidgetColor.rgb(hex) ?: 0)
    Column(modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        ColorPresets.Preset.entries.chunked(8).forEach { presets ->
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                presets.forEach { preset ->
                    ColorChip(
                        selected = preset.value == current,
                        label = preset.label,
                        onClick = { onSelect(preset.value) },
                    ) {
                        Box(Modifier.size(28.dp).clip(CircleShape).background(swatch(preset.value)))
                    }
                }
            }
        }
        if (custom != null) {
            Row {
                ColorChip(selected = true, label = "직접 고른 색 $custom", onClick = {}) {
                    Box(Modifier.size(28.dp).clip(CircleShape).background(swatch(custom)))
                }
            }
        }
    }
}
