package io.github.guest01.aldotwidget.widget

import android.content.Context
import android.os.Build
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.CircularProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity as actionStartIntent
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import io.github.guest01.aldotwidget.AldotApp
import io.github.guest01.aldotwidget.MainActivity
import io.github.guest01.aldotwidget.R
import io.github.guest01.aldotwidget.data.AppSettings
import io.github.guest01.aldotwidget.data.LineLabels
import io.github.guest01.aldotwidget.data.Quota
import io.github.guest01.aldotwidget.data.RefreshPolicy
import io.github.guest01.aldotwidget.data.SyncStatus
import io.github.guest01.aldotwidget.data.ThemeColor
import io.github.guest01.aldotwidget.data.UsageFormat
import io.github.guest01.aldotwidget.data.UsageSnapshot
import io.github.guest01.aldotwidget.data.UsageState
import io.github.guest01.aldotwidget.data.WidgetColor
import io.github.guest01.aldotwidget.data.WidgetOpacity
import io.github.guest01.aldotwidget.data.sampleSnapshot
import java.time.Instant
import java.time.ZoneId
import kotlin.math.roundToInt

/**
 * 홈 화면 위젯. Compose와 비슷하게 쓰지만, 실제로는 RemoteViews로 바뀌어 런처가 그린다.
 * 그래서 androidx.compose.material3 컴포넌트가 아니라 androidx.glance.* 컴포넌트만 쓸 수 있다.
 */
class UsageWidget : GlanceAppWidget() {

    // 런처가 알려 주는 실제 크기로 그린다. 고리 크기와 막대 길이를 위젯 크기에 맞춰 계산하기 때문이다.
    override val sizeMode = SizeMode.Exact

    // 위젯 목록 미리보기는 실제 크기를 모르므로 여러 크기로 미리 그려 둔다.
    // 런처는 미리보기 칸에 들어가는 것 중 가장 큰 것을 고른다 (칸보다 크면 못 고르고 더 작은 모양이 나온다).
    override val previewSizeMode = SizeMode.Responsive(PREVIEW_SIZES)

    /** Android 15+ 위젯 목록에 보일 미리보기. 실제 위젯과 같은 코드로 가짜 데이터를 그린다. */
    override suspend fun providePreview(context: Context, widgetCategory: Int) {
        provideContent {
            UsageWidgetContent(UsageState(snapshot = sampleSnapshot(), status = SyncStatus.OK))
        }
    }

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        // 런처가 알려 준 실제 크기 (레이아웃 기준값을 정할 때 참고). adb logcat -s AldotWidget
        Log.d(TAG, "sizes=${GlanceAppWidgetManager(context).getAppWidgetSizes(id)}")
        val container = (context.applicationContext as AldotApp).container
        // 처음 그릴 때부터 고른 색과 불투명도, 회선이 나오도록 먼저 읽어 둔다
        val initialSettings = container.settingsStore.current()
        val appWidgetId = GlanceAppWidgetManager(context).getAppWidgetId(id)
        val initialLine = container.lineChoices.widgetLineNow(appWidgetId)
        provideContent {
            val state by container.usageStore.state.collectAsState(initial = null)
            val settings by container.settingsStore.settings.collectAsState(initial = initialSettings)
            val lineId by container.lineChoices.widgetLine(appWidgetId).collectAsState(initial = initialLine)
            CompositionLocalProvider(
                LocalAccent provides accentOf(settings.themeColor),
                LocalInk provides paletteOf(settings),
            ) {
                UsageWidgetContent(state, lineId, appWidgetId)
            }
        }
    }

    companion object {
        private const val TAG = "AldotWidget"

        // 1칸은 고리만 있어서 한 크기면 되고, 2칸은 막대 길이가 폭을 따르므로 폭을 몇 단계로 나눈다
        private val PREVIEW_SIZES = buildSet {
            add(DpSize(80.dp, 80.dp))
            for (width in listOf(140, 170, 200, 230)) {
                add(DpSize(width.dp, 80.dp))
                add(DpSize(width.dp, 180.dp))
            }
        }
    }
}

