package com.ibadet.app

import android.content.Context
import android.content.SharedPreferences
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object LocalBackupManager {
    private const val MAX_BACKUP_CHARS = 10 * 1024 * 1024

    private val preferenceNames = listOf(
        "ibadet_preferences",
        "ibadet_heading_appearance",
        "ibadet_progress_widget",
        "ibadet_location",
        "ibadet_notification_preferences",
        "ibadet_live",
        "ibadet_history",
        "ibadet_counter_history",
        "ibadet_tracking",
        "ibadet_counter_media",
        "ibadet_dhikr_years", "ibadet_fasting_years",
        "ibadet_quran",
        "ibadet_quran_meal",
        "ibadet_feature_Notlarım",
        "ibadet_feature_Geçmişlerim",
        "ibadet_feature_Ramazanlarım",
        "ibadet_feature_Farz Namazlarımın Tesbihatları",
        "ibadet_feature_Takvimim",
        "ibadet_feature_Peygamberlerimiz",
        "ibadet_feature_Zikirlerim",
        "prophets_manager"
    )

    // Pending widget approvals must not be replayed after restoring a backup.
    private val excludedPreferenceNames = setOf("ibadet_widget_actions")

    private fun allPreferenceNames(context: Context): List<String> {
        val storedNames = File(context.applicationInfo.dataDir, "shared_prefs")
            .listFiles()
            .orEmpty()
            .asSequence()
            .filter { it.isFile && it.name.endsWith(".xml") }
            .map { it.name.removeSuffix(".xml") }
            .toList()
        return (preferenceNames + storedNames)
            .filter { it.startsWith("ibadet_") || it == "prophets_manager" }
            .filterNot { it in excludedPreferenceNames }
            .distinct()
            .sorted()
    }

    fun createBackup(context: Context): String {
        val root = JSONObject()
        root.put("format", "IBADET_BACKUP")
        root.put("version", 1)
        root.put("created_at", System.currentTimeMillis())
        val all = JSONObject()
        allPreferenceNames(context).forEach { name ->
            val source = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val values = JSONObject()
            source.all.forEach { (key, value) ->
                when (value) {
                    is Set<*> -> values.put(key, JSONArray(value.filterIsInstance<String>().toSet()))
                    null -> values.put(key, JSONObject.NULL)
                    else -> values.put(key, value)
                }
            }
            all.put(name, values)
        }
        root.put("preferences", all)
        return root.toString(2)
    }

    /**
     * Parses and validates the complete backup before changing any preference file.
     * Each file is committed synchronously; if a write fails, already-touched files
     * are restored from their in-memory snapshots.
     */
    fun restoreBackup(context: Context, content: String) {
        require(content.isNotBlank() && content.length <= MAX_BACKUP_CHARS) {
            "Yedek dosyası boş veya izin verilen boyuttan büyük."
        }

        val root = JSONObject(content)
        require(root.optString("format") == "IBADET_BACKUP") {
            "Bu dosya İBADET yedeği değil."
        }
        require(root.optInt("version", -1) == 1) {
            "Bu yedek biçiminin sürümü desteklenmiyor."
        }
        val all = root.optJSONObject("preferences")
            ?: throw IllegalArgumentException("Yedekte tercihler bölümü bulunamadı.")

        // Decode every supported preference before the first write. This prevents a
        // malformed later section from leaving earlier sections partially restored.
        val decoded = linkedMapOf<String, Map<String, Any?>>()
        val names = all.keys()
        while (names.hasNext()) {
            val name = names.next()
            if (name !in preferenceNames && !name.startsWith("ibadet_feature_")) continue
            if (name in excludedPreferenceNames) continue
            val values = all.optJSONObject(name)
                ?: throw IllegalArgumentException("Yedekte '$name' bölümü geçersiz.")
            val decodedValues = linkedMapOf<String, Any?>()
            val keys = values.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                decodedValues[key] = decodeValue(values.get(key))
            }
            decoded[name] = decodedValues
        }

        val snapshots = linkedMapOf<String, Map<String, Any?>>()
        try {
            decoded.forEach { (name, values) ->
                val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
                snapshots[name] = snapshot(prefs)
                val editor = prefs.edit().clear()
                values.forEach { (key, value) -> putValue(editor, key, value) }
                check(editor.commit()) { "Yedek '$name' bölümü diske yazılamadı." }
            }
        } catch (failure: Exception) {
            var rollbackFailure: Exception? = null
            snapshots.entries.toList().asReversed().forEach { (name, values) ->
                runCatching {
                    val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
                    values.forEach { (key, value) -> putValue(editor, key, value) }
                    check(editor.commit()) { " '$name' bölümü geri yüklenemedi." }
                }.onFailure { rollbackFailure = it as? Exception ?: RuntimeException(it) }
            }
            if (rollbackFailure != null) {
                failure.addSuppressed(rollbackFailure!!)
            }
            throw IllegalStateException("Yedek geri yüklenemedi; önceki kayıtlar geri alınmaya çalışıldı.", failure)
        }
    }

    private fun decodeValue(value: Any?): Any? = when (value) {
        JSONObject.NULL -> null
        is String, is Boolean, is Int, is Long -> value
        is Double -> {
            require(value.isFinite() && value >= -Float.MAX_VALUE.toDouble() && value <= Float.MAX_VALUE.toDouble()) {
                "Yedekte desteklenmeyen sayısal değer var."
            }
            value.toFloat()
        }
        is JSONArray -> buildSet {
            for (index in 0 until value.length()) {
                val item = value.get(index)
                require(item is String) { "Yedekteki liste yalnızca metin içerebilir." }
                add(item)
            }
        }
        else -> throw IllegalArgumentException("Yedekte desteklenmeyen veri türü var.")
    }

    private fun snapshot(prefs: SharedPreferences): Map<String, Any?> =
        prefs.all.mapValues { (_, value) ->
            if (value is Set<*>) value.filterIsInstance<String>().toSet() else value
        }

    private fun putValue(editor: SharedPreferences.Editor, key: String, value: Any?) {
        when (value) {
            null -> editor.remove(key)
            is String -> editor.putString(key, value)
            is Boolean -> editor.putBoolean(key, value)
            is Int -> editor.putInt(key, value)
            is Long -> editor.putLong(key, value)
            is Float -> editor.putFloat(key, value)
            is Set<*> -> editor.putStringSet(key, value.filterIsInstance<String>().toSet())
            else -> throw IllegalArgumentException("Desteklenmeyen tercih değeri: $key")
        }
    }
}
