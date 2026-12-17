package io.github.guest01.aldotwidget.ui.lines

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.Line
import io.github.guest01.aldotwidget.data.LineLabels
import io.github.guest01.aldotwidget.data.UsageFormat
import io.github.guest01.aldotwidget.data.UsageSnapshot
import io.github.guest01.aldotwidget.ui.main.MaxContentWidth
import io.github.guest01.aldotwidget.ui.onboarding.PrimaryButton
import io.github.guest01.aldotwidget.ui.theme.AldotTheme
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** 회선 고르기를 어디서 열었는지. 제목·버튼 글자와 왼쪽 위 버튼(닫기·뒤로)이 다르다 */
enum class LinePickerMode {
    /** 위젯을 홈 화면에 놓을 때 런처가 연 화면 */
    PLACE,

    /** 앱의 "홈 화면에 위젯 추가" */
    APP,

    /** 이미 놓은 위젯을 길게 눌러 '설정', 또는 "회선을 찾을 수 없어요" 위젯을 눌렀을 때 */
    CHANGE,
}

/**
 * 위젯에 보여 줄 회선 고르기 (시안 "위젯 회선 고르기").
 * 위: 고른 회선으로 그린 2×1 위젯 미리 보기. 가운데: 회선 목록(라디오). 아래: 확인 버튼.
 * 볼 수 없는 회선(파트너사가 정보를 주지 않음)은 고를 수 없게 흐리게 두고 이유를 적는다.
 */
@Composable
fun LinePickerScreen(
    lines: List<Line>,
    snapshots: Map<String, UsageSnapshot>,
    initial: String?,
    mode: LinePickerMode,
    onConfirm: (Line) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AldotTheme.colors
    val firstChoice = lines.firstOrNull { it.entrId == initial && it.queryable }
        ?: lines.firstOrNull { it.representative && it.queryable }
        ?: lines.firstOrNull { it.queryable }
    var selectedId by rememberSaveable { mutableStateOf(firstChoice?.entrId) }
    val selected = lines.firstOrNull { it.entrId == selectedId }
    val current = lines.firstOrNull { it.entrId == initial }

    val (title, body, action) = when (mode) {
        LinePickerMode.PLACE -> Triple(
            "위젯에 보여 줄 회선을 골라요",
            "위젯마다 다른 회선을 고를 수 있어요. 나중에 위젯을 길게 눌러 바꿀 수도 있어요.",
            "이 회선으로 놓기",
        )
        LinePickerMode.APP -> Triple("어느 회선을 홈 화면에 놓을까요?", "고른 뒤 홈 화면에 놓을 자리를 정해요.", "홈 화면에 추가")
        LinePickerMode.CHANGE -> Triple(
            "이 위젯의 회선을 바꿔요",
            current?.let { "지금은 ${LineLabels.chip(it)} 회선을 보여 주고 있어요." } ?: "보여 주던 회선을 찾을 수 없어요. 다른 회선을 골라 주세요.",
            "이 회선으로 바꾸기",
        )
    }

    Box(modifier.fillMaxSize().background(colors.bg), contentAlignment = Alignment.TopCenter) {
        Column(Modifier.widthIn(max = MaxContentWidth).fillMaxSize().padding(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 20.dp)) {
            Row(Modifier.fillMaxWidth().height(48.dp), verticalAlignment = Alignment.CenterVertically) {
                // 아이콘 버튼은 누르는 영역(48dp)이 아이콘보다 커서, 아이콘이 왼쪽 여백과 줄이 맞도록 당긴다
                IconButton(onClick = onClose, modifier = Modifier.offset(x = (-12).dp)) {
                    if (mode == LinePickerMode.APP) {
                        Icon(painterResource(R.drawable.ic_chevron_left), contentDescription = "뒤로", tint = colors.text)
                    } else {
                        Icon(painterResource(R.drawable.ic_x), contentDescription = "닫기", tint = colors.text)
                    }
                }
            }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                Text(
                    title, fontSize = 24.sp, lineHeight = 33.sp, fontWeight = FontWeight.ExtraBold, color = colors.text,
                    modifier = Modifier.padding(top = 4.dp).semantics { heading() },
                )
                Text(body, fontSize = 14.sp, lineHeight = 21.sp, color = colors.sub, modifier = Modifier.padding(top = 6.dp))

                WidgetPreview(selected, selected?.let { snapshots[it.entrId] }, lines, Modifier.padding(top = 18.dp))

                Text(
                    "회선 ${lines.size}개", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = colors.sub,
                    modifier = Modifier.padding(top = 18.dp, bottom = 10.dp),
                )
                Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    lines.forEach { line ->
                        LineRow(
                            line = line,
                            remaining = snapshots[line.entrId]?.data?.let { UsageFormat.dataKb(it.remaining) },
                            selected = line.entrId == selectedId,
                            onSelect = { selectedId = line.entrId },
                        )
                    }
                }
            }
            PrimaryButton(action, onClick = { selected?.let(onConfirm) }, modifier = Modifier.padding(top = 12.dp))
        }
    }
}

