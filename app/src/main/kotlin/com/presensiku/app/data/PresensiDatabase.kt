package com.presensiku.app.data

import android.content.Context
import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.android.AndroidSqliteDriver
import com.presensiku.app.db.PresensiDb

/** Nama file database SQLite internal aplikasi. */
const val DB_NAME = "presensiku.db"

/** Buat driver SQLite Android untuk skema [PresensiDb] pada database [DB_NAME]. */
fun createPresensiDriver(context: Context): SqlDriver =
    AndroidSqliteDriver(PresensiDb.Schema, context.applicationContext, DB_NAME)
