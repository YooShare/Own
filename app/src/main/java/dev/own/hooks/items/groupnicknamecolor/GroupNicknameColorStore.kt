package dev.own.hooks.items.groupnicknamecolor

import android.content.Context
import android.content.SharedPreferences
import dev.own.hooks.items.membertitle.MemberTitleStore
import dev.own.hooks.items.realtail.RealNameTailStore
import dev.own.preferences.OwnStorage

class GroupNicknameColorStore(context: Context) {
    private val prefs: SharedPreferences =
        OwnStorage.preferences(context, GroupNicknameColorSettings.PREFS_NAME)

    fun isEnabled(): Boolean =
        prefs.getBoolean(GroupNicknameColorSettings.KEY_ENABLE, GroupNicknameColorSettings.DEFAULT_ENABLE)

    fun color(): MemberTitleStore.ColorSpec? = MemberTitleStore.parseColorSpec(
        prefs.getString(GroupNicknameColorSettings.KEY_COLOR, GroupNicknameColorSettings.DEFAULT_COLOR)
    )

    fun weight(): Int = RealNameTailStore.cleanWeight(
        prefs.getInt(GroupNicknameColorSettings.KEY_WEIGHT, GroupNicknameColorSettings.DEFAULT_WEIGHT)
    )

    companion object {
        fun cleanColorSpec(value: String?): String = RealNameTailStore.cleanColorSpec(value)

        fun cleanWeight(value: Int): Int = RealNameTailStore.cleanWeight(value)
    }
}
