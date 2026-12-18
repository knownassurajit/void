package com.knownassurajit.app.launcher.voidlauncher.ui.screen

import android.app.Application
import android.app.Notification
import android.service.notification.StatusBarNotification
import android.util.Log
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.app.NotificationCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.knownassurajit.app.launcher.voidlauncher.LocalFixedStatusBarHeight
import com.knownassurajit.app.launcher.voidlauncher.R
import com.knownassurajit.app.launcher.voidlauncher.data.AppNotificationSummary
import com.knownassurajit.app.launcher.voidlauncher.data.NotificationGroup
import com.knownassurajit.app.launcher.voidlauncher.helper.FeatureAvailability
import com.knownassurajit.app.launcher.voidlauncher.helper.LocalNotificationSummarizer
import com.knownassurajit.app.launcher.voidlauncher.helper.NotificationService
import com.knownassurajit.app.launcher.voidlauncher.ui.components.DismissibleCard
import com.knownassurajit.app.launcher.voidlauncher.ui.components.NotificationAccessPrompt
import com.knownassurajit.app.launcher.voidlauncher.ui.components.NotificationCard
import com.knownassurajit.app.launcher.voidlauncher.ui.components.PanelMessage
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidPanelTitle
import com.knownassurajit.app.launcher.voidlauncher.ui.components.VoidSectionDivider
import com.knownassurajit.app.launcher.voidlauncher.ui.components.panelTitlePadding
import com.knownassurajit.app.launcher.voidlauncher.ui.components.rememberNotificationAccess
import com.knownassurajit.app.launcher.voidlauncher.ui.components.screenBackSwipe
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidAppTheme
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.VoidDimens
import com.knownassurajit.app.launcher.voidlauncher.ui.theme.withTabularFigures
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// ── ViewModel ──

