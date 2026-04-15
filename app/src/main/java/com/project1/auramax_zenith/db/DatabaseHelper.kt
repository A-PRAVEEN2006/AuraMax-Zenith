package com.project1.auramax_zenith.db

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

data class ScanHistory(
    val id: Int = 0,
    val gender: String,
    val dateTimestamp: Long = System.currentTimeMillis(),
    val overallScore: Float,
    val potentialScore: Float,
    val jawlineScore: Float,
    val cheekbonesScore: Float,
    val masculinityScore: Float,
    val beautyScore: Float,
    val skinQualityScore: Float,
    val hairQualityScore: Float,
    val adviceJson: String
)

class DatabaseHelper(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {

    companion object {
        private const val DATABASE_NAME = "auramax_history.db"
        private const val DATABASE_VERSION = 3
        const val TABLE_SCANS = "scans"

        // Single instance of flows to mirror Room's reactive streams
        val _scansFlow = MutableStateFlow<List<ScanHistory>>(emptyList())
    }

    override fun onCreate(db: SQLiteDatabase) {
        val createTable = ("CREATE TABLE " + TABLE_SCANS + "("
                + "id INTEGER PRIMARY KEY AUTOINCREMENT,"
                + "gender TEXT,"
                + "dateTimestamp INTEGER,"
                + "overallScore REAL,"
                + "potentialScore REAL,"
                + "jawlineScore REAL,"
                + "cheekbonesScore REAL,"
                + "masculinityScore REAL,"
                + "beautyScore REAL,"
                + "skinQualityScore REAL,"
                + "hairQualityScore REAL,"
                + "adviceJson TEXT" + ")")
        db.execSQL(createTable)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_SCANS")
        onCreate(db)
    }

    fun insertScan(scan: ScanHistory) {
        val db = this.writableDatabase
        val values = ContentValues().apply {
            put("gender", scan.gender)
            put("dateTimestamp", scan.dateTimestamp)
            put("overallScore", scan.overallScore)
            put("potentialScore", scan.potentialScore)
            put("jawlineScore", scan.jawlineScore)
            put("cheekbonesScore", scan.cheekbonesScore)
            put("masculinityScore", scan.masculinityScore)
            put("beautyScore", scan.beautyScore)
            put("skinQualityScore", scan.skinQualityScore)
            put("hairQualityScore", scan.hairQualityScore)
            put("adviceJson", scan.adviceJson)
        }
        db.insert(TABLE_SCANS, null, values)
        db.close()
        refreshScans()
    }

    fun getAllScansFlow(): Flow<List<ScanHistory>> {
        refreshScans()
        return _scansFlow
    }

    private fun refreshScans() {
        val scanList = mutableListOf<ScanHistory>()
        val query = "SELECT * FROM $TABLE_SCANS ORDER BY dateTimestamp DESC"
        val db = this.readableDatabase
        val cursor = try {
            db.rawQuery(query, null)
        } catch (e: Exception) {
            // If table missing columns, drop and recreate
            db.execSQL("DROP TABLE IF EXISTS $TABLE_SCANS")
            onCreate(db)
            db.rawQuery(query, null)
        }

        if (cursor.moveToFirst()) {
            do {
                scanList.add(
                    ScanHistory(
                        id = cursor.getInt(cursor.getColumnIndexOrThrow("id")),
                        gender = cursor.getString(cursor.getColumnIndexOrThrow("gender")) ?: "MALE",
                        dateTimestamp = cursor.getLong(cursor.getColumnIndexOrThrow("dateTimestamp")),
                        overallScore = cursor.getFloat(cursor.getColumnIndexOrThrow("overallScore")),
                        potentialScore = cursor.getFloat(cursor.getColumnIndexOrThrow("potentialScore")),
                        jawlineScore = cursor.getFloat(cursor.getColumnIndexOrThrow("jawlineScore")),
                        cheekbonesScore = cursor.getFloat(cursor.getColumnIndexOrThrow("cheekbonesScore")),
                        masculinityScore = cursor.getFloat(cursor.getColumnIndexOrThrow("masculinityScore")),
                        beautyScore = cursor.getFloat(cursor.getColumnIndexOrThrow("beautyScore")),
                        skinQualityScore = cursor.getFloat(cursor.getColumnIndexOrThrow("skinQualityScore")),
                        hairQualityScore = cursor.getFloat(cursor.getColumnIndexOrThrow("hairQualityScore")),
                        adviceJson = cursor.getString(cursor.getColumnIndexOrThrow("adviceJson"))
                    )
                )
            } while (cursor.moveToNext())
        }
        cursor.close()
        db.close()
        _scansFlow.value = scanList
    }
}
