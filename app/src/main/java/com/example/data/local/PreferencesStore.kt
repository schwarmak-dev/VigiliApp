package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.Hemisphere
import com.example.domain.model.NotificationPreferences
import com.example.domain.model.PostCategory
import com.example.domain.tarot.DailyCardState
import com.example.domain.tarot.DailyTarotDeck
import com.example.ui.theme.AppThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.vigiliaDataStore by preferencesDataStore(name = "vigilia_prefs")

class PreferencesStore(private val context: Context) {
    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val HEMISPHERE = stringPreferencesKey("hemisphere")
        val SESSION_USER_ID = stringPreferencesKey("session_user_id")
        val ONBOARDING_DISMISSED = booleanPreferencesKey("onboarding_dismissed")
    }

    private fun draftTextKey(userId: String) = stringPreferencesKey("draft_text_$userId")
    private fun draftCategoryKey(userId: String) = stringPreferencesKey("draft_category_$userId")
    private fun dailyCardDateKey(userId: String) = stringPreferencesKey("daily_card_date_$userId")
    private fun dailyCardIndexKey(userId: String) = intPreferencesKey("daily_card_index_$userId")
    private fun notifyDmKey(userId: String) = booleanPreferencesKey("notify_dm_$userId")
    private fun notifyGroupsKey(userId: String) = booleanPreferencesKey("notify_groups_$userId")
    private fun notifyRitualsKey(userId: String) = booleanPreferencesKey("notify_rituals_$userId")
    private fun lastNotifiedAtKey(userId: String) = longPreferencesKey("last_notified_at_$userId")

    val themeMode: Flow<AppThemeMode> = context.vigiliaDataStore.data.map { prefs ->
        AppThemeMode.fromId(prefs[Keys.THEME_MODE])
    }

    val hemisphere: Flow<Hemisphere> = context.vigiliaDataStore.data.map { prefs ->
        Hemisphere.fromId(prefs[Keys.HEMISPHERE])
    }

    val sessionUserId: Flow<String?> = context.vigiliaDataStore.data.map { prefs ->
        prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() }
    }

    val onboardingDismissed: Flow<Boolean> = context.vigiliaDataStore.data.map { prefs ->
        prefs[Keys.ONBOARDING_DISMISSED] ?: false
    }

    val draftText: Flow<String> = context.vigiliaDataStore.data.map { prefs ->
        val uid = prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() } ?: return@map ""
        prefs[draftTextKey(uid)].orEmpty()
    }

    val draftCategory: Flow<PostCategory> = context.vigiliaDataStore.data.map { prefs ->
        val uid = prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() } ?: return@map PostCategory.GENERAL
        PostCategory.fromLabel(prefs[draftCategoryKey(uid)])
    }

    val dailyCardState: Flow<DailyCardState> = context.vigiliaDataStore.data.map { prefs ->
        val uid = prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() }
        DailyCardState(
            todayKey = DailyTarotDeck.todayKey(),
            lockedDateKey = uid?.let { prefs[dailyCardDateKey(it)] },
            lockedCardIndex = uid?.let { prefs[dailyCardIndexKey(it)] }
        )
    }

    val notificationPreferences: Flow<NotificationPreferences> = context.vigiliaDataStore.data.map { prefs ->
        val uid = prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() }
            ?: return@map NotificationPreferences()
        NotificationPreferences(
            dmEnabled = prefs[notifyDmKey(uid)] ?: true,
            groupsEnabled = prefs[notifyGroupsKey(uid)] ?: true,
            ritualsEnabled = prefs[notifyRitualsKey(uid)] ?: true
        )
    }

    val lastNotifiedAt: Flow<Long> = context.vigiliaDataStore.data.map { prefs ->
        val uid = prefs[Keys.SESSION_USER_ID]?.takeIf { it.isNotBlank() } ?: return@map 0L
        prefs[lastNotifiedAtKey(uid)] ?: 0L
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.vigiliaDataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setHemisphere(hemisphere: Hemisphere) {
        context.vigiliaDataStore.edit { it[Keys.HEMISPHERE] = hemisphere.id }
    }

    suspend fun setOnboardingDismissed(dismissed: Boolean) {
        context.vigiliaDataStore.edit { it[Keys.ONBOARDING_DISMISSED] = dismissed }
    }

    suspend fun setSessionUserId(userId: String?) {
        context.vigiliaDataStore.edit { prefs ->
            if (userId.isNullOrBlank()) {
                prefs.remove(Keys.SESSION_USER_ID)
            } else {
                prefs[Keys.SESSION_USER_ID] = userId
            }
        }
    }

    suspend fun saveDraft(userId: String, text: String, category: PostCategory) {
        if (userId.isBlank()) return
        context.vigiliaDataStore.edit { prefs ->
            prefs[draftTextKey(userId)] = text
            prefs[draftCategoryKey(userId)] = category.label
        }
    }

    suspend fun clearDraft(userId: String) {
        if (userId.isBlank()) return
        context.vigiliaDataStore.edit { prefs ->
            prefs.remove(draftTextKey(userId))
            prefs.remove(draftCategoryKey(userId))
        }
    }

    suspend fun lockDailyCardForToday(userId: String, todayKey: String, cardIndex: Int) {
        if (userId.isBlank()) return
        val dateKey = dailyCardDateKey(userId)
        val indexKey = dailyCardIndexKey(userId)
        context.vigiliaDataStore.edit { prefs ->
            if (prefs[dateKey] != todayKey || prefs[indexKey] == null) {
                prefs[dateKey] = todayKey
                prefs[indexKey] = cardIndex
            }
        }
    }

    suspend fun setNotificationPreferences(
        userId: String,
        dmEnabled: Boolean,
        groupsEnabled: Boolean,
        ritualsEnabled: Boolean
    ) {
        if (userId.isBlank()) return
        context.vigiliaDataStore.edit { prefs ->
            prefs[notifyDmKey(userId)] = dmEnabled
            prefs[notifyGroupsKey(userId)] = groupsEnabled
            prefs[notifyRitualsKey(userId)] = ritualsEnabled
        }
    }

    suspend fun setLastNotifiedAt(userId: String, timestamp: Long) {
        if (userId.isBlank()) return
        context.vigiliaDataStore.edit { prefs ->
            val current = prefs[lastNotifiedAtKey(userId)] ?: 0L
            if (timestamp > current) {
                prefs[lastNotifiedAtKey(userId)] = timestamp
            }
        }
    }
}