/**
 * 시안의 고정 색. 폰이 다크 모드면 night 색을 쓴다 (런처가 알아서 바꿔 끼운다).
 * 강조색은 사용자가 고른 테마 색(LocalAccent)이고, 다크 모드에서는 같은 계열의 밝은 색이다.
 * 글씨·보조 글씨·바탕선은 설정에서 직접 고른 색이 있으면 그 색으로 바뀔 수 있어서(LocalInk) 아래 함수로 만든다.
 */
private fun cardColor(ink: WidgetColorSet) = ColorProvider(day = Color(ink.bgDay), night = Color(ink.bgNight))

private fun textColor(ink: WidgetColorSet) = ColorProvider(day = Color(ink.textDay), night = Color(ink.textNight))

private fun subColor(ink: WidgetColorSet) = ColorProvider(day = Color(ink.subDay), night = Color(ink.subNight))

private fun trackColor(ink: WidgetColorSet) = ColorProvider(day = Color(ink.trackDay), night = Color(ink.trackNight))

private fun errorColor(ink: WidgetColorSet) = ColorProvider(day = Color(ink.errorDay), night = Color(ink.errorNight))

/**
 * 카드 색·글씨색·보조 글씨색·바탕선 색을 설정에서 정한다.
 * 불투명도(100%·75%·50%·25%)는 배경색의 알파로 곱해진다 (WidgetPalette).
 */
private fun paletteOf(settings: AppSettings) =
    WidgetPalette.of(settings.widgetBgColor, settings.widgetTextColor, settings.widgetOpacity)

/** 사용자가 고른 글씨색·배경색 조합. 위젯 전체에 내려보낸다 (기본: 둘 다 자동 = 예전 모양) */
private val LocalInk = staticCompositionLocalOf { WidgetPalette.of(WidgetColor.AUTO, WidgetColor.AUTO, WidgetOpacity.DEFAULT) }

/** 사용자가 고른 테마 색(설정). 위젯 전체에 내려보낸다. */
private val LocalAccent = staticCompositionLocalOf { accentOf(ThemeColor.DEFAULT) }

private fun accentOf(color: ThemeColor) = ColorProvider(day = Color(color.day), night = Color(color.night))

/**
 * 아래쪽 상태 줄에 필요한 값.
 * compact는 2×1용: 회선 끝자리가 붙으면 "34** · 20:08 기준"이 좁은 2칸(≈179dp)에서 잘려서 "기준"을 뺀다.
 */
private class WidgetStatus(val failed: Boolean, val refreshing: Boolean, val long: String, val short: String, val compact: String)

/**
 * @param lineId 이 위젯에 고른 회선. null이면 대표회선 (회선이 하나뿐이거나 1.0.x에서 놓은 위젯)
 * @param appWidgetId 회선을 다시 고르는 화면을 열 때 쓴다. 위젯 목록 미리보기에서는 null
 */
