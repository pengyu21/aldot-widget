package io.github.guest01.aldotwidget.data

import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.mutablePreferencesOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsParsingTest {

    @Test
    fun `처음 설치하면 기본값`() {
        assertEquals(
            AppSettings(RefreshInterval.HOUR_1, onboardingCompleted = false, ThemeColor.DEFAULT, WidgetOpacity.OPAQUE),
            appSettingsFrom(emptyPreferences()),
        )
    }

    @Test
    fun `저장한 값을 그대로 읽는다`() {
        val prefs = mutablePreferencesOf(
            SettingsKeys.INTERVAL to "MINUTES_30",
            SettingsKeys.ONBOARDING_COMPLETED to true,
            SettingsKeys.THEME_COLOR to "#C2410C",
            SettingsKeys.WIDGET_OPACITY to "FIFTY",
            SettingsKeys.WIDGET_BG_COLOR to "#12224a",
            SettingsKeys.WIDGET_TEXT_COLOR to "#FFD43B",
        )
        assertEquals(
            AppSettings(
                RefreshInterval.MINUTES_30, onboardingCompleted = true, ThemeColor.Preset.ORANGE.value, WidgetOpacity.FIFTY,
                widgetBgColor = "#12224a", widgetTextColor = "#ffd43b",
            ),
            appSettingsFrom(prefs),
        )
    }

    @Test
    fun `예전 버전이 저장한 테마 색 이름도 그 색으로 읽는다`() {
        // 1.1.2까지는 enum 이름("BLUE"·"ORANGE")을 저장했다
        assertEquals("#1b64da", appSettingsFrom(mutablePreferencesOf(SettingsKeys.THEME_COLOR to "BLUE")).themeColor)
        assertEquals("#c2410c", appSettingsFrom(mutablePreferencesOf(SettingsKeys.THEME_COLOR to "ORANGE")).themeColor)
        // 프리셋에 없는 직접 고른 색도 그대로
        assertEquals("#7a3ec8", appSettingsFrom(mutablePreferencesOf(SettingsKeys.THEME_COLOR to "#7A3EC8")).themeColor)
    }

    @Test
    fun `위젯 색은 auto가 기본이고 잘못된 값이면 auto로`() {
        assertEquals(WidgetColor.AUTO, appSettingsFrom(emptyPreferences()).widgetBgColor)
        assertEquals(WidgetColor.AUTO, appSettingsFrom(emptyPreferences()).widgetTextColor)
        val broken = mutablePreferencesOf(
            SettingsKeys.WIDGET_BG_COLOR to "black",
            SettingsKeys.WIDGET_TEXT_COLOR to "#12345",
        )
        assertEquals(WidgetColor.AUTO, appSettingsFrom(broken).widgetBgColor)
        assertEquals(WidgetColor.AUTO, appSettingsFrom(broken).widgetTextColor)
        // 예전 버전에서 온 auto는 그대로 auto
        val auto = mutablePreferencesOf(
            SettingsKeys.WIDGET_BG_COLOR to "auto",
            SettingsKeys.WIDGET_TEXT_COLOR to "AUTO",
        )
        assertEquals(WidgetColor.AUTO, appSettingsFrom(auto).widgetBgColor)
        assertEquals(WidgetColor.AUTO, appSettingsFrom(auto).widgetTextColor)
    }

    @Test
    fun `예전 버전이 저장한, 지금은 없는 값은 기본값으로`() {
        // 3시간 주기는 로그인이 2시간이면 풀려서 없앴다. 그 전에 고른 사람의 설정이 남아 있을 수 있다
        val prefs = mutablePreferencesOf(
            SettingsKeys.INTERVAL to "HOURS_3",
            SettingsKeys.THEME_COLOR to "CORAL",
            SettingsKeys.WIDGET_OPACITY to "TEN",
        )
        val settings = appSettingsFrom(prefs)
        assertEquals(RefreshInterval.DEFAULT, settings.refreshInterval)
        assertEquals(ThemeColor.DEFAULT, settings.themeColor)
        assertEquals(WidgetOpacity.DEFAULT, settings.widgetOpacity)
    }

    @Test
    fun `위젯 불투명도 단계와 알파`() {
        // 100%는 예전과 똑같이(알파 1, 시스템 위젯 배경 그대로), 낮은 단계는 비치는 값
        assertEquals(listOf(1f, 0.75f, 0.5f, 0.25f), WidgetOpacity.entries.map { it.alpha })
        assertEquals(listOf("100%", "75%", "50%", "25%"), WidgetOpacity.entries.map { it.label })
        assertFalse(WidgetOpacity.OPAQUE.seeThrough)
        assertTrue(WidgetOpacity.SEVENTY_FIVE.seeThrough)
        assertTrue(WidgetOpacity.TWENTY_FIVE.seeThrough)
        // 알파가 1이면 카드 색이 예전 값(흰색·어두운 남색) 그대로다
        assertEquals(1f, WidgetOpacity.OPAQUE.alpha)
    }
}
