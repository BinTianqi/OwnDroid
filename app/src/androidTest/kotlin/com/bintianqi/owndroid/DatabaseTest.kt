package com.bintianqi.owndroid

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Before
import org.junit.Test

class DatabaseTest {
    lateinit var context: Context

    @Before
    fun setupEnvironment() {
        context = InstrumentationRegistry.getInstrumentation().targetContext
    }

    @Test
    fun db_create() {
        val db = MyDbHelper(context, "test-create")
        db.readableDatabase // The database is lazy-created, we have to access it
    }

    @Test
    fun db_upgrade() {
        val initialDb = InitialDb(context)
        initialDb.close()
        initialDb.readableDatabase

        val db = MyDbHelper(context, "test-upgrade")
        db.readableDatabase
    }

    /** Create a database at version 1 */
    class InitialDb(val context: Context) : SQLiteOpenHelper(context, "test-upgrade", null, 1) {
        override fun onCreate(p0: SQLiteDatabase) {
            context.assets.open("sql/ct/dhizuku_clients.sql").use {
                it.readBytes().decodeToString()
            }
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        }
    }
}