@Composable
private fun UsageWidgetContent(
    state: UsageState?,
    lineId: String? = null,
    appWidgetId: Int? = null,
) {
    // 설정에서 고른 배경색·불투명도·글씨색. 기본(둘 다 자동)이면 예전과 같은 색이다
    val ink = LocalInk.current
    val seeThrough = ((ink.bgDay ushr 24) and 0xFF) < 0xFF
    val size = LocalSize.current
    val layout = WidgetLayout.of(size)
    val tiny = layout == WidgetLayout.TINY
    val context = LocalContext.current
    val chosen = state?.line(lineId)
    // 고른 회선이 목록에서 사라졌거나(해지 등) 볼 수 없는 회선이 됐으면 다시 고르게 한다.
    // 회선이 하나만 남았으면 고를 게 없으므로 그 회선(대표회선)을 그대로 보여 준다
    val missing = lineId != null && state != null && state.multiLine && chosen == null
    val unavailable = chosen != null && !chosen.queryable
    val repick = (missing || unavailable) && appWidgetId != null
    val line = chosen ?: state?.representative
    val tag = if (state != null && line != null) LineLabels.widgetTag(line, state.lines) else null

    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            // 100%면 예전처럼 시스템 위젯 배경을 같이 쓴다.
            // 반투명을 고르면 그 배경(불투명한 흰색·어두운 카드)이 뒤를 가려 카드가 비쳐 보이지 않으므로 빼고,
            // 카드 색만 알파로 칠한다 (모서리는 아래 launcherCorner가 그대로 둔다)
            .then(if (seeThrough) GlanceModifier else GlanceModifier.appWidgetBackground())
            .background(cardColor(ink))
            .launcherCorner()
            .clickable(
                if (repick) actionStartIntent(LinePickerActivity.intent(context, appWidgetId!!))
                else actionStartActivity<MainActivity>(),
            ),
    ) {
        val snapshot = state?.snapshotFor(chosen?.entrId)
        when {
            // 위젯 글자는 줄바꿈 규칙을 정할 수 없어서 1×1에서는 한 줄에 들어가는 짧은 문구를 쓴다
            state == null -> Message(tiny, if (tiny) "불러오는 중" else "불러오는 중…")
            state.status == SyncStatus.NEED_LOGIN ->
                if (tiny) Message(true, "로그인 필요", "눌러서 열기") else Message(false, "로그인이 필요해요", "눌러서 앱 열기")
            missing ->
                if (tiny) Message(true, "회선 없음", "눌러서 고르기") else Message(false, "회선을 찾을 수 없어요", "눌러서 다시 고르기")
            unavailable ->
                if (tiny) Message(true, "볼 수 없음", "눌러서 고르기") else Message(false, "이 회선은 볼 수 없어요", "눌러서 다시 고르기")
            snapshot == null && state.status == SyncStatus.ERROR ->
                if (tiny) Message(true, "갱신 실패", "눌러서 열기") else Message(false, "불러오지 못했어요", "눌러서 앱 열기")
            // 고른 회선의 값이 아직 없다 (방금 고른 회선을 처음 조회하는 중 등)
            snapshot == null && chosen != null -> Message(tiny, if (tiny) "불러오는 중" else "불러오는 중…")
            snapshot == null -> {
                val appName = LocalContext.current.getString(R.string.app_name)
                if (tiny) Message(true, appName, "눌러서 시작") else Message(false, appName, "눌러서 로그인")
            }
            else -> {
                val status = statusOf(snapshot, state, tag)
                when (layout) {
                    WidgetLayout.TINY -> Tiny(snapshot, status, size)
                    WidgetLayout.COMPACT -> Compact(snapshot, status, size)
                    WidgetLayout.SQUARE -> Square(snapshot, status, size)
                    WidgetLayout.WIDE -> Wide(snapshot, status, size)
                }
                // 1×1은 아래 시각 줄이, 2×1은 라벨 줄 오른쪽이 새로고침 버튼이다.
                // 2×2·4×2는 오른쪽 위에 따로 둔다
                if (layout != WidgetLayout.TINY && layout != WidgetLayout.COMPACT) CornerRefresh(status.refreshing)
            }
        }
    }
}

/** @param tag 회선이 여러 개면 시각 줄 앞에 붙는 번호 끝자리 (예: "34**"). 1×1의 짧은 글자에는 붙이지 않는다 */
private fun statusOf(snapshot: UsageSnapshot, state: UsageState, tag: String?): WidgetStatus {
    val now = Instant.now()
    val zone = ZoneId.systemDefault()
    val failed = state.status == SyncStatus.ERROR
    val refreshing = RefreshPolicy.isRefreshing(state.refreshingSince, now.toEpochMilli())
    return WidgetStatus(
        failed = failed,
        refreshing = refreshing,
        long = WidgetText.withTag(tag, WidgetText.long(snapshot.fetchedAt, failed, refreshing, now, zone)),
        short = WidgetText.short(snapshot.fetchedAt, failed, refreshing, now, zone),
        compact = if (tag == null) {
            WidgetText.long(snapshot.fetchedAt, failed, refreshing, now, zone)
        } else {
            WidgetText.withTag(tag, WidgetText.short(snapshot.fetchedAt, failed, refreshing, now, zone))
        },
    )
}

