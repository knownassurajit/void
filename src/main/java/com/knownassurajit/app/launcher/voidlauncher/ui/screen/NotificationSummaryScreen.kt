package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import android.app.Notification
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat
import android.text.format.DateUtils
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.knownassurajit.app.launcher.voidlauncher.data.AppNotificationSummary
import com.knownassurajit.app.launcher.voidlauncher.data.db.NotificationSummaryEntity
import com.knownassurajit.app.launcher.voidlauncher.data.db.VoidDatabase
import com.knownassurajit.app.launcher.voidlauncher.helper.AiSummarizer
import com.knownassurajit.app.launcher.voidlauncher.helper.NotificationService
import com.knownassurajit.app.launcher.voidlauncher.helper.SyncLogStatus
import com.knownassurajit.app.launcher.voidlauncher.helper.VoidSyncLogger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.layout.navigationBarsPadding
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import kotlin.math.abs

// ── Cache & ViewModel ──

internal object NotificationSummaryCache {
    data class CachedSummary(
        val fingerprint: String,
        val aiSummary: String,
    )

    private val entries = HashMap<String, CachedSummary>()

    fun fingerprintFromEntries(items: List<Pair<String, Long>>): String =
        items.joinToString(separator = "|") { (key, postTime) -> "${key.length}:$key@$postTime" }

    fun fingerprintFor(notifications: List<StatusBarNotification>): String =
        fingerprintFromEntries(notifications.map { it.key to it.postTime })

    @Synchronized
    fun get(packageName: String, fingerprint: String): String? {
        val entry = entries[packageName] ?: return null
        return if (entry.fingerprint == fingerprint) entry.aiSummary else null
    }

    @Synchronized
    fun put(packageName: String, fingerprint: String, aiSummary: String) {
        entries[packageName] = CachedSummary(fingerprint = fingerprint, aiSummary = aiSummary)
    }

    @Synchronized
    fun remove(packageName: String) {
        entries.remove(packageName)
    }

    @Synchronized
    fun evictMissing(activePackages: Set<String>) {
        entries.keys.retainAll(activePackages)
    }

    @Synchronized
    fun containsPackage(packageName: String): Boolean = entries.containsKey(packageName)

    @Synchronized
    fun size(): Int = entries.size

    @Synchronized
    fun clear() {
        entries.clear()
    }
}

internal data class ResolvedSummaryEntry<T>(
    val item: T,
    val fingerprint: String,
    val cachedSummary: String?,
)

internal fun <T> resolveSummariesWithCache(
    groups: List<T>,
    packageSelector: (T) -> String,
    fingerprintSelector: (T) -> String,
    cache: NotificationSummaryCache = NotificationSummaryCache,
): List<ResolvedSummaryEntry<T>> {
    val activePackages = groups.mapTo(HashSet(groups.size), packageSelector)
    cache.evictMissing(activePackages)
    return groups.map { group ->
        val pkg = packageSelector(group)
        val fp = fingerprintSelector(group)
        ResolvedSummaryEntry(
            item = group,
            fingerprint = fp,
            cachedSummary = cache.get(pkg, fp),
        )
    }
}

class NotificationSummaryViewModel(application: Application) : AndroidViewModel(application) {
    companion object {
        private const val TAG = "NotificationSummaryVM"
        private const val SUMMARY_DEBOUNCE_MS = 250L
    }

    private val summarizer = AiSummarizer(application.applicationContext)
    private val summaryJobs = mutableMapOf<String, Job>()
    private var generation = 0L

    private val _summaries = MutableStateFlow<List<AppNotificationSummary>>(emptyList())
    val summaries: StateFlow<List<AppNotificationSummary>> = _summaries.asStateFlow()

    private val _isAiAvailable = MutableStateFlow<Boolean?>(null)
    val isAiAvailable: StateFlow<Boolean?> = _isAiAvailable.asStateFlow()

    private val summaryDao = runCatching { VoidDatabase.get(application.applicationContext).notificationSummaryDao() }.getOrNull()

