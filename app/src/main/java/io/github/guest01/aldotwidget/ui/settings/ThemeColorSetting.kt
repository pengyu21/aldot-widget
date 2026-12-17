package io.github.guest01.aldotwidget.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.ui.theme.AldotTheme

/**
 * 테마 색 고르기 (설정 → 꾸미기). 앱과 홈 화면 위젯의 강조색(위젯의 고리 그래프·막대)이 함께 바뀐다.
 *
 * 이름 줄 아래에 프리셋 8색 동그라미를 늘어놓고, 맨 뒤가 '직접 입력'(#RRGGBB)이다.
 * 프리셋에 없는 색을 넣었으면 그 색도 동그라미로 하나 보여 준다. 고르면 바로 저장되고 위젯이 다시 그려진다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ThemeColorSetting(
    icon: Int = R.drawable.ic_palette,
    title: String = "테마 색",
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AldotTheme.colors
    var showHexDialog by rememberSaveable { mutableStateOf(false) }
    val current = ThemeColor.parse(value)
    // 프리셋에 없는 직접 고른 색이면 동그라미를 하나 더 보여 준다
    val custom = current.takeIf { ThemeColor.presetLabel(it) == null }
    // 동그라미는 지금 화면(밝게·어둡게)에서 실제로 쓰일 색으로 보여 준다
    val dark = colors.isDark
    fun swatch(hex: String) = Color(if (dark) ThemeColor.night(hex) else ThemeColor.day(hex))

    Column(modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(32.dp).clip(RoundedCornerShape(10.dp)).background(colors.segment),
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(icon), contentDescription = null, tint = colors.sub, modifier = Modifier.size(17.dp))
            }
            Text(
                title, fontSize = 15.sp, lineHeight = 20.sp, color = colors.text,
                modifier = Modifier.padding(start = 12.dp).weight(1f),
            )
            Text(
                ThemeColor.label(current),
                fontSize = 13.sp, lineHeight = 18.sp, color = colors.sub,
            )
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 44.dp, top = 6.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            ThemeColor.Preset.entries.forEach { preset ->
                ColorChip(
                    selected = current == preset.value,
                    label = preset.label,
                    onClick = { onSelect(preset.value) },
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(swatch(preset.value)))
                }
            }
            if (custom != null) {
                ColorChip(selected = true, label = "직접 고른 색 $custom", onClick = {}) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(swatch(custom)))
                }
            }
            // 직접 입력: HEX를 넣는 창을 연다
            Row(
                Modifier
                    .heightIn(min = 34.dp)
                    .clip(CircleShape)
                    .border(1.dp, colors.line, CircleShape)
                    .clickable(role = Role.Button) { showHexDialog = true }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("직접 입력", fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent)
            }
        }
    }

    if (showHexDialog) {
        HexColorDialog(
            title = "$title 직접 입력",
            initial = current,
            hint = "앱과 위젯에 쓸 색을 #RRGGBB 형식으로 적어 주세요. 예: #0B7A55",
            onDismiss = { showHexDialog = false },
            onConfirm = {
                onSelect(it)
                showHexDialog = false
            },
        )
    }
}
