package com.ibadet.app

import android.content.pm.ApplicationInfo
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class LocalBackupManagerTest {
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun androidAutomaticBackupIsEnabledAsASecondBackupLayer() {
        assertTrue(context.applicationInfo.flags and ApplicationInfo.FLAG_ALLOW_BACKUP != 0)
    }

    @Test
    fun backupIncludesHeadingAppearanceAndWidgetConfiguration() {
        val json = JSONObject(LocalBackupManager.createBackup(context))
        val preferences = json.getJSONObject("preferences")

        assertTrue(preferences.has("ibadet_heading_appearance"))
        assertTrue(preferences.has("ibadet_progress_widget"))
        assertTrue(preferences.has("ibadet_preferences"))
        assertTrue(preferences.has("ibadet_tracking"))
        assertTrue(preferences.has("prophets_manager"))
    }

    @Test
    fun manualBackupIncludesLiveAndDynamicallyCreatedFeaturePreferencesButNotPendingWidgetActions() {
        val live = context.getSharedPreferences("ibadet_live", 0)
        val custom = context.getSharedPreferences("ibadet_feature_Özel Bölüm", 0)
        val actions = context.getSharedPreferences("ibadet_widget_actions", 0)
        try {
            live.edit().putString("backup_test", "live").commit()
            custom.edit().putString("backup_test", "custom").commit()
            actions.edit().putString("pending_test", "do-not-replay").commit()

            val preferences = JSONObject(LocalBackupManager.createBackup(context)).getJSONObject("preferences")

            assertTrue(preferences.has("ibadet_live"))
            assertTrue(preferences.has("ibadet_feature_Özel Bölüm"))
            assertTrue(!preferences.has("ibadet_widget_actions"))
        } finally {
            live.edit().remove("backup_test").commit()
            custom.edit().remove("backup_test").commit()
            actions.edit().remove("pending_test").commit()
        }
    }

    @Test
    fun backupRestorePreservesCounterHistoryAndActiveSession() {
        val prefs = context.getSharedPreferences("ibadet_counter_history", 0)
        try {
            prefs.edit().clear().commit()
            CounterHistoryStore.recordChange(
                context, "Zikirlerim", "BackupTest", 5, 12,
                source = "APP", timestamp = 1_900_000_200_001L
            )
            CounterHistoryStore.recordChange(
                context, "Zikirlerim", "BackupTest", 12, 10,
                source = "WIDGET", timestamp = 1_900_000_200_002L
            )
            val beforeBackup = CounterHistoryStore.history(context, "Zikirlerim", "BackupTest")
            val beforeSession = CounterHistoryStore.session(context, "Zikirlerim", "BackupTest")!!
            val backup = LocalBackupManager.createBackup(context)
            assertTrue(JSONObject(backup).getJSONObject("preferences").has("ibadet_counter_history"))

            prefs.edit().clear().commit()
            assertTrue(CounterHistoryStore.history(context, "Zikirlerim", "BackupTest").isEmpty())
            assertEquals(null, CounterHistoryStore.session(context, "Zikirlerim", "BackupTest"))
            LocalBackupManager.restoreBackup(context, backup)

            val session = CounterHistoryStore.session(context, "Zikirlerim", "BackupTest")
            assertEquals(beforeSession.startedAt, session?.startedAt)
            assertEquals(beforeSession.startValue, session?.startValue)
            assertEquals(beforeSession.currentValue, session?.currentValue)
            assertEquals(beforeSession.plusTotal, session?.plusTotal)
            assertEquals(beforeSession.minusTotal, session?.minusTotal)
            assertEquals(beforeBackup.toSet(), CounterHistoryStore.history(context, "Zikirlerim", "BackupTest").toSet())
            assertEquals(5, session?.startValue)
            assertEquals(10, session?.currentValue)
            assertEquals(7, session?.plusTotal)
            assertEquals(2, session?.minusTotal)
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun backupRestoreKeepsFinishedSessionClosedAndRetainsItsLifecycleHistory() {
        val prefs = context.getSharedPreferences("ibadet_counter_history", 0)
        try {
            prefs.edit().clear().commit()
            CounterHistoryStore.recordChange(context, "Namazlarım", "Sabah", 2, 5)
            assertTrue(CounterHistoryStore.finishSession(context, "Namazlarım", "Sabah"))
            val backup = LocalBackupManager.createBackup(context)

            prefs.edit().clear().commit()
            LocalBackupManager.restoreBackup(context, backup)

            assertEquals(null, CounterHistoryStore.session(context, "Namazlarım", "Sabah"))
            val history = CounterHistoryStore.history(context, "Namazlarım", "Sabah")
            assertTrue(history.any { it.source == "SESSION_START" })
            assertTrue(history.any { it.source == "SESSION_FINISH" })
            assertTrue(history.any { it.source == "APP" && it.before == 2 && it.after == 5 })
        } finally {
            prefs.edit().clear().commit()
        }
    }

    @Test
    fun restoreCanRecreateCustomSectionPreferencesOnANewInstall() {
        val sectionName = "ibadet_feature_Yeni Bölüm"
        val backup = JSONObject()
            .put("format", "IBADET_BACKUP")
            .put("version", 1)
            .put(
                "preferences",
                JSONObject().put(sectionName, JSONObject().put("saved_entry", "korunmuş kayıt"))
            )
            .toString()

        LocalBackupManager.restoreBackup(context, backup)

        val restored = context.getSharedPreferences(sectionName, 0)
        assertEquals("korunmuş kayıt", restored.getString("saved_entry", null))
        restored.edit().clear().commit()
    }

    @Test
    fun restoreRejectsFilesThatAreNotIbadetBackupsWithoutChangingPreferences() {
        val prefs = context.getSharedPreferences("ibadet_heading_appearance", 0)
        prefs.edit().putString("mode_Namazlarım", "text").commit()

        val result = runCatching {
            LocalBackupManager.restoreBackup(context, """{"format":"OTHER","version":1,"preferences":{}}""")
        }

        assertTrue(result.isFailure)
        assertEquals("text", prefs.getString("mode_Namazlarım", null))
    }

    @Test
    fun restoreRejectsUnsupportedVersionWithoutChangingPreferences() {
        val prefs = context.getSharedPreferences("ibadet_heading_appearance", 0)
        prefs.edit().putString("backup_version_test", "keep").commit()
        val backup = """{"format":"IBADET_BACKUP","version":99,"preferences":{}}"""

        val result = runCatching { LocalBackupManager.restoreBackup(context, backup) }

        assertTrue(result.isFailure)
        assertEquals("keep", prefs.getString("backup_version_test", null))
        prefs.edit().remove("backup_version_test").commit()
    }

    @Test
    fun malformedLaterSectionIsRejectedBeforeAnyPreferenceIsChanged() {
        val headings = context.getSharedPreferences("ibadet_heading_appearance", 0)
        headings.edit().putString("restore_atomicity_test", "original").commit()
        val backup = JSONObject()
            .put("format", "IBADET_BACKUP")
            .put("version", 1)
            .put(
                "preferences",
                JSONObject()
                    .put("ibadet_heading_appearance", JSONObject().put("restore_atomicity_test", "replacement"))
                    .put("ibadet_progress_widget", JSONObject().put("invalid_nested_value", JSONObject().put("x", 1)))
            )
            .toString()

        val result = runCatching { LocalBackupManager.restoreBackup(context, backup) }

        assertTrue(result.isFailure)
        assertEquals("original", headings.getString("restore_atomicity_test", null))
        headings.edit().remove("restore_atomicity_test").commit()
    }

    @Test
    fun backupRestoreRoundTripsStringsNumbersBooleansAndStringSets() {
        val headings = context.getSharedPreferences("ibadet_heading_appearance", 0)
        val widget = context.getSharedPreferences("ibadet_progress_widget", 0)
        try {
            headings.edit()
                .putString("round_trip_text", "başlık")
                .putBoolean("round_trip_enabled", true)
                .putInt("round_trip_count", 42)
                .putLong("round_trip_timestamp", 1234567890123L)
                .putFloat("round_trip_scale", 1.25f)
                .commit()
            widget.edit().putStringSet("round_trip_sections", setOf("Namazlarım", "Zikirlerim")).commit()

            val backup = LocalBackupManager.createBackup(context)
            headings.edit().remove("round_trip_text").remove("round_trip_enabled")
                .remove("round_trip_count").remove("round_trip_timestamp").remove("round_trip_scale").commit()
            widget.edit().remove("round_trip_sections").commit()

            LocalBackupManager.restoreBackup(context, backup)

            assertEquals("başlık", headings.getString("round_trip_text", null))
            assertTrue(headings.getBoolean("round_trip_enabled", false))
            assertEquals(42, headings.getInt("round_trip_count", 0))
            assertEquals(1234567890123L, headings.getLong("round_trip_timestamp", 0L))
            assertEquals(1.25f, headings.getFloat("round_trip_scale", 0f), 0.001f)
            assertEquals(setOf("Namazlarım", "Zikirlerim"), widget.getStringSet("round_trip_sections", emptySet()))
        } finally {
            headings.edit().remove("round_trip_text").remove("round_trip_enabled")
                .remove("round_trip_count").remove("round_trip_timestamp").remove("round_trip_scale").commit()
            widget.edit().remove("round_trip_sections").commit()
        }
    }
}