@OptIn(FlowPreview::class)
class NotificationSummaryViewModel internal constructor(
    application: Application,
    private val notificationsFlow: Flow<List<NotificationGroup>>,
    private val summarizer: LocalNotificationSummarizer,
    private val dismissPackageAction: (String) -> Unit,
    private val computeDispatcher: CoroutineDispatcher,
    private val debounceMs: Long,
    private val groupTextExtractor: (NotificationGroup) -> List<String>,
    private val groupKeyExtractor: (NotificationGroup) -> Set<String>,
    private val summarizeAction: suspend (List<String>) -> String? = summarizer::summarize,
) : AndroidViewModel(application) {
    constructor(application: Application) : this(
        application = application,
        notificationsFlow = NotificationService.notificationsState,
        summarizer = LocalNotificationSummarizer(),
        dismissPackageAction = NotificationService::dismissNotificationsForPackage,
        computeDispatcher = Dispatchers.Default,
        debounceMs = SUMMARY_DEBOUNCE_MS,
        groupTextExtractor = { group -> extractNotificationTexts(group.notifications) },
        groupKeyExtractor = { group -> group.notifications.mapTo(mutableSetOf()) { it.key } },
    )

    internal companion object {
        private const val TAG = "NotificationSummaryVM"
        internal const val SUMMARY_DEBOUNCE_MS = 250L
    }

    private data class DismissedSnapshot(
        val latestTimestamp: Long,
        val keys: Set<String>,
    )

    private val dismissMutex = Mutex()
    private val dismissedSnapshots = mutableMapOf<String, DismissedSnapshot>()
    private val latestGroupSnapshots = mutableMapOf<String, DismissedSnapshot>()
    private var generation = 0L

    private val _summaries = MutableStateFlow<ImmutableList<AppNotificationSummary>>(persistentListOf())
    val summaries: StateFlow<ImmutableList<AppNotificationSummary>> = _summaries.asStateFlow()

    init {
        viewModelScope.launch {
            notificationsFlow
                .onEach { groups ->
                    dismissMutex.withLock {
                        reconcileSnapshotsAndExpireDismissedLocked(groups)
                    }
                }.debounce(debounceMs)
                .collectLatest { groups ->
                    val currentGeneration: Long
                    val sortedGroups: List<NotificationGroup>
                    val batchSnapshots: List<DismissedSnapshot>
                    val loadingBatch: ImmutableList<AppNotificationSummary>
                    dismissMutex.withLock {
                        generation += 1L
                        currentGeneration = generation
                        val visibleGroups = filterSuppressedGroupsLocked(groups)
                        if (visibleGroups.isEmpty()) {
                            _summaries.value = persistentListOf()
                            return@collectLatest
                        }
                        sortedGroups = visibleGroups.sortedByDescending { it.latestTimestamp }
                        batchSnapshots =
                            sortedGroups.map { group ->
                                DismissedSnapshot(
                                    latestTimestamp = group.latestTimestamp,
                                    keys = groupKeyExtractor(group),
                                )
                            }
                        loadingBatch =
                            sortedGroups
                                .map { group ->
                                    AppNotificationSummary(
                                        packageName = group.packageName,
                                        appLabel = group.appLabel,
                                        notifications = group.notifications,
                                        latestTimestamp = group.latestTimestamp,
                                        isLoading = true,
                                    )
                                }.toImmutableList()
                        _summaries.value = loadingBatch
                    }

                    val completedBatch =
                        withContext(computeDispatcher) {
                            coroutineScope {
                                sortedGroups
                                    .zip(loadingBatch)
                                    .map { (group, summary) ->
                                        async {
                                            val texts =
                                                try {
                                                    groupTextExtractor(group)
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Log.w(TAG, "summary_extract_failed reason=${e.javaClass.simpleName}")
                                                    emptyList()
                                                }
                                            val resolvedSummary =
                                                try {
                                                    summarizeAction(texts) ?: texts.joinToString(". ")
                                                } catch (e: CancellationException) {
                                                    throw e
                                                } catch (e: Exception) {
                                                    Log.w(TAG, "summary_generation_failed reason=${e.javaClass.simpleName}")
                                                    texts.joinToString(". ")
                                                }
                                            summary.copy(
                                                summary = resolvedSummary,
                                                isLoading = false,
                                            )
                                        }
                                    }.awaitAll()
                            }
                        }

                    dismissMutex.withLock {
                        if (currentGeneration != generation) return@collectLatest
                        val finalBatch =
                            completedBatch
                                .zip(batchSnapshots)
                                .filter { (summary, batchSnapshot) ->
                                    val latest = latestGroupSnapshots[summary.packageName] ?: return@filter false
                                    if (latest.latestTimestamp != batchSnapshot.latestTimestamp || latest.keys != batchSnapshot.keys) {
                                        return@filter false
                                    }
                                    val dismissed = dismissedSnapshots[summary.packageName] ?: return@filter true
                                    hasNewNotificationActivity(summary.latestTimestamp, batchSnapshot.keys, dismissed)
                                }.map { (summary, _) -> summary }
                                .toImmutableList()
                        _summaries.value = finalBatch
                    }
                }
        }
    }

    fun dismissApp(packageName: String) {
        viewModelScope.launch {
            dismissMutex.withLock {
                val snapshot = latestGroupSnapshots[packageName]
                if (snapshot != null) {
                    dismissedSnapshots[packageName] = snapshot
                }
                _summaries.value = _summaries.value.filter { it.packageName != packageName }.toImmutableList()
            }
            dismissPackageAction(packageName)
        }
    }

    private fun reconcileSnapshotsAndExpireDismissedLocked(groups: List<NotificationGroup>) {
        val activePackages = groups.mapTo(mutableSetOf()) { it.packageName }
        dismissedSnapshots.keys.retainAll(activePackages)
        latestGroupSnapshots.clear()
        groups.forEach { group ->
            val currentKeys = groupKeyExtractor(group)
            latestGroupSnapshots[group.packageName] =
                DismissedSnapshot(
                    latestTimestamp = group.latestTimestamp,
                    keys = currentKeys,
                )
            val dismissed = dismissedSnapshots[group.packageName]
            if (dismissed != null && hasNewNotificationActivity(group.latestTimestamp, currentKeys, dismissed)) {
                dismissedSnapshots.remove(group.packageName)
            }
        }
    }

    private fun filterSuppressedGroupsLocked(groups: List<NotificationGroup>): List<NotificationGroup> =
        groups.filter { group ->
            val snapshot = dismissedSnapshots[group.packageName] ?: return@filter true
            hasNewNotificationActivity(group.latestTimestamp, groupKeyExtractor(group), snapshot)
        }

    private fun hasNewNotificationActivity(
        latestTimestamp: Long,
        currentKeys: Set<String>,
        dismissed: DismissedSnapshot,
    ): Boolean = latestTimestamp > dismissed.latestTimestamp || (currentKeys - dismissed.keys).isNotEmpty()
}

