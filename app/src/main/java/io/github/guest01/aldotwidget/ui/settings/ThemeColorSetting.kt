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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.ui.theme.AldotTheme

/**
 * 테마 색 고르기 (설정 → 꾸미기). 앱과 홈 화면 위젯의 강조색(위젯의 고리 그래프·막대)이 함께 바뀐다.
 *
 * 이름 줄 아래에 선명한 색 프리셋 16색을 두 줄로 늘어놓고, 맨 아랫줄에 '더 많은 색'을 둔다.
 * '더 많은 색'을 누르면 채도×밝기 팔레트 + 무지개 색상 막대가 있는 컬러 피커가 열린다 (코드 입력 아님).
 * 프리셋에 없는 색을 골랐으면 그 색도 동그라미로 하나 보여 준다. 고르면 바로 저장되고 위젯이 다시 그려진다.
 */
@Composable
internal fun ThemeColorSetting(
    icon: Int = R.drawable.ic_palette,
    title: String = "테마 색",
    value: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    /** 컬러 피커의 미리보기 카드에 쓸 지금 위젯 색 */
    widgetBgColor: String = WidgetColor.AUTO,
    widgetTextColor: String = WidgetColor.AUTO,
) {
    val colors = AldotTheme.colors
    var showPicker by rememberSaveable { mutableStateOf(false) }
    val current = ThemeColor.parse(value)
    // 프리셋에 없는 직접 고른 색이면 동그라미를 하나 더 보여 준다
    val custom = current.takeIf { ThemeColor.presetLabel(it) == null }
    // 동그라미는 고른 색 그대로 보여 준다 (쨍한 색이 파스텔처럼 보이지 않게).
    // 실제 앱·위젯에 쓰이는 모습은 위의 '위젯 미리보기'와 컬러 피커 안 미리보기에서 확인한다
    fun swatch(hex: String) = argb(WidgetColor.rgb(hex) ?: 0)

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
        ColorPresetGrid(
            selected = current,
            onSelect = onSelect,
            swatch = { swatch(it) },
            custom = custom,
            onMore = { showPicker = true },
            modifier = Modifier.padding(start = 44.dp, top = 6.dp),
        )
    }

    if (showPicker) {
        ColorPickerDialog(
            title = "$title 고르기",
            initial = current,
            target = PreviewTarget.THEME,
            themeColor = current,
            bgColor = widgetBgColor,
            textColor = widgetTextColor,
            onDismiss = { showPicker = false },
            onConfirm = {
                onSelect(it)
                showPicker = false
            },
        )
    }
}
