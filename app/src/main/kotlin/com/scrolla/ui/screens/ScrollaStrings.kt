package com.scrolla.ui.screens

object ScrollaStrings {
    // Global
    const val APP_NAME = "Scrolla"

    // Screen 1: Sign In
    const val SIGN_IN_HEADLINE = "How many kilometres did you scroll today?"
    const val SIGN_IN_SUBHEADLINE = "Start measuring the physical distance of your digital habits."
    const val SIGN_IN_BUTTON = "Continue with Google"
    const val SIGN_IN_FINE_PRINT = "Google sign-in · Firebase backup of daily totals · account-linked tracking diagnostics. App details stay local unless exported."

    // Onboarding — Phase 1: The Question
    const val ONBOARDING_QUESTION = "How far do you think you scroll each day?"
    const val ONBOARDING_GUESS_FEW = "A few centimetres"
    const val ONBOARDING_GUESS_METRE = "About a metre"
    const val ONBOARDING_GUESS_KM = "Several kilometres"

    // Onboarding — Phase 2: The Reveal
    const val ONBOARDING_REVEAL_NUMBER = "2.8"
    const val ONBOARDING_REVEAL_UNIT = "km"
    const val ONBOARDING_REVEAL_CONTEXT_1 = "Example distance"
    const val ONBOARDING_REVEAL_CONTEXT_2 = "Vertical content movement"

    // Onboarding — Phase 3: The Invitation
    const val ONBOARDING_INVITE_HEADLINE = "Your friends scroll too."
    const val ONBOARDING_INVITE_BODY = "The one who scrolls least, wins."

    // Onboarding — Actions
    const val ONBOARDING_ACTION_NEXT = "Continue"
    const val ONBOARDING_ACTION_START = "Start Tracking"

    // Phase 4: Permission Ask
    const val PERMISSION_HEADLINE = "One permission needed"
    const val PERMISSION_SUBHEADLINE = "Scrolla estimates vertical content travel from Android scroll events. You can disable access in Settings."

    const val PERMISSION_TRACK_HEADER = "What we track:"
    const val PERMISSION_TRACK_1 = "How far you scroll in each app (distance only)"
    const val PERMISSION_TRACK_2 = "Which apps you're scrolling in"
    const val PERMISSION_TRACK_3 = "The time of day you scroll most"

    const val PERMISSION_NEVER_HEADER = "What we do not read"
    const val PERMISSION_NEVER_1 = "What you're reading or watching"
    const val PERMISSION_NEVER_2 = "Text, images, or passwords"
    const val PERMISSION_NEVER_3 = "Anything you type"

    const val PERMISSION_DATA_HEADER = "Where your data goes:"
    const val PERMISSION_DATA_1 = "App and hour details stay local unless you export them"
    const val PERMISSION_DATA_2 = "Groups receive your name, daily and weekly distances"
    const val PERMISSION_DATA_3 = "Firebase receives daily backups and tracking diagnostics"

    const val PERMISSION_BUTTON = "Grant permission"
    const val PERMISSION_WHY_LINK = "Why does Scrolla need this?"
    const val PERMISSION_WHY_BODY = "Android's Accessibility feature lets Scrolla read scroll events — the same system used by apps like TalkBack for screen readers. Scrolla only reads how far views scroll, not what's on screen. You can turn this off at any time in Settings → Accessibility."

    // Phase 4b: Battery Whitelist
    const val BATTERY_HEADLINE = "Keep Scrolla running"
    const val BATTERY_SUBHEADLINE = "Scrolla needs to run in the background to measure distance. Android's battery optimizer might stop it unless you whitelist it."
    const val BATTERY_MANUFACTURER_PREFIX = "Settings for your"
    const val BATTERY_OPEN_SETTINGS_BUTTON = "Open battery settings"
    const val BATTERY_CONTINUE_BUTTON = "I've done this"
    // Shown instead of "Open battery settings" where each step carries its own
    // button, so the primary action becomes acknowledgement rather than a fifth
    // route to the same screens (P2.15).
    const val BATTERY_DONE_BUTTON = "Done — keep tracking"

