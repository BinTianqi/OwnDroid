package com.bintianqi.owndroid

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.bintianqi.owndroid.feature.applications.AppGroupRepository
import com.bintianqi.owndroid.feature.work_profile.CrossProfileIntentFilterRepository

class MyDbHelper(
    val context: Context, name: String = "data"
): SQLiteOpenHelper(context, name, null, 16) {
    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(getSQL("sql/ct/dhizuku_clients.sql"))

        db.execSQL(getSQL("sql/ct/security_logs.sql"))
        db.execSQL(getSQL("sql/ct/network_logs.sql"))

        db.execSQL(getSQL("sql/ct/app_groups.sql"))
        db.execSQL(getSQL("sql/ct/app_group_apps.sql"))

        db.execSQL(getSQL("sql/ct/cpif2.sql"))
        db.execSQL(getSQL("sql/ct/cpif_actions.sql"))
        db.execSQL(getSQL("sql/ct/cpif_mime_types.sql"))
        db.execSQL(getSQL("sql/ct/cpif_categories.sql"))

        db.execSQL(TIME_BLOCK_RULES_TABLE)
        db.execSQL(TIME_BLOCK_SUSPENDED_TABLE)
        db.execSQL(TIME_BLOCK_USAGE_TABLE)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        Log.d(TAG, "Upgrading database from $oldVersion to $newVersion")
        if (oldVersion < 2) {
            db.execSQL(getSQL("sql/ct/security_logs.sql"))
        }
        if (oldVersion < 3) {
            db.execSQL(getSQL("sql/ct/network_logs.sql"))
        }
        if (oldVersion < 4) {
            db.execSQL(getSQL("sql/ct/old/app_groups_v1.sql"))
        }
        if (oldVersion < 8) {
            db.execSQL(getSQL("sql/ct/old/cpif.sql"))
        }
        if (oldVersion < 9) {
            db.execSQL("DROP TABLE cpif")
            db.execSQL(getSQL("sql/ct/old/cpif2_v1.sql"))
        }
        if (oldVersion < 10) {
            db.execSQL("ALTER TABLE cpif2 ADD COLUMN enabled INTEGER DEFAULT TRUE")
        }
        if (oldVersion < 11) {
            // Table `cpif2` won't have column `enabled` if the table is created at version 10
            // It will only have that column if it's upgraded from a previous version
            // At this point, we don't know whether that table has that column
            // So, re-create that table to ensure it has that column
            db.execSQL("DROP TABLE cpif2")
            db.execSQL(getSQL("sql/ct/old/cpif2_v2.sql"))
        }
        if (oldVersion < 12) {
            db.execSQL(TIME_BLOCK_RULES_TABLE)
            db.execSQL(TIME_BLOCK_SUSPENDED_TABLE)
        }
        if (oldVersion < 13) {
            db.execSQL(TIME_BLOCK_USAGE_TABLE)
        }
        if (oldVersion < 14) {
            val repo = AppGroupRepository(db)
            val groups = repo.getAppGroupsV1()
            // Dropping column leads to crashes on older Android versions, see issue #382
            // So we simply keep that column
            //db.execSQL("ALTER TABLE app_groups DROP COLUMN apps")
            db.execSQL(getSQL("sql/ct/app_group_apps.sql"))
            groups.forEach {
                repo.setGroupApps(it.id.toLong(), it.apps)
            }
        }
        if (oldVersion < 15) {
            db.execSQL("ALTER TABLE app_groups ADD COLUMN position INTEGER")
        }
        if (oldVersion < 16) {
            db.execSQL("ALTER TABLE cpif2 ADD COLUMN empty_mime INTEGER DEFAULT FALSE")
            db.execSQL(getSQL("sql/ct/cpif_actions.sql"))
            db.execSQL(getSQL("sql/ct/cpif_mime_types.sql"))
            db.execSQL(getSQL("sql/ct/cpif_categories.sql"))
            val repo = CrossProfileIntentFilterRepository(db)
            repo.migrateExtras()
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Debug builds are often installed over newer builds (branch switching).
        // SQLiteOpenHelper crashes by default on downgrade; reset the DB instead.
        Log.w(TAG, "DB downgrade $oldVersion -> $newVersion, resetting all tables")
        val tables = mutableListOf<String>()
        db.rawQuery(
            "SELECT name FROM sqlite_master WHERE type='table' AND name NOT LIKE 'sqlite_%' AND name NOT LIKE 'android_%'",
            null
        ).use { c ->
            while (c.moveToNext()) tables += c.getString(0)
        }
        for (table in tables) {
            db.execSQL("DROP TABLE IF EXISTS `$table`")
        }
        onCreate(db)
    }

    fun getSQL(path: String): String {
        return context.assets.open(path).use {
            it.readBytes().decodeToString()
        }
    }

    companion object {
        const val TIME_BLOCK_RULES_TABLE = "CREATE TABLE time_block_rules (" +
                "id INTEGER PRIMARY KEY," +
                "package_name TEXT, daily_limit_minutes INTEGER," +
                "blocked_windows TEXT, allowed_windows TEXT, enabled INTEGER)"
        const val TIME_BLOCK_SUSPENDED_TABLE = "CREATE TABLE time_block_suspended (" +
                "package_name TEXT PRIMARY KEY)"
        const val TIME_BLOCK_USAGE_TABLE = "CREATE TABLE time_block_usage (" +
                "package_name TEXT PRIMARY KEY," +
                "used_ms INTEGER, day_epoch INTEGER)"

        private const val TAG = "MyDbHelper"
    }
}
