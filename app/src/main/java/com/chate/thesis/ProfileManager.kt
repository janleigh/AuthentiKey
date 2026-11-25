package com.chate.thesis

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.io.File
import java.time.Instant

// ---------------------------------------------------------------------------
// Constants
// ---------------------------------------------------------------------------
private const val TAG = "ProfileManager"
private const val DB_VERSION = 2

// ---------------------------------------------------------------------------
// Data class
// ---------------------------------------------------------------------------
data class UserProfile(
    val userId: String,
    var keystrokeCount: Int,
    // PENDING | READY | ACTIVE
    var status: String,
    val createdAt: String,
    var updatedAt: String,
    val minKeystrokes: Int,
    val vectors: MutableList<DoubleArray>,
    var currentRound: Int = 1,
    var roundKeystrokes: Int = 0,
    var awaitingNextRound: Boolean = false,
) {
    /** Overall enrollment progress across all 3 rounds as a percentage (0‑100). */
    val progressPct: Double
        get() = calculateOverallProgressPct(currentRound, roundKeystrokes, awaitingNextRound, status)

    /** Progress within the active round as a percentage (0‑100). */
    val roundProgressPct: Double
        get() = calculateRoundProgressPct(roundKeystrokes, awaitingNextRound)

    /** True when the profile has been trained and is usable. */
    val isReady: Boolean
        get() = status == "READY" || status == "ACTIVE"
}