    // Phase 5: Join or Create Group
    const val GROUP_HEADLINE = "Join your friends"
    const val GROUP_SUBHEADLINE = "Enter a 6-digit code from a friend"

    const val GROUP_JOIN_PLACEHOLDER = "Enter code (e.g. A3KX72)"
    const val GROUP_JOIN_BUTTON = "Join group"
    const val GROUP_JOIN_ERROR_NOT_FOUND = "Group not found — check the code and try again"
    const val GROUP_JOIN_ERROR_OWN_CODE = "That's your own group code — share it with a friend to invite them"

    const val GROUP_CREATE_BODY = "Create a group and share the code with friends"
    const val GROUP_CREATE_BUTTON = "Create group"
    const val GROUP_CODE_LABEL = "Your group code is"
    const val GROUP_CODE_SHARE_SUBTEXT = "Share this with up to 10 friends to invite them"
    const val GROUP_CODE_SHARE_BUTTON = "Share code"
    const val GROUP_CODE_COPY_LINK = "Copy code"

    const val GROUP_SKIP = "Skip for now — you can join a group later"

    // Onboarding join screen — the path for someone with no code.
    // Creating a group lives inside the app, not here.
    const val GROUP_NO_CODE_LABEL = "No code?"
    const val GROUP_SOLO_TITLE = "Go solo for now"
    const val GROUP_SOLO_BODY = "Track your own distance. Join a group whenever."

    // =========================================
    // Screen 5: Home
    // =========================================
    const val HOME_TITLE = "Scrolla"
    const val HOME_UNIT = "km"
    // HOME_LANDMARK_PREFIX was here, unused since it was written, and it is
    // what made the widget render "about the height of Eiffel Tower height" —
    // it reads like the app's phrasing and never was. Home builds its own
    // lead-in from DistanceFormatter.landmarkComparison(). Deleted rather than
    // kept: dead copy that misleads is worse than no copy.
    const val HOME_EMPTY_LANDMARK = "start scrolling to see your distance"
    const val HOME_WAITING_FOR_SENSOR = "waiting for the first scroll to be measured"
    const val HOME_STANDING_UNAVAILABLE = "no group results yet"
    const val HOME_INSIGHT_PLACEHOLDER_LABEL = "today's insight"
    const val HOME_INSIGHT_PLACEHOLDER_BODY = "Scroll today to see your insights here"
    const val HOME_INSIGHT_PERSONAL_BEST_LABEL = "personal best"
    const val HOME_INSIGHT_PEAK_HOUR_LABEL = "peak scroll time"
    const val HOME_INSIGHT_QUICK_WIN_LABEL = "quick win"

    // =========================================
    // Screen 6: Leaderboard
    // =========================================
    const val LEADERBOARD_TITLE = "Leaderboard"
    const val LEADERBOARD_MOST_IMPROVED = " has improved most this week"

    /** The same line when the winner is the reader. */
    const val LEADERBOARD_MOST_IMPROVED_SELF = " have improved most this week"
    const val LEADERBOARD_MOST_CONSISTENT = "is most consistent this week"
    const val LEADERBOARD_STAT_TODAY = "today"
    const val LEADERBOARD_STAT_YESTERDAY = "yesterday"
    const val LEADERBOARD_STAT_WEEK_AVG = "7-day avg"
    const val LEADERBOARD_SELF_NAME = "You"
    const val LEADERBOARD_HALL_OF_FAME_PREFIX = "Group's best day:"
    const val LEADERBOARD_HALL_OF_FAME_LINK = "Hall of fame"
    const val LEADERBOARD_EMPTY_SOLO_HEADLINE = "You're the only one here"
    const val LEADERBOARD_EMPTY_SOLO_BODY = "Share your group code to invite friends. Until then, here's your personal progress."
    const val LEADERBOARD_NO_DATA = "No data yet — start scrolling"
    const val PROFILE_TRACKING_SINCE_UNKNOWN = "Tracking has not started yet"
    const val PROFILE_NO_GROUPS = "Not in a group yet"
    const val LEADERBOARD_NO_GROUP_TITLE = "No group yet"
    const val LEADERBOARD_EMPTY_NO_GROUP = "Join a group to see how you compare."
    const val LEADERBOARD_EMPTY_NO_TOTALS = "No totals have synced for today yet."

