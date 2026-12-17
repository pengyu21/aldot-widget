package io.github.guest01.aldotwidget.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.ui.theme.AldotTheme

/**
 * 위젯 배경색·글씨색 고르기 (설정 → 꾸미기).
 *
 * 맨 앞이 '자동'(폰의 밝게/어둡게를 따름), 그다음 선명한 색 프리셋 16색, 맨 뒤가 '더 많은 색'(컬러 피커)이다.
 * 프리셋에 없는 색을 골랐으면 그 색도 동그라미로 하나 보여 준다.
 * 고르면 바로 저장되고 홈 화면 위젯이 다시 그려진다.
 */
@Composable
internal fun WidgetColorSetting(
    icon: Int,
    title: String,
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** 컬러 피커의 미리보기 카드에 쓸 지금 설정 (테마 색·반대쪽 색) */
    themeColor: String = ThemeColor.DEFAULT,
    otherColor: String = WidgetColor.AUTO,
    target: PreviewTarget = PreviewTarget.WIDGET_BG,
) {
    val colors = AldotTheme.colors
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val current = WidgetColor.parse(value)
    // 프리셋에 없는 직접 고른 색이면 동그라미를 하나 더 보여 준다
    val custom = current.takeIf { !WidgetColor.isAuto(it) && WidgetColor.presetLabel(it) == null }
    // 동그라미는 그 색을 그대로(밝기를 깎지 않고) 보여 준다
    fun swatch(hex: String) = Color(android.graphics.Color.parseColor(hex))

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
        ColorPresetGrid(
            selected = current,
            onSelect = onSelect,
            swatch = { swatch(it) },
            custom = custom,
            autoSelected = WidgetColor.isAuto(current),
            onAuto = { onSelect(WidgetColor.AUTO) },
            onMore = { showPicker = true },
            modifier = Modifier.padding(start = 44.dp, top = 6.dp),
        )
    }

    if (showPicker) {
        // 자동일 때는 화면(밝게·어둡게)에서 지금 쓰는 색에서 피커를 연다
        val autoBg = if (colors.isDark) "#1f242c" else "#ffffff"
        val autoText = if (colors.isDark) "#f2f4f6" else "#191f28"
        val initial = if (WidgetColor.isAuto(current)) {
            if (target == PreviewTarget.WIDGET_TEXT) autoText else autoBg
        } else {
            current
        }
        ColorPickerDialog(
            title = "$title 고르기",
            initial = initial,
            target = target,
            themeColor = themeColor,
            bgColor = if (target == PreviewTarget.WIDGET_BG) current else otherColor,
            textColor = if (target == PreviewTarget.WIDGET_TEXT) current else otherColor,
            onDismiss = { showPicker = false },
            onConfirm = {
                onSelect(it)
                showPicker = false
            },
        )
    }
}

/** #RRGGBB를 직접 넣는 창. 형식이 맞을 때만 확인할 수 있다 (위젯 배경색·글씨색과 테마 피커가 함께 쓴다) */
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
                    placeholder = { Text("#FF6B4A", color = colors.muted) },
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