/** 1×1: 가운데 고리 안에 남은 용량, 아래 시각 줄을 누르면 새로고침 */
@Composable
private fun Tiny(snapshot: UsageSnapshot, status: WidgetStatus, size: DpSize) {
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val data = snapshot.data
        // 1칸 크기는 기기마다 크게 다르다 (Pixel ≈82dp, Fold8 커버 ≈113dp). 남는 높이에 맞춰 고리를 키우고,
        // 작은 고리에서는 글자와 선을 줄여 숫자가 고리에 겹치지 않게 한다.
        val ringSize = minOf(60.dp, size.height - 12.dp - TINY_STATUS_HEIGHT, size.width - 16.dp)
        val small = ringSize < 56.dp
        Ring(ratio = data?.remainingRatio ?: 0f, size = ringSize, stroke = if (small) 5.dp else 6.dp) {
            val (number, unit) = WidgetText.splitUnit(data?.let { UsageFormat.dataKb(it.remaining) } ?: "-")
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(number, style = valueStyle(if (small) 12 else 14), maxLines = 1)
                if (unit.isNotEmpty()) Text(unit, style = subStyle(if (small) 8 else 9), maxLines = 1)
            }
        }
        Row(
            modifier = GlanceModifier
                .fillMaxWidth()
                .height(TINY_STATUS_HEIGHT)
                .clickable(actionRunCallback<RefreshAction>()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StatusIcon(status, 11.dp)
            Spacer(GlanceModifier.width(3.dp))
            Text(status.short, style = statusStyle(status), maxLines = 1)
        }
    }
}

private val TINY_STATUS_HEIGHT = 20.dp

/**
 * 2×1: 왼쪽 고리(남은 %), 오른쪽 라벨·남은 용량·테더링·시각.
 *
 * 라벨("데이터")과 새로고침은 한 줄에 나란히 두어 아이콘이 글자를 덮을 자리를 없앴하고,
 * 테더링·시각 줄은 칸 폭을 재어(WidgetFit) 2칸 폭(170dp)에서도 `…`로 잘리지 않는 크기로 그린다.
 */