    /**
     * BUILD_PLAN 2.7a. Not an error — the board above it is real, it is
     * simply the last thing we knew rather than the current one. The
     * wording avoids "offline" because Firestore serving from disk only
     * tells us the server was not reached, not why.
     */
    const val LEADERBOARD_FROM_CACHE = "Saved results — couldn't reach the server"
    const val LEADERBOARD_NO_RECORD_YET = "No group record set yet"
    const val LEADERBOARD_LEFT_GROUP_SUFFIX = "(left)"

    // Error states (shared)
    const val ERROR_NO_CONNECTION = "No connection — showing last saved data"
    const val ERROR_COULDNT_LOAD = "Couldn't load — showing last known ranking"
    const val ERROR_RETRY = "Something went wrong — tap to retry"
    const val ERROR_DISMISS = "OK"
    const val ERROR_RETRY_ACTION = "Retry"
    const val ERROR_PRIMARY_GROUP = "Couldn't set that as your main group"
    const val ERROR_EXPORT_FAILED = "Couldn't build your export"

    /** Deletion stopped part-way. Deliberately explicit that the account still
     *  exists — a user who believes they are deleted and is not has been
     *  actively misled, which is worse than a visible failure. */
    const val SETTINGS_DELETE_PARTIAL = "Deletion incomplete. Tracking remains paused. Reconnect and retry Delete my account."
    const val ERROR_CANT_SYNC = "Couldn't sync — will retry automatically"
    const val ERROR_LAST_UPDATED_PREFIX = "Last updated"

    /** Shown when a group read fails. Deliberately not "you have no groups" —
     *  a failed read is not an empty result, and saying so to someone who is in
     *  two groups is worse than saying nothing. */
    const val ERROR_GROUPS_UNAVAILABLE = "Couldn't load your groups — tap to retry"

    // =========================================
    // Screen 7: Insights
    // =========================================
    const val INSIGHTS_TITLE = "Insights"
    const val INSIGHTS_SECTION_THIS_WEEK = "this week"
    const val INSIGHTS_SECTION_TOP_APPS = "top apps by distance"
    const val INSIGHTS_SECTION_PEAK_TIME = "peak scroll time"
    const val INSIGHTS_PRIVACY_NOTE = "App breakdown stays on this device and is never shared with your group. It is kept until you clear it in Settings."
    const val INSIGHTS_EMPTY_TOP_APPS = "Keep scrolling to see your top apps"
    const val INSIGHTS_EMPTY_PEAK_TIME = "Your peak time will appear after a few days of data"
    const val INSIGHTS_NO_DATA_DAY = "no data yet"

    // Accessibility
    const val STATE_LOADING = "Loading"

    // =========================================
    // Screen 8: Profile Tab
    // =========================================
    const val PROFILE_PERSONAL_BEST_LABEL = "Personal best"
    const val PROFILE_PERSONAL_BEST_EMPTY = "Keep scrolling to set your first record"
    const val PROFILE_PERSONAL_BEST_LINK = "Personal records"
    const val PROFILE_HALL_OF_FAME_LINK = "Hall of fame"
    const val PROFILE_HALL_OF_FAME_RECORD_HOLDER = "You hold the group's best day"
    const val PROFILE_HALL_OF_FAME_EMPTY = "No record set yet — be the first"
    const val PROFILE_GROUPS_LINK = "Manage groups"

    /**
     * Profile's group summary. Two constants because "1 groups" was shipping,
     * and one group is what most people have.
     *
     * Neither mentions a widget. The line used to read "N groups · Name on
     * widget", promising a surface that does not exist — widgets are BUILD_PLAN
     * 3.1, the largest build still outstanding. Telling someone their group is
     * on a widget they cannot have is the same class of error as a screen
     * showing preview data as if it were theirs.
     */
    const val PROFILE_GROUPS_ONE = "1 group"
    const val PROFILE_GROUPS_MANY = "%d groups"

