package com.monogluco.app.data.local

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import androidx.core.database.sqlite.transaction
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

interface DoseHistoryLocalDataSource {
    fun observeAllRecords(): Flow<List<DoseRecordDto>>
    suspend fun upsertRecord(record: DoseRecordDto)
    suspend fun replaceAllRecords(records: List<DoseRecordDto>)
    suspend fun deleteRecord(id: String)
}

class SqliteDoseHistoryDataSource(
    context: Context,
    private val legacyDataStore: MonoGlucoDataStore,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO
) : DoseHistoryLocalDataSource {

    private val dbHelper = HistoryDbHelper(context.applicationContext)
    private val versionFlow = MutableStateFlow(0L)
    private val migrationMutex = Mutex()
    @Volatile
    private var migrationChecked = false

    override fun observeAllRecords(): Flow<List<DoseRecordDto>> = versionFlow
        .map {
            ensureLegacyMigrated()
            queryAllRecords()
        }
        .flowOn(ioDispatcher)

    override suspend fun upsertRecord(record: DoseRecordDto) {
        withContext(ioDispatcher) {
            ensureLegacyMigrated()
            dbHelper.writableDatabase.insertWithOnConflict(
                TABLE_NAME,
                null,
                record.toContentValues(),
                SQLiteDatabase.CONFLICT_REPLACE
            )
            bumpVersion()
        }
    }

    override suspend fun replaceAllRecords(records: List<DoseRecordDto>) {
        withContext(ioDispatcher) {
            ensureLegacyMigrated()
            val db = dbHelper.writableDatabase
            db.transaction {
                delete(TABLE_NAME, null, null)
                records.forEach { rec ->
                    insertWithOnConflict(
                        TABLE_NAME,
                        null,
                        rec.toContentValues(),
                        SQLiteDatabase.CONFLICT_REPLACE
                    )
                }
            }
            bumpVersion()
        }
    }

    override suspend fun deleteRecord(id: String) {
        withContext(ioDispatcher) {
            ensureLegacyMigrated()
            dbHelper.writableDatabase.delete(
                TABLE_NAME,
                "$COL_ID = ?",
                arrayOf(id)
            )
            bumpVersion()
        }
    }

    private suspend fun ensureLegacyMigrated() {
        if (migrationChecked) return
        migrationMutex.withLock {
            if (migrationChecked) return
            val legacy = legacyDataStore.consumeLegacyHistoryForMigration()
            if (!legacy.isNullOrEmpty()) {
                val db = dbHelper.writableDatabase
                db.transaction {
                    legacy.forEach { dto ->
                        insertWithOnConflict(
                            TABLE_NAME,
                            null,
                            dto.toContentValues(),
                            SQLiteDatabase.CONFLICT_IGNORE
                        )
                    }
                }
            }
            migrationChecked = true
        }
    }

    private fun queryAllRecords(): List<DoseRecordDto> {
        val db = dbHelper.readableDatabase
        val result = mutableListOf<DoseRecordDto>()
        db.query(
            TABLE_NAME,
            ALL_COLUMNS,
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC"
        ).use { cursor ->
            val idxId = cursor.getColumnIndexOrThrow(COL_ID)
            val idxTs = cursor.getColumnIndexOrThrow(COL_TIMESTAMP)
            val idxGlucose = cursor.getColumnIndexOrThrow(COL_GLUCOSE)
            val idxMeal = cursor.getColumnIndexOrThrow(COL_MEAL_SUMMARY)
            val idxCorr = cursor.getColumnIndexOrThrow(COL_CORRECTION_UNITS)
            val idxMealU = cursor.getColumnIndexOrThrow(COL_MEAL_UNITS)
            val idxApplied = cursor.getColumnIndexOrThrow(COL_APPLIED_UNITS)
            val idxExercise = cursor.getColumnIndexOrThrow(COL_EXERCISE)
            val idxNote = cursor.getColumnIndexOrThrow(COL_NOTE)
            val idxTrend = cursor.getColumnIndexOrThrow(COL_GLUCOSE_TREND)

            while (cursor.moveToNext()) {
                result.add(
                    DoseRecordDto(
                        id = cursor.getString(idxId),
                        timestampEpochMillis = cursor.getLong(idxTs),
                        glucoseMgDl = cursor.getInt(idxGlucose),
                        mealSummary = cursor.getString(idxMeal),
                        correctionUnits = cursor.getDouble(idxCorr),
                        mealUnits = cursor.getDouble(idxMealU),
                        appliedUnits = cursor.getDouble(idxApplied),
                        hadExerciseAdjustment = cursor.getInt(idxExercise) != 0,
                        note = cursor.getString(idxNote),
                        glucoseTrend = if (cursor.isNull(idxTrend)) null else cursor.getString(idxTrend)
                    )
                )
            }
        }
        return result
    }

    private fun DoseRecordDto.toContentValues(): ContentValues = ContentValues().apply {
        put(COL_ID, id)
        put(COL_TIMESTAMP, timestampEpochMillis)
        put(COL_GLUCOSE, glucoseMgDl)
        put(COL_MEAL_SUMMARY, mealSummary)
        put(COL_CORRECTION_UNITS, correctionUnits)
        put(COL_MEAL_UNITS, mealUnits)
        put(COL_APPLIED_UNITS, appliedUnits)
        put(COL_EXERCISE, if (hadExerciseAdjustment) 1 else 0)
        put(COL_NOTE, note)
        if (glucoseTrend != null) {
            put(COL_GLUCOSE_TREND, glucoseTrend)
        } else {
            putNull(COL_GLUCOSE_TREND)
        }
    }

    private fun bumpVersion() {
        versionFlow.value = versionFlow.value + 1L
    }

    private class HistoryDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        DATABASE_NAME,
        null,
        DATABASE_VERSION
    ) {
        init {
            setWriteAheadLoggingEnabled(true)
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE IF NOT EXISTS $TABLE_NAME (
                    $COL_ID TEXT PRIMARY KEY NOT NULL,
                    $COL_TIMESTAMP INTEGER NOT NULL,
                    $COL_GLUCOSE INTEGER NOT NULL,
                    $COL_MEAL_SUMMARY TEXT NOT NULL,
                    $COL_CORRECTION_UNITS REAL NOT NULL,
                    $COL_MEAL_UNITS REAL NOT NULL,
                    $COL_APPLIED_UNITS REAL NOT NULL,
                    $COL_EXERCISE INTEGER NOT NULL DEFAULT 0,
                    $COL_NOTE TEXT NOT NULL DEFAULT '',
                    $COL_GLUCOSE_TREND TEXT DEFAULT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                "CREATE INDEX IF NOT EXISTS $INDEX_TIMESTAMP ON $TABLE_NAME($COL_TIMESTAMP DESC)"
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            if (oldVersion < 2) {
                db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COL_GLUCOSE_TREND TEXT DEFAULT NULL")
            }
        }
    }

    private companion object {
        const val DATABASE_NAME = "monogluco_history.db"
        const val DATABASE_VERSION = 2
        const val TABLE_NAME = "dose_records"
        const val INDEX_TIMESTAMP = "idx_dose_records_timestamp"

        const val COL_ID = "id"
        const val COL_TIMESTAMP = "timestamp_epoch_millis"
        const val COL_GLUCOSE = "glucose_mg_dl"
        const val COL_MEAL_SUMMARY = "meal_summary"
        const val COL_CORRECTION_UNITS = "correction_units"
        const val COL_MEAL_UNITS = "meal_units"
        const val COL_APPLIED_UNITS = "applied_units"
        const val COL_EXERCISE = "had_exercise_adjustment"
        const val COL_NOTE = "note"
        const val COL_GLUCOSE_TREND = "glucose_trend"

        val ALL_COLUMNS = arrayOf(
            COL_ID,
            COL_TIMESTAMP,
            COL_GLUCOSE,
            COL_MEAL_SUMMARY,
            COL_CORRECTION_UNITS,
            COL_MEAL_UNITS,
            COL_APPLIED_UNITS,
            COL_EXERCISE,
            COL_NOTE,
            COL_GLUCOSE_TREND
        )
    }
}