@Composable
private fun Compact(snapshot: UsageSnapshot, status: WidgetStatus, size: DpSize) {
    val context = LocalContext.current
    val data = snapshot.data
    val tethering = WidgetText.tetheringCompact(snapshot.tethering)
    val ratio = data?.remainingRatio ?: 0f
    // 낮은 2×1(일부 런처 ≈80dp)에서는 네 줄이 빠듯하므로 한 단계 작게 그린다
    val tight = CompactLayout.tight(size)
    // 고리는 오른쪽 글자 자리를 TEXT_MIN만큼 남기고 그만큼만 키운다
    val ringSize = CompactLayout.ringSize(size)
    val textWidth = CompactLayout.textWidth(size)
    Row(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = CompactLayout.H_PADDING, vertical = CompactLayout.V_PADDING),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Ring(ratio = ratio, size = ringSize, stroke = 6.dp) {
            Text("${(ratio * 100).roundToInt()}%", style = valueStyle(if (tight) 11 else 12), maxLines = 1)
        }
        Spacer(GlanceModifier.width(CompactLayout.GAP))
        Column(GlanceModifier.width(textWidth)) {
            // 첫 줄: 라벨 + 새로고침 나란히 (겹칠 자리가 없다)
            Row(GlanceModifier.fillMaxWidth().height(CompactLayout.HEADER), verticalAlignment = Alignment.CenterVertically) {
                Text("데이터", style = subStyle(if (tight) 10 else 11), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                CompactRefresh(status.refreshing)
            }
            if (data == null) {
                Text("정보 없음", style = valueStyle(if (tight) 15 else 17), maxLines = 1)
            } else {
                // 좁은 폭에서도 "100.7 GB"가 잘리지 않게 둘을 붙여 잰 폭으로 숫자 크기를 고른다
                val (number, unit) = WidgetText.splitUnit(UsageFormat.dataKb(data.remaining))
                val unitSp = if (tight) 11 else 12
                val numberSp = WidgetFit.numberSp(
                    context, number, unit, unitSp, textWidth,
                    if (tight) listOf(17, 15, 13) else listOf(20, 18, 16, 14),
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(number, style = valueStyle(numberSp), maxLines = 1)
                    Text(" $unit", style = valueStyle(unitSp), maxLines = 1, modifier = GlanceModifier.padding(bottom = 2.dp))
                }
            }
            // 테더링 한도가 있는 요금제에만 한 줄 더 (기본 데이터와 따로 관리되는 양이라 따로 보여 준다)
            if (tethering != null) {
                val tetherSp = WidgetFit.sp(
                    context, tethering, textWidth,
                    if (tight) listOf(10, 9) else listOf(12, 11, 10, 9),
                )
                Text(tethering, style = subStyle(tetherSp), maxLines = 1)
            }
            // 기준 시각. 회선 끝자리가 붙어도 잘리지 않게 폭을 재어 크기를 고른다
            val statusText = status.compact
            val statusSp = WidgetFit.sp(
                context, statusText, textWidth - if (status.failed && !status.refreshing) 14.dp else 0.dp,
                if (tight) listOf(9, 8) else listOf(10, 9, 8),
            )
            StatusLine(status, statusText, statusSp)
        }
    }
}

/**
 * 2×1 안의 자리 나누기. 화면 없이 재는 시험(CompactFitTest)이 같은 값을 쓰도록 한곳에 모았다.
 * 2칸 폭 170dp면 고리 50dp, 오른쪽 글자 자리 88dp가 남는다.
 */
internal object CompactLayout {
    val H_PADDING = 12.dp
    val V_PADDING = 8.dp
    val GAP = 8.dp
    val RING = 50.dp
    val RING_MIN = 32.dp
    val TEXT_MIN = 78.dp

    /** 라벨·새로고침이 놓이는 첫 줄 높이 */
    val HEADER = 20.dp

    /** 이보다 낮은 칸(일부 런처 ≈80dp)에서는 네 줄이 빠듯해 한 단계 작게 그린다 */
    val ROOMY_HEIGHT = 96.dp

    /** 고리 지름. 오른쪽 글자 자리를 TEXT_MIN만큼 남기고, 칸 높이를 넘지 않게 */
    fun ringSize(size: DpSize): Dp = minOf(
        RING,
        size.height - V_PADDING * 2,
        size.width - H_PADDING * 2 - GAP - TEXT_MIN,
    ).coerceAtLeast(RING_MIN)

    /** 오른쪽 글자(숫자·테더링·시각)가 쓸 수 있는 폭 */
    fun textWidth(size: DpSize): Dp = size.width - H_PADDING * 2 - ringSize(size) - GAP

    fun tight(size: DpSize): Boolean = size.height < ROOMY_HEIGHT
}

/** 2×1의 새로고침: 라벨 줄 오른쪽. 누르면 바로 갱신한다 */
@Composable
private fun CompactRefresh(refreshing: Boolean) {
    Box(
        modifier = GlanceModifier.size(20.dp).clickable(actionRunCallback<RefreshAction>()),
        contentAlignment = Alignment.Center,
    ) {
        if (refreshing) {
            CircularProgressIndicator(GlanceModifier.size(14.dp), color = LocalAccent.current)
        } else {
            Image(
                provider = ImageProvider(R.drawable.ic_refresh),
                contentDescription = "새로고침",
                modifier = GlanceModifier.size(16.dp),
                colorFilter = ColorFilter.tint(subColor(LocalInk.current)),
            )
        }
    }
}