    // =========================================
    // Screen 9: Settings
    // =========================================
    const val SETTINGS_TITLE = "Settings"

    // Service Health
    const val SETTINGS_HEALTH_SECTION = "Service health"
    const val SETTINGS_HEALTH_ACTIVE_BUTTON = "Battery settings"
    const val SETTINGS_HEALTH_UNKNOWN_BUTTON = "Open accessibility settings"
    const val SETTINGS_HEALTH_LAST_SYNC = "Last synced %s"

    /** When tracking last recorded anything. This is the number that exposes a
     *  dead accessibility service: a card claiming "active" above a "last
     *  recorded 09:34" from this morning is visibly contradicting itself, which
     *  is the whole point of showing it. */
    const val SETTINGS_HEALTH_LAST_RECORDED = "Last recorded %s"
    const val SETTINGS_HEALTH_NEVER_RECORDED = "Nothing recorded yet"
    const val SETTINGS_HEALTH_NEVER_SYNCED = "Not synced yet"
    const val SETTINGS_HEALTH_UNKNOWN_TITLE = "Tracking status unknown"
    const val SETTINGS_HEALTH_UNKNOWN_BODY = "Scrolla has not recorded anything yet, so it cannot confirm tracking is working. Scroll in any app for a moment and check back."
    const val SETTINGS_HEALTH_ACTIVE_TITLE = "Tracking is active"
    const val SETTINGS_HEALTH_ACTIVE_SUBTITLE = "Accessibility permission enabled"
    const val SETTINGS_HEALTH_STOPPED_TITLE = "Tracking stopped"
    const val SETTINGS_HEALTH_STOPPED_BODY = "The accessibility permission was turned off — Scrolla can't measure distance without it"
    const val SETTINGS_HEALTH_STOPPED_BUTTON = "Re-enable in Settings"
    const val SETTINGS_HEALTH_DEGRADED_TITLE = "Tracking may be limited"
    const val SETTINGS_HEALTH_DEGRADED_BODY = "Scrolla is enabled but hasn't received recent scroll events — this may be a battery restriction"
    const val SETTINGS_HEALTH_DEGRADED_BUTTON = "Check battery settings"
    const val SETTINGS_HEALTH_INTERRUPTED_TITLE = "Tracking was interrupted"
    const val SETTINGS_HEALTH_INTERRUPTED_BODY_TEMPLATE = "Your phone may have stopped Scrolla to save battery — this is common on %s devices"
    const val SETTINGS_HEALTH_INTERRUPTED_BUTTON = "Fix battery settings"

    // Tracking-off banner (P2.12). Shown across every tab whenever the
    // accessibility service is not enabled — a crash, or a UPI app having asked
    // the user to turn it off. Deliberately not preachy: it states the fact and
    // offers the one action that fixes it.
    const val BANNER_TRACKING_OFF_TITLE = "Tracking is off"
    const val BANNER_TRACKING_OFF_BODY = "Scroll distance isn't being recorded. Turn Scrolla back on in Accessibility settings."
    const val BANNER_TRACKING_OFF_ACTION = "Turn on"

    const val SETTINGS_LAST_SYNCED_PREFIX = "Last synced"
    const val SETTINGS_NEVER_SYNCED = "Never synced"
    const val SETTINGS_BATTERY_SECTION_TEMPLATE = "Battery settings — your phone: %s"
    const val SETTINGS_WIDGET_GROUP_LABEL = "Widget group"
    const val SETTINGS_WIDGET_GROUP_SUBTEXT = "shown on your home screen widget"
    const val SETTINGS_PERMISSION_INFO = "What this permission can see"
    const val SETTINGS_REBOOT_NOTE = "Permission is re-checked after every restart"

    // Account
    const val SETTINGS_ACCOUNT_SECTION = "Account"