    init {
        viewModelScope.launch(Dispatchers.IO) {
            summaryDao?.observeAll()?.collect { rows ->
                rows.forEach { row ->
                    NotificationSummaryCache.put(row.packageName, row.fingerprint, row.aiSummary)
                }
            }
        }

        viewModelScope.launch {
            _isAiAvailable.value = summarizer.isAvailable()
        }

        viewModelScope.launch {
            NotificationService.notificationsState.collect { groups ->
                generation += 1
                val currentGeneration = generation
                val sortedGroups = groups.sortedByDescending { it.latestTimestamp }
                val activePackages = sortedGroups.mapTo(HashSet(sortedGroups.size)) { it.packageName }
                summaryJobs.keys.filter { it !in activePackages }.forEach { pkg ->
                    summaryJobs.remove(pkg)?.cancel()
                }

                val resolved = resolveSummariesWithCache(
                    groups = sortedGroups,
                    packageSelector = { it.packageName },
                    fingerprintSelector = { NotificationSummaryCache.fingerprintFor(it.notifications) },
                )

                val summaryList = resolved.map { entry ->
                    val group = entry.item
                    val cached = entry.cachedSummary
                    if (cached != null) {
                        summaryJobs.remove(group.packageName)?.cancel()
                    }
                    AppNotificationSummary(
                        packageName = group.packageName,
                        appLabel = group.appLabel,
                        notifications = group.notifications,
                        aiSummary = cached,
                        latestTimestamp = group.latestTimestamp,
                        isLoading = cached == null,
                    )
                }

                _summaries.value = summaryList

                // Generate AI summaries in background only for uncached or changed packages
                resolved.forEach { entry ->
                    if (entry.cachedSummary != null) return@forEach
                    val group = entry.item
                    val fingerprint = entry.fingerprint
                    summaryJobs[group.packageName]?.cancel()
                    summaryJobs[group.packageName] = launch {
                        val texts = withContext(Dispatchers.Default) {
                            extractNotificationTexts(group.notifications)
                        }

                        val aiResult = summarizer.summarize(group.appLabel, texts)
                        if (currentGeneration != generation) return@launch

                        val finalSummary = aiResult ?: texts.joinToString(". ")
                        NotificationSummaryCache.put(group.packageName, fingerprint, finalSummary)
                        launch(Dispatchers.IO) {
                            runCatching {
                                summaryDao?.upsert(
                                    NotificationSummaryEntity(
                                        packageName = group.packageName,
                                        fingerprint = fingerprint,
                                        aiSummary = finalSummary,
                                        updatedAtMillis = System.currentTimeMillis(),
                                    )
                                )
                            }
                            VoidSyncLogger.record(
                                source = "notif_summary",
                                status = SyncLogStatus.UPDATED,
                                itemCount = group.notifications.size,
                            )
                        }
                        _summaries.value = _summaries.value.map { current ->
                            if (current.packageName == group.packageName) {
                                current.copy(
                                    aiSummary = finalSummary,
                                    isLoading = false,
                                )
                            } else {
                                current
                            }
                        }
                    }
                }
            }
        }
    }

    fun dismissApp(packageName: String) {
        summaryJobs.remove(packageName)?.cancel()
        NotificationSummaryCache.remove(packageName)
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { summaryDao?.delete(packageName) }
        }
        NotificationService.dismissNotificationsForPackage(packageName)
        _summaries.value = _summaries.value.filter { it.packageName != packageName }
    }

    private fun extractNotificationTexts(notifications: List<android.service.notification.StatusBarNotification>): List<String> {
        return notifications.mapNotNull { sbn ->
            val notification = sbn.notification
            val extras = notification.extras

            // ── Tier 1: Try MessagingStyle extraction for conversation reconstruction ──
            val messagingText = try {
                val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
                if (style != null) {
                    val messages = style.messages
                    if (messages.isNotEmpty()) {
                        messages.joinToString(" | ") { msg: NotificationCompat.MessagingStyle.Message ->
                            val sender = msg.person?.name ?: style.conversationTitle ?: ""
                            val text = msg.text?.toString()?.trim().orEmpty()
                            val mimeType = msg.dataMimeType
                            val mediaTag = when {
                                mimeType == null -> ""
                                mimeType.startsWith("image/") -> " [Image attached]"
                                mimeType.startsWith("video/") -> " [Video attached]"
                                mimeType.startsWith("audio/") -> " [Audio attached]"
                                else -> " [Media attached]"
                            }
                            if (sender.isNotBlank()) "$sender: $text$mediaTag" else "$text$mediaTag"
                        }
                    } else null
                } else null
            } catch (_: Exception) { null }

            if (!messagingText.isNullOrBlank()) return@mapNotNull messagingText

            // ── Tier 2: Standard notification fields ──
            val title = extras.getCharSequence("android.title")?.toString()?.trim().orEmpty()
            val text = extras.getCharSequence("android.text")?.toString()?.trim().orEmpty()
            val bigText = extras.getCharSequence("android.bigText")?.toString()?.trim().orEmpty()
            val lines = extras.getCharSequenceArray("android.textLines")
                ?.map { it.toString().trim() }
                ?.filter { it.isNotBlank() }
                .orEmpty()

            // Detect media metadata from extras — no binary processing
            val hasImage = extras.containsKey(Notification.EXTRA_PICTURE) ||
                           extras.containsKey(Notification.EXTRA_LARGE_ICON)
            val mediaTag = if (hasImage) " [Image attached]" else ""

            when {
                title.isNotBlank() && bigText.isNotBlank() -> "$title: $bigText$mediaTag"
                title.isNotBlank() && text.isNotBlank() -> "$title: $text$mediaTag"
                bigText.isNotBlank() -> "$bigText$mediaTag"
                text.isNotBlank() -> "$text$mediaTag"
                lines.isNotEmpty() -> lines.joinToString(" • ") + mediaTag
                title.isNotBlank() -> "$title$mediaTag"
                else -> null
            }
        }
    }
}

