package io.github.guest01.aldotwidget.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.ColorPresets
import io.github.guest01.aldotwidget.ui.theme.AldotTheme

/**
 * 색 동그라미 목록 (설정 → 꾸미기의 테마 색·위젯 배경색·위젯 글씨색).
 *
 * 선명한 색 열두 개를 두 줄로 늘어놓고, 맨 아랫줄에 '자동'(위젯 색만)·직접 고른 색·'더 많은 색'을 둔다.
 * 동그라미 크기는 칸 폭에서 계산해서, 좁은 폰에서도 여덟 개가 잘리지 않고 한 줄에 들어간다.
 * 손가락으로 색만 보고 바로 고를 수 있게 이름 없이 색으로만 보여 주고, 이름은 접근성 설명에 담는다.
 * '더 많은 색'을 누르면 채도×밝기 팔레트가 있는 컬러 피커가 열린다.
 */
@Composable
internal fun ColorPresetGrid(
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** 화면(밝게·어둡게)에서 실제로 쓰일 색으로 보여 준다 */
    swatch: @Composable (String) -> Color,
    /** 프리셋에 없는 직접 고른 색이면 그 색도 하나 더 보여 준다 */
    custom: String? = null,
    /** 맨 앞에 '자동'(위젯 배경·글씨색)을 둔다 */
    autoSelected: Boolean = false,
    onAuto: (() -> Unit)? = null,
    onMore: () -> Unit,
) {
    val gap = 2.dp
    val rows = ColorPresets.Preset.entries.chunked(8)
    BoxWithConstraints(modifier.fillMaxWidth().selectableGroup()) {
        // 여덟 개가 한 줄에 들어가는 크기. 칸이 좁으면 동그라미도 함께 작아진다
        val chip = minOf(40.dp, (maxWidth - gap * 7) / 8)
        Column(verticalArrangement = Arrangement.spacedBy(gap)) {
            rows.forEach { presets ->
                Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                    presets.forEach { preset ->
                        ColorChip(
                            selected = preset.value == selected,
                            label = preset.label,
                            onClick = { onSelect(preset.value) },
                            size = chip,
                        ) { Box(Modifier.size(chip - 8.dp).clip(CircleShape).background(swatch(preset.value))) }
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(gap), verticalAlignment = Alignment.CenterVertically) {
                if (onAuto != null) {
                    ColorChip(selected = autoSelected, label = "자동", onClick = onAuto, size = chip) {
                        Box(
                            Modifier
                                .size(chip - 8.dp)
                                .clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color.White, Color(0xFF1F242C)))),
                        )
                    }
                }
                if (custom != null) {
                    ColorChip(selected = true, label = "직접 고른 색 $custom", onClick = {}, size = chip) {
                        Box(Modifier.size(chip - 8.dp).clip(CircleShape).background(swatch(custom)))
                    }
                }
                MoreColorsChip(onClick = onMore)
            }
        }
    }
}

/** 색 동그라미 하나. 고른 것은 바깥에 테마 색 고리를 둘러서 색만으로 구분하지 않는다 */
@Composable
internal fun ColorChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    size: Dp = 36.dp,
    circle: Dp = size - 8.dp,
    color: @Composable () -> Unit,
) {
    val colors = AldotTheme.colors
    Box(
        Modifier
            .size(size)
            .clip(CircleShape)
            .selectable(selected = selected, onClick = onClick, role = Role.RadioButton)
            .semantics {
                contentDescription = label
                stateDescription = if (selected) "고름" else "고르지 않음"
            },
        contentAlignment = Alignment.Center,
    ) {
        // 색 동그라미. 흰색·검은색도 바탕과 구분되도록 얇은 테두리를 둔다
        Box(
            Modifier.size(circle).clip(CircleShape).border(1.dp, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(circle - 2.dp).clip(CircleShape)) { color() }
        }
        // 고른 표시는 색 위가 아니라 바깥 고리로
        if (selected) Box(Modifier.size(size - 2.dp).border(2.dp, colors.accent, CircleShape))
    }
}

/** '더 많은 색' — 채도×밝기 팔레트가 있는 컬러 피커를 연다 (예전의 '직접 입력' 자리) */
@Composable
internal fun MoreColorsChip(onClick: () -> Unit, label: String = "더 많은 색") {
    val colors = AldotTheme.colors
    Row(
        Modifier
            .heightIn(min = 36.dp)
            .clip(RoundedCornerShape(18.dp))
            .border(1.dp, colors.line, RoundedCornerShape(18.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(start = 12.dp, end = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_palette), contentDescription = null, tint = colors.accent, modifier = Modifier.size(16.dp))
        Text(
            label, fontSize = 13.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold, color = colors.accent,
            modifier = Modifier.padding(start = 6.dp),
        )
    }
}