    const val SETTINGS_VERSION_LABEL = "Version"
    /** Shown in place of the version when a newer build is published.
     *  Tapping opens the download. Scrolla is installed outside the Play
     *  Store, so nothing else will ever tell anyone an update exists. */
    const val SETTINGS_UPDATE_TEMPLATE = "Update to %s"
    const val SETTINGS_NOT_YET_AVAILABLE = "Not yet available"
    /**
     * The caption that travels with the recap card (BUILD_PLAN 3.2).
     *
     * It explains the game, because the image is going to land in front of
     * people who have never heard of a leaderboard you win by losing.
     * Without that clause "I scrolled 1.2 km this week" reads as a boast
     * about the wrong thing.
     */
    const val RECAP_SHARE_FAILED = "Couldn't build your recap card"

    const val RECAP_SHARE_TEMPLATE =
        "I scrolled %s this week. Scrolla is a leaderboard where the lowest number wins."
    const val RECAP_EMPTY_HEADLINE = "nothing recorded yet"
    const val RECAP_EMPTY_BODY = "Your first full week will show up here."
    const val SETTINGS_DISPLAY_NAME_LABEL = "Display name"
    const val SETTINGS_DISPLAY_NAME_PLACEHOLDER = "Your name"
    const val SETTINGS_DISPLAY_NAME_SUBTEXT = "Shown to friends on the leaderboard"
    const val SETTINGS_DISPLAY_NAME_SAVED = "Name updated"
    const val SETTINGS_BACKUP_LABEL = "Backup sign-in"
    const val SETTINGS_BACKUP_SUBTEXT = "Add a phone number so you can sign in if you lose access to Google"
    const val SETTINGS_BACKUP_ADD = "Add phone number"
    const val SETTINGS_BACKUP_LINKED = "Phone number linked"
    const val SETTINGS_SIGN_OUT = "Sign out"
    const val SETTINGS_SIGN_OUT_TITLE = "Sign out of Scrolla?"
    const val SETTINGS_SIGN_OUT_BODY = "Tracking pauses. This account’s history remains on this device until deletion."
    // Scrolla keeps per-app history indefinitely (decision 2026-09-06). That is
    // a defensible choice only if the user can undo it, so this is the undo.
    // Worded as "app history" rather than "scroll events" because the user
    // recognises the App Breakdown screen, not the table behind it.
    // ── Tracking gap (P2.12) ──
    // Shown when the switch is on but nothing has been recorded for hours. Leads
    // with the evidence, because the whole reason this is worth interrupting for
    // is that the user cannot see the problem themselves: on a leaderboard where
    // lower wins, a dead tracker looks exactly like a good day.
    const val BANNER_GAP_TITLE_TEMPLATE = "Nothing recorded for %s"
    const val BANNER_GAP_BODY = "No recent scroll events. If you were scrolling, check your battery settings."
    const val BANNER_GAP_ACTION = "Fix"

    // The permanent home for the OEM background-kill steps, now that they no
    // longer block onboarding. Named for the outcome the user wants rather than
    // the mechanism — nobody opens Settings looking for "autostart".
    const val SETTINGS_KEEP_RUNNING_LABEL = "Keep tracking running"
    const val SETTINGS_KEEP_RUNNING_VALUE_TEMPLATE = "%s settings"

    // ── Restricted settings (Android 13+) ──
    // Android hides the Accessibility switch for apps installed outside the Play
    // Store until the user explicitly unlocks it. Scrolla is sideloaded by
    // decision (P0.5a), so this blocks *every* user on API 33+, on every
    // manufacturer. Discovered 2026-09-06 when a reinstall re-armed the block and
    // the switch could not be turned on at all.
    //
    // "Restricted setting" is quoted verbatim because that is the exact phrase
    // the system dialog shows — the user needs to recognise it, not parse a
    // paraphrase of it.
    const val RESTRICTED_HEADLINE = "Unlock the switch first"
    const val RESTRICTED_SUBHEADLINE =
        "Android hides Accessibility for apps installed outside the Play Store. " +
            "If you tap the switch and see “Restricted setting”, this is why."
    const val RESTRICTED_STEPS_HEADER = "Three taps"
    const val RESTRICTED_STEP_1 = "Tap the button below to open Scrolla's app info"
    const val RESTRICTED_STEP_2 = "Tap the ⋮ menu, top right"
    const val RESTRICTED_STEP_3 = "Choose “Allow restricted settings”"
    const val RESTRICTED_BUTTON = "Open app info"
    const val RESTRICTED_SKIP = "Mine isn't blocked — skip"
    const val RESTRICTED_WHY_LINK = "Why does Android do this?"
    const val RESTRICTED_WHY_BODY =
        "Accessibility is powerful, so Android makes sideloaded apps ask for it twice — " +
            "once from you here, and once from the system. It is a real protection against " +
            "apps that install quietly and then read your screen. Scrolla only reads scroll " +
            "distance, never content, but the block applies to every app equally."

