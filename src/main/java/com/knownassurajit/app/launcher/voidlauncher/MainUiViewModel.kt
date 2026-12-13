package com.knownassurajit.app.launcher.voidlauncher

import android.app.Application
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.util.Log
import android.view.Gravity
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.knownassurajit.app.launcher.voidlauncher.data.HomeAppsCap
import com.knownassurajit.app.launcher.voidlauncher.data.HomescreenPreferences
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs
import com.knownassurajit.app.launcher.voidlauncher.data.Prefs.SwipeAction
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeMath
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeResult
import com.knownassurajit.app.launcher.voidlauncher.helper.ScreenTimeSource
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeStyle
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.HomeTextColor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.TemporalAccessor
import java.util.Locale

@Immutable
data class HomeClockState(
    val currentTime: String = "",
    val currentDate: String = "",
    val batteryLevel: Int = 100,
    val screenTime: String = "",
)

@Immutable
data class MainUiState(
    val currentTime: String = "",
    val currentDate: String = "",
    val batteryLevel: Int = 100,
    val screenTime: String = "",
    val homeApps: List<HomeApp> = emptyList(),
    val clockHorizontalAlignment: Int = Gravity.START,
    val clockVerticalAlignment: Int = Gravity.BOTTOM,
    val appHorizontalAlignment: Int = Gravity.START,
    val appVerticalAlignment: Int = Gravity.BOTTOM,
    val showClock: Boolean = true,
    val showDate: Boolean = true,
    val showScreenTime: Boolean = true,
    val showHomeApps: Boolean = true,
    val showStatusBar: Boolean = false,
    val homeAppsCount: Int = HomeAppsCap.DEFAULT,
    val leftSwipeAction: String = SwipeAction.WIDGETS,
    val rightSwipeAction: String = SwipeAction.NOTIFICATION_SUMMARY,
    val clockSectionWeight: Float = 0.35f,
    val clockSizeScale: Float = 1.0f,
    val dateSizeScale: Float = 1.0f,
    val screenTimeSizeScale: Float = 1.0f,
    val homeSectionOrder: String = "clock_first",
    val homeTextSizeScale: Float = 1.0f,
    val appDrawerTextSizeScale: Float = 1.0f,
    val appSpacingDp: Float = 16f,
    val enableGestures: Boolean = true,
    val enableSwipeDownNotifications: Boolean = true,
    val appFont: String = "google_sans",
    val use24HourClock: Boolean = false,
    val showSeconds: Boolean = false,
    val animationSpeed: String = Prefs.AnimationSpeed.STANDARD,
    val contentSwipeToBack: Boolean = true,
    val privateSpacePlacement: String = Prefs.PrivateSpacePlacement.BOTTOM,
    val clockOpacity: Float = HomeStyle.MAX_OPACITY,
    val homeAppsOpacity: Float = HomeStyle.MAX_OPACITY,
    val clockColor: String = HomeTextColor.Default.key,
    val homeAppsColor: String = HomeTextColor.Default.key,
    val clockFontWeight: Int = HomeStyle.DEFAULT_CLOCK_WEIGHT,
    val homeAppsFontWeight: Int = HomeStyle.DEFAULT_APP_WEIGHT,
    val homeSidePaddingDp: Float = HomeStyle.DEFAULT_SIDE_PADDING_DP,
    val showAppScreenTime: Boolean = true,
)

