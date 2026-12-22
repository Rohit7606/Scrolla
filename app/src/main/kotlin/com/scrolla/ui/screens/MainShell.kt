package com.scrolla.ui.screens
import kotlinx.parcelize.Parcelize
import kotlin.math.roundToInt
import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import android.provider.Settings
import com.scrolla.device.BatteryWhitelistHelper
import android.net.Uri
import android.os.Parcelable
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Insights
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.draw.clip
import com.scrolla.ui.components.bounceClick
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scrolla.model.DistanceFormatter
import com.scrolla.update.UpdateCheck
import com.scrolla.ui.ScrollaGraph
import com.scrolla.ui.ScrollaMessages
import androidx.compose.runtime.rememberCoroutineScope
import com.scrolla.share.RecapCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import com.scrolla.ui.components.RefreshOnResume
import com.scrolla.ui.components.rememberTapHaptic
import com.scrolla.ui.theme.ScrollaType
import com.scrolla.ui.theme.scrollaColors

sealed class ScreenRoute : Parcelable {
    @Parcelize object MainTabs : ScreenRoute()
    @Parcelize object Settings : ScreenRoute()
    @Parcelize object PersonalRecords : ScreenRoute()
    @Parcelize object HallOfFame : ScreenRoute()
    @Parcelize object ManageGroups : ScreenRoute()
    @Parcelize object JoinGroup : ScreenRoute()
    @Parcelize object CreateGroup : ScreenRoute()
    @Parcelize object WeeklyRecap : ScreenRoute()
    @Parcelize object AppBreakdown : ScreenRoute()
    @Parcelize object Privacy : ScreenRoute()
}

/**
 * Primary destinations for Scrolla's Navigation Bar.
 */
private data class Destination(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val contentDescription: String
)

// "Board" was an abbreviation nobody says out loud, and Home/Board/
// Insights/Profile mixed three registers. These are the four things the
// user actually came for.
private val destinations = listOf(
    Destination("Today", Icons.Filled.Home, Icons.Outlined.Home, "Today, Tab 1 of 4"),
    Destination("Group", Icons.Filled.BarChart, Icons.Outlined.BarChart, "Group leaderboard, Tab 2 of 4"),
    Destination("Insights", Icons.Filled.Insights, Icons.Outlined.Insights, "Insights, Tab 3 of 4"),
    Destination("You", Icons.Filled.Person, Icons.Outlined.Person, "Your profile, Tab 4 of 4")
)