/** 2×2: 데이터 크게 + 막대, 음성·문자 한 줄씩, 맨 아래 상태 */
@Composable
private fun Square(snapshot: UsageSnapshot, status: WidgetStatus, size: DpSize) {
    // Glance는 Row·Column·Box 하나에 자식을 10개까지만 그리고 나머지는 버린다.
    // 그래서 데이터 / 음성·문자 / 상태를 묶음으로 나눈다 (한 Column에 다 넣었을 때 맨 아래 상태 줄이 사라졌다).
    Column(GlanceModifier.fillMaxSize().padding(CONTENT_PADDING)) {
        Column(GlanceModifier.fillMaxWidth()) {
            // 첫 줄은 오른쪽 위 새로고침 아이콘과 높이를 맞춘다.
            // 낮은 2×2(200dp 미만)에서 글자를 키우면 맨 아래 상태 줄이 잘려서, 그때는 통신사 이름 줄을 뺀다.
            if (size.height >= 200.dp) {
                Box(GlanceModifier.height(20.dp), contentAlignment = Alignment.CenterStart) {
                    Text(snapshot.partnerName ?: "알닷", style = subStyle(11), maxLines = 1)
                }
                Spacer(GlanceModifier.height(6.dp))
                Text("데이터 남음", style = subStyle(11))
            } else {
                Box(GlanceModifier.height(20.dp), contentAlignment = Alignment.CenterStart) {
                    Text("데이터 남음", style = subStyle(11))
                }
            }
            val data = snapshot.data
            Text(data?.let { UsageFormat.dataKb(it.remaining) } ?: "정보 없음", style = valueStyle(24), maxLines = 1)
            if (data != null) {
                Spacer(GlanceModifier.height(6.dp))
                Bar(data.remainingRatio, width = size.width - CONTENT_PADDING * 2)
            }
        }
        Column(GlanceModifier.fillMaxWidth().padding(top = 10.dp)) {
            SmallQuotaLine("음성", snapshot.voice, UsageFormat::voiceMinutes)
            Spacer(GlanceModifier.height(4.dp))
            SmallQuotaLine("문자", snapshot.sms, UsageFormat::smsCount)
            // 테더링 한도가 있는 요금제에만 한 줄 더
            if (snapshot.tethering != null) {
                Spacer(GlanceModifier.height(4.dp))
                SmallQuotaLine("테더링", snapshot.tethering, UsageFormat::dataKb)
            }
        }
        Spacer(GlanceModifier.defaultWeight())
        StatusLine(status)
    }
}

/** 2×2를 넓혔을 때: 위에 이름과 상태, 아래에 막대 세 줄 */
@Composable
private fun Wide(snapshot: UsageSnapshot, status: WidgetStatus, size: DpSize) {
    Column(GlanceModifier.fillMaxSize().padding(CONTENT_PADDING)) {
        Row(GlanceModifier.height(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(snapshot.partnerName ?: "알닷", style = subStyle(12), maxLines = 1, modifier = GlanceModifier.defaultWeight())
            // 넓은 위젯은 막대 세 줄에 테더링 막대까지 넣으면 세로가 모자라서, 위쪽 줄에 글자로 둔다
            val tetheringText = WidgetText.tethering(snapshot.tethering)
            if (tetheringText != null) {
                Text(tetheringText, style = subStyle(11), maxLines = 1)
                Spacer(GlanceModifier.width(8.dp))
            }
            StatusLine(status)
        }
        // 남는 높이는 가운데에 두어 막대들이 아래 여백(16dp)에 붙게 한다
        Spacer(GlanceModifier.defaultWeight())
        val barWidth = size.width - CONTENT_PADDING * 2
        QuotaRow("데이터", snapshot.data, UsageFormat::dataKb, barWidth)
        Spacer(GlanceModifier.height(14.dp))
        QuotaRow("음성", snapshot.voice, UsageFormat::voiceMinutes, barWidth)
        Spacer(GlanceModifier.height(14.dp))
        QuotaRow("문자", snapshot.sms, UsageFormat::smsCount, barWidth)
    }
}

private val CONTENT_PADDING = 16.dp

@Composable
private fun SmallQuotaLine(label: String, quota: Quota?, format: (Long) -> String) {
    Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = subStyle(12), modifier = GlanceModifier.defaultWeight())
        Text(quota?.let { format(it.remaining) } ?: "-", style = valueStyle(12), maxLines = 1)
    }
}

