package io.github.guest01.aldotwidget.ui.settings

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.guest01.aldotwidget.data.ColorMath
import io.github.guest01.aldotwidget.data.PickerColor
import io.github.guest01.aldotwidget.data.WidgetOpacity
import io.github.guest01.aldotwidget.ui.theme.AldotTheme
import kotlin.math.roundToInt

/** 0xRRGGBB → 불투명한 Compose 색 (Color(Int)는 알파까지 읽으므로 앞에 FF를 붙인다) */
internal fun argb(rgb: Int): Color = Color(0xFF000000L or (rgb.toLong() and 0xFFFFFFL))

/**
 * 손가락으로 색을 고르는 창 (테마 색·위젯 배경색·위젯 글씨색).
 *
 * 왼쪽 위가 흰색, 오른쪽 위가 그 색상의 가장 쨍한 색, 아래로 갈수록 어두워지는 **채도×밝기 팔레트**와,
 * 그 위의 **무지개 색상 막대**를 끌어서 원하는 색을 만든다. #RRGGBB 코드를 칠할 일은 없다.
 * 아래에는 지금 고른 색으로 2×1 위젯이 어떻게 보일지 미리보기 카드가 바로 바뀌어 보인다.
 */
@Composable
internal fun ColorPickerDialog(
    title: String,
    initial: String,
    target: PreviewTarget,
    themeColor: String,
    bgColor: String,
    textColor: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    opacity: WidgetOpacity = WidgetOpacity.OPAQUE,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(
            Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 24.dp),
            contentAlignment = Alignment.Center,
        ) {
            ColorPickerPanel(
                title = title,
                initial = initial,
                target = target,
                themeColor = themeColor,
                bgColor = bgColor,
                textColor = textColor,
                opacity = opacity,
                onCancel = onDismiss,
                onConfirm = onConfirm,
            )
        }
    }
}