@Composable
fun MainShell(
    modifier: Modifier = Modifier,
    /** Signing out clears the Firebase session; without this the shell stayed on
     *  screen showing a logged-in UI backed by a dead session. */
    onSignedOut: () -> Unit = {},
    /** A group code from an invite link, or null. See [GroupDeepLink]. */
    inviteCode: String? = null,
    /** Called once the invite has been opened, so the same link cannot reopen
     *  the join screen every time the activity is recreated — a rotation would
     *  otherwise throw the user back into a join they had already finished. */
    onInviteConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    // Outlives the tap but not the screen: a share cancelled by
    // navigating away should stop, not finish into a dead context.
    val shareScope = rememberCoroutineScope()
    var routeStack by rememberSaveable { mutableStateOf(listOf<ScreenRoute>(ScreenRoute.MainTabs)) }

    // An invite link lands the user on the join screen with the code already in
    // it. Keyed on the code so a second, different invite still opens, and
    // consumed immediately so it fires once rather than on every recomposition.
    var pendingInvite by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(inviteCode) {
        if (inviteCode != null) {
            pendingInvite = inviteCode
            routeStack = routeStack + ScreenRoute.JoinGroup
            onInviteConsumed()
        }
    }
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    // Survives rotation so a freshly created code is never lost before it is shared.
    var createdGroupCode by rememberSaveable { mutableStateOf<String?>(null) }

    // S2.3 — sync on the interval timer for as long as the shell is composed,
    // and again whenever the app returns to foreground.
    val syncViewModel: SyncViewModel = viewModel()
    LaunchedEffect(Unit) { syncViewModel.runPeriodicSync() }
    RefreshOnResume { syncViewModel.syncNow("foreground") }

    val currentRoute = routeStack.last()

    val navigateTo: (ScreenRoute) -> Unit = { route ->
        routeStack = routeStack + route
    }
    val popBackStack: () -> Unit = {
        if (routeStack.size > 1) {
            routeStack = routeStack.dropLast(1)
        }
    }

    // Handle physical/system back button
    BackHandler(enabled = routeStack.size > 1) {
        popBackStack()
    }

    // The host sits above AnimatedContent rather than inside MainTabsScreen's
    // Scaffold, so a message raised on a detail screen (Settings, Hall of Fame,
    // the group flows) is still shown. Inside the tab Scaffold it would only
    // ever appear on the four main tabs.
    val snackbarHostState = androidx.compose.runtime.remember { SnackbarHostState() }
    LaunchedEffect(Unit) {
        ScrollaMessages.messages.collect { message ->
            val result = snackbarHostState.showSnackbar(
                message = message.text,
                actionLabel = message.actionLabel,
                withDismissAction = message.actionLabel == null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) message.action?.invoke()
        }
    }

    // Tracking-off banner (P2.12), asked of the system rather than of Room.
    //
    // This read the health row until 2026-09-06, when that row was caught
    // claiming isServiceRunning = 1 and isAccessibilityServiceEnabled = 1 on a
    // device that reported accessibility_enabled = 0 and Bound services:{}. A
    // package replace kills the process without onDestroy, so nothing writes
    // false, and the only re-check ran on MainActivity resume — leaving the app
    // silently reassuring between a rebuild and the next foreground.
    //
    // A banner that exists to say "nothing is being recorded" must never be
    // hidden by a stale cache, so it asks AccessibilityManager directly. See
    // rememberAccessibilityEnabled.
    val accessibilityEnabled by rememberAccessibilityEnabled()
    val trackingOff = !accessibilityEnabled

    // The other outage — the switch is on, but the process was killed and
    // nothing has been recorded since. Room is the right source here, unlike the
    // banner above: this asks "when did we last record anything", which is a
    // fact about our own history rather than about current system state.
    //
    // Read only for lastEventTimestamp. Note the Flow cannot emit while tracking
    // is dead, because emissions come from flushes — so this is evaluated at
    // composition, which is exactly when the user has opened the app to look.
    val serviceHealth by ScrollaGraph.scrollRepository.observeServiceHealth()
        .collectAsState(initial = null)

    val gapHours = serviceHealth?.let { health ->
        val now = System.currentTimeMillis()
        if (TrackingGap.isSuspicious(accessibilityEnabled, health.lastEventTimestamp, now)) {
            TrackingGap.wakingHoursSince(health.lastEventTimestamp, now, java.time.ZoneId.systemDefault())
        } else {
            null
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    AnimatedContent(
        targetState = currentRoute,
        modifier = Modifier.fillMaxSize(),
        transitionSpec = {
            fadeIn(animationSpec = tween(200)) togetherWith
                fadeOut(animationSpec = tween(150))
        },
        label = "route_content"
    ) { route ->
        when (route) {
            is ScreenRoute.MainTabs -> {
                MainTabsScreen(
                    selectedTab = selectedTab,
                    onTabSelected = { selectedTab = it },
                    onSettingsClick = { navigateTo(ScreenRoute.Settings) },
                    onPersonalRecordsClick = { navigateTo(ScreenRoute.PersonalRecords) },
                    onHallOfFameClick = { navigateTo(ScreenRoute.HallOfFame) },
                    onManageGroupsClick = { navigateTo(ScreenRoute.ManageGroups) },
                    onAppBreakdownClick = { navigateTo(ScreenRoute.AppBreakdown) },
                    onShowRecapClick = { navigateTo(ScreenRoute.WeeklyRecap) }
                )
            }
            is ScreenRoute.Privacy -> {
                PrivacyScreen(onBackClick = popBackStack)
            }
            is ScreenRoute.Settings -> {
                val settingsViewModel: SettingsViewModel = viewModel()
                val settingsState by settingsViewModel.uiState.collectAsState()


                val reauth = androidx.activity.compose.rememberLauncherForActivityResult(
                    androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()
                ) { result ->
                    val token = runCatching {
                        com.google.android.gms.auth.api.signin.GoogleSignIn
                            .getSignedInAccountFromIntent(result.data).result.idToken
                    }.getOrNull()
                    settingsViewModel.deleteAccount(context, token) { onSignedOut() }
                }

                SettingsScreen(
                    serviceHealthState = settingsState.serviceHealth,
                    deviceOem = settingsState.deviceOem,
                    displayName = settingsState.displayName,
                    phoneLinked = settingsState.phoneLinked,
                    appVersion = settingsState.appVersion,
                    updateVersion = settingsState.updateVersion,
                    onUpdateClick = {
                        // Handed to the browser and the system installer rather
                        // than downloaded in-app: that needs
                        // REQUEST_INSTALL_PACKAGES and a PackageInstaller
                        // session whose failure modes all end with a
                        // half-installed app on someone else's phone. This is
                        // the same flow they already completed once.
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse(UpdateCheck.DOWNLOAD_URL))
                        )
                    },
                    onBackClick = popBackStack,
                    onSignOutClick = {
                        settingsViewModel.signOut(context, onSignedOut)
                    },
                    onExportDataClick = {
                        settingsViewModel.exportData(context) { uri ->
                            // EXTRA_STREAM, not EXTRA_TEXT: the latter puts the
                            // whole CSV in the message body, so chat apps paste
                            // it as a very long message instead of attaching a
                            // file. FLAG_GRANT_READ_URI_PERMISSION is what lets
                            // the chosen app actually open the content:// URI.
                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "text/csv"
                                putExtra(Intent.EXTRA_SUBJECT, ScrollaStrings.SETTINGS_EXPORT_SUBJECT)
                                putExtra(Intent.EXTRA_STREAM, uri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                        }
                    },
                    onPrivacyClick = { navigateTo(ScreenRoute.Privacy) },
                    onClearHistoryClick = { settingsViewModel.clearAppHistory() },
                    isClearingHistory = settingsState.isClearingHistory,
                    clearHistoryResult = settingsState.clearHistoryResult,
                    onDismissClearHistoryResult = { settingsViewModel.dismissClearHistoryResult() },
                    isDeleting = settingsState.isDeleting,
                    deleteError = settingsState.deleteError,
                    onDismissDeleteError = { settingsViewModel.dismissDeleteError() },
                    onDeleteAccountClick = {
                        reauth.launch(com.scrolla.auth.AuthRepository().reauthIntent(context))
                    },
                    onFixBatteryClick = {
                        // The health card's action button was inert, which is the
                        // worst place for a dead control: it only appears when
                        // tracking is already broken. Route each failure to the
                        // screen that actually fixes it.
                        val health = settingsState.serviceHealth
                        // No health row means tracking has never run, so the
                        // useful destination is Accessibility, not battery.
                        if (health == null || !health.isAccessibilityServiceEnabled) {
                            context.startActivity(
                                Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } else if (!BatteryWhitelistHelper().openBatterySettings(context)) {
                            // openBatterySettings returns false when no OEM intent
                            // resolved. Fall back to this app's settings page so the
                            // button never does nothing.
                            context.startActivity(
                                Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.fromParts("package", context.packageName, null)
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                    }
                )
            }
            is ScreenRoute.PersonalRecords -> {
                val recordsViewModel: PersonalRecordsViewModel = viewModel()
                val recordsState by recordsViewModel.uiState.collectAsState()

                // These ViewModels are activity-scoped: `viewModel()` here resolves
                // to the Activity, because this router is a `when (currentRoute)`
                // rather than a NavHost with per-destination stores. So `init` runs
                // once per process and navigating away and back reuses the same
                // instance — the screen would keep showing whatever it loaded the
                // first time it was ever opened. Found 2026-09-07 when the group
                // record was corrected in Firestore and Hall of Fame went on
                // displaying the old figure until the app was force-stopped.
                LaunchedEffect(Unit) { recordsViewModel.refresh() }

                PersonalRecordsScreen(
                    hasData = recordsState.hasData,
                    bestDayKm = recordsState.bestDayKm,
                    bestDayDate = recordsState.bestDayDate,
                    bestAvgKm = recordsState.bestAvgKm,
                    bestAvgDate = recordsState.bestAvgDate,
                    onBackClick = popBackStack
                )
            }
            is ScreenRoute.HallOfFame -> {
                val fameViewModel: HallOfFameViewModel = viewModel()
                val fameState by fameViewModel.uiState.collectAsState()

                // These ViewModels are activity-scoped: `viewModel()` here resolves
                // to the Activity, because this router is a `when (currentRoute)`
                // rather than a NavHost with per-destination stores. So `init` runs
                // once per process and navigating away and back reuses the same
                // instance — the screen would keep showing whatever it loaded the
                // first time it was ever opened. Found 2026-09-07 when the group
                // record was corrected in Firestore and Hall of Fame went on
                // displaying the old figure until the app was force-stopped.
                LaunchedEffect(Unit) { fameViewModel.refresh() }

                HallOfFameScreen(
                    hasRecord = fameState.hasRecord,
                    recordHolderName = fameState.recordHolderName,
                    recordDistanceKm = fameState.recordDistanceKm,
                    recordDate = fameState.recordDate,
                    errorMessage = fameState.errorMessage,
                    onRetryClick = { fameViewModel.refresh() },
                    isCurrentUserHolder = fameState.isCurrentUserHolder,
                    gapToRecordKm = fameState.gapToRecordKm,
                    onBackClick = popBackStack
                )
            }
            is ScreenRoute.ManageGroups -> {
                val leaderboardViewModel: LeaderboardViewModel = viewModel()
                val boardState by leaderboardViewModel.uiState.collectAsState()

                // A group created or joined moments ago must be here — the cached
                // list is why it previously took a screen switch to appear.
                LaunchedEffect(Unit) { leaderboardViewModel.refresh() }

                GroupSwitcherScreen(
                    groups = boardState.groups.map {
                        GroupInfo(
                            id = it.groupId,
                            name = it.groupName,
                            memberCount = it.memberCount,
                            isWidgetGroup = it.isPrimary
                        )
                    },
                    activeGroupId = boardState.activeGroup?.groupId.orEmpty(),
                    onBackClick = popBackStack,
                    onJoinAnotherClick = { navigateTo(ScreenRoute.JoinGroup) },
                    onCreateGroupClick = { navigateTo(ScreenRoute.CreateGroup) },
                    onSetWidgetGroupClick = { group ->
                        leaderboardViewModel.setPrimaryGroup(group.id)
                    },
                    onRenameClick = { group, newName ->
                        leaderboardViewModel.renameGroup(group.id, newName)
                    },
                    onLeaveClick = { group ->
                        leaderboardViewModel.leaveGroup(group.id)
                    },
                    onShareClick = { group ->
                        // The group's document id is its join code, so no lookup
                        // is needed to invite someone later.
                        val message = String.format(
                            ScrollaStrings.GROUP_SHARE_TEMPLATE,
                            group.name,
                            group.id
                        )
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, message)
                        }
                        context.startActivity(Intent.createChooser(send, null))
                    },
                    onGroupClick = { groupId ->
                        leaderboardViewModel.selectGroup(groupId)
                        // Land on the board for the group just picked. Popping back
                        // to wherever the user came from made selection feel inert.
                        routeStack = listOf(ScreenRoute.MainTabs)
                        selectedTab = 1
                    }
                )
            }
            is ScreenRoute.JoinGroup -> {
                val groupViewModel: GroupViewModel = viewModel()
                val leaderboardViewModel: LeaderboardViewModel = viewModel()
                val isLoading by groupViewModel.isLoading.collectAsState()
                val errorMessage by groupViewModel.errorMessage.collectAsState()

                JoinGroupScreen(
                    initialCode = pendingInvite.orEmpty(),
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onBackClick = {
                        groupViewModel.clearError()
                        popBackStack()
                    },
                    onJoinClick = { code ->
                        groupViewModel.joinGroup(code) {
                            groupViewModel.clearError()
                            leaderboardViewModel.refresh()
                            // Straight to the board for the group just joined.
                            routeStack = listOf(ScreenRoute.MainTabs)
                            selectedTab = 1
                        }
                    },
                    onCreateGroupClick = {
                        groupViewModel.clearError()
                        navigateTo(ScreenRoute.CreateGroup)
                    }
                )
            }
            is ScreenRoute.CreateGroup -> {
                val groupViewModel: GroupViewModel = viewModel()
                val leaderboardViewModel: LeaderboardViewModel = viewModel()
                val isLoading by groupViewModel.isLoading.collectAsState()
                val errorMessage by groupViewModel.errorMessage.collectAsState()

                CreateGroupScreen(
                    isLoading = isLoading,
                    errorMessage = errorMessage,
                    onBackClick = {
                        groupViewModel.clearError()
                        popBackStack()
                    },
                    createdCode = createdGroupCode,
                    onDoneClick = {
                        createdGroupCode = null
                        groupViewModel.clearError()
                        routeStack = listOf(ScreenRoute.MainTabs)
                        selectedTab = 1
                    },
                    onCreateClick = { name ->
                        groupViewModel.createGroup(name) { code ->
                            groupViewModel.clearError()
                            // Show the code rather than popping — it is the only
                            // way anyone else can ever join this group.
                            createdGroupCode = code
                            leaderboardViewModel.refresh()
                        }
                    }
                )
            }
            is ScreenRoute.WeeklyRecap -> {
                val recapViewModel: WeeklyRecapViewModel = viewModel()
                val recapState by recapViewModel.uiState.collectAsState()

                // These ViewModels are activity-scoped: `viewModel()` here resolves
                // to the Activity, because this router is a `when (currentRoute)`
                // rather than a NavHost with per-destination stores. So `init` runs
                // once per process and navigating away and back reuses the same
                // instance — the screen would keep showing whatever it loaded the
                // first time it was ever opened. Found 2026-09-07 when the group
                // record was corrected in Firestore and Hall of Fame went on
                // displaying the old figure until the app was force-stopped.
                LaunchedEffect(Unit) { recapViewModel.refresh() }

                WeeklyRecapScreen(
                    weeklyDistanceKm = recapState.weeklyDistanceKm,
                    landmarkText = recapState.landmarkText,
                    hasData = recapState.hasData,
                    onSkipClick = popBackStack,
                    onShareClick = {
                        // The card is built off the main thread. It is a
                        // 1080x1350 PNG and the compress alone is long enough to
                        // drop frames on a tap, which on the one screen meant to
                        // make someone want to post would read as the app
                        // hanging.
                        shareScope.launch {
                            val uri = withContext(Dispatchers.Default) {
                                runCatching {
                                    val card = RecapCard.render(
                                        context = context,
                                        weekKm = recapState.weeklyDistanceKm,
                                        landmark = recapState.landmarkText
                                    )
                                    RecapCard.writeToCache(
                                        context,
                                        card,
                                        LocalDate.now().toString()
                                    )
                                }.getOrNull()
                            }

                            if (uri == null) {
                                // Say so rather than opening a chooser with
                                // nothing attached. A share that silently
                                // degrades to text is worse than one that admits
                                // it failed: the user posts the wrong thing and
                                // never finds out.
                                ScrollaMessages.show(ScrollaStrings.RECAP_SHARE_FAILED)
                                return@launch
                            }

                            val send = Intent(Intent.ACTION_SEND).apply {
                                type = "image/png"
                                putExtra(Intent.EXTRA_STREAM, uri)
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    RecapCard.shareText(recapState.weeklyDistanceKm)
                                )
                                // Without this the receiving app gets a URI it
                                // is not allowed to open, which most of them
                                // report as "couldn't load image" rather than as
                                // a permission problem.
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(send, null))
                        }
                    }
                )
            }
            is ScreenRoute.AppBreakdown -> {
                val breakdownViewModel: AppBreakdownViewModel = viewModel()
                val breakdownState by breakdownViewModel.uiState.collectAsState()

                // These ViewModels are activity-scoped: `viewModel()` here resolves
                // to the Activity, because this router is a `when (currentRoute)`
                // rather than a NavHost with per-destination stores. So `init` runs
                // once per process and navigating away and back reuses the same
                // instance — the screen would keep showing whatever it loaded the
                // first time it was ever opened. Found 2026-09-07 when the group
                // record was corrected in Firestore and Hall of Fame went on
                // displaying the old figure until the app was force-stopped.
                LaunchedEffect(Unit) { breakdownViewModel.refresh() }

                // The board is read here, not inside AppBreakdownViewModel
                // (BUILD_PLAN 3.4). That ViewModel has no GroupRepository on
                // purpose, so the per-app figures have no code path to the
                // cloud — DATA_CONTRACT §3.2 — and joining the two halves in
                // this router keeps it that way. Only one number crosses: how
                // much a 20% cut would save. No app name, no app total.
                val nudgeViewModel: LeaderboardViewModel = viewModel()
                val nudgeBoard by nudgeViewModel.uiState.collectAsState()
                LaunchedEffect(Unit) { nudgeViewModel.refreshIfStale() }

                AppBreakdownScreen(
                    hasData = breakdownState.hasData,
                    topApp = breakdownState.topApp,
                    targetRank = cutNudgeRank(
                        topAppKm = breakdownState.apps.firstOrNull()?.distanceKm ?: 0f,
                        selfKm = nudgeBoard.entries.firstOrNull { it.isSelf }?.distanceKm,
                        memberKm = nudgeBoard.entries.map { it.distanceKm }
                    )?.let { ScrollaFormatters.formatOrdinal(it) },
                    apps = breakdownState.apps,
                    onBackClick = popBackStack
                )
            }
        }
    }

        // Only over the tabs, never over a pushed screen.
        //
        // These banners are aligned to the top of the outer Box, which makes
        // them an overlay rather than a row — so on any detail screen they sat
        // on top of that screen's own back arrow and title. Seen on device
        // 2026-09-15 on the join screen, which is the worst possible place for
        // it: a new user has tracking off by definition, so the very first
        // screen an invite link opens for them was one with no visible way back
        // and no title saying what it was.
        //
        // The banner is ambient awareness for the main surface. A detail screen
        // is transient and the banner is still there when they return.
        if (currentRoute is ScreenRoute.MainTabs) {
        if (trackingOff) {
            TrackingOffBanner(
                onFixClick = {
                    context.startActivity(
                        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    )
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )
        } else if (gapHours != null) {
            // Deliberately `else if`. Both messages explain missing data, and
            // showing them together would give one problem two different causes
            // and two different fixes. "Switched off" is the more actionable
            // explanation, so it wins when both are true.
            TrackingGapBanner(
                wakingHours = gapHours,
                onFixClick = {
                    // Straight to the OEM screen: the switch is on, so
                    // Accessibility is not the problem here. Falls back to app
                    // info when no OEM intent resolves, so the button is never
                    // inert — the failure mode the health card's button had.
                    if (!BatteryWhitelistHelper().openBatterySettings(context)) {
                        context.startActivity(
                            Intent(
                                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                Uri.fromParts("package", context.packageName, null)
                            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .windowInsetsPadding(WindowInsets.statusBars)
            )
        }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
        )
    }
}

/**
 * Sits above every tab whenever tracking is off (P2.12). Uses the error role so
 * it reads as a problem, not a tip, and carries the one action that resolves it.
 * It intentionally cannot be dismissed: the state it reports is real and
 * persistent, and a dismissable warning about silent data loss would just be
 * swiped away and forgotten — which is the failure it exists to prevent.
 */
/**
 * The switch is on, but nothing has been recorded for hours.
 *
 * Same shape as [TrackingOffBanner] on purpose — one visual language for "your
 * data has a hole in it", whatever caused it. What differs is the headline,
 * which leads with the measured gap rather than a state: the user has no way to
 * notice this themselves, since on a reverse leaderboard a dead tracker and a
 * disciplined day are the same number.
 */
@Composable
private fun TrackingGapBanner(
    wakingHours: Double,
    onFixClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.scrollaColors
    // Rounded to whole hours. The underlying figure is a proxy built on assumed
    // waking hours, and "7 hours" claims about as much precision as it has;
    // "6.8 hours" would dress a heuristic up as a measurement.
    val hours = wakingHours.roundToInt().coerceAtLeast(1)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.warningContainer)
            .border(1.dp, colors.warning.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .bounceClick(onClick = onFixClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = String.format(
                    ScrollaStrings.BANNER_GAP_TITLE_TEMPLATE,
                    if (hours == 1) "an hour" else "$hours hours"
                ),
                style = MaterialTheme.typography.titleSmall,
                color = colors.onWarningContainer
            )
            Text(
                text = ScrollaStrings.BANNER_GAP_BODY,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onWarningContainer.copy(alpha = 0.85f)
            )
        }
        Text(
            text = ScrollaStrings.BANNER_GAP_ACTION,
            style = MaterialTheme.typography.labelLarge,
            color = colors.warning
        )
    }
}

@Composable
private fun TrackingOffBanner(
    onFixClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.scrollaColors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(colors.warningContainer)
            .border(1.dp, colors.warning.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
            .bounceClick(onClick = onFixClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Filled.Warning,
            contentDescription = null,
            tint = colors.warning,
            modifier = Modifier.size(20.dp)
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = ScrollaStrings.BANNER_TRACKING_OFF_TITLE,
                style = MaterialTheme.typography.titleSmall,
                color = colors.onWarningContainer
            )
            Text(
                text = ScrollaStrings.BANNER_TRACKING_OFF_BODY,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onWarningContainer.copy(alpha = 0.85f)
            )
        }
        Text(
            text = ScrollaStrings.BANNER_TRACKING_OFF_ACTION,
            style = MaterialTheme.typography.labelLarge,
            color = colors.warning
        )
    }
}

@Composable
private fun MainTabsScreen(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onSettingsClick: () -> Unit,
    onPersonalRecordsClick: () -> Unit,
    onHallOfFameClick: () -> Unit,
    onManageGroupsClick: () -> Unit,
    onAppBreakdownClick: () -> Unit,
    onShowRecapClick: () -> Unit
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        contentWindowInsets = WindowInsets(0.dp),
        bottomBar = {
            ScrollaNavigationBar(
                selectedTab = selectedTab,
                onTabSelected = onTabSelected
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = selectedTab,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            // Tabs travel in the direction you moved. The old spec faded
            // every switch, which read as four unrelated pages rather
            // than one row you are moving along.
            transitionSpec = {
                val forward = targetState > initialState
                val distance = 40
                (
                    slideInHorizontally(tween(220)) { if (forward) distance else -distance } +
                        fadeIn(tween(180))
                    ) togetherWith (
                    slideOutHorizontally(tween(220)) { if (forward) -distance else distance } +
                        fadeOut(tween(120))
                    )
            },
            label = "tab_content"
        ) { tab ->
            when (tab) {
                0 -> {
                    val homeViewModel: HomeViewModel = viewModel()
                    val homeState by homeViewModel.uiState.collectAsState()

                    // The standing card reads the Group tab's own ViewModel rather
                    // than fetching a second copy. viewModel() here resolves to the
                    // activity's store, so this is the same instance the Leaderboard
                    // uses — one staleness window, one set of Firestore reads, and no
                    // way for the two screens to disagree about the same rank.
                    val leaderboardViewModel: LeaderboardViewModel = viewModel()
                    val boardState by leaderboardViewModel.uiState.collectAsState()
                    val standing = boardState.selfStanding()

                    RefreshOnResume { homeViewModel.refresh() }
                    LaunchedEffect(Unit) { leaderboardViewModel.refreshIfStale() }
                    RefreshOnResume { leaderboardViewModel.refreshIfStale() }

                    HomeScreen(
                        scrollDistanceKm = homeState.todayKm,
                        yesterdayKm = homeState.yesterdayKm,
                        landmarkText = homeState.landmarkText,
                        hasSensorData = homeState.hasSensorData,
                        isLoading = homeState.isLoading,
                        // Null until a rank is genuinely true — see selfStanding().
                        rankPosition = standing?.rankPosition,
                        groupSize = standing?.groupSize,
                        // Named even without a rank, so the card reads "— / College
                        // Friends" rather than disowning a group the user is in.
                        groupName = standing?.groupName ?: boardState.activeGroup?.groupName,
                        // Was hardcoded to the peak-hour type, so the "rotating"
                        // card showed one insight and rendered nothing at all
                        // when peakHour was null.
                        insightLabel = homeState.insight?.label
                            ?: ScrollaStrings.HOME_INSIGHT_PLACEHOLDER_LABEL,
                        insightBody = homeState.insight?.body
                            ?: ScrollaStrings.HOME_INSIGHT_PLACEHOLDER_BODY,
                        onSettingsClick = onSettingsClick,
                        onRankChipClick = { onTabSelected(1) } // Switch to leaderboard
                    )
                }
                1 -> {
                    val leaderboardViewModel: LeaderboardViewModel = viewModel()
                    val boardState by leaderboardViewModel.uiState.collectAsState()

                    // Staleness check on tab open rather than a live listener (S2.4).
                    LaunchedEffect(Unit) { leaderboardViewModel.refreshIfStale() }
                    RefreshOnResume { leaderboardViewModel.refreshIfStale() }

                    LeaderboardScreen(
                        groupName = boardState.activeGroup?.groupName
                            ?: ScrollaStrings.LEADERBOARD_NO_GROUP_TITLE,
                        mostImprovedName = boardState.mostImproved?.displayName,
                        mostImprovedIsSelf = boardState.mostImproved?.isSelf == true,
                        entries = boardState.entries,
                        groupStats = boardState.groupStats ?: GroupStats(0f, 0f, 0f),
                        groupBestDay = boardState.groupBestDay,
                        memberCount = boardState.activeGroup?.memberCount,
                        isFromCache = boardState.isFromCache,
                        errorMessage = boardState.errorMessage,
                        onRetryClick = { leaderboardViewModel.refresh() },
                        isRefreshing = boardState.isRefreshing,
                        onRefresh = { leaderboardViewModel.refreshFromPull() },
                        onSwitchGroupClick = onManageGroupsClick,
                        emptyBoardMessage = if (boardState.activeGroup == null) {
                            ScrollaStrings.LEADERBOARD_EMPTY_NO_GROUP
                        } else {
                            ScrollaStrings.LEADERBOARD_EMPTY_NO_TOTALS
                        },
                        onHallOfFameClick = onHallOfFameClick
                    )
                }
                2 -> {
                    val insightsViewModel: InsightsViewModel = viewModel()
                    val insightsState by insightsViewModel.uiState.collectAsState()

                    RefreshOnResume { insightsViewModel.refresh() }

                    InsightsScreen(
                        weekData = insightsState.weekData,
                        topApps = insightsState.topApps,
                        peakTimeText = insightsState.peakTimeText,
                        onAppBreakdownClick = onAppBreakdownClick,
                        onShowRecapClick = onShowRecapClick
                    )
                }
                3 -> {
                    val profileViewModel: ProfileViewModel = viewModel()
                    val profileState by profileViewModel.uiState.collectAsState()

                    RefreshOnResume { profileViewModel.refresh() }

                    ProfileScreen(
                        displayName = profileState.displayName,
                        memberSinceLabel = null,
                        personalBestKm = profileState.personalBestKm,
                        personalBestRelativeDate = profileState.personalBestDate,
                        sevenDayAvgKm = profileState.sevenDayAvgKm,
                        previousSevenDayAvgKm = profileState.previousSevenDayAvgKm,
                        hallOfFameGapKm = profileState.hallOfFameGapKm,
                        isRecordHolder = profileState.isRecordHolder,
                        groupCount = profileState.groupCount,
                        errorMessage = profileState.errorMessage,
                        primaryGroupName = profileState.primaryGroupName,
                        onSettingsClick = onSettingsClick,
                        onPersonalRecordsClick = onPersonalRecordsClick,
                        onHallOfFameClick = onHallOfFameClick,
                        onManageGroupsClick = onManageGroupsClick
                    )
                }
            }
        }
    }
}

@Composable
private fun ScrollaNavigationBar(
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val tap = rememberTapHaptic()
    val hairline = MaterialTheme.scrollaColors.cardBorder

    // The accent marks where you are — that is one of its four uses in
    // the whole app. The pill indicator is gone: with a coloured icon
    // AND a coloured label AND a filled container, the bar was shouting
    // three times to say one thing.
    NavigationBar(
        modifier = modifier.drawBehind {
            drawLine(
                color = hairline,
                start = Offset(0f, 0f),
                end = Offset(size.width, 0f),
                strokeWidth = 1.dp.toPx()
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        tonalElevation = 0.dp
    ) {
        destinations.forEachIndexed { index, dest ->
            val selected = selectedTab == index
            NavigationBarItem(
                selected = selected,
                onClick = { tap(); onTabSelected(index) },
                icon = {
                    Icon(
                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                        contentDescription = dest.contentDescription,
                        modifier = Modifier.size(21.dp)
                    )
                },
                label = {
                    Text(
                        text = dest.label,
                        style = ScrollaType.Caption.copy(fontSize = 10.5.sp)
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.scrollaColors.textLow,
                    unselectedTextColor = MaterialTheme.scrollaColors.textLow,
                    indicatorColor = Color.Transparent
                )
            )
        }
    }
}