// ── Screen ──

@Composable
fun NotificationSummaryScreen(
    viewModel: NotificationSummaryViewModel = viewModel(),
    onBack: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val featureAvailable = remember(context) { FeatureAvailability.isNotificationSummaryAvailable(context) }
    if (!featureAvailable) {
        FeatureUnavailableScreen(
            "Notification Summary",
            "AI notification summary is unavailable on this device. Check notification listener access and on-device AI support.",
            onBack
        )
        return
    }

    val summaries by viewModel.summaries.collectAsState()
    val aiAvailable by viewModel.isAiAvailable.collectAsState()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = LocalFixedStatusBarHeight.current)
            .navigationBarsPadding()
            .screenBackSwipe(onBack)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Notification Summary",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Medium
            )
            // Total notification count badge
            val totalCount = summaries.sumOf { it.notifications.size }
            if (totalCount > 0) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }

        if (aiAvailable == false) {
            Text(
                text = "On-device AI summary is not available on this device. Displaying raw notification content.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 20.dp),
            color = MaterialTheme.colorScheme.outlineVariant
        )

        if (summaries.isEmpty()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "All clear",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "No pending notifications to summarize",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(
                    items = summaries,
                    key = { it.packageName }
                ) { summary ->
                    val dismissState = rememberSwipeToDismissBoxState(
                        confirmValueChange = { value ->
                            if (value != SwipeToDismissBoxValue.Settled) {
                                viewModel.dismissApp(summary.packageName)
                                true
                            } else false
                        }
                    )

                    SwipeToDismissBox(
                        state = dismissState,
                        backgroundContent = {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp),
                                contentAlignment = Alignment.CenterEnd
                            ) {
                                Text(
                                    text = "Dismiss",
                                    color = MaterialTheme.colorScheme.error,
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    ) {
                        SummaryCard(summary)
                    }
                }
            }
        }
    } // Column
    } // Box
}

@Composable
private fun SummaryCard(summary: AppNotificationSummary) {
    val relativeTime = remember(summary.latestTimestamp) {
        DateUtils.getRelativeTimeSpanString(
            summary.latestTimestamp,
            System.currentTimeMillis(),
            DateUtils.MINUTE_IN_MILLIS,
            DateUtils.FORMAT_ABBREV_RELATIVE
        ).toString()
    }

    OutlinedCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // App header with notification count badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = summary.appLabel,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    // Notification count badge
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.secondaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${summary.notifications.size}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
                Text(
                    text = relativeTime,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // AI Summary or loading
            if (summary.isLoading) {
                Text(
                    text = "Summarizing notifications...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                )
            } else {
                val summaryText = summary.aiSummary ?: "No summary available"
                // Parse bullets: split on "• " or "* " line markers
                val bullets = summaryText
                    .split("\n")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .map { line ->
                        line.removePrefix("• ").removePrefix("* ").removePrefix("- ").trim()
                    }
                    .filter { it.isNotBlank() }

                if (bullets.size > 1) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        bullets.forEach { bullet ->
                            Text(
                                text = "• $bullet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                } else {
                    Text(
                        text = summaryText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }
    }
}