// ---------------------------------------------------------------------------
// SQLiteOpenHelper
// ---------------------------------------------------------------------------
private class ProfileDbHelper(context: Context) :
    SQLiteOpenHelper(context, "profiles.db", null, DB_VERSION) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS profiles (
                user_id             TEXT PRIMARY KEY,
                keystroke_count     INTEGER NOT NULL DEFAULT 0,
                status              TEXT    NOT NULL DEFAULT 'PENDING',
                created_at          TEXT    NOT NULL,
                updated_at          TEXT    NOT NULL,
                min_keystrokes      INTEGER NOT NULL,
                vectors_json        TEXT    NOT NULL DEFAULT '[]',
                current_round       INTEGER NOT NULL DEFAULT 1,
                round_keystrokes    INTEGER NOT NULL DEFAULT 0,
                awaiting_next_round INTEGER NOT NULL DEFAULT 0
            )
            """.trimIndent(),
        )
        Log.d(TAG, "profiles table created")
    }

    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int,
    ) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE profiles ADD COLUMN current_round INTEGER NOT NULL DEFAULT 1")
            db.execSQL("ALTER TABLE profiles ADD COLUMN round_keystrokes INTEGER NOT NULL DEFAULT 0")
            db.execSQL("ALTER TABLE profiles ADD COLUMN awaiting_next_round INTEGER NOT NULL DEFAULT 0")

            val cursor = db.query("profiles", arrayOf("user_id", "status", "keystroke_count"), null, null, null, null, null)
            cursor.use {
                while (it.moveToNext()) {
                    val userId = it.getString(0)
                    val status = it.getString(1)
                    val keystrokeCount = it.getInt(2)
                    val migrated = migrateLegacyEnrollmentState(status, keystrokeCount)
                    val cv =
                        ContentValues().apply {
                            put("current_round", migrated.currentRound)
                            put("round_keystrokes", migrated.roundKeystrokes)
                            put("awaiting_next_round", if (migrated.awaitingNextRound) 1 else 0)
                            if (status == "PENDING") {
                                put("min_keystrokes", TOTAL_ENROLLMENT_KEYSTROKES)
                            }
                        }
                    db.update("profiles", cv, "user_id = ?", arrayOf(userId))
                }
            }
            Log.i(TAG, "Migrated profiles table from v$oldVersion to v$newVersion")
        }
    }
}

// ---------------------------------------------------------------------------
// ProfileManager
// ---------------------------------------------------------------------------
class ProfileManager(
    context: Context,
) {
    private val dbHelper = ProfileDbHelper(context)
    private val modelDir: File = File(context.filesDir, "models").also { it.mkdirs() }
    private val minKs = TOTAL_ENROLLMENT_KEYSTROKES
    private val gson = Gson()

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Append a validated feature‑vector window to the user's enrollment
     * profile. Pauses at each 150-keystroke round boundary and fits the
     * OCSVM and Mahalanobis models once Round 3 completes.
     */
    fun addEnrollmentWindow(
        userId: String,
        featureVector: FeatureVector,
    ): UserProfile {
        val profile = getOrCreateProfile(userId)

        if (profile.isReady || profile.awaitingNextRound) {
            Log.d(TAG, "Ignoring enrollment window for $userId (status=${profile.status}, awaitingNextRound=${profile.awaitingNextRound})")
            return profile
        }

        if (!featureVector.isValid()) {
            Log.w(TAG, "Invalid feature vector for $userId — skipping")
            return profile
        }

        val statArr = featureVector.toStatArray()
        profile.vectors.add(statArr)

        val currentSnapshot =
            EnrollmentRoundSnapshot(
                currentRound = profile.currentRound,
                roundKeystrokes = profile.roundKeystrokes,
                awaitingNextRound = profile.awaitingNextRound,
                totalKeystrokes = profile.keystrokeCount,
                status = profile.status,
            )
        val nextSnapshot = applyEnrollmentWindow(currentSnapshot, featureVector.keystrokeCount, profile.vectors.size)

        profile.currentRound = nextSnapshot.currentRound
        profile.roundKeystrokes = nextSnapshot.roundKeystrokes
        profile.awaitingNextRound = nextSnapshot.awaitingNextRound
        profile.keystrokeCount = nextSnapshot.totalKeystrokes
        profile.updatedAt = Instant.now().toString()

        if (profile.status == "PENDING" && nextSnapshot.status == "READY") {
            Log.i(TAG, "Enrollment complete across $ENROLLMENT_ROUNDS rounds for $userId — fitting models")
            fitModels(userId, profile.vectors)
            profile.status = "READY"
        }

        saveProfile(profile)
        return profile
    }

    /** Advance from a completed round checkpoint to the next enrollment round. */
    fun advanceToNextRound(userId: String): UserProfile? {
        val profile = getProfile(userId) ?: return null
        val currentSnapshot =
            EnrollmentRoundSnapshot(
                currentRound = profile.currentRound,
                roundKeystrokes = profile.roundKeystrokes,
                awaitingNextRound = profile.awaitingNextRound,
                totalKeystrokes = profile.keystrokeCount,
                status = profile.status,
            )
        val nextSnapshot = advanceEnrollmentRound(currentSnapshot)
        if (nextSnapshot == currentSnapshot) return profile

        profile.currentRound = nextSnapshot.currentRound
        profile.roundKeystrokes = nextSnapshot.roundKeystrokes
        profile.awaitingNextRound = nextSnapshot.awaitingNextRound
        profile.updatedAt = Instant.now().toString()
        saveProfile(profile)
        Log.i(TAG, "Advanced $userId to enrollment round ${profile.currentRound}")
        return profile
    }

    /** Load a previously trained OCSVM model from disk, or null. */
    fun getOcsvm(userId: String): OCSVMModel? {
        val file = File(modelDir, "${userId}_ocsvm.json")
        if (!file.exists()) {
            Log.w(TAG, "OCSVM model file not found for $userId")
            return null
        }
        return try {
            val json = file.readText()
            OCSVMModel.fromJson(json)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load OCSVM model for $userId", e)
            null
        }
    }

    /** Load a previously trained Mahalanobis normalizer from disk, or null. */
    fun getMahalanobis(userId: String): MahalanobisNormalizer? {
        val file = File(modelDir, "${userId}_mahalanobis.json")
        if (!file.exists()) {
            Log.w(TAG, "Mahalanobis model file not found for $userId")
            return null
        }
        return try {
            val json = file.readText()
            MahalanobisNormalizer.fromJson(json)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to load Mahalanobis model for $userId", e)
            null
        }
    }

    /** Retrieve a single profile, or null if it does not exist. */
    fun getProfile(userId: String): UserProfile? {
        val db = dbHelper.readableDatabase
        val cursor =
            db.query(
                "profiles",
                null,
                "user_id = ?",
                arrayOf(userId),
                null,
                null,
                null,
            )
        cursor.use {
            if (!it.moveToFirst()) return null
            return cursorToProfile(it)
        }
    }

    /** Return every enrolled user id. */
    fun listUsers(): List<String> {
        val db = dbHelper.readableDatabase
        val cursor =
            db.query(
                "profiles",
                arrayOf("user_id"),
                null,
                null,
                null,
                null,
                "user_id ASC",
            )
        val users = mutableListOf<String>()
        cursor.use {
            while (it.moveToNext()) {
                users.add(it.getString(it.getColumnIndexOrThrow("user_id")))
            }
        }
        return users
    }

    /** Delete a user's profile and all associated model files. */
    fun deleteUser(userId: String) {
        val db = dbHelper.writableDatabase
        val deleted = db.delete("profiles", "user_id = ?", arrayOf(userId))
        Log.i(TAG, "Deleted $deleted profile row(s) for $userId")

        // Clean up model files
        File(modelDir, "${userId}_ocsvm.json").delete()
        File(modelDir, "${userId}_mahalanobis.json").delete()
    }

    // -----------------------------------------------------------------------
    // Internal helpers
    // -----------------------------------------------------------------------

    fun getOrCreateProfile(userId: String): UserProfile {
        val existing = getProfile(userId)
        if (existing != null) return existing

        val now = Instant.now().toString()
        val profile =
            UserProfile(
                userId = userId,
                keystrokeCount = 0,
                status = "PENDING",
                createdAt = now,
                updatedAt = now,
                minKeystrokes = minKs,
                vectors = mutableListOf(),
            )
        saveProfile(profile)
        Log.i(TAG, "Created new profile for $userId (minKs=$minKs)")
        return profile
    }

    private fun fitModels(
        userId: String,
        vectors: MutableList<DoubleArray>,
    ) {
        val vectorList: List<DoubleArray> = vectors.toList()

        // Train & persist OCSVM
        val ocsvm = OCSVMModel()
        ocsvm.train(vectorList)
        val ocsvmJson = ocsvm.toJson()
        File(modelDir, "${userId}_ocsvm.json").writeText(ocsvmJson)
        Log.d(TAG, "OCSVM model saved for $userId (${ocsvmJson.length} chars)")

        // Train & persist Mahalanobis normalizer
        val mahal = MahalanobisNormalizer()
        mahal.fit(vectorList)
        val mahalJson = mahal.toJson()
        File(modelDir, "${userId}_mahalanobis.json").writeText(mahalJson)
        Log.d(TAG, "Mahalanobis model saved for $userId (${mahalJson.length} chars)")
    }

    private fun saveProfile(profile: UserProfile) {
        val db = dbHelper.writableDatabase
        val vectorsJson = gson.toJson(profile.vectors.map { it.toList() })

        val cv =
            ContentValues().apply {
                put("user_id", profile.userId)
                put("keystroke_count", profile.keystrokeCount)
                put("status", profile.status)
                put("created_at", profile.createdAt)
                put("updated_at", profile.updatedAt)
                put("min_keystrokes", profile.minKeystrokes)
                put("vectors_json", vectorsJson)
                put("current_round", profile.currentRound)
                put("round_keystrokes", profile.roundKeystrokes)
                put("awaiting_next_round", if (profile.awaitingNextRound) 1 else 0)
            }
        db.insertWithOnConflict("profiles", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun cursorToProfile(cursor: android.database.Cursor): UserProfile {
        val vectorsJson = cursor.getString(cursor.getColumnIndexOrThrow("vectors_json"))
        val listType = object : TypeToken<List<List<Double>>>() {}.type
        val rawVectors: List<List<Double>> = gson.fromJson(vectorsJson, listType)
        val vectors = rawVectors.map { it.toDoubleArray() }.toMutableList()

        return UserProfile(
            userId = cursor.getString(cursor.getColumnIndexOrThrow("user_id")),
            keystrokeCount = cursor.getInt(cursor.getColumnIndexOrThrow("keystroke_count")),
            status = cursor.getString(cursor.getColumnIndexOrThrow("status")),
            createdAt = cursor.getString(cursor.getColumnIndexOrThrow("created_at")),
            updatedAt = cursor.getString(cursor.getColumnIndexOrThrow("updated_at")),
            minKeystrokes = cursor.getInt(cursor.getColumnIndexOrThrow("min_keystrokes")),
            vectors = vectors,
            currentRound = cursor.getInt(cursor.getColumnIndexOrThrow("current_round")),
            roundKeystrokes = cursor.getInt(cursor.getColumnIndexOrThrow("round_keystrokes")),
            awaitingNextRound = cursor.getInt(cursor.getColumnIndexOrThrow("awaiting_next_round")) != 0,
        )
    }
}