    const val SETTINGS_CLEAR_HISTORY_LABEL = "Clear app history"
    const val SETTINGS_CLEAR_HISTORY_TITLE = "Clear your app history?"
    const val SETTINGS_CLEAR_HISTORY_BODY =
        "This deletes the record of which apps you scrolled and when, for every day before today.\n\n" +
            "Daily totals remain. Clearing old hourly evidence may change personal records.\n\n" +
            "This cannot be undone."
    const val SETTINGS_CLEAR_HISTORY_CONFIRM = "Clear history"
    const val SETTINGS_CLEAR_HISTORY_CANCEL = "Keep it"
    const val SETTINGS_CLEAR_HISTORY_IN_PROGRESS = "Clearing..."
    const val SETTINGS_CLEAR_HISTORY_DONE = "App history cleared"
    const val SETTINGS_CLEAR_HISTORY_FAILED = "Could not clear history — nothing was deleted"

    const val SETTINGS_DELETE_ACCOUNT = "Delete account"
    const val SETTINGS_HAPTICS_LABEL = "Haptic feedback"
    const val SETTINGS_HAPTICS_ON = "On"
    const val SETTINGS_HAPTICS_OFF = "Off"
    const val SETTINGS_PRIVACY_LABEL = "Privacy"

    // Screen 13: Privacy (BUILD_PLAN 1.6)
    //
    // Every claim here is checkable against the code, and several are checkable
    // against the device. Nothing on this screen is a promise where a fact was
    // available: an app that asks to observe every scroll a person makes does
    // not get to be vague about what it sees.
    const val PRIVACY_TITLE = "Privacy"

    // Two constants rather than one with a line break in it. The contrast
    // between the two sentences is the whole summary, so the break is
    // structural, not wrapping — it should not be at the mercy of screen width.
    const val PRIVACY_SUMMARY_HEADLINE_1 = "Scrolla estimates how far content moves."
    const val PRIVACY_SUMMARY_HEADLINE_2 = "It does not read screen text."
    const val PRIVACY_SUMMARY_BODY =
        "It runs on an accessibility service, which is a serious permission, so this page says exactly what that does and does not give it."

    const val PRIVACY_RECEIVES_SECTION = "What Scrolla receives"
    const val PRIVACY_RECEIVES_BODY =
        "One kind of signal: “a view was scrolled”. Each one tells Scrolla how far the content moved and which app it happened in. That becomes a distance, an hour, and a package name."

    const val PRIVACY_CANNOT_SECTION = "What it cannot see"
    const val PRIVACY_CANNOT_1 = "The words on your screen"
    const val PRIVACY_CANNOT_2 = "Anything you type, including passwords"
    const val PRIVACY_CANNOT_3 = "Your messages, photos, or accounts"
    const val PRIVACY_CANNOT_4 = "What any app is showing you"
    const val PRIVACY_CANNOT_FOOTNOTE =
        "This is not a promise we are asking you to take on trust. Scrolla declares canRetrieveWindowContent=“false”, so Android never sends it screen content in the first place. You can check it: Settings → Accessibility → Scrolla."

    const val PRIVACY_ON_DEVICE_SECTION = "What stays on this phone"
    const val PRIVACY_ON_DEVICE_BODY =
        "Your per-app breakdown — which apps you scrolled and how far in each. It is written to a database on this device and is never uploaded, not to your group and not to us. If you uninstall Scrolla without exporting it, it is gone."