@Composable
private fun QuotaRow(label: String, quota: Quota?, format: (Long) -> String, barWidth: Dp) {
    Column(GlanceModifier.fillMaxWidth()) {
        Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, style = subStyle(13), modifier = GlanceModifier.defaultWeight())
            Text(quota?.let { "${format(it.remaining)} 남음" } ?: "정보 없음", style = valueStyle(13), maxLines = 1)
        }
        if (quota != null) {
            Spacer(GlanceModifier.height(5.dp))
            Bar(quota.remainingRatio, barWidth)
        }
    }
}

/** 상태 줄: 실패면 경고 아이콘 + 빨간 글자, 아니면 회색 글자 */
@Composable
private fun StatusLine(status: WidgetStatus, text: String = status.long, sizeSp: Int = 10) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (status.failed && !status.refreshing) {
            WarningIcon(11.dp)
            Spacer(GlanceModifier.width(3.dp))
        }
        Text(text, style = statusStyle(status, sizeSp), maxLines = 1)
    }
}

/** 1×1 시각 줄 앞의 아이콘: 갱신 중이면 도는 표시, 실패면 경고, 아니면 새로고침 */
@Composable
private fun StatusIcon(status: WidgetStatus, size: Dp) {
    when {
        status.refreshing -> CircularProgressIndicator(GlanceModifier.size(size), color = LocalAccent.current)
        status.failed -> WarningIcon(size)
        else -> Image(
            provider = ImageProvider(R.drawable.ic_refresh),
            contentDescription = "새로고침",
            modifier = GlanceModifier.size(size),
            colorFilter = ColorFilter.tint(subColor(LocalInk.current)),
        )
    }
}

@Composable
private fun WarningIcon(size: Dp) {
    Image(
        provider = ImageProvider(R.drawable.ic_warning),
        contentDescription = "갱신 실패",
        modifier = GlanceModifier.size(size),
        colorFilter = ColorFilter.tint(errorColor(LocalInk.current)),
    )
}

/** 2×1 이상: 오른쪽 위 새로고침. 아이콘 가장자리가 위·오른쪽 16dp에 오도록 40dp 버튼을 5dp 안쪽에 둔다. */
@Composable
private fun CornerRefresh(refreshing: Boolean) {
    Box(GlanceModifier.fillMaxSize().padding(5.dp), contentAlignment = Alignment.TopEnd) {
        Box(
            modifier = GlanceModifier.size(40.dp).cornerRadius(20.dp).clickable(actionRunCallback<RefreshAction>()),
            contentAlignment = Alignment.Center,
        ) {
            if (refreshing) {
                CircularProgressIndicator(GlanceModifier.size(18.dp), color = LocalAccent.current)
            } else {
                Image(
                    provider = ImageProvider(R.drawable.ic_refresh),
                    contentDescription = "새로고침",
                    modifier = GlanceModifier.size(18.dp),
                    colorFilter = ColorFilter.tint(subColor(LocalInk.current)),
                )
            }
        }
    }
}

/** 원형 게이지. 바탕 고리와 남은 비율 고리를 겹치고 가운데에 글자를 둔다. */
@Composable
private fun Ring(ratio: Float, size: Dp, stroke: Dp, content: @Composable () -> Unit) {
    val density = LocalContext.current.resources.displayMetrics.density
    val sizePx = (size.value * density).roundToInt().coerceAtLeast(1)
    val strokePx = stroke.value * density
    Box(GlanceModifier.size(size), contentAlignment = Alignment.Center) {
        Image(
            provider = ImageProvider(RingBitmaps.track(sizePx, strokePx)),
            contentDescription = null,
            modifier = GlanceModifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(trackColor(LocalInk.current)),
        )
        Image(
            provider = ImageProvider(RingBitmaps.arc(sizePx, strokePx, ratio)),
            contentDescription = "남은 비율 ${(ratio * 100).roundToInt()}%",
            modifier = GlanceModifier.fillMaxSize(),
            colorFilter = ColorFilter.tint(LocalAccent.current),
        )
        content()
    }
}

