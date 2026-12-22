package com.scrolla.ui.screens

import android.content.Context
import com.scrolla.auth.AccountScope
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.util.Log
import android.os.Build
import com.scrolla.BuildConfig
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.scrolla.auth.AuthRepository
import com.scrolla.firestore.GroupRepository
import com.scrolla.room.ScrollRepository
import com.scrolla.room.ScrollaDatabase
import com.scrolla.room.ServiceHealthState
import com.scrolla.update.UpdateCheck
import com.scrolla.update.UpdateRepository
import com.scrolla.ui.ScrollaGraph
import com.scrolla.ui.ScrollaMessages
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class SettingsUiState(
    /** Null means "not read yet", which is not the same as healthy — see the screen. */
    val serviceHealth: ServiceHealthState? = null,
    val deviceOem: String = Build.MANUFACTURER.replaceFirstChar { it.uppercase() },
    val displayName: String = "",
    val phoneLinked: Boolean = false,
    val isDeleting: Boolean = false,
    /** Non-null when deletion failed. The screen must say so rather than
     *  silently leaving the account intact. */
    val deleteError: String? = null,
    val isClearingHistory: Boolean = false,
    /** Non-null once a clear finishes — success or failure, both reported. */
    val clearHistoryResult: String? = null,
    val appVersion: String = BuildConfig.VERSION_NAME,
    /**
     * The newer version on GitHub, or null when there is none or we could not
     * find out. Both are "offer nothing" — an update prompt that cannot be
     * verified is worse than no prompt, because it cannot be dismissed either.
     */
    val updateVersion: String? = null
)

/**
 * Settings, including the Service Health card (SPRINT_LOG S2.7).
 *
 * Health is collected from `observeServiceHealth()`, never polled — Room emits
 * on every flush, and `ScrollRepository` documents that requirement explicitly.
 */
