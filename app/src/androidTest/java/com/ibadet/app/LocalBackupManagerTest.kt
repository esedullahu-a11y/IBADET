package com.ibadet.app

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
    fun restoreRejectsFilesThatAreNotIbadetBackupsWithoutChangingPreferences() {
        val prefs = context.getSharedPreferences("ibadet_heading_appearance", 0)
        prefs.edit().putString("mode_Namazlarım", "text").commit()

        val result = runCatching {
            LocalBackupManager.restoreBackup(context, """{"format":"OTHER","version":1,"preferences":{}}""")
        }

        assertTrue(result.isFailure)
        assertEquals("text", prefs.getString("mode_Namazlarım", null))
    }
}
