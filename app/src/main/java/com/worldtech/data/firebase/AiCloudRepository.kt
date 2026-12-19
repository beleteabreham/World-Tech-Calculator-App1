package com.worldtech.data.firebase

import android.content.Context
import com.worldtech.R
import com.worldtech.data.ai.AiPersonalizationConfig
import com.worldtech.data.ai.AiReasoningMode
import com.worldtech.data.model.AiConversationRecord
import com.worldtech.data.model.AiMessageRecord
import com.worldtech.data.model.AiUserPreferences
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

class AiCloudRepository(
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
            throw IllegalStateException("User must be signed in before syncing AI data.")
        }
        return uid
    }

    fun observeAiPreferences(userId: String): Flow<AiUserPreferences?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/aiSettings/$PREFS_DOC_ID"
        emitAll(
            getDb().collection("users").document(userId)
                .collection("aiSettings").document(PREFS_DOC_ID)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(AiUserPreferences::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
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

    suspend fun saveAiPreferences(userId: String, config: AiPersonalizationConfig): Result<Unit> {
        val path = "users/$userId/aiSettings/$PREFS_DOC_ID"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user preferences write." }
            val docRef = getDb().collection("users").document(verifiedUid)
                .collection("aiSettings").document(PREFS_DOC_ID)
            val record = AiUserPreferences(
                userId = verifiedUid,
                modelChoice = config.modelChoice.name,
                defaultMode = config.defaultMode.name,
                responseLength = config.responseLength.name,
                responseStyle = config.responseStyle.name,
                memoryEnabled = config.memoryEnabled,
                autoVerifyMath = config.autoVerifyMath,
                ttsAutoSpeak = config.ttsAutoSpeak,
                memoryNotes = config.memoryNotes.map { it.trim().take(240) }.filter { it.isNotEmpty() }.take(30)
            )
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(record.toUpdateMap()).await()
            } else {
                docRef.set(record.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeConversations(userId: String): Flow<List<AiConversationRecord>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/conversations"
        emitAll(
            getDb().collection("users").document(userId)
                .collection("conversations")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiConversationRecord::class.java,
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

    fun observeMessages(userId: String, conversationId: String): Flow<List<AiMessageRecord>> = flow {
        require(userId.isNotBlank() && conversationId.isNotBlank()) { "IDs must not be blank" }
        val path = "users/$userId/conversations/$conversationId/messages"
        emitAll(
            getDb().collection("users").document(userId)
                .collection("conversations").document(conversationId)
                .collection("messages")
                .orderBy("clientOrderMillis", Query.Direction.ASCENDING)
                .limit(300)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AiMessageRecord::class.java,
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

    suspend fun upsertConversation(
        userId: String,
        conversationId: String,
        title: String,
        mode: AiReasoningMode,
        archived: Boolean = false
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user conversation write." }
            require(conversationId.matches(ID_REGEX)) { "Invalid conversation ID" }
            val docRef = getDb().collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
            val existing = docRef.get().await()
            val cleanTitle = title.trim().ifBlank { "New Chat" }.take(120)
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "mode" to mode.name,
                        "archived" to archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val record = AiConversationRecord(
                    userId = verifiedUid,
                    title = cleanTitle,
                    mode = mode.name,
                    archived = archived
                )
                docRef.set(record.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateConversationMeta(
        userId: String,
        conversationId: String,
        title: String? = null,
        archived: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user conversation update." }
            require(conversationId.matches(ID_REGEX)) { "Invalid conversation ID" }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (title != null) {
                updates["title"] = title.trim().ifBlank { "New Chat" }.take(120)
            }
            if (archived != null) {
                updates["archived"] = archived
            }
            getDb().collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        userId: String,
        conversationId: String,
        messageId: String,
        record: AiMessageRecord
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId/messages/$messageId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user message write." }
            require(conversationId.matches(ID_REGEX) && messageId.matches(ID_REGEX)) { "Invalid document ID" }
            val docRef = getDb().collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
            docRef.set(record.copy(userId = verifiedUid, conversationId = conversationId).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun markMessageSaved(
        userId: String,
        conversationId: String,
        messageId: String
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId/messages/$messageId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user message update." }
            require(conversationId.matches(ID_REGEX) && messageId.matches(ID_REGEX)) { "Invalid document ID" }
            getDb().collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
                .collection("messages").document(messageId)
                .update(
                    mapOf(
                        "savedToHistory" to true,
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

    suspend fun deleteMessagesFrom(
        userId: String,
        conversationId: String,
        fromMillis: Long
    ): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId/messages"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user message delete." }
            require(conversationId.matches(ID_REGEX)) { "Invalid conversation ID" }
            val db = getDb()
            val colRef = db.collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
                .collection("messages")
            val snap = colRef.whereGreaterThanOrEqualTo("clientOrderMillis", fromMillis).get().await()
            snap.documents.chunked(400).forEach { chunk ->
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

    suspend fun deleteConversation(userId: String, conversationId: String): Result<Unit> {
        val path = "users/$userId/conversations/$conversationId"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user conversation delete." }
            require(conversationId.matches(ID_REGEX)) { "Invalid conversation ID" }
            val db = getDb()
            val convRef = db.collection("users").document(verifiedUid)
                .collection("conversations").document(conversationId)
            val msgs = convRef.collection("messages").get().await()
            msgs.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            convRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAllConversations(userId: String): Result<Unit> {
        val path = "users/$userId/conversations"
        return try {
            val verifiedUid = requireUserId()
            check(verifiedUid == userId) { "Refusing cross-user conversation clear." }
            val db = getDb()
            val convCol = db.collection("users").document(verifiedUid).collection("conversations")
            val convDocs = convCol.get().await().documents
            convDocs.forEach { convDoc ->
                val msgs = convDoc.reference.collection("messages").get().await()
                msgs.documents.chunked(400).forEach { chunk ->
                    val batch = db.batch()
                    chunk.forEach { batch.delete(it.reference) }
                    batch.commit().await()
                }
            }
            convDocs.chunked(400).forEach { chunk ->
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
        const val PREFS_DOC_ID = "preferences"
        private val ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
    }
}