/** Copies every Home setting from [hs]; the one mapping shared by the change listener and [MainUiViewModel.refreshFromPrefs]. */
internal fun MainUiState.withHomescreenPreferences(hs: HomescreenPreferences): MainUiState =
    copy(
        clockHorizontalAlignment = hs.clockHorizontalAlignment,
        clockVerticalAlignment = hs.clockVerticalAlignment,
        appHorizontalAlignment = hs.appHorizontalAlignment,
        appVerticalAlignment = hs.appVerticalAlignment,
        showClock = hs.showClock,
        showDate = hs.showDate,
        showScreenTime = hs.showScreenTime,
        showHomeApps = hs.showHomeApps,
        homeAppsCount = hs.maxApps,
        showStatusBar = hs.showStatusBar,
        leftSwipeAction = hs.leftSwipeAction,
        rightSwipeAction = hs.rightSwipeAction,
        clockSectionWeight = hs.clockSectionWeight,
        clockSizeScale = hs.clockSizeScale,
        dateSizeScale = hs.dateSizeScale,
        screenTimeSizeScale = hs.screenTimeSizeScale,
        homeSectionOrder = hs.homeSectionOrder,
        homeTextSizeScale = hs.homeTextSizeScale,
        appDrawerTextSizeScale = hs.appDrawerTextSizeScale,
        appSpacingDp = hs.appSpacingDp,
        enableGestures = hs.enableGestures,
        enableSwipeDownNotifications = hs.enableSwipeDownNotifications,
        appFont = hs.appFont,
        use24HourClock = hs.use24HourClock,
        showSeconds = hs.showSeconds,
        animationSpeed = hs.animationSpeed,
        contentSwipeToBack = hs.contentSwipeToBack,
        privateSpacePlacement = hs.privateSpacePlacement,
        clockOpacity = hs.clockOpacity,
        homeAppsOpacity = hs.homeAppsOpacity,
        clockColor = hs.clockColor,
        homeAppsColor = hs.homeAppsColor,
        clockFontWeight = hs.clockFontWeight,
        homeAppsFontWeight = hs.homeAppsFontWeight,
        homeSidePaddingDp = hs.homeSidePaddingDp,
        showAppScreenTime = hs.showAppScreenTime,
    )

@Immutable
data class HomeApp(
    val position: Int,
    val label: String,
    val packageName: String,
    val activityClassName: String?,
    val userString: String,
    val isShortcut: Boolean = false,
    val shortcutId: String = "",
)

private data class ClockFormatConfig(
    val use24HourClock: Boolean,
    val showSeconds: Boolean,
)

/**
 * UI-state ViewModel. Exposes [uiState] for Home layout/preferences/apps and [clockState] for
 * high-frequency clock, date, battery, and screen-time updates so clock ticks do not recompose
 * the activity or Home app list.
 *
 * App-launching and persistence side effects live in [MainViewModel].
 */
