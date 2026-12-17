package io.github.guest01.aldotwidget.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * 2×1(2칸×1줄) 위젯에서 글자가 `…`로 잘리지 않는지 실제 글꼴 폭으로 확인한다.
 *
 * 사용자 제보(2026-12-17): 2×1에서 "테더링 15.5…"처럼 말줄임이 보였고, 고리(50dp)가 작아 보였다.
 * 위젯 글자는 RemoteViews의 TextView가 그리므로, 같은 글꼴로 잰 폭이 그 TextView가 쓰는 폭이다.
 * 글자 크기를 고르는 WidgetFit과 자리 나누는 CompactLayout을 실제 코드 그대로 불러 쓴다.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [36], qualifiers = "w390dp-h844dp-xhdpi")
class CompactFitTest {

    private val context: Context get() = RuntimeEnvironment.getApplication()

    /** 폰 글자 크기를 바꾼 화면. 위젯은 115%까지만 커진다 */
    private fun contextAt(fontScale: Float): Context {
        val base = RuntimeEnvironment.getApplication()
        val config = Configuration(base.resources.configuration).apply { this.fontScale = fontScale }
        return base.createConfigurationContext(config)
    }

    /** 실측한 2칸 폭: Pixel 179dp, 제보된 좁은 폰 170dp, Fold8 커버 226dp */
    private val widths = listOf(170, 179, 226)

    private fun size(width: Int) = DpSize(width.dp, 101.dp)

    /** 화면이 실제로 쓰는 것과 같은 순서: 필요한 글자 폭 → 고리 → 글자 자리 */
    private fun textWidth(ctx: Context, width: Int, tethering: String?, number: String = "81.6", unit: String = "GB"): Float =
        CompactLayout.textWidth(
            size(width),
            CompactLayout.neededTextWidth(ctx, number, unit, tethering, "22:33 기준", tight = false),
        ).value

