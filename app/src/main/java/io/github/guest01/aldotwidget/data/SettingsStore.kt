package io.github.guest01.aldotwidget.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

/**
 * 자동 갱신 주기. 많은 사람이 쓰면 알닷 서버 부담이 커서 기본값은 보수적으로 1시간.
 * (알닷 자체도 "전산 반영이 늦을 수 있다"고 안내해서 30분보다 자주 조회해도 얻는 게 적다)
 * WorkManager 주기 작업의 최소 주기는 15분이다.
 *
 * 상한: 알닷의 refreshToken 쿠키는 발급 후 2시간이면 만료된다(실측). 2시간 안에 한 번은 갱신해야
 * 로그인이 이어지므로 2시간 이상의 주기는 두지 않는다. (저장된 값이 목록에 없으면 기본값으로 돌아간다)
 */
enum class RefreshInterval(val minutes: Long, val label: String) {
    MINUTES_30(30, "30분"),
    HOUR_1(60, "1시간");

    companion object {
        val DEFAULT = HOUR_1
    }
}

data class AppSettings(
    val refreshInterval: RefreshInterval = RefreshInterval.DEFAULT,
    /** 첫 로그인 뒤 단계별 안내(알림·배터리·위젯)를 끝냈는지. 한 번만 보여 준다. */
    val onboardingCompleted: Boolean = false,
    /** 테마 색(앱·위젯 강조색). "#rrggbb" (기본: 파랑). 프리셋 8색 또는 직접 고른 색 */
    val themeColor: String = ThemeColor.DEFAULT,
    /** 홈 화면 위젯 카드의 불투명도. 낮추면 위젯 뒤 홈 화면이 비친다 */
    val widgetOpacity: WidgetOpacity = WidgetOpacity.DEFAULT,
    /** 위젯 카드 배경색. "auto"(기본)면 폰의 밝게/어둡게를 따르고, 직접 고른 색은 "#rrggbb" */
    val widgetBgColor: String = WidgetColor.AUTO,
    /** 위젯 글씨색. "auto"(기본)면 폰의 밝게/어둡게를 따르고, 직접 고른 색은 "#rrggbb" */
    val widgetTextColor: String = WidgetColor.AUTO,
)

/**
 * 위젯 카드의 불투명도. 화면에 보이는 비율 그대로 단계로 고른다 (100% = 지금처럼 불투명).
 * alpha: 위젯 배경색에 곱하는 값. 100%에서 alpha를 1로 두고 그대로 곱해도 결과가 같아서
 * 반투명을 고르지 않은 사람의 위젯은 예전과 똑같이 그려진다.
 */
enum class WidgetOpacity(val alpha: Float, val label: String) {
    OPAQUE(1f, "100%"),
    SEVENTY_FIVE(0.75f, "75%"),
    FIFTY(0.5f, "50%"),
    TWENTY_FIVE(0.25f, "25%");

    /** 100%면 위젯이 시스템 위젯 배경을 함께 써서 예전과 같은 모양이고, 뒤가 비치지 않는다 */
    val seeThrough: Boolean get() = alpha < 1f

    companion object {
        val DEFAULT = OPAQUE
    }
}

/**
 * 저장된 값 → 설정. 저장된 이름이 지금 목록에 없으면(예: 없어진 "3시간" 주기, 바뀐 색 이름) 기본값으로 돌아간다.
 * 안드로이드 없이 테스트할 수 있게 저장소와 분리했다.
 */