@Composable
private fun LineRow(line: Line, remaining: String?, selected: Boolean, onSelect: () -> Unit) {
    val colors = AldotTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .clip(shape)
            .background(if (selected) colors.stage else Color.Transparent)
            .border(if (selected) BorderStroke(2.dp, colors.accent) else BorderStroke(1.dp, colors.line), shape)
            .selectable(selected = selected, enabled = line.queryable, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // 줄 전체가 라디오 버튼이라 동그라미 자체는 누를 수 없게 둔다 (onClick = null)
        RadioButton(
            selected = selected, onClick = null, enabled = line.queryable,
            colors = RadioButtonDefaults.colors(selectedColor = colors.accent, unselectedColor = colors.muted),
        )
        Column(Modifier.weight(1f).padding(start = 12.dp).alpha(if (line.queryable) 1f else 0.55f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(line.phoneMasked ?: LineLabels.chip(line), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = colors.text)
                if (line.representative) Badge("대표", colors.stage, colors.accent, strong = true)
                if (line.prepaid) Badge("선불", colors.segment, colors.sub)
                if (line.child) Badge("자녀", colors.segment, colors.sub)
            }
            Text(
                if (line.queryable) line.planName ?: line.partnerName ?: "" else "파트너사가 정보를 주지 않아 볼 수 없어요",
                fontSize = 13.sp, color = colors.sub, maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (remaining != null) {
            Text(remaining, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = colors.sub, modifier = Modifier.padding(start = 8.dp))
        }
    }
}

@Composable
private fun Badge(text: String, background: Color, color: Color, strong: Boolean = false) {
    Text(
        text, fontSize = 11.sp, fontWeight = if (strong) FontWeight.ExtraBold else FontWeight.Bold, color = color,
        modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(background).padding(horizontal = 6.dp, vertical = 1.dp),
    )
}

/** 고른 회선으로 2×1 위젯이 어떻게 보일지. 실제 위젯과 같은 배치를 앱 화면 부품으로 흉내 낸다 */
@Composable
private fun WidgetPreview(line: Line?, snapshot: UsageSnapshot?, lines: List<Line>, modifier: Modifier = Modifier) {
    val colors = AldotTheme.colors
    val data = snapshot?.data
    val ratio = data?.remainingRatio ?: 0f
    val tag = line?.let { LineLabels.widgetTag(it, lines) }
    val time = snapshot?.fetchedAt?.atZone(ZoneId.systemDefault())?.let { timeFormat.format(it) }
    val status = listOfNotNull(tag, time?.let { "$it 기준" }).joinToString(" · ")
    val amount = data?.let { UsageFormat.dataKb(it.remaining) } ?: "-"
    Box(
        modifier.fillMaxWidth().height(134.dp).clip(RoundedCornerShape(20.dp))
            .background(if (colors.isDark) Color(0xFF2A3039) else Color(0xFFD9E1EA))
            .clearAndSetSemantics { contentDescription = "위젯 미리 보기: 데이터 $amount 남음" },
        contentAlignment = Alignment.Center,
    ) {
        Row(
            Modifier.size(width = 226.dp, height = 102.dp).shadow(4.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(if (colors.isDark) Color(0xFF1F242C) else Color.White)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(64.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val stroke = 7.dp.toPx()
                    val inset = stroke / 2
                    val arcSize = Size(size.width - stroke, size.height - stroke)
                    drawArc(colors.line, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
                    if (ratio > 0f) {
                        drawArc(colors.graph, -90f, 360f * ratio, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
                    }
                }
                Text("${(ratio * 100).roundToInt()}%", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = colors.text)
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text("데이터 남음", fontSize = 11.sp, lineHeight = 14.sp, color = colors.sub)
                Text(amount, fontSize = 20.sp, lineHeight = 25.sp, fontWeight = FontWeight.ExtraBold, color = colors.text, maxLines = 1)
                Text(status, fontSize = 10.sp, lineHeight = 13.sp, color = colors.sub, maxLines = 1)
            }
        }
    }
}

private val timeFormat = DateTimeFormatter.ofPattern("HH:mm")
