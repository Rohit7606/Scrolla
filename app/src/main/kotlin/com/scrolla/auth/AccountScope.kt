package com.scrolla.auth

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import kotlinx.coroutines.sync.Mutex

/** All cloud synchronization and deletion share one barrier. Never reassign legacy rows. */
object AccountScope {
    val barrier = Mutex()
    val uid: String? get() = FirebaseAuth.getInstance().currentUser?.uid

    fun databaseName(owner: String?) = if (owner == null) "signed_out_health" else
        "account_" + owner.toByteArray().joinToString("") { "%02x".format(it) }

    private fun prefs(context: Context) = context.getSharedPreferences("account_state", Context.MODE_PRIVATE)
    fun consented(context: Context, owner: String) = prefs(context).getBoolean("consent_$owner", false)
    fun consent(context: Context, owner: String) {
        prefs(context).edit().putBoolean("consent_$owner", true).apply()
    }
    fun deleting(context: Context, owner: String) = prefs(context).getBoolean("delete_$owner", false)
    fun active(context: Context): String? = uid?.takeIf { consented(context, it) && !deleting(context, it) }
    fun markDeleting(context: Context, owner: String) {
        check(uid == owner && prefs(context).edit().putBoolean("delete_$owner", true).commit())
    }
    fun forget(context: Context, owner: String) {
        prefs(context).edit().remove("delete_$owner").remove("consent_$owner").apply()
    }
}