    const val PRIVACY_LEAVES_SECTION = "What leaves this phone"
    const val PRIVACY_LEAVES_1_TITLE = "Your daily total, to your groups"
    const val PRIVACY_LEAVES_1_BODY = "Groups receive your account ID, display name, daily distance, update time and weekly totals when available. Group records include the name, date and distance."
    const val PRIVACY_LEAVES_2_TITLE = "Your daily totals, to your own backup"
    const val PRIVACY_LEAVES_2_BODY =
        "Stored against your account so a new phone can restore your history. Only you can read it. Per-app data is not included — which is also why a reinstall cannot bring it back."

    const val PRIVACY_LEAVES_3_TITLE = "Whether tracking is still working, to us"
    const val PRIVACY_LEAVES_3_BODY =
        "Whether the permission is on, whether the service is running, and when it last recorded anything — with your phone model and Android version. No distances and no app names. It exists because Android makers kill background services silently: without it, Scrolla can stop measuring on your phone and nobody, including us, would ever know."

    const val PRIVACY_CRASH_SECTION = "Crash reports"
    const val PRIVACY_CRASH_BODY =
        "When something fails, Scrolla sends the error and where it happened, tagged with your account id so repeated failures can be recognised as one person’s. It does not attach your distances or the names of the apps you scroll. Device model, Android version and free storage come with it."

    const val PRIVACY_RETENTION_SECTION = "How long it is kept"
    const val PRIVACY_RETENTION_BODY =
        "Indefinitely, by decision rather than oversight. Deleting data cannot be undone and a retention rule can always be added later, so Scrolla keeps it and gives you the switch instead."

    const val PRIVACY_REMOVE_SECTION = "Getting it all back, or gone"
    const val PRIVACY_REMOVE_BODY = "Export shares up to 365 daily rows and today’s top five app labels. Clear app history removes earlier app rows and their record eligibility evidence. Delete my account requires Google confirmation. If interrupted, retry from Settings. Old unassigned data requires clearing app storage."

    const val PRIVACY_PAYMENT_SECTION = "Payment apps"
    const val PRIVACY_PAYMENT_BODY =
        "Some payment apps refuse to run while any accessibility service is enabled, including Scrolla. That is their anti-fraud check doing its job, and Scrolla does not try to get around it. If one of yours does this, you can turn Scrolla off in Android’s Accessibility settings and back on afterwards."

    const val PRIVACY_FOOTER = "Updated 22 December 2026."

    const val SETTINGS_EXPORT_LABEL = "Export my data"
    const val SETTINGS_EXPORT_SUBJECT = "My Scrolla data"
    const val SETTINGS_DELETE_TITLE = "Delete your Scrolla account?"
    const val SETTINGS_DELETE_BODY = "Confirm with Google to remove this account, its local history, cloud totals and memberships. Tracking pauses during deletion. Legacy unassigned data and prior exports are separate. This cannot be undone."
    const val SETTINGS_DELETE_INPUT_HINT = "Type DELETE to confirm"
    const val SETTINGS_DELETE_CONFIRM = "Delete my account"
    const val SETTINGS_DELETE_CANCEL = "Keep my account"
    const val SETTINGS_DELETE_IN_PROGRESS = "Deleting your account..."
    const val SETTINGS_DELETE_ERROR = "Couldn't delete your account — try again or contact support"
    /** The only genuinely new string here. Every other delete-flow string below
     *  was written months ago and never rendered, including the type-to-confirm
     *  hint — the original design was stronger than a plain dialog and had
     *  simply never been wired up. */
    const val SETTINGS_DELETE_REAUTH = "For your security, sign in again before deleting your account"

    // =========================================
    // Screens 10-11: Groups
    // =========================================
    const val GROUP_SWITCHER_TITLE = "Your groups"
    const val GROUP_RENAME_ACTION = "Rename group"
    const val GROUP_RENAME_TITLE = "Rename this group"
    const val GROUP_RENAME_LABEL = "Group name"
    const val GROUP_RENAME_SAVE = "Save"
    const val GROUP_RENAME_CANCEL = "Cancel"
    const val GROUP_RENAME_FAILED = "Couldn't rename the group"
    const val GROUP_LEAVE_ACTION = "Leave group"
    const val GROUP_LEAVE_TITLE = "Leave this group?"

