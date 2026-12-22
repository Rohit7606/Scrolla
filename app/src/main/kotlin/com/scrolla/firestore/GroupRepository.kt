package com.scrolla.firestore

import android.util.Log
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.sync.withLock
import com.scrolla.auth.AccountScope

/** Raised when a user tries to join a group they are already a member of. */
class AlreadyInGroupException : Exception("You're already in this group")

/** One group the user belongs to, joined with the group's own metadata. */
data class GroupMembership(
    val groupId: String,
    val groupName: String,
    val displayName: String,
    val isPrimary: Boolean,
    val memberCount: Int,
    /**
     * When this user joined this group, epoch millis, or null for a membership
     * written before it was read back.
     *
     * Both `joinGroup` and `createGroup` have always written `joinedAt`, and
     * until 2026-09-07 nothing ever read it — so a group record could be set by
     * a day from before the group existed. See `RecordEligibility.notBefore`.
     */
    val joinedAt: Long? = null
)

/**
 * A membership row exactly as it is stored under `users/{uid}/groups`, with no
 * group metadata joined onto it (BUILD_PLAN 2.2c).
 *
 * [GroupMembership] is this plus a read of `groups/{id}` for the name and member
 * count, which is what a *screen* needs. A sync pass needs neither: it writes
 * totals keyed by group id and it bounds records by `joinedAt`, both of which
 * live on the membership itself. Reading the group document to get them cost a
 * read per group per pass for two fields nobody looked at.
 */
data class GroupMembershipRef(
    val groupId: String,
    val displayName: String,
    val joinedAt: Long?
)

/** One member's total for a single day, as stored under /groups/{id}/dailyTotals. */
data class MemberDailyTotal(
    val userId: String,
    val displayName: String,
    val totalKm: Float,
    /**
     * This member's own seven-day totals, written by their own device during
     * sync (BUILD_PLAN 3.3). Null when they have no data in that window —
     * absent, not zero, which is what makes someone who joined on Friday
     * ineligible for "most improved" rather than its biggest loser.
     *
     * They ride in this document rather than in a query of their own so the
     * award costs no reads: fourteen days x N members per board view would have
     * undone 2.2c several times over.
     */
    val last7Km: Float? = null,
    val prev7Km: Float? = null
)

/**
 * A group's board for one day, and whether it came off the wire or off the disk
 * (BUILD_PLAN 2.7a).
 *
 * Firestore keeps local persistence on by default, so a read with no network
 * succeeds from cache rather than failing — which is why 2.7's premise ("being
 * on the train reads as an error") turned out to be wrong on device. The board
 * is right to render. It was wrong to render *silently*: "1 of 1 synced today"
 * is a claim about right now, and from cache it can be hours old.
 *
 * The flag is returned with the data rather than exposed as a separate query so
 * it cannot drift from the rows it describes, and so a caller has to decide what
 * to do about it instead of not knowing there was anything to decide.
 */
data class GroupLeaderboard(
    val totals: List<MemberDailyTotal>,
    /** True when Firestore served this from disk — no server round trip. */
    val isFromCache: Boolean
)

/** A group's all-time best (lowest) single day, from the group metadata document. */
data class GroupRecord(
    val recordKm: Float,
    val recordHolder: String,
    val recordDate: String,
    val recordUid: String? = null
)