/** 컬러 피커 창의 내용. 창(Dialog) 없이 그릴 수 있어서 스냅숏 시험도 이 함수를 쓴다 */
@Composable
internal fun ColorPickerPanel(
    title: String,
    initial: String,
    target: PreviewTarget,
    themeColor: String,
    bgColor: String,
    textColor: String,
    onCancel: () -> Unit,
    onConfirm: (String) -> Unit,
    opacity: WidgetOpacity = WidgetOpacity.OPAQUE,
    modifier: Modifier = Modifier,
) {
    val colors = AldotTheme.colors
    var picked by remember(initial) { mutableStateOf(PickerColor.of(initial)) }
    var showCode by remember { mutableStateOf(false) }
    val rgb = picked.rgb

    Surface(
        modifier = modifier.widthIn(max = 380.dp).fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = colors.bg,
        shadowElevation = 8.dp,
    ) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp)) {
            Text(title, fontSize = 18.sp, lineHeight = 24.sp, fontWeight = FontWeight.ExtraBold, color = colors.text)
            Text(
                "팔레트를 끌어 색을 고르고, 무지개 막대로 색상을 바꿔요",
                fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted,
                modifier = Modifier.padding(top = 4.dp),
            )

            SaturationValueBox(
                picked = picked,
                onChange = { picked = it },
                modifier = Modifier.padding(top = 14.dp),
            )
            HueBar(
                picked = picked,
                onChange = { picked = it },
                modifier = Modifier.padding(top = 12.dp),
            )

            Text(
                "이렇게 보여요", fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted,
                modifier = Modifier.padding(top = 16.dp, bottom = 6.dp),
            )
            MiniWidgetPreviewFor(
                candidate = rgb,
                target = target,
                themeColor = themeColor,
                bgColor = bgColor,
                textColor = textColor,
                opacity = opacity,
            )

            Row(
                Modifier.fillMaxWidth().padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // 코드는 고른 색을 확인하는 참고용. 직접 칠할 일은 없고, 필요할 때만 눌러 연다
                Text(
                    "코드 ${picked.hex}", fontSize = 12.sp, lineHeight = 17.sp, color = colors.muted,
                    modifier = Modifier.weight(1f),
                )
                TextButton(onClick = { showCode = true }) {
                    Text("코드로 입력", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.sub)
                }
            }

            Row(
                Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                TextButton(onClick = onCancel, modifier = Modifier.heightIn(min = 44.dp)) {
                    Text("취소", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.sub)
                }
                Button(
                    onClick = { onConfirm(picked.hex) },
                    modifier = Modifier.heightIn(min = 44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.button, contentColor = Color.White),
                ) {
                    Text("이 색 쓰기", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showCode) {
        HexColorDialog(
            title = "$title 코드로 입력",
            initial = picked.hex,
            hint = "위에서 고른 색을 #RRGGBB 코드로 바꿔 넣을 수 있어요. 예: #FF6B4A",
            onDismiss = { showCode = false },
            onConfirm = {
                picked = PickerColor.of(it)
                showCode = false
            },
        )
    }
}

/** 채도(가로) × 밝기(세로) 팔레트. 누르거나 끌면 그 자리의 색이 된다 */
@Composable
private fun SaturationValueBox(picked: PickerColor, onChange: (PickerColor) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(picked)
    val pureHue = argb(ColorMath.fromHsv(picked.hue, 1f, 1f))
    val thumb = 24.dp
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                fun pick(position: Offset) {
                    if (size.width <= 0 || size.height <= 0) return
                    val saturation = (position.x / size.width).coerceIn(0f, 1f)
                    val value = 1f - (position.y / size.height).coerceIn(0f, 1f)
                    onChange(current.atPlain(saturation, value))
                }
                detectDragGestures(onDragStart = { pick(it) }, onDrag = { change, _ -> pick(change.position) })
            }
            .semantics { contentDescription = "채도와 밝기 팔레트. 손가락으로 끌어 색을 골라요" },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRect(Brush.horizontalGradient(listOf(Color.White, pureHue)))
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, Color.Black)))
        }
        // 고른 자리 표시. 흰 테두리를 둘러 어떤 색 위에서도 보인다
        Box(
            Modifier
                .offset(
                    x = (maxWidth - thumb) * picked.saturation,
                    y = (maxHeight - thumb) * (1f - picked.value),
                )
                .size(thumb)
                .clip(CircleShape)
                .background(argb(picked.rgb))
                .border(3.dp, Color.White, CircleShape),
        )
    }
}

/** 무지개 색상 막대. 끌면 같은 채도·밝기에서 색상만 바뀐다 */
@Composable
private fun HueBar(picked: PickerColor, onChange: (PickerColor) -> Unit, modifier: Modifier = Modifier) {
    val current by rememberUpdatedState(picked)
    val stops = remember { (0..360 step 30).map { argb(ColorMath.fromHsv(it.toFloat(), 1f, 1f)) } }
    val thumb = 26.dp
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(thumb)
            .clip(CircleShape)
            .pointerInput(Unit) {
                fun pick(position: Offset) {
                    if (size.width <= 0) return
                    onChange(current.atHue((position.x / size.width).coerceIn(0f, 1f) * 360f))
                }
                detectDragGestures(onDragStart = { pick(it) }, onDrag = { change, _ -> pick(change.position) })
            }
            .semantics { contentDescription = "색상 막대. 좌우로 끌어 색을 바꿔요" },
    ) {
        Canvas(Modifier.fillMaxSize()) { drawRect(Brush.horizontalGradient(stops)) }
        Box(
            Modifier
                .offset(x = (maxWidth - thumb) * (picked.hue / 360f))
                .size(thumb)
                .clip(CircleShape)
                .background(argb(picked.pureHue))
                .border(3.dp, Color.White, CircleShape)
                .border(1.dp, Color.Black.copy(alpha = 0.18f), CircleShape),
        )
    }
}

/** 팔레트에 보이는 색 이름 (접근성 설명·시험용) */
internal fun pickerHueLabel(picked: PickerColor): String = "색상 ${picked.hue.roundToInt()}도"
