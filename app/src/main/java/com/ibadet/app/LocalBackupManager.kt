package com.ibadet.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

object LocalBackupManager {
    private val preferenceNames = listOf(
        "ibadet_preferences",
        "ibadet_heading_appearance",
        "ibadet_progress_widget",
        "ibadet_location",
        "ibadet_notification_preferences",
        "ibadet_history",
        "ibadet_tracking",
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

    fun createBackup(context: Context): String {
        val root = JSONObject()
        root.put("format", "IBADET_BACKUP")
        root.put("version", 1)
        root.put("created_at", System.currentTimeMillis())
        val all = JSONObject()
        preferenceNames.forEach { name ->
            val source = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val values = JSONObject()
            source.all.forEach { (key, value) ->
                when (value) {
                    is Set<*> -> values.put(key, JSONArray(value.filterIsInstance<String>()))
                    null -> values.put(key, JSONObject.NULL)
                    else -> values.put(key, value)
                }
            }
            all.put(name, values)
        }
        root.put("preferences", all)
        return root.toString(2)
    }

    fun restoreBackup(context: Context, content: String) {
        val root = JSONObject(content)
        require(root.optString("format") == "IBADET_BACKUP") { "Bu dosya İBADET yedeği değil." }
        val all = root.getJSONObject("preferences")
        val names = all.keys()
        while (names.hasNext()) {
            val name = names.next()
            if (name !in preferenceNames) continue
            val values = all.getJSONObject(name)
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit().clear()
            val keys = values.keys()
            while (keys.hasNext()) {
                val key = keys.next()
                when (val value = values.get(key)) {
                    JSONObject.NULL -> editor.remove(key)
                    is JSONArray -> {
                        val set = buildSet {
                            for (i in 0 until value.length()) add(value.getString(i))
                        }
                        editor.putStringSet(key, set)
                    }
                    is Boolean -> editor.putBoolean(key, value)
                    is Int -> editor.putInt(key, value)
                    is Long -> editor.putLong(key, value)
                    is Double -> editor.putFloat(key, value.toFloat())
                    else -> editor.putString(key, value.toString())
                }
            }
            editor.apply()
        }
    }
}
