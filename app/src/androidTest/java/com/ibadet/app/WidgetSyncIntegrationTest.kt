package com.ibadet.app

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WidgetSyncIntegrationTest {
    private val context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearSyncState() {
        listOf(
            "ibadet_widget_actions",
            "ibadet_progress_widget",
            "ibadet_feature_Zikirlerim",
            "ibadet_feature_Farz Namazlarımın Tesbihatları",
            "ibadet_tracking",
            "ibadet_counter_history"
        ).forEach { name ->
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear().commit()
        }
    }

    @Test
    fun widgetTapQueuesTheConfiguredActionForTheAppWithoutChangingSourceData() {
        val widgetId = 812
        context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE).edit()
            .putString("widget_${widgetId}_section", "Zikirlerim")
            .putString("widget_${widgetId}_item", "Sübhanallah")
            .commit()
        val source = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
        source.edit().putInt("dhikr_Sübhanallah", 17).commit()
        val recordingContext = RecordingContext(context)

        AllahDhikrWidgetProvider().onReceive(
            recordingContext,
            Intent(context, AllahDhikrWidgetProvider::class.java)
                .setAction("com.ibadet.app.action.ALLAH_DHIKR_PLUS")
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        )

        val pending = WidgetActionStore.pending(context).single()
        assertEquals("Zikirlerim", pending.section)
        assertEquals("Sübhanallah", pending.item)
        assertEquals("ZIKIR_PLUS", pending.operation)
        assertEquals("BEKLIYOR", pending.decision)
        assertEquals(17, source.getInt("dhikr_Sübhanallah", -1))
        assertNotNull(recordingContext.startedIntent)
        assertEquals(
            "Zikirlerim",
            recordingContext.startedIntent?.getStringExtra(MainActivity.EXTRA_OPEN_SECTION)
        )
        assertEquals(
            "Sübhanallah",
            recordingContext.startedIntent?.getStringExtra(MainActivity.EXTRA_OPEN_ITEM)
        )
    }

    @Test
    fun widgetInstancesUseTheirOwnSectionAndItemConfiguration() {
        val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
        widgetPrefs.edit()
            .putString("widget_901_section", "Farz Namazlarımın Tesbihatları")
            .putString("widget_901_item", "Sabah")
            .putString("widget_902_section", "Zikirlerim")
            .putString("widget_902_item", "Elhamdülillah")
            .commit()
        val recordingContext = RecordingContext(context)
        val provider = AllahDhikrWidgetProvider()

        provider.onReceive(recordingContext, Intent(context, AllahDhikrWidgetProvider::class.java)
            .setAction("com.ibadet.app.action.ALLAH_DHIKR_PLUS")
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 901))
        provider.onReceive(recordingContext, Intent(context, AllahDhikrWidgetProvider::class.java)
            .setAction("com.ibadet.app.action.ALLAH_DHIKR_MINUS")
            .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, 902))

        val pending = WidgetActionStore.pending(context).associateBy { it.item }
        assertEquals("COUNTER_PLUS", pending.getValue("Sabah").operation)
        assertEquals("Farz Namazlarımın Tesbihatları", pending.getValue("Sabah").section)
        assertEquals("ZIKIR_MINUS", pending.getValue("Elhamdülillah").operation)
        assertEquals("Zikirlerim", pending.getValue("Elhamdülillah").section)
    }

    @Test
    fun widgetSummaryReadsTheLatestAppOwnedCounterAndTrackingValues() {
        val zikirPrefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
        zikirPrefs.edit().putInt("dhikr_Allah", 42).commit()
        val zikirSummary = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Zikirlerim", "Allah")
        assertTrue(zikirSummary.contains("Tamamlanan sayı: 42"))
        assertTrue(zikirSummary.contains("Hedeflenen sayı: 0"))
        assertTrue(zikirSummary.contains("Tamamlanmayan sayı: 0"))
        assertTrue(AllahDhikrWidgetProvider.widgetSummaryFor(context, "Allah", "Allah").contains("Tamamlanan sayı: 42"))

        val prayerPrefs = context.getSharedPreferences(
            "ibadet_feature_Farz Namazlarımın Tesbihatları",
            Context.MODE_PRIVATE
        )
        prayerPrefs.edit().putInt("counter_Sabah", 9).commit()
        assertEquals(
            true,
            AllahDhikrWidgetProvider.widgetSummaryFor(context, "Farz Namazlarımın Tesbihatları", "Sabah").contains("Tamamlanan sayı: 9")
        )

        context.getSharedPreferences("ibadet_tracking", Context.MODE_PRIVATE).edit()
            .putStringSet("completed", setOf("Namazlarım:1", "Namazlarım:2", "Namazlarım • Sabah:1"))
            .commit()
        val generalPrayerSummary = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Namazlarım", "Genel")
        assertTrue(generalPrayerSummary.startsWith("Tamamlanan sayı: 3"))
        assertTrue(generalPrayerSummary.contains("Hedeflenen sayı:"))
        assertTrue(generalPrayerSummary.contains("Tamamlanmayan sayı:"))
        val morningPrayerSummary = AllahDhikrWidgetProvider.widgetSummaryFor(context, "Namazlarım", "Sabah")
        assertTrue(morningPrayerSummary.startsWith("Tamamlanan sayı: 1"))
        assertTrue(morningPrayerSummary.contains("Hedeflenen sayı:"))
        assertTrue(morningPrayerSummary.contains("Tamamlanmayan sayı:"))

        context.getSharedPreferences("ibadet_history", Context.MODE_PRIVATE).edit()
            .putStringSet("entries", setOf("1|İlk kayıt", "2|İkinci kayıt"))
            .commit()
        assertEquals(
            "Kayıt: 2",
            AllahDhikrWidgetProvider.widgetSummaryFor(context, "Geçmişlerim", "")
        )
    }

    private class RecordingContext(base: Context) : ContextWrapper(base) {
        var startedIntent: Intent? = null
            private set

        override fun startActivity(intent: Intent) {
            startedIntent = Intent(intent)
        }
    }
    @Test
    fun widgetTapApprovalWritesAppCounterAndRefreshesWidgetForBothCounterTypes() {
        val provider = AllahDhikrWidgetProvider()
        val recordingContext = RecordingContext(context)
        val widgetPrefs = context.getSharedPreferences("ibadet_progress_widget", Context.MODE_PRIVATE)
        val zikirPrefs = context.getSharedPreferences("ibadet_feature_Zikirlerim", Context.MODE_PRIVATE)
        val tesbihatPrefs = context.getSharedPreferences(
            "ibadet_feature_Farz Namazlarımın Tesbihatları", Context.MODE_PRIVATE
        )

        val zikirWidgetId = 813
        widgetPrefs.edit()
            .putString("widget_${zikirWidgetId}_section", "Zikirlerim")
            .putString("widget_${zikirWidgetId}_item", "Allah")
            .commit()
        zikirPrefs.edit().putInt("dhikr_Allah", 20).commit()
        provider.onReceive(
            recordingContext,
            Intent(context, AllahDhikrWidgetProvider::class.java)
                .setAction("com.ibadet.app.action.ALLAH_DHIKR_PLUS")
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, zikirWidgetId)
        )
        val zikirAction = WidgetActionStore.pending(context).single()
        assertEquals(20, zikirPrefs.getInt("dhikr_Allah", -1))
        assertTrue(applyApprovedWidgetCounterAction(context, zikirAction))
        assertEquals(21, zikirPrefs.getInt("dhikr_Allah", -1))
        assertTrue(AllahDhikrWidgetProvider.widgetSummaryFor(context, "Zikirlerim", "Allah").contains("Tamamlanan sayı: 21"))

        val tesbihatWidgetId = 814
        widgetPrefs.edit()
            .putString("widget_${tesbihatWidgetId}_section", "Farz Namazlarımın Tesbihatları")
            .putString("widget_${tesbihatWidgetId}_item", "Sabah")
            .commit()
        tesbihatPrefs.edit().putInt("counter_Sabah", 6).commit()
        provider.onReceive(
            recordingContext,
            Intent(context, AllahDhikrWidgetProvider::class.java)
                .setAction("com.ibadet.app.action.ALLAH_DHIKR_PLUS")
                .putExtra(android.appwidget.AppWidgetManager.EXTRA_APPWIDGET_ID, tesbihatWidgetId)
        )
        val tesbihatAction = WidgetActionStore.pending(context).single()
        assertEquals(6, tesbihatPrefs.getInt("counter_Sabah", -1))
        assertTrue(applyApprovedWidgetCounterAction(context, tesbihatAction))
        assertEquals(7, tesbihatPrefs.getInt("counter_Sabah", -1))
        assertEquals(
            true,
            AllahDhikrWidgetProvider.widgetSummaryFor(context, "Farz Namazlarımın Tesbihatları", "Sabah").contains("Tamamlanan sayı: 7")
        )
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, zikirAction.id)?.decision)
        assertEquals("ONAYLANDI", WidgetActionStore.action(context, tesbihatAction.id)?.decision)
    }

}
