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
 * 사용자 제보(2026-12-17): 2×1에서 "테더링 15.5…"처럼 말줄임이 보였다.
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

    /** 테더링 줄: 요금제에 나올 수 있는 값들. 모두 10sp 이상으로 그려져야 한다 */
    @Test
    fun `테더링 줄은 2칸 폭에서 잘리지 않는다`() {
        val texts = listOf("테더링 4.5GB", "테더링 15.5GB", "테더링 30GB", "테더링 100.5GB", "테더링 1023MB")
        for (fontScale in listOf(1f, 1.15f, 1.3f)) {
            val ctx = contextAt(fontScale)
            for (width in widths) {
                val max = CompactLayout.textWidth(size(width))
                texts.forEach { text ->
                    val sp = WidgetFit.sp(ctx, text, max, listOf(12, 11, 10, 9))
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp에서 잘림",
                        WidgetFit.widthDp(ctx, text, sp) + 2f <= max.value + 0.01f,
                    )
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp로 너무 작음",
                        sp >= 10,
                    )
                }
            }
        }
    }

    /** 사용자가 본 값(15.5GB)은 170dp에서도 11sp 이상으로 그려진다 (요청: 11~12sp) */
    @Test
    fun `제보된 값은 요청한 크기로 그려진다`() {
        listOf(1f, 1.15f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            val max = CompactLayout.textWidth(size(170))
            val sp = WidgetFit.sp(ctx, "테더링 15.5GB", max, listOf(12, 11, 10, 9))
            assertTrue("15.5GB가 ${sp}sp", sp >= 11)
        }
    }

    /** 남은 데이터 큰 숫자: "100.7 GB"도 다 들어간다 */
    @Test
    fun `남은 용량 숫자도 잘리지 않는다`() {
        listOf("81.6" to "GB", "100.7" to "GB", "999.9" to "GB", "831" to "MB", "1023" to "MB").forEach { (number, unit) ->
            listOf(1f, 1.15f).forEach { fontScale ->
                val ctx = contextAt(fontScale)
                for (width in widths) {
                    val max = CompactLayout.textWidth(size(width))
                    val sp = WidgetFit.numberSp(ctx, number, unit, 12, max, listOf(20, 18, 16, 14))
                    val used = WidgetFit.widthDp(ctx, number, sp, bold = true) + WidgetFit.widthDp(ctx, " $unit", 12, bold = true)
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$number $unit\"가 ${sp}sp에서 잘림",
                        used + 2f <= max.value + 0.01f,
                    )
                    assertTrue("$number $unit 가 ${sp}sp로 너무 작음", sp >= 16)
                }
            }
        }
    }

    /** 첫 줄 "데이터" + 오른쪽 새로고침 아이콘(20dp)이 나란히 들어간다 */
    @Test
    fun `라벨과 새로고침이 겹치지 않는다`() {
        listOf(1f, 1.15f, 1.3f).forEach { fontScale ->
            val ctx = contextAt(fontScale)
            for (width in widths) {
                val max = CompactLayout.textWidth(size(width))
                val label = WidgetFit.widthDp(ctx, "데이터", 11) + 20f
                assertTrue("폰 글자 ${fontScale}배, 2칸 ${width}dp: 라벨 ${label}dp + 아이콘", label <= max.value)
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
                val max = CompactLayout.textWidth(size(width))
                texts.forEach { text ->
                    val sp = WidgetFit.sp(ctx, text, max, listOf(10, 9, 8))
                    assertTrue(
                        "폰 글자 ${fontScale}배, 2칸 ${width}dp: \"$text\"가 ${sp}sp에서 잘림",
                        WidgetFit.widthDp(ctx, text, sp) + 2f <= max.value + 0.01f,
                    )
                }
            }
        }
    }

    /** 자리 나누기: 2칸 170dp에서 고리 50dp, 글자 자리 88dp */
    @Test
    fun `2칸 폭에서 자리 나누기`() {
        assertEquals(88f, CompactLayout.textWidth(size(170)).value, 0.01f)
        assertEquals(97f, CompactLayout.textWidth(size(179)).value, 0.01f)
        assertEquals(50f, CompactLayout.ringSize(size(170)).value, 0.01f)
        // 아주 좁은 2칸(140dp)에서는 고리를 32dp까지 줄여 글자 자리를 76dp 지킨다
        assertEquals(32f, CompactLayout.ringSize(size(140)).value, 0.01f)
        assertEquals(76f, CompactLayout.textWidth(size(140)).value, 0.01f)
    }
}