    /** 테더링 줄: 요금제에 나올 수 있는 값들. 모두 10sp 이상으로 그려져야 한다 */
    @Test
    fun `테더링 줄은 2칸 폭에서 잘리지 않는다`() {
        val texts = listOf("테더링 4.5GB", "테더링 15.5GB", "테더링 30GB", "테더링 100.5GB", "테더링 1023MB")
        for (fontScale in listOf(1f, 1.15f, 1.3f)) {
            val ctx = contextAt(fontScale)
            for (width in widths) {
                texts.forEach { text ->
                    val max = textWidth(ctx, width, text)
                    val sp = WidgetFit.sp(ctx, text, max.dp, listOf(12, 11, 10, 9))
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp에서 잘림 (자리 ${max}dp)",
                        WidgetFit.widthDp(ctx, text, sp) + 2f <= max + 0.01f,
                    )
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp로 너무 작음",
                        sp >= 10,
                    )
                }
            }
        }
    }

    /**
     * 사용자가 본 값(15.5GB)은 170dp에서 11sp 이상으로 그려진다.
     * 폰 글자를 키운 사람(115%)은 고리를 키운 대신 한 단계 작은 10sp가 된다 (2026-12-17 요청: 고리 확대 우선).
     */
    @Test
    fun `제보된 값은 요청한 크기로 그려진다`() {
        listOf(1f, 1.15f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            val max = textWidth(ctx, 170, "테더링 15.5GB")
            val sp = WidgetFit.sp(ctx, "테더링 15.5GB", max.dp, listOf(12, 11, 10, 9))
            assertTrue("폰 글자 ${fontScale}배: 15.5GB가 ${sp}sp", if (fontScale <= 1f) sp >= 11 else sp >= 10)
        }
    }

    /** 남은 데이터 큰 숫자: "100.7 GB"도 다 들어간다 */
    @Test
    fun `남은 용량 숫자도 잘리지 않는다`() {
        listOf("81.6" to "GB", "100.7" to "GB", "999.9" to "GB", "831" to "MB", "1023" to "MB").forEach { (number, unit) ->
            listOf(1f, 1.15f).forEach { fontScale ->
                val ctx = contextAt(fontScale)
                for (width in widths) {
                    val max = textWidth(ctx, width, "테더링 15.5GB", number, unit)
                    val sp = WidgetFit.numberSp(ctx, number, unit, 12, max.dp, listOf(20, 18, 16, 14))
                    val used = WidgetFit.widthDp(ctx, number, sp, bold = true) + WidgetFit.widthDp(ctx, " $unit", 12, bold = true)
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$number $unit\"가 ${sp}sp에서 잘림 (자리 ${max}dp)",
                        used + 2f <= max + 0.01f,
                    )
                    assertTrue("$number $unit 가 ${sp}sp로 너무 작음", sp >= 16)
                }
            }
        }
    }

    /** 첫 줄 "데이터"(12sp) + 오른쪽 새로고침 자리(HEADER 22dp)가 나란히 들어간다 */
    @Test
    fun `라벨과 새로고침이 겹치지 않는다`() {
        listOf(1f, 1.15f, 1.3f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            for (width in widths) {
                val max = textWidth(ctx, width, "테더링 15.5GB")
                val label = WidgetFit.widthDp(ctx, "데이터", 12) + CompactLayout.HEADER.value
                assertTrue("폰 글자 ${fontScale}배, 2칸 ${width}dp: 라벨 ${label}dp + 아이콘 (자리 ${max}dp)", label <= max)
            }
        }
    }

    /** 기준 시각 줄(회선 끝자리·실패 문구 포함)도 잘리지 않는다 */
    @Test
    fun `기준 시각 줄도 잘리지 않는다`() {
        val texts = listOf("22:33 기준", "10/27 20:08 기준", "34** · 20:08", "갱신 실패 · 20:08", "갱신 중…")
        listOf(1f, 1.15f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            for (width in widths) {
                val max = textWidth(ctx, width, "테더링 15.5GB")
                texts.forEach { text ->
                    val sp = WidgetFit.sp(ctx, text, max.dp, listOf(10, 9, 8))
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp에서 잘림 (자리 ${max}dp)",
                        WidgetFit.widthDp(ctx, text, sp) + 2f <= max + 0.01f,
                    )
                }
            }
        }
    }

    /**
     * 자리 나누기: 2칸 170dp에서 고리 64dp(글자 자리 때문에), 179dp에서 고리 73dp(칸 높이까지 남는 폭을 고리가 쓴다).
     * 고리를 키우는 만큼 글자 자리가 줄지만, 위 시험들이 그 폭에서도 잘리지 않는 것을 확인한다.
     */
    @Test
    fun `2칸 폭에서 자리 나누기`() {
        assertEquals(74f, CompactLayout.textWidth(size(170)).value, 0.01f)
        assertEquals(74f, CompactLayout.textWidth(size(179)).value, 0.01f)
        assertEquals(64f, CompactLayout.ringSize(size(170)).value, 0.01f)
        assertEquals(73f, CompactLayout.ringSize(size(179)).value, 0.01f)
        // 실기기 사진(폭 179dp·높이 101dp)에서도 폭이 허락하는 73dp까지 커진다
        assertEquals(73f, CompactLayout.ringSize(DpSize(179.dp, 101.dp)).value, 0.01f)
        // 아주 좁은 2칸(140dp)에서는 고리를 줄여 글자 자리를 74dp 지킨다
        assertEquals(34f, CompactLayout.ringSize(size(140)).value, 0.01f)
        assertEquals(74f, CompactLayout.textWidth(size(140)).value, 0.01f)
        // 낮은 2칸에서는 칸 높이에 맞춰 고리가 줄어 카드 밖으로 나가지 않는다
        assertEquals(64f, CompactLayout.ringSize(DpSize(170.dp, 80.dp)).value, 0.01f)
        assertEquals(58f, CompactLayout.ringSize(DpSize(170.dp, 74.dp)).value, 0.01f)
        assertTrue(CompactLayout.ringSize(DpSize(170.dp, 70.dp)) < 60.dp)
    }

    /**
     * 1.1.5의 고리 확대: 폭이 넉넉한 실기기 칸(사진 기준 폭 약 218dp·높이 약 111dp)에서는
     * 칸 높이를 다 쓴 고리가 나온다 (1.1.4까지는 64dp에 막혀 위아래 여백이 컸다).
     * 오른쪽 글자 자리(neededText)는 그래도 지킨다.
     */
    @Test
    fun `높고 넓은 칸에서는 고리가 칸 높이까지 커진다`() {
        val ctx = contextAt(1f)
        val needed = CompactLayout.neededTextWidth(ctx, "81.4", "GB", "테더링 15.5GB", "06:04 기준", tight = false)
        // 실기기 사진에서 재어 본 칸 (2×1 확대 위젯)
        assertEquals(95f, CompactLayout.ringSize(DpSize(218.dp, 111.dp), needed).value, 0.5f)
        // 글자 자리는 폭에서 고리를 빼고 남는 만큼 그대로 확보된다
        val textWidth = CompactLayout.textWidth(DpSize(218.dp, 111.dp), needed)
        assertTrue("글자 자리 ${textWidth}dp < 필요 ${needed}dp", textWidth >= needed)
        // 폰 글자를 키운 화면에서도(115%) 고리가 칸 높이에 맞춰 커진다
        val needed115 = CompactLayout.neededTextWidth(contextAt(1.15f), "81.4", "GB", "테더링 15.5GB", "06:04 기준", tight = false)
        val ring115 = CompactLayout.ringSize(DpSize(218.dp, 111.dp), needed115)
        assertTrue("115%에서 고리 ${ring115}dp", ring115 >= 80.dp)
        // 커진 고리에는 선도 굵고 퍼센트 글자도 크다
        assertEquals(10, CompactLayout.stroke(ring115).value.toInt())
        assertTrue(CompactLayout.ringValueSp(ring115, tight = false) >= 15)
    }

    /** 테더링이 100GB를 넘는 날(폰 글자 115%)에는 고리를 조금 줄여 글자 자리를 넓힌다 */
    @Test
    fun `긴 테더링 값이면 고리를 줄여 자리를 넓힌다`() {
        val ctx = contextAt(1.15f)
        val wide = CompactLayout.neededTextWidth(ctx, "81.6", "GB", "테더링 100.5GB", "22:33 기준", tight = false)
        val normal = CompactLayout.neededTextWidth(context, "81.6", "GB", "테더링 15.5GB", "22:33 기준", tight = false)
        assertEquals(64f, CompactLayout.ringSize(size(170), normal).value, 0.01f)
        val reduced = CompactLayout.ringSize(size(170), wide)
        assertTrue("긴 값에서 고리 ${reduced}dp", reduced < 64.dp && reduced >= 48.dp)
        // 줄인 자리에서는 10sp로 끝까지 들어간다
        val max = CompactLayout.textWidth(size(170), wide).value
        assertTrue(WidgetFit.widthDp(ctx, "테더링 100.5GB", 10) + 2f <= max)
    }

    /** 고리는 예전(50dp)보다 확실히 커졌고, 그 안의 "59%"도 고리에 겹치지 않게 들어간다 */
    @Test
    fun `고리가 커지고 퍼센트 글자가 고리 안에 들어간다`() {
        val ring = CompactLayout.ringSize(size(170))
        assertTrue("고리 ${ring}dp", ring >= 62.dp)
        listOf(1f, 1.15f, 1.3f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            val sp = CompactLayout.ringValueSp(ring, tight = false)
            val inner = ring.value - CompactLayout.stroke(ring).value * 2
            assertTrue(
                "폰 글자 ${fontScale}배: \"59%\" ${sp}sp가 고리 안 ${inner}dp에 안 들어감",
                WidgetFit.widthDp(ctx, "59%", sp, bold = true) <= inner - 4f,
            )
        }
    }
}