class GroupRepository(
    private val firestore: FirebaseFirestore = FirebaseFirestore.getInstance()
) {
    companion object {
        const val DELETED_HOLDER = "[deleted]"

        /** Matches the bound enforced in isGroupRename(). Both exist: the rule
         *  is the only one a hostile client cannot skip. */
        const val MAX_GROUP_NAME_LENGTH = 40
        private const val TAG = "GroupRepository"
        private const val GROUP_CODE_LENGTH = 6
    }

    private fun generateGroupCode(): String {
        val chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789"
        val random = java.security.SecureRandom()
        return (1..GROUP_CODE_LENGTH)
            .map { chars[random.nextInt(chars.length)] }
            .joinToString("")
    }

    /**
     * Creates a new group, adding the creator as the first member.
     * Returns the 6-digit group code on success.
     */
    private suspend fun addMembership(
        userId: String, displayName: String, code: String, newName: String?
    ) {
        check(AccountScope.active(com.google.firebase.FirebaseApp.getInstance().applicationContext) == userId)
        require(code.matches(Regex("[A-Z0-9]{6}")))
        val groups = firestore.collection("users").document(userId).collection("groups")
        val membership = groups.document(code)
        val current = kotlinx.coroutines.withTimeout(15_000L) {
            groups.get(com.google.firebase.firestore.Source.SERVER).await()
        }
        if (current.documents.any { it.id == code }) throw AlreadyInGroupException()
        val group = firestore.collection("groups").document(code)
        val batch = firestore.batch()
        if (newName == null) {
            // Joining requires the code but never grants a pre-join read.
            batch.update(group, "members", FieldValue.arrayUnion(userId))
        } else {
            require(newName.length in 1..MAX_GROUP_NAME_LENGTH)
            batch.set(group, mapOf(
                "groupName" to newName, "groupCode" to code,
                "createdBy" to userId, "createdAt" to FieldValue.serverTimestamp(),
                "members" to listOf(userId)
            ))
        }
        batch.set(membership, mapOf(
            "displayName" to displayName, "joinedAt" to FieldValue.serverTimestamp(),
            "isPrimary" to current.isEmpty
        ))
        kotlinx.coroutines.withTimeout(15_000L) { batch.commit().await() }
    }

    suspend fun createGroup(userId: String, displayName: String, groupName: String): Result<String> = runCatching {
        val code = generateGroupCode()
        AccountScope.barrier.withLock { addMembership(userId, displayName, code, groupName.trim()) }
        code
    }

    suspend fun joinGroup(userId: String, displayName: String, groupCode: String): Result<Unit> = runCatching {
        AccountScope.barrier.withLock { addMembership(userId, displayName, groupCode.trim().uppercase(), null) }
    }

    suspend fun getUserGroups(userId: String): Result<List<GroupMembership>> {
        return try {
            val memberships = firestore.collection("users").document(userId)
                .collection("groups").get().await()

            val groups = memberships.documents.mapNotNull { membership ->
                val groupId = membership.id
                val groupDoc = firestore.collection("groups").document(groupId).get().await()
                if (!groupDoc.exists()) {
                    // Group deleted out from under the membership — skip rather than
                    // render a ghost row.
                    Log.w(TAG, "Membership")
                    return@mapNotNull null
                }
                GroupMembership(
                    groupId = groupId,
                    groupName = groupDoc.getString("groupName") ?: groupId,
                    displayName = membership.getString("displayName") ?: "Unknown",
                    isPrimary = membership.getBoolean("isPrimary") ?: false,
                    memberCount = (groupDoc.get("members") as? List<*>)?.size ?: 0,
                    joinedAt = membership.getTimestamp("joinedAt")?.toDate()?.time
                )
            }
            Result.success(groups)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load groups")
            Result.failure(e)
        }
    }

    /**
     * Which groups this user belongs to — **one read**, no group documents
     * (BUILD_PLAN 2.2c).
     *
     * This is what a sync pass wants. [getUserGroups] answers the same question
     * and then reads `groups/{id}` for each one to get a name and a member
     * count, which a screen needs and a sync does not.
     *
     * A failure here is a failure, not an empty list. The distinction matters:
     * the caller must not read "no groups" out of "could not tell", mark the
     * pass a success and leave the user off every board for the day.
     */
    suspend fun getMemberships(userId: String): Result<List<GroupMembershipRef>> {
        return try {
            val memberships = firestore.collection("users").document(userId)
                .collection("groups").get().await()

            Result.success(
                memberships.documents.map { doc ->
                    GroupMembershipRef(
                        groupId = doc.id,
                        displayName = doc.getString("displayName") ?: "Unknown",
                        joinedAt = doc.getTimestamp("joinedAt")?.toDate()?.time
                    )
                }
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load memberships")
            Result.failure(e)
        }
    }

    /**
     * One day's totals for a group, ranked ascending — lowest km wins, per
     * `scrolla_project_summary.md`. A one-shot `get()`, never `onSnapshot()`
     * (SPRINT_LOG S2.4), so a leaderboard tab cannot hold an open listener.
     *
     * B only ever reads this collection; A's sync owns the writes
     * (`DATA_CONTRACT.md` §3.3).
     */
    suspend fun getGroupLeaderboard(groupId: String, date: String): Result<GroupLeaderboard> {
        return try {
            val snapshot = firestore.collection("groups").document(groupId)
                .collection("dailyTotals")
                .whereEqualTo("date", date)
                .get().await()

            val totals = snapshot.documents.mapNotNull { doc ->
                val userId = doc.getString("userId") ?: return@mapNotNull null
                val km = doc.getDouble("totalKm")?.toFloat() ?: return@mapNotNull null
                val submitted = doc.getTimestamp("updatedAt")?.toDate()?.time ?: return@mapNotNull null
                if (!ScorePolicy.rankable(km, submitted, System.currentTimeMillis())) return@mapNotNull null
                MemberDailyTotal(
                    userId = userId,
                    displayName = doc.getString("displayName") ?: "Unknown",
                    totalKm = km,
                    // Absent on every document written before 2026-09-15, and on
                    // any member still running an older build. getDouble returns
                    // null for a missing field, which is exactly the "no
                    // baseline" case the award already refuses to rank.
                    last7Km = doc.getDouble("last7Km")?.toFloat(),
                    prev7Km = doc.getDouble("prev7Km")?.toFloat()
                )
            }.sortedBy { it.totalKm }

            // Logged because the whole of 2.7a rests on this flag being true
            // when the server is unreachable, and that is a claim about
            // Firestore's behaviour on a real phone rather than about this
            // code. Verified on device with the radios off, 2026-09-14.
            if (snapshot.metadata.isFromCache) {
                Log.d(TAG, "Leaderboard served from CACHE")
            }

            Result.success(
                GroupLeaderboard(totals = totals, isFromCache = snapshot.metadata.isFromCache)
            )
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load leaderboard")
            Result.failure(e)
        }
    }

    /** The group's all-time record, or null if no record has been set yet. */
    suspend fun getGroupRecord(groupId: String): Result<GroupRecord?> {
        return try {
            val doc = firestore.collection("groups").document(groupId).get().await()
            val recordKm = doc.getDouble("recordKm")?.toFloat()
            val record = if (recordKm == null) {
                null
            } else {
                GroupRecord(
                    recordKm = recordKm,
                    recordHolder = doc.getString("recordHolder") ?: "Unknown",
                    recordDate = doc.getString("recordDate") ?: "",
                    recordUid = doc.getString("recordUid")
                )
            }
            Result.success(record)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load record")
            Result.failure(e)
        }
    }

    /**
     * Renames a group. Any member may do it — see `isGroupRename()` in
     * `firestore.rules` for why it is not creator-only.
     *
     * The name lives only on the group document; `getUserGroups()` reads it from
     * there rather than from the per-user membership record, so one write is
     * enough and no copies can drift.
     */
    suspend fun renameGroup(groupId: String, newName: String): Result<Unit> {
        val trimmed = newName.trim()
        if (trimmed.isEmpty() || trimmed.length > MAX_GROUP_NAME_LENGTH) {
            return Result.failure(IllegalArgumentException("Group name must be 1–$MAX_GROUP_NAME_LENGTH characters"))
        }
        return try {
            firestore.collection("groups").document(groupId)
                .update("groupName", trimmed).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to rename group")
            Result.failure(e)
        }
    }

    /**
     * Leaves a single group, taking this user's data in it with them.
     *
     * Removing only the `members` entry would leave their `dailyTotals`
     * documents behind, and the leaderboard reads those — so someone who had
     * left would keep appearing on the board with a live number, which is the
     * opposite of leaving.
     *
     * Account deletion reuses this operation, so the two cannot drift
     * apart: whatever "remove me from this group" means, it means the same thing
     * in both places.
     */
    suspend fun leaveGroup(groupId: String, userId: String, displayName: String): Result<Unit> =
        runCatching { AccountScope.barrier.withLock { kotlinx.coroutines.withTimeout(30_000L) { removeMembership(groupId, userId) } } }

    private suspend fun removeMembership(groupId: String, userId: String) {
            check(AccountScope.uid == userId)
            val group = firestore.collection("groups").document(groupId)
            val membership = firestore.collection("users").document(userId).collection("groups").document(groupId)
            // Retain the membership as a retry pointer until every score is gone.
            val rows = group.collection("dailyTotals").whereEqualTo("userId", userId)
                .get(com.google.firebase.firestore.Source.SERVER).await().documents
            for (chunk in rows.chunked(400)) {
                val batch = firestore.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            firestore.runTransaction { tx ->
                val snapshot = tx.get(group)
                val members = snapshot.get("members") as? List<*> ?: error("Membership unavailable")
                check(userId in members)
                if (members.size == 1) {
                    tx.delete(group)
                } else {
                    val changes = mutableMapOf<String, Any>("members" to FieldValue.arrayRemove(userId))
                    if (snapshot.getString("recordUid") == userId) {
                        for (key in listOf("recordUid", "recordKm", "recordHolder", "recordDate"))
                            changes[key] = FieldValue.delete()
                    }
                    if (snapshot.getString("createdBy") == userId) changes["createdBy"] = FieldValue.delete()
                    tx.update(group, changes)
                }
                tx.delete(membership)
                Unit
            }.await()
        }

    suspend fun deleteAllUserData(userId: String, displayName: String): Result<List<String>> = runCatching {
        val user = firestore.collection("users").document(userId)
        val groups = user.collection("groups").get(com.google.firebase.firestore.Source.SERVER).await()
        groups.documents.forEach { removeMembership(it.id, userId) }
        BackupRepository(firestore).deleteAll(userId).getOrThrow()
        user.delete().await()
        emptyList()
    }

    suspend fun updateGroupRecordIfBetter(
        groupId: String,
        displayName: String,
        day: String,
        candidateKm: Float,
        ownerUid: String
    ): Result<Boolean> {
        return try {
            val existing = getGroupRecord(groupId).getOrElse { return Result.failure(it) }
            if (existing != null && candidateKm >= existing.recordKm) {
                return Result.success(false)
            }
            firestore.collection("groups").document(groupId)
                .update(
                    mapOf(
                        "recordKm" to candidateKm,
                        "recordUid" to ownerUid,
                        "recordHolder" to displayName,
                        "recordDate" to day
                    )
                )
                .await()
            Log.d(TAG, "Group record")
            Result.success(true)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to update record")
            Result.failure(e)
        }
    }

    /**
     * Moves the primary flag to [groupId]. The primary group is the one the
     * widget shows, so exactly one membership may carry it.
     */
    suspend fun setPrimaryGroup(userId: String, groupId: String): Result<Unit> {
        return try {
            val memberships = firestore.collection("users").document(userId)
                .collection("groups").get().await()

            val batch = firestore.batch()
            memberships.documents.forEach { doc ->
                batch.update(doc.reference, "isPrimary", doc.id == groupId)
            }
            batch.commit().await()

            Log.d(TAG, "Primary group set to")
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to set primary group")
            Result.failure(e)
        }
    }
}