@OptIn(ExperimentalCoroutinesApi::class)
class MainUiViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val appContext = application.applicationContext
    private val prefs = Prefs.get(appContext)
    private val screenTimeSource = ScreenTimeSource(appContext)

    private val _uiState: MutableStateFlow<MainUiState>
    val uiState: StateFlow<MainUiState>

    private val _clockState: MutableStateFlow<HomeClockState>
    val clockState: StateFlow<HomeClockState>

    private val timeBroadcastEpoch = MutableStateFlow(0L)

    private val batteryReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 100) ?: 100
                _clockState.update { it.copy(batteryLevel = level) }
            }
        }

    private val timeChangeReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context?,
                intent: Intent?,
            ) {
                timeBroadcastEpoch.update { it + 1L }
            }
        }

    init {
        val initialPrefs = prefs.homescreenPreferences.value
        val initialApps = loadHomeApps(initialPrefs.maxApps)
        _uiState =
            MutableStateFlow(
                MainUiState().withHomescreenPreferences(initialPrefs).copy(homeApps = initialApps),
            )
        uiState = _uiState.asStateFlow()

        val initialNow = ZonedDateTime.now()
        val initialLocale = Locale.getDefault()
        _clockState =
            MutableStateFlow(
                HomeClockState(
                    currentTime = formatTime(initialNow, initialPrefs.use24HourClock, initialPrefs.showSeconds, initialLocale),
                    currentDate = formatDate(initialNow, initialLocale),
                ),
            )
        clockState = _clockState.asStateFlow()

        val hasClockSubscribers =
            _clockState.subscriptionCount
                .map { it > 0 }
                .distinctUntilChanged()

        val clockFormats =
            _uiState
                .map { ClockFormatConfig(it.use24HourClock, it.showSeconds) }
                .distinctUntilChanged()

        val showScreenTimeFlow =
            _uiState
                .map { it.showScreenTime }
                .distinctUntilChanged()

        // Smart clock ticker: paused when clockState has no active subscribers; restarts immediately on
        // re-subscribe, format toggle, or system time/timezone/date change.
        viewModelScope.launch {
            combine(
                hasClockSubscribers,
                clockFormats,
                timeBroadcastEpoch,
            ) { active, config, _ ->
                active to config
            }.collectLatest { (active, config) ->
                if (!active) return@collectLatest
                var lastFormattedDate: LocalDate? = null
                var lastLocale: Locale? = null
                var forceDateRefresh = true
                while (isActive) {
                    val now = ZonedDateTime.now()
                    val locale = Locale.getDefault()
                    val timeStr = formatTime(now, config.use24HourClock, config.showSeconds, locale)
                    val today = now.toLocalDate()
                    val dateStr =
                        if (forceDateRefresh || today != lastFormattedDate || locale != lastLocale) {
                            lastFormattedDate = today
                            lastLocale = locale
                            forceDateRefresh = false
                            formatDate(now, locale)
                        } else {
                            null
                        }
                    _clockState.update { prev ->
                        prev.copy(
                            currentTime = timeStr,
                            currentDate = dateStr ?: prev.currentDate,
                        )
                    }
                    delay(computeNextClockDelayMillis(now, config.showSeconds))
                }
            }
        }

        // Screen time polling: paused when clockState has no active subscribers or screen time is off.
        viewModelScope.launch {
            combine(
                hasClockSubscribers,
                showScreenTimeFlow,
            ) { active, showScreenTime ->
                active && showScreenTime
            }.distinctUntilChanged()
                .collectLatest { shouldPoll ->
                    if (!shouldPoll) return@collectLatest
                    while (isActive) {
                        loadScreenTime()
                        delay(SCREEN_TIME_POLL_INTERVAL_MS)
                    }
                }
        }

        // Register battery receiver
        try {
            ContextCompat.registerReceiver(
                appContext,
                batteryReceiver,
                IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (e: Exception) {
            Log.w(TAG, "battery_receiver_register_failed reason=${e.javaClass.simpleName}")
        }

        // Register system time/timezone/date change receiver
        try {
            val timeFilter =
                IntentFilter().apply {
                    addAction(Intent.ACTION_TIME_CHANGED)
                    addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    addAction(Intent.ACTION_DATE_CHANGED)
                }
            ContextCompat.registerReceiver(
                appContext,
                timeChangeReceiver,
                timeFilter,
                ContextCompat.RECEIVER_NOT_EXPORTED,
            )
        } catch (e: Exception) {
            Log.w(TAG, "time_receiver_register_failed reason=${e.javaClass.simpleName}")
        }

        // Observe pref changes — skip duplicate emission of initial value
        viewModelScope.launch {
            var lastAppliedPrefs = initialPrefs
            var lastMaxApps = initialPrefs.maxApps
            var lastHomeAppsVersion = initialPrefs.homeAppsVersion
            prefs.homescreenPreferences
                .collect { hsPrefs ->
                    if (hsPrefs == lastAppliedPrefs) return@collect
                    lastAppliedPrefs = hsPrefs
                    val reloadApps =
                        hsPrefs.homeAppsVersion != lastHomeAppsVersion ||
                            HomeAppsCap.shouldReloadHomeApps(lastMaxApps, hsPrefs.maxApps)
                    lastMaxApps = hsPrefs.maxApps
                    lastHomeAppsVersion = hsPrefs.homeAppsVersion
                    val apps = if (reloadApps) loadHomeApps(hsPrefs.maxApps) else _uiState.value.homeApps
                    _uiState.update { it.withHomescreenPreferences(hsPrefs).copy(homeApps = apps) }
                }
        }
    }

    private fun loadHomeApps(count: Int): List<HomeApp> {
        val apps = mutableListOf<HomeApp>()
        val limit = count.coerceIn(0, 10)
        for (i in 1..limit) {
            val name = prefs.getAppName(i)
            if (name.isNotBlank()) {
                apps.add(
                    HomeApp(
                        position = i,
                        label = name,
                        packageName = prefs.getAppPackage(i),
                        activityClassName = prefs.getAppActivityClassName(i),
                        userString = prefs.getAppUser(i),
                        isShortcut = prefs.getIsShortcut(i),
                        shortcutId = prefs.getShortcutId(i),
                    ),
                )
            }
        }
        return apps
    }

    fun refreshFromPrefs() {
        val hsPrefs = prefs.currentHomescreenPreferences()
        val apps = loadHomeApps(hsPrefs.maxApps.coerceIn(0, 10))
        _uiState.update { it.withHomescreenPreferences(hsPrefs).copy(homeApps = apps) }
    }

    /**
     * Reads today's total off the main thread. Nothing is queried while the feature is off, and the
     * total is the sum of the per-app figures the app library shows (see [ScreenTimeSource]).
     */
    private suspend fun loadScreenTime() {
        if (!prefs.showScreenTimeWidget) return
        val text =
            withContext(Dispatchers.IO) {
                val value =
                    when (val result = screenTimeSource.loadToday()) {
                        ScreenTimeResult.PermissionRequired -> appContext.getString(R.string.screen_time_permission_required)
                        ScreenTimeResult.Unavailable -> appContext.getString(R.string.screen_time_data_unavailable)
                        is ScreenTimeResult.Usage ->
                            if (result.totalMillis >
                                0L
                            ) {
                                ScreenTimeMath.hoursMinutes(result.totalMillis)
                            } else {
                                appContext.getString(R.string.screen_time_none)
                            }
                    }
                appContext.getString(R.string.screen_time_line, value)
            }
        _clockState.update { it.copy(screenTime = text) }
    }

    override fun onCleared() {
        try {
            appContext.unregisterReceiver(batteryReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "battery_receiver_unregister_failed reason=${e.javaClass.simpleName}")
        }
        try {
            appContext.unregisterReceiver(timeChangeReceiver)
        } catch (e: Exception) {
            Log.w(TAG, "time_receiver_unregister_failed reason=${e.javaClass.simpleName}")
        }
        super.onCleared()
    }

    internal companion object {
        private const val TAG = "MainUiViewModel"
        private const val SCREEN_TIME_POLL_INTERVAL_MS = 60_000L

        private val timeFormat12 = DateTimeFormatter.ofPattern("h:mm a")
        private val timeFormat24 = DateTimeFormatter.ofPattern("HH:mm")
        private val timeFormat12Seconds = DateTimeFormatter.ofPattern("h:mm:ss a")
        private val timeFormat24Seconds = DateTimeFormatter.ofPattern("HH:mm:ss")
        private val dateFormat = DateTimeFormatter.ofPattern("EEE, d MMM")

        internal fun formatTime(
            now: TemporalAccessor,
            use24HourClock: Boolean,
            showSeconds: Boolean,
            locale: Locale = Locale.getDefault(),
        ): String {
            val formatter =
                when {
                    use24HourClock && showSeconds -> timeFormat24Seconds
                    use24HourClock -> timeFormat24
                    showSeconds -> timeFormat12Seconds
                    else -> timeFormat12
                }
            val formatted = formatter.withLocale(locale).format(now)
            return if (use24HourClock) formatted else formatted.uppercase(locale)
        }

        internal fun formatDate(
            now: TemporalAccessor,
            locale: Locale = Locale.getDefault(),
        ): String = dateFormat.withLocale(locale).format(now).uppercase(locale)

        internal fun computeNextClockDelayMillis(
            now: ZonedDateTime,
            showSeconds: Boolean,
        ): Long {
            val millisIntoSecond = now.nano / 1_000_000L
            val delayMs =
                if (showSeconds) {
                    1_000L - millisIntoSecond
                } else {
                    (60 - now.second) * 1_000L - millisIntoSecond
                }
            return delayMs.coerceAtLeast(1L)
        }
    }
}