    /** Says the totals go too. Leaving while your numbers stay on the board
     *  would not be leaving. */
    const val GROUP_LEAVE_BODY =
        "You'll be removed from %s, and your totals in it will be deleted. You can rejoin later with the group code."
    const val GROUP_LEAVE_CONFIRM = "Leave"
    const val GROUP_LEAVE_CANCEL = "Stay"
    const val GROUP_LEAVE_FAILED = "Couldn't leave the group"
    const val GROUP_SWITCHER_WIDGET_LABEL = "Widget group"
    const val GROUP_SWITCHER_ADD = "+ Join another group"
    const val GROUP_SWITCHER_CREATE = "+ Create a new group"
    const val GROUP_SWITCHER_CODE_LABEL = "Code"
    const val GROUP_SWITCHER_SET_WIDGET = "Use this group on the widget"
    const val GROUP_SHARE_TEMPLATE = "Join my Scrolla group %1\$s with code %2\$s — https://rohit7606.github.io/scrolla-releases/?g=%2\$s"
    const val GROUP_SWITCHER_EMPTY = "You're not in any groups yet"
    const val GROUP_SWITCHER_EMPTY_BUTTON = "Join a group"
    const val JOIN_GROUP_TITLE = "Join a group"
    const val JOIN_GROUP_PLACEHOLDER = "Enter 6-digit code"
    const val JOIN_GROUP_BUTTON = "Join"
    const val JOIN_GROUP_SUCCESS_TEMPLATE = "You've joined %s"
    const val JOIN_GROUP_ERROR_NOT_FOUND = "Group not found — check the code"
    const val JOIN_GROUP_ERROR_ALREADY = "You're already in this group"
    const val JOIN_GROUP_ERROR_OWN = "That's your own group code"

    // =========================================
    // Screen 12: Weekly Recap
    // =========================================
    const val RECAP_HEADLINE = "Your week in scroll"
    const val RECAP_STAT_SUFFIX = "this week"
    const val RECAP_LANDMARK_PREFIX = "that's"
    const val RECAP_SHARE = "Share your recap"
    const val RECAP_SKIP = "Maybe later"
    const val RECAP_FOOTER = "Scrolla"

    /**
     * Only on the share card, never on the screen (BUILD_PLAN 3.2).
     * In the app the rules of the game are the app around it; in
     * someone else's feed there is no app around it, and a distance
     * with no framing reads as a boast about the wrong thing.
     */
    const val RECAP_SHARE_TAGLINE = "the one who scrolls least wins"

    // =========================================
    // Screen 13: Personal Records
    // =========================================
    const val RECORDS_TITLE = "Your records"
    const val RECORDS_BEST_DAY_LABEL = "lowest day"
    const val RECORDS_SEVEN_DAY_LABEL = "7-day average"
    const val RECORDS_EMPTY = "Your records will appear after a couple of days of data"

    // =========================================
    // Screen 14: Hall of Fame
    // =========================================
    const val HALL_OF_FAME_TITLE = "Group records"
    const val HALL_OF_FAME_PROGRESS_TEMPLATE = "You're %s from the group's best day"
    const val HALL_OF_FAME_HOLDER = "You hold the group's best day"
    const val HALL_OF_FAME_NO_RECORD_TITLE = "No record set yet"
    const val HALL_OF_FAME_NO_RECORD_BODY = "The first person to complete a day will set the record"

    // =========================================
    // Screen 15: App Breakdown
    // =========================================
    const val APP_BREAKDOWN_TITLE = "App breakdown"
    const val APP_BREAKDOWN_SUBTITLE = "Today's scroll by app — stays on your device"
    const val APP_BREAKDOWN_NUDGE_TEMPLATE = "Cutting %s by 20%% would put you in %s"
    const val APP_BREAKDOWN_BIGGEST_TEMPLATE = "%s is your biggest source today"
    const val APP_BREAKDOWN_EMPTY = "No app data yet today — keep scrolling"
    const val APP_BREAKDOWN_PRIVACY = "App breakdown stays on this device and is never shared with your group. It is kept until you clear it in Settings."
}
