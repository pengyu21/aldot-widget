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
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.ui.theme.AldotTheme

/**
 * 위젯 배경색·글씨색 고르기 (설정 → 꾸미기).
 *
 * 이름 줄 아래에 색 동그라미를 늘어놓고, 맨 앞이 '자동'(폰의 밝게/어둡게를 따름), 그다음 프리셋,
 * 맨 뒤가 '직접 입력'(#RRGGBB)이다. 프리셋에 없는 색을 넣었으면 그 색도 동그라미로 하나 보여 준다.
 * 고르면 바로 저장되고 홈 화면 위젯이 다시 그려진다.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun WidgetColorSetting(
    icon: Int,
    title: String,
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AldotTheme.colors
    var showHexDialog by rememberSaveable { mutableStateOf(false) }
    val current = WidgetColor.parse(value)
    // 프리셋에 없는 직접 고른 색이면 동그라미를 하나 더 보여 준다
    val custom = current.takeIf { !WidgetColor.isAuto(it) && WidgetColor.presetLabel(it) == null }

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
                WidgetColor.presetLabel(current) ?: WidgetColor.label(current),
                fontSize = 13.sp, lineHeight = 18.sp, color = colors.sub,
            )
        }
        FlowRow(
            Modifier.fillMaxWidth().padding(start = 44.dp, top = 6.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            ColorChip(selected = WidgetColor.isAuto(current), label = "자동", onClick = { onSelect(WidgetColor.AUTO) }) {
                Box(
                    Modifier
                        .size(24.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color.White, Color(0xFF1F242C)))),
                )
            }
            WidgetColor.Preset.entries.forEach { preset ->
                ColorChip(
                    selected = current == preset.value,
                    label = preset.label,
                    onClick = { onSelect(preset.value) },
                ) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(preset.value))))
                }
            }
            if (custom != null) {
                ColorChip(selected = true, label = "직접 고른 색 $custom", onClick = {}) {
                    Box(Modifier.size(24.dp).clip(CircleShape).background(Color(android.graphics.Color.parseColor(custom))))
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
            hint = "위젯에 쓸 색을 #RRGGBB 형식으로 적어 주세요. 예: #1B64DA",
            initial = current,
            onDismiss = { showHexDialog = false },
            onConfirm = {
                onSelect(it)
                showHexDialog = false
            },
        )
    }
}

/** 색 동그라미 하나. 고른 것은 바깥에 테마 색 고리를 둘러서 색만으로 구분하지 않게 한다 */
@Composable
internal fun ColorChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    color: @Composable () -> Unit,
) {
    val colors = AldotTheme.colors
    Box(
        Modifier
            .size(42.dp)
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
            Modifier.size(30.dp).clip(CircleShape).border(1.dp, colors.line, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Box(Modifier.size(28.dp).clip(CircleShape)) { color() }
        }
        // 고른 표시는 색 위가 아니라 바깥 고리로
        if (selected) Box(Modifier.size(38.dp).border(2.dp, colors.accent, CircleShape))
    }
}

/** #RRGGBB를 직접 넣는 창. 형식이 맞을 때만 확인할 수 있다 (위젯 배경색·글씨색과 테마 색이 함께 쓴다) */
@Composable
internal fun HexColorDialog(
    title: String,
    initial: String,
    hint: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val colors = AldotTheme.colors
    var text by remember { mutableStateOf(if (WidgetColor.isAuto(initial)) "" else initial) }
    val normalized = WidgetColor.normalize(text)
    val wrong = text.isNotBlank() && normalized == null
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = colors.bg,
        title = { Text(title, fontSize = 18.sp, fontWeight = FontWeight.ExtraBold, color = colors.text) },
        text = {
            Column {
                Text(hint, fontSize = 13.sp, lineHeight = 19.sp, color = colors.sub)
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.trim().take(7) },
                    singleLine = true,
                    isError = wrong,
                    placeholder = { Text("#1B64DA", color = colors.muted) },
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Characters,
                        keyboardType = KeyboardType.Ascii,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
                if (wrong) {
                    Text(
                        "‘#RRGGBB’ 형식이 아니에요. 6자리 HEX로 적어 주세요",
                        fontSize = 12.sp, lineHeight = 17.sp, color = colors.warn, modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { normalized?.let(onConfirm) }, enabled = normalized != null) {
                Text(
                    "확인", fontWeight = FontWeight.Bold,
                    color = if (normalized != null) colors.accent else colors.muted,
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소", color = colors.sub) }
        },
    )
}