internal fun appSettingsFrom(prefs: Preferences) = AppSettings(
    refreshInterval = prefs[SettingsKeys.INTERVAL]
        ?.let { name -> RefreshInterval.entries.firstOrNull { it.name == name } }
        ?: RefreshInterval.DEFAULT,
    onboardingCompleted = prefs[SettingsKeys.ONBOARDING_COMPLETED] ?: false,
    // 예전 버전은 enum 이름("BLUE" 등)을 저장했다. 그 이름도 지금 색으로 옮겨 읽는다
    themeColor = ThemeColor.parse(prefs[SettingsKeys.THEME_COLOR]),
    widgetOpacity = prefs[SettingsKeys.WIDGET_OPACITY]
        ?.let { name -> WidgetOpacity.entries.firstOrNull { it.name == name } }
        ?: WidgetOpacity.DEFAULT,
    // 예전 버전이 저장한 값이 없거나, HEX 형식이 아니면 auto(폰 설정을 따름)로 돌아간다
    widgetBgColor = WidgetColor.parse(prefs[SettingsKeys.WIDGET_BG_COLOR]),
    widgetTextColor = WidgetColor.parse(prefs[SettingsKeys.WIDGET_TEXT_COLOR]),
)

internal object SettingsKeys {
    val INTERVAL = stringPreferencesKey("refresh_interval")
    val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
    val THEME_COLOR = stringPreferencesKey("theme_color")
    val WIDGET_OPACITY = stringPreferencesKey("widget_opacity")
    val WIDGET_BG_COLOR = stringPreferencesKey("widget_bg_color")
    val WIDGET_TEXT_COLOR = stringPreferencesKey("widget_text_color")
    val DEMO_MODE = booleanPreferencesKey("demo_mode")
    val SESSION_EXTENDED_AT = longPreferencesKey("session_extended_at")
}

// 사용량(usage)과 다른 파일에 저장한다. 로그아웃할 때 사용량은 지우지만 설정은 남긴다.
private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

class SettingsStore(context: Context) {

    private val dataStore = context.applicationContext.settingsDataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map(::appSettingsFrom)

    suspend fun current(): AppSettings = settings.first()

    suspend fun setRefreshInterval(interval: RefreshInterval) {
        dataStore.edit { it[SettingsKeys.INTERVAL] = interval.name }
    }

    /** 테마 색. "#rrggbb"로 저장한다 (형식이 아니면 기본 파랑) */
    suspend fun setThemeColor(value: String) {
        dataStore.edit { it[SettingsKeys.THEME_COLOR] = ThemeColor.parse(value) }
    }

    suspend fun setWidgetOpacity(opacity: WidgetOpacity) {
        dataStore.edit { it[SettingsKeys.WIDGET_OPACITY] = opacity.name }
    }

    /** 위젯 배경색. "auto"이거나 "#rrggbb"로 저장한다 (형식이 아니면 auto) */
    suspend fun setWidgetBgColor(value: String) {
        dataStore.edit { it[SettingsKeys.WIDGET_BG_COLOR] = WidgetColor.parse(value) }
    }

    /** 위젯 글씨색. "auto"이거나 "#rrggbb"로 저장한다 (형식이 아니면 auto) */
    suspend fun setWidgetTextColor(value: String) {
        dataStore.edit { it[SettingsKeys.WIDGET_TEXT_COLOR] = WidgetColor.parse(value) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean = true) {
        dataStore.edit { it[SettingsKeys.ONBOARDING_COMPLETED] = completed }
    }

    /**
     * 샘플 데이터 모드: 알닷 서버 대신 가짜 데이터로 앱과 위젯을 그린다 (화면 확인용).
     * 개발용 앱에만 있는 DemoReceiver(src/debug)로만 켤 수 있다. 배포용 앱에서는 항상 false.
     */
    suspend fun demoMode(): Boolean = dataStore.data.first()[SettingsKeys.DEMO_MODE] ?: false

    suspend fun setDemoMode(on: Boolean) {
        dataStore.edit { it[SettingsKeys.DEMO_MODE] = on }
    }

    /** 로그인을 마지막으로 연장한 시각 (epoch 밀리초). 로그인 전이거나 만료됐으면 0 */
    suspend fun sessionExtendedAt(): Long = dataStore.data.first()[SettingsKeys.SESSION_EXTENDED_AT] ?: 0L

    suspend fun setSessionExtendedAt(epochMillis: Long) {
        dataStore.edit { it[SettingsKeys.SESSION_EXTENDED_AT] = epochMillis }
    }
}
