package com.worldtech.data.firebase

import android.content.Context
import com.worldtech.R
import com.worldtech.data.model.CalculationRecord
import com.worldtech.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext

class WorldtechCalcRepository(
    private val lazyDb: Lazy<FirebaseFirestore>,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(
        db: FirebaseFirestore,
        auth: FirebaseAuth = Firebase.auth
    ) : this(lazyOf(db), auth)

    constructor(context: Context) : this(
        lazy(LazyThreadSafetyMode.SYNCHRONIZED) {
            FirebaseFirestore.getInstance(
                context.applicationContext.getString(R.string.firestore_database_id)
            )
        }
    )

    private suspend fun getDb(): FirebaseFirestore =
        if (lazyDb.isInitialized()) lazyDb.value
        else withContext(Dispatchers.IO) { lazyDb.value }

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("User must be signed in with Google before accessing cloud storage.")
        }
        return uid
    }

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId"
        val db = getDb()
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeCalculations(userId: String): Flow<List<CalculationRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/calculations"
        val db = getDb()
        emitAll(
            db.collection("users").document(userId).collection("calculations")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CalculationRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == userId) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(
        defaultDisplayName: String,
        defaultLanguageCode: String = "SYSTEM",
        defaultAppearanceMode: String = "DARK",
        defaultCurrency: String = "USD",
        defaultAngleUnit: String = "DEG"
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val db = getDb()
            val docRef = db.collection("users").document(verifiedUid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDisplayName.trim().take(80)
                val safeAppearance = defaultAppearanceMode.takeIf { it in UserProfile.ALLOWED_APPEARANCE } ?: "DARK"
                val safeAngle = defaultAngleUnit.takeIf { it in UserProfile.ALLOWED_ANGLE } ?: "DEG"
                val safeCurrency = defaultCurrency.trim().uppercase()
                    .takeIf { CURRENCY_REGEX.matches(it) } ?: "USD"
                val profile = UserProfile(
                    userId = verifiedUid,
                    displayName = safeName,
                    appearanceMode = safeAppearance,
                    defaultCurrency = safeCurrency,
                    angleUnit = safeAngle,
                    languageCode = defaultLanguageCode
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        appearanceMode: String,
        defaultCurrency: String,
        angleUnit: String,
        languageCode: String = "SYSTEM",
        displayNameFallback: String = ""
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(appearanceMode in UserProfile.ALLOWED_APPEARANCE) { "Invalid appearance mode." }
            require(angleUnit in UserProfile.ALLOWED_ANGLE) { "Invalid angle unit." }
            require(com.worldtech.util.LanguageManager.isValidCode(languageCode)) {
                "Invalid language code."
            }
            val cleanCurrency = defaultCurrency.trim().uppercase()
            require(CURRENCY_REGEX.matches(cleanCurrency)) {
                "Currency must be a 3-letter code like USD."
            }
            val docRef = getDb().collection("users").document(verifiedUid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "appearanceMode" to appearanceMode,
                        "defaultCurrency" to cleanCurrency,
                        "angleUnit" to angleUnit,
                        "languageCode" to languageCode,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val safeName = (auth.currentUser?.displayName?.ifBlank { displayNameFallback } ?: displayNameFallback)
                    .trim()
                    .take(80)
                val profile = UserProfile(
                    userId = verifiedUid,
                    displayName = safeName,
                    appearanceMode = appearanceMode,
                    defaultCurrency = cleanCurrency,
                    angleUnit = angleUnit,
                    languageCode = languageCode
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addCalculation(
        category: String,
        toolId: String,
        toolName: String,
        expression: String,
        result: String,
        note: String? = null
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/calculations"
        return try {
            val verifiedUid = requireUserId()
            require(category in setOf("CALCULATOR", "CONVERTER", "FINANCE", "UTILITY", "AI")) {
                "Invalid calculation category."
            }
            val cleanToolId = toolId.trim().take(40)
            val cleanToolName = toolName.trim().take(80)
            val cleanExpression = expression.trim().take(300)
            val cleanResult = result.trim().take(200)
            require(cleanToolId.isNotEmpty()) { "Invalid tool ID." }
            require(cleanToolName.isNotEmpty()) { "Invalid tool name." }
            require(cleanExpression.isNotEmpty() && cleanResult.isNotEmpty()) {
                "Expression and result must not be empty."
            }

            val docRef = getDb().collection("users").document(verifiedUid)
                .collection("calculations").document()
            docPath = docRef.path
            val record = CalculationRecord(
                userId = verifiedUid,
                category = category,
                toolId = cleanToolId,
                toolName = cleanToolName,
                expression = cleanExpression,
                result = cleanResult,
                note = note?.trim()?.takeIf { it.isNotEmpty() }?.take(300)
            )
            docRef.set(record.toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCalculation(userId: String, calcId: String): Result<Unit> {
        val docPath = "users/$userId/calculations/$calcId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(ID_REGEX.matches(calcId)) { "Invalid calculation ID." }
            getDb().collection("users").document(verifiedUid)
                .collection("calculations").document(calcId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearCalculations(userId: String): Result<Unit> {
        val path = "users/$userId/calculations"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Signed-in user changed; refusing cross-user clear." }
            val db = getDb()
            val colRef = db.collection("users").document(verifiedUid).collection("calculations")
            val snapshots = colRef.get().await()
            val chunks = snapshots.documents.chunked(400)
            for (chunk in chunks) {
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        private val CURRENCY_REGEX = Regex("^[A-Z]{3}$")
    }
}