class SettingsViewModel(
    private val authRepository: AuthRepository = AuthRepository(),
    private val scrollRepository: ScrollRepository = ScrollaGraph.scrollRepository,
    private val groupRepository: GroupRepository = GroupRepository(),
    private val updateRepository: UpdateRepository = UpdateRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(SettingsUiState())
    val uiState: StateFlow<SettingsUiState> = _uiState.asStateFlow()

    init {
        val user = authRepository.currentUser
        _uiState.value = _uiState.value.copy(
            displayName = user?.displayName.orEmpty(),
            // A linked phone shows up as a second provider on the same account.
            phoneLinked = user?.providerData?.any { it.providerId == "phone" } == true
        )

        // Scrolla is installed outside the Play Store, so nothing else in the
        // world will ever tell anyone a new build exists. Checked on open
        // rather than on a schedule: one anonymous GET, and Settings is where
        // someone already goes when they suspect something is out of date.
        viewModelScope.launch {
            val latest = updateRepository.latestVersion()
            if (UpdateCheck.isNewer(latest, BuildConfig.VERSION_NAME)) {
                _uiState.value = _uiState.value.copy(updateVersion = latest?.removePrefix("v"))
            }
        }

        viewModelScope.launch {
            scrollRepository.observeServiceHealth().collect { health ->
                _uiState.value = _uiState.value.copy(serviceHealth = health)
            }
        }
    }

    fun signOut(context: Context, done: () -> Unit) {
        if (_uiState.value.isDeleting) return
        viewModelScope.launch {
            AccountScope.barrier.withLock {
                authRepository.signOut(context)
                done()
            }
        }
    }

    fun deleteAccount(context: Context, token: String?, onDeleted: () -> Unit) {
        val user = authRepository.currentUser ?: return
        if (_uiState.value.isDeleting) return
        if (token.isNullOrBlank()) {
            _uiState.value = _uiState.value.copy(deleteError = ScrollaStrings.SETTINGS_DELETE_REAUTH)
            return
        }
        _uiState.value = _uiState.value.copy(isDeleting = true, deleteError = null)
        viewModelScope.launch {
            var started = false
            try {
                val credential = com.google.firebase.auth.GoogleAuthProvider.getCredential(token, null)
                user.reauthenticate(credential).await()
                AccountScope.barrier.withLock {
                    check(AccountScope.uid == user.uid)
                    withContext(Dispatchers.IO) { AccountScope.markDeleting(context, user.uid) }
                    started = true
                    com.scrolla.widget.ScrollaWidgetProvider.refreshAll(context)
                    val problems = kotlinx.coroutines.withTimeoutOrNull(90_000L) {
                        groupRepository.deleteAllUserData(user.uid, user.displayName.orEmpty()).getOrThrow()
                    } ?: error("Cleanup timed out")
                    check(problems.isEmpty())
                    withContext(Dispatchers.IO) {
                        com.scrolla.service.accountWrites.withLock {
                            ScrollaDatabase.getDatabase(context, user.uid).clearAllTables()
                        }
                        for (dir in listOf("exports", "share")) {
                            context.cacheDir.resolve(dir).listFiles()?.forEach { check(it.delete()) }
                        }
                    }
                    check(AccountScope.uid == user.uid)
                    check(kotlinx.coroutines.withTimeoutOrNull(30_000L) {
                        authRepository.deleteAccount(context).getOrThrow()
                        true
                    } == true)
                    AccountScope.forget(context, user.uid)
                    onDeleted()
                }
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(deleteError =
                    if (started) ScrollaStrings.SETTINGS_DELETE_PARTIAL else ScrollaStrings.SETTINGS_DELETE_REAUTH)
            } finally {
                _uiState.value = _uiState.value.copy(isDeleting = false)
            }
        }
    }

    fun exportData(context: Context, onReady: (android.net.Uri) -> Unit) {
        viewModelScope.launch {
            val today = java.time.LocalDate.now()
            val history = scrollRepository.getRecentDailyTotals(EXPORT_DAYS)
            val topApps = scrollRepository.getTodayTopApps()
            val text = DataExport.build(
                displayName = _uiState.value.displayName,
                generatedOn = today.toString(),
                dailyTotals = history,
                todayTopApps = topApps,
                appLabel = { ScrollaGraph.appLabel(it) }
            )

            val uri = runCatching {
                DataExport.writeToCache(context, text, today.toString())
            }.getOrElse { error ->
                Log.e(TAG, "Failed to write export file", error)
                ScrollaMessages.show(ScrollaStrings.ERROR_EXPORT_FAILED)
                return@launch
            }
            onReady(uri)
        }
    }

    fun dismissDeleteError() {
        _uiState.value = _uiState.value.copy(deleteError = null)
    }

    /**
     * Clears the per-app, per-hour history and reports what happened.
     *
     * Scrolla keeps `scroll_events` indefinitely by decision (2026-09-06) —
     * it is the only table that records *which* apps were scrolled and *when*,
     * and it is never synced anywhere. Keeping it forever is defensible only if
     * the user can undo it, so this is that undo.
     *
     * The result is reported either way. A destructive tap that returns to an
     * unchanged screen — App Breakdown still shows today, because today is
     * deliberately kept — would otherwise look like nothing happened.
     */
    fun clearAppHistory() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isClearingHistory = true, clearHistoryResult = null)
            val ok = scrollRepository.clearAppHistory()
            _uiState.value = _uiState.value.copy(
                isClearingHistory = false,
                clearHistoryResult = if (ok) {
                    ScrollaStrings.SETTINGS_CLEAR_HISTORY_DONE
                } else {
                    ScrollaStrings.SETTINGS_CLEAR_HISTORY_FAILED
                }
            )
        }
    }

    fun dismissClearHistoryResult() {
        _uiState.value = _uiState.value.copy(clearHistoryResult = null)
    }

    private companion object {
        const val TAG = "SettingsViewModel"
        /** A year is well past what Room retains, so this is "everything". */
        const val EXPORT_DAYS = 365
    }
}
