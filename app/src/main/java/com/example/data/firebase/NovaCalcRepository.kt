package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CalculationRecord
import com.example.data.model.UserProfile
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class NovaCalcRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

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

    suspend fun ensureUserProfile(defaultDisplayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid
        val path = "users/${uid ?: "unauthenticated"}"
        return try {
            val verifiedUid = requireUserId()
            val docRef = db.collection("users").document(verifiedUid)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val safeName = defaultDisplayName.trim().take(80)
                val profile = UserProfile(
                    userId = verifiedUid,
                    displayName = safeName,
                    appearanceMode = "DARK",
                    defaultCurrency = "USD",
                    angleUnit = "DEG"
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
        angleUnit: String
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(appearanceMode in UserProfile.ALLOWED_APPEARANCE) { "Invalid appearance mode." }
            require(angleUnit in UserProfile.ALLOWED_ANGLE) { "Invalid angle unit." }
            val cleanCurrency = defaultCurrency.trim().uppercase()
            require(Regex("^[A-Z]{3}$").matches(cleanCurrency)) {
                "Currency must be a 3-letter code like USD."
            }
            db.collection("users").document(verifiedUid)
                .update(
                    mapOf(
                        "appearanceMode" to appearanceMode,
                        "defaultCurrency" to cleanCurrency,
                        "angleUnit" to angleUnit,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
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
            require(category in setOf("CALCULATOR", "CONVERTER", "FINANCE", "UTILITY")) {
                "Invalid calculation category."
            }
            require(toolId.isNotBlank() && toolId.length <= 40) { "Invalid tool ID." }
            require(toolName.isNotBlank() && toolName.length <= 80) { "Invalid tool name." }
            require(expression.isNotBlank() && result.isNotBlank()) {
                "Expression and result must not be empty."
            }

            val docRef = db.collection("users").document(verifiedUid)
                .collection("calculations").document()
            docPath = docRef.path
            val record = CalculationRecord(
                userId = verifiedUid,
                category = category,
                toolId = toolId,
                toolName = toolName,
                expression = expression.take(300),
                result = result.take(200),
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
            require(calcId.isNotBlank()) { "Calculation ID must not be blank." }
            db.collection("users").document(verifiedUid)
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
}