private fun extractNotificationTexts(notifications: List<StatusBarNotification>): List<String> =
    notifications.mapNotNull { sbn ->
        val notification = sbn.notification
        val extras = notification.extras

        // ── Tier 1: Try MessagingStyle extraction for conversation reconstruction ──
        val messagingText =
            try {
                val style = NotificationCompat.MessagingStyle.extractMessagingStyleFromNotification(notification)
                if (style != null) {
                    val messages = style.messages
                    if (messages.isNotEmpty()) {
                        messages.joinToString(" | ") { msg: NotificationCompat.MessagingStyle.Message ->
                            val sender = msg.person?.name ?: style.conversationTitle ?: ""
                            val text =
                                msg.text
                                    ?.toString()
                                    ?.trim()
                                    .orEmpty()
                            val mimeType = msg.dataMimeType
                            val mediaTag =
                                when {
                                    mimeType == null -> ""
                                    mimeType.startsWith("image/") -> " [Image attached]"
                                    mimeType.startsWith("video/") -> " [Video attached]"
                                    mimeType.startsWith("audio/") -> " [Audio attached]"
                                    else -> " [Media attached]"
                                }
                            if (sender.isNotBlank()) "$sender: $text$mediaTag" else "$text$mediaTag"
                        }
                    } else {
                        null
                    }
                } else {
                    null
                }
            } catch (_: Exception) {
                null
            }

        if (!messagingText.isNullOrBlank()) return@mapNotNull messagingText

        // ── Tier 2: Standard notification fields ──
        val title =
            extras
                .getCharSequence("android.title")
                ?.toString()
                ?.trim()
                .orEmpty()
        val text =
            extras
                .getCharSequence("android.text")
                ?.toString()
                ?.trim()
                .orEmpty()
        val bigText =
            extras
                .getCharSequence("android.bigText")
                ?.toString()
                ?.trim()
                .orEmpty()
        val lines =
            extras
                .getCharSequenceArray("android.textLines")
                ?.map { it.toString().trim() }
                ?.filter { it.isNotBlank() }
                .orEmpty()

        // Detect media metadata from extras — no binary processing
        val hasImage =
            extras.containsKey(Notification.EXTRA_PICTURE) ||
                notification.getLargeIcon() != null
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

// ── Screen ──

@Composable
fun NotificationSummaryScreen(
    viewModel: NotificationSummaryViewModel = viewModel(),
    onBack: () -> Unit,
) {
    if (!FeatureAvailability.isNotificationSummaryAvailable(LocalContext.current)) {
        FeatureUnavailableScreen(
            stringResource(R.string.notification_summary),
            stringResource(R.string.summary_unavailable_body),
            onBack,
        )
        return
    }

    val hasAccess = rememberNotificationAccess()
    val summaries by viewModel.summaries.collectAsStateWithLifecycle()

    NotificationSummaryContent(
        summaries = summaries,
        hasAccess = hasAccess,
        onDismiss = viewModel::dismissApp,
        onBack = onBack,
    )
}

@Composable
internal fun NotificationSummaryContent(
    summaries: ImmutableList<AppNotificationSummary>,
    hasAccess: Boolean,
    onDismiss: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalCount = remember(summaries) { summaries.sumOf { it.notifications.size } }

    Column(
        modifier =
            modifier
                .fillMaxSize()
                .padding(top = LocalFixedStatusBarHeight.current)
                .navigationBarsPadding()
                .screenBackSwipe(onBack),
    ) {
        VoidPanelTitle(
            text = stringResource(R.string.notification_summary),
            modifier = Modifier.panelTitlePadding(),
        ) {
            if (hasAccess && totalCount > 0) TotalCountPill(totalCount)
        }
        if (hasAccess) {
            Text(
                text = stringResource(R.string.notification_summary_notice),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier =
                    Modifier.padding(
                        start = VoidDimens.screenPadding,
                        end = VoidDimens.screenPadding,
                        bottom = VoidDimens.rowSpacing,
                    ),
            )
        }

        val contentModifier =
            Modifier
                .weight(1f)
                .fillMaxWidth()
        when {
            !hasAccess -> NotificationAccessPrompt(modifier = contentModifier)
            summaries.isEmpty() ->
                PanelMessage(
                    title = stringResource(R.string.summary_all_clear),
                    body = stringResource(R.string.no_summary),
                    modifier = contentModifier,
                )
            else -> {
                val listState = rememberLazyListState()
                if (listState.canScrollBackward) {
                    VoidSectionDivider(modifier = Modifier.padding(horizontal = VoidDimens.screenPadding))
                }
                SummaryList(
                    summaries = summaries,
                    listState = listState,
                    onDismiss = onDismiss,
                    modifier = contentModifier,
                )
            }
        }
    }
}

/** How many notifications the summary covers, said in words to a screen reader. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TotalCountPill(count: Int) {
    val description = pluralStringResource(R.plurals.notification_count, count, count)
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier =
            Modifier
                .padding(start = VoidDimens.rowSpacing)
                .clearAndSetSemantics { contentDescription = description },
    ) {
        Text(
            text = "$count",
            style = MaterialTheme.typography.labelLargeEmphasized.withTabularFigures(),
            modifier = Modifier.padding(horizontal = VoidDimens.widgetPickerRowGap, vertical = VoidDimens.compactSpacing),
        )
    }
}

@Composable
private fun SummaryList(
    summaries: ImmutableList<AppNotificationSummary>,
    listState: LazyListState,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val dismissLabel = stringResource(R.string.dismiss)
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = VoidDimens.screenPadding, vertical = VoidDimens.rowSpacing),
        verticalArrangement = Arrangement.spacedBy(VoidDimens.cardGap),
    ) {
        items(
            items = summaries,
            key = { it.packageName },
            contentType = { "summary_card" },
        ) { summary ->
            DismissibleCard(
                dismissLabel = dismissLabel,
                onDismiss = { onDismiss(summary.packageName) },
                modifier = Modifier.animateItem(),
            ) {
                SummaryCard(summary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SummaryCard(summary: AppNotificationSummary) {
    val relativeTime = remember(summary.latestTimestamp) { relativeTimeOf(summary.latestTimestamp) }
    NotificationCard(
        appLabel = summary.appLabel,
        count = summary.notifications.size,
        time = relativeTime,
    ) {
        if (summary.isLoading) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(VoidDimens.rowSpacing),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LoadingIndicator(modifier = Modifier.size(VoidDimens.fontStateIconSize))
                Text(
                    text = stringResource(R.string.summarizing),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            val bullets = remember(summary.summary) { SummaryBullets.parse(summary.summary) }
            when (bullets.size) {
                0 -> SummaryText(stringResource(R.string.summary_empty), muted = true)
                1 -> SummaryText(bullets.first())
                else ->
                    Column(verticalArrangement = Arrangement.spacedBy(VoidDimens.compactSpacing)) {
                        bullets.forEach { bullet -> SummaryText(stringResource(R.string.summary_bullet, bullet)) }
                    }
            }
        }
    }
}

@Composable
private fun SummaryText(
    text: String,
    muted: Boolean = false,
) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = if (muted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
    )
}

/** Splits a summary into its points: one per line, without the bullet a model or the fallback put in front. */
internal object SummaryBullets {
    /** A bullet, star or hyphen that starts a line and stands alone: followed by space or nothing ("Re-sent" keeps its hyphen). */
    private val marker = Regex("""^[•*-](\s+|$)""")

    fun parse(text: String?): List<String> =
        text
            .orEmpty()
            .lines()
            .map { line -> line.trim().replaceFirst(marker, "").trim() }
            .filter { it.isNotBlank() }
}

@Preview(showBackground = true)
@Composable
private fun NotificationSummaryContentPreview() {
    VoidAppTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NotificationSummaryContent(
                summaries =
                    persistentListOf(
                        AppNotificationSummary(
                            packageName = "com.example.chat",
                            appLabel = "Messages",
                            notifications = emptyList(),
                            summary = "• Alex: Dinner moved to 7 pm\n• Sam: Sent the address",
                            latestTimestamp = System.currentTimeMillis() - 120_000L,
                            isLoading = false,
                        ),
                        AppNotificationSummary(
                            packageName = "com.example.mail",
                            appLabel = "Mail",
                            notifications = emptyList(),
                            latestTimestamp = System.currentTimeMillis() - 600_000L,
                            isLoading = true,
                        ),
                    ),
                hasAccess = true,
                onDismiss = {},
                onBack = {},
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun NotificationSummaryAllClearPreview() {
    VoidAppTheme(dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            NotificationSummaryContent(
                summaries = persistentListOf(),
                hasAccess = true,
                onDismiss = {},
                onBack = {},
            )
        }
    }
}
