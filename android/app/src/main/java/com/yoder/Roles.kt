package com.yoder

import android.app.role.RoleManager
import android.content.Context

/**
 * The home role, kept out of MainActivity on purpose: RoleManager only exists from API 29, and a
 * class that merely mentions it can fail verification on the unit's API 28 even from inside a
 * guarded branch. Nothing here loads unless the caller has already checked the version.
 */
object Roles {

    fun holdsHome(context: Context): Boolean {
        val roles = context.getSystemService(RoleManager::class.java) ?: return false
        return roles.isRoleHeld(RoleManager.ROLE_HOME)
    }
}