/** 둥근 막대. 위젯 크기를 알고 있어서(SizeMode.Exact) 채운 길이를 dp로 계산한다. */
@Composable
private fun Bar(ratio: Float, width: Dp, height: Dp = 6.dp) {
    Box(GlanceModifier.width(width).height(height).background(trackColor(LocalInk.current)).cornerRadius(height / 2)) {
        val filled = width * ratio.coerceIn(0f, 1f)
        if (filled > 0.dp) {
            // 아주 짧으면 둥근 끝이 찌그러지지 않게 최소 길이를 막대 높이로 둔다
            Box(
                GlanceModifier.width(maxOf(filled, height)).height(height)
                    .background(LocalAccent.current).cornerRadius(height / 2),
            ) {}
        }
    }
}

@Composable
private fun Message(tiny: Boolean, title: String, subtitle: String? = null) {
    val align = if (tiny) TextAlign.Center else TextAlign.Start
    // 1칸은 좁아서(Pixel ≈82dp) 여백을 줄이고 글자를 한 줄로 고정한다. 넘치면 글자 중간에서 줄이 바뀐다.
    Column(
        modifier = GlanceModifier.fillMaxSize().padding(horizontal = if (tiny) 8.dp else CONTENT_PADDING, vertical = CONTENT_PADDING),
        verticalAlignment = Alignment.CenterVertically,
        horizontalAlignment = if (tiny) Alignment.CenterHorizontally else Alignment.Start,
    ) {
        Text(title, style = valueStyle(if (tiny) 12 else 15).copy(textAlign = align), maxLines = if (tiny) 1 else 2)
        if (subtitle != null) {
            Spacer(GlanceModifier.height(4.dp))
            Text(subtitle, style = subStyle(if (tiny) 10 else 11).copy(textAlign = align), maxLines = if (tiny) 1 else 2)
        }
    }
}

/** 런처의 위젯 모서리와 같은 둥글기 (Android 12+). 그 아래 버전은 모서리를 깎을 수 없다. */
private fun GlanceModifier.launcherCorner(): GlanceModifier =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        cornerRadius(android.R.dimen.system_app_widget_background_radius)
    } else {
        this
    }

/**
 * 위젯 글자 크기. 폰의 글자 크기 설정을 따르되 115%까지만 키운다.
 * 위젯 칸은 글자 설정과 상관없이 크기가 그대로라, 더 키우면 1×1에서 "로그인 …"처럼 잘린다.
 */
@Composable
private fun widgetSp(size: Int): TextUnit {
    val fontScale = LocalContext.current.resources.configuration.fontScale
    return (size * minOf(fontScale, MAX_FONT_SCALE) / fontScale).sp
}

private const val MAX_FONT_SCALE = 1.15f

@Composable
private fun valueStyle(sizeSp: Int) =
    TextStyle(color = textColor(LocalInk.current), fontSize = widgetSp(sizeSp), fontWeight = FontWeight.Bold)

@Composable
private fun subStyle(sizeSp: Int) = TextStyle(color = subColor(LocalInk.current), fontSize = widgetSp(sizeSp))

/** 상태 줄. 실패면 경고 색, 아니면 보조 글씨색. sizeSp는 좁은 칸에서 한 단계 작게 쓸 때 보낸다 */
@Composable
private fun statusStyle(status: WidgetStatus, sizeSp: Int = 10) = TextStyle(
    color = if (status.failed && !status.refreshing) errorColor(LocalInk.current) else subColor(LocalInk.current),
    fontSize = widgetSp(sizeSp),
)
