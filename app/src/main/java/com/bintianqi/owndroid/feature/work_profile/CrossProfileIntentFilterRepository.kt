package com.bintianqi.owndroid.feature.work_profile

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import androidx.core.database.sqlite.transaction

class CrossProfileIntentFilterRepository(val database: SQLiteDatabase) {
    fun setFilter(
        id: Long?, data: IntentFilterOptions, emptyMime: Boolean, direction: Int
    ): Long {
        val cv = ContentValues()
        cv.put("direction", direction)
        cv.put("created_at", System.currentTimeMillis())
        cv.put("empty_mime", emptyMime)
        return database.transaction {
            val newId = if (id == null) {
                database.insert("cpif2", null, cv)
            } else {
                database.update("cpif2", cv, "id = ?", arrayOf(id.toString()))
                id
            }
            setFilterExtras(newId, data)
            newId
        }
    }

    /** Should be wrapped in a transaction */
    private fun setFilterExtras(id: Long, data: IntentFilterOptions) {
        database.delete("cpif_actions", "filter_id = ?", arrayOf(id.toString()))
        database.delete("cpif_categories", "filter_id = ?", arrayOf(id.toString()))
        database.delete("cpif_mime_types", "filter_id = ?", arrayOf(id.toString()))

        database.compileStatement(
            "INSERT INTO cpif_actions VALUES (?, ?)"
        ).use { stmt ->
            stmt.bindLong(1, id)
            data.actions.forEach {
                stmt.bindString(2, it)
                stmt.executeInsert()
            }
        }

        database.compileStatement(
            "INSERT INTO cpif_categories VALUES (?, ?)"
        ).use { stmt ->
            stmt.bindLong(1, id)
            data.categories.forEach {
                stmt.bindString(2, it)
                stmt.executeInsert()
            }
        }

        database.compileStatement(
            "INSERT INTO cpif_mime_types VALUES (?, ?)"
        ).use { stmt ->
            stmt.bindLong(1, id)
            data.mimeTypes.forEach {
                stmt.bindString(2, it)
                stmt.executeInsert()
            }
        }
    }

    fun setEnabled(id: Long, enabled: Boolean) {
        val cv = ContentValues()
        cv.put("enabled", if (enabled) 1 else 0)
        database.update("cpif2", cv, "id = ?", arrayOf(id.toString()))
    }

    fun getAllFilters(): List<IntentFilterEntry> {
        val allActions = mutableListOf<Pair<Long, String>>()
        database.rawQuery("SELECT * FROM cpif_actions", null).use {
            while (it.moveToNext()) allActions += it.getLong(0) to it.getString(1)
        }

        val allCategories = mutableListOf<Pair<Long, String>>()
        database.rawQuery("SELECT * FROM cpif_categories", null).use {
            while (it.moveToNext()) allCategories += it.getLong(0) to it.getString(1)
        }

        val allMimeTypes = mutableListOf<Pair<Long, String>>()
        database.rawQuery("SELECT * FROM cpif_mime_types", null).use {
            while (it.moveToNext()) allMimeTypes += it.getLong(0) to it.getString(1)
        }

        val list = mutableListOf<IntentFilterEntry>()
        database.rawQuery(
            "SELECT id, direction, created_at, enabled, empty_mime FROM cpif2 ORDER BY created_at DESC",
            null
        ).use { cursor ->
            while (cursor.moveToNext()) {
                val id = cursor.getLong(0)
                val options = IntentFilterOptions(
                    allActions.filter { it.first == id }.map { it.second },
                    allCategories.filter { it.first == id }.map { it.second },
                    allMimeTypes.filter { it.first == id }.map { it.second },
                )
                list += IntentFilterEntry(
                    id, options,
                    time = cursor.getLong(2),
                    emptyMime = cursor.getInt(4) != 0,
                    direction = cursor.getInt(1),
                    enabled = cursor.getInt(3) != 0
                )
            }
        }
        return list
    }

    fun deleteById(id: Long) {
        database.delete("cpif2", "id = ?", arrayOf("$id"))
    }

    fun deleteAllCrossProfileIntentFilters() {
        database.delete("cpif2", null, null)
    }

    fun migrateExtras() {
        val filters = mutableListOf<Pair<Long, IntentFilterOptions>>()
        database.rawQuery(
            "SELECT id, action_str, category, mime_type FROM cpif2", null
        ).use {
            while (it.moveToNext()) {
                filters += it.getLong(0) to IntentFilterOptions(
                    listOf(it.getString(1)), listOf(it.getString(2)), listOf(it.getString(3))
                )
            }
        }
        database.transaction {
            filters.forEach {
                setFilterExtras(it.first, it.second)
            }
        }
    }
}
