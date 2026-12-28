package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class QuizRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google хаягаар нэвтэрнэ үү.")

    private fun logFlowError(error: Throwable, op: OperationType, path: String, expectedUid: String?) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(ex, op, path)
        }
    }

    // --- User Profile & Stats ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snap ->
                    if (snap.exists()) {
                        snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val snap = ref.get().await()
            if (!snap.exists()) {
                val safeName = displayName.trim().take(60).ifBlank { "Сурагч" }
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "avatarIndex" to Random.nextInt(0, 8),
                        "totalGames" to 0,
                        "totalWins" to 0,
                        "totalScore" to 0,
                        "bestStreak" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateAvatar(avatarIndex: Int): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "avatarIndex" to avatarIndex.coerceIn(0, 7),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateDisplayName(newName: String): Result<Unit> {
        var path = "users/unknown"
        return try {
            val uid = requireUserId()
            val clean = newName.trim().take(60)
            require(clean.isNotEmpty()) { "Нэрээ оруулна уу." }
            val ref = db.collection("users").document(uid)
            path = ref.path
            ref.update(
                mapOf(
                    "displayName" to clean,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Match History ---
    fun observeMatchResults(userId: String): Flow<List<MatchResult>> = flow {
        val path = "users/$userId/results"
        emitAll(
            db.collection("users").document(userId).collection("results")
                .snapshots()
                .map { snap ->
                    snap.toObjects(MatchResult::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveMatchResultAndStats(
        quizId: String,
        quizTitle: String,
        category: String,
        mode: GameMode,
        score: Int,
        correctCount: Int,
        totalQuestions: Int,
        bestStreak: Int,
        rank: Int,
        fallbackDisplayName: String,
    ): Result<Unit> {
        var path = "users/unknown/results"
        return try {
            val uid = requireUserId()
            ensureUserProfile(fallbackDisplayName)

            val resultRef = db.collection("users").document(uid).collection("results").document()
            path = resultRef.path
            val safeScore = score.coerceIn(0, 500000)
            val safeStreak = bestStreak.coerceIn(0, 100)
            resultRef.set(
                mapOf(
                    "userId" to uid,
                    "quizId" to quizId.take(128).ifBlank { "quiz" },
                    "quizTitle" to quizTitle.trim().take(100).ifBlank { "Сорил" },
                    "category" to category.trim().take(40).ifBlank { "Ерөнхий" },
                    "mode" to mode.value,
                    "score" to safeScore,
                    "correctCount" to correctCount.coerceIn(0, 100),
                    "totalQuestions" to totalQuestions.coerceIn(1, 100),
                    "bestStreak" to safeStreak,
                    "rank" to rank.coerceIn(1, 200),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            val userRef = db.collection("users").document(uid)
            path = userRef.path
            val snap = userRef.get().await()
            val curGames = (snap.getLong("totalGames") ?: 0L).toInt()
            val curWins = (snap.getLong("totalWins") ?: 0L).toInt()
            val curScore = (snap.getLong("totalScore") ?: 0L).toInt()
            val curBestStreak = (snap.getLong("bestStreak") ?: 0L).toInt()

            userRef.update(
                mapOf(
                    "totalGames" to (curGames + 1).coerceAtMost(100000),
                    "totalWins" to (curWins + if (rank == 1) 1 else 0).coerceAtMost(100000),
                    "totalScore" to (curScore + safeScore).coerceAtMost(100000000),
                    "bestStreak" to maxOf(curBestStreak, safeStreak),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Quizzes ---
    fun observePublicQuizzes(userId: String): Flow<List<Quiz>> = flow {
        val path = "quizzes"
        emitAll(
            db.collection("quizzes")
                .whereEqualTo("sharedPublic", true)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { docToQuiz(it) }
                        .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyQuizzes(userId: String): Flow<List<Quiz>> = flow {
        val path = "quizzes"
        emitAll(
            db.collection("quizzes")
                .whereEqualTo("ownerId", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { docToQuiz(it) }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun docToQuiz(doc: DocumentSnapshot): Quiz? {
        val data = doc.data ?: return null
        val rawQuestions = (data["questions"] as? List<*>) ?: emptyList<Any>()
        val parsedQuestions = rawQuestions.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            (item as? Map<String, Any?>)?.let { QuizQuestion.fromMap(it) }
        }
        return Quiz(
            id = doc.id,
            ownerId = data["ownerId"]?.toString().orEmpty(),
            ownerName = data["ownerName"]?.toString().orEmpty().ifBlank { "Багш" },
            title = data["title"]?.toString().orEmpty(),
            description = data["description"]?.toString().orEmpty(),
            category = data["category"]?.toString().orEmpty().ifBlank { "Ерөнхий" },
            colorHex = data["colorHex"]?.toString().orEmpty().ifBlank { "#46178F" },
            sharedPublic = data["sharedPublic"] as? Boolean ?: true,
            questionCount = (data["questionCount"] as? Number)?.toInt() ?: parsedQuestions.size,
            questions = parsedQuestions,
            playsCount = (data["playsCount"] as? Number)?.toInt() ?: 0,
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    suspend fun saveQuiz(
        existingId: String?,
        ownerName: String,
        title: String,
        description: String,
        category: String,
        colorHex: String,
        sharedPublic: Boolean,
        questions: List<QuizQuestion>,
    ): Result<String> {
        var path = "quizzes"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.length >= 2) { "Сорилын нэр дор хаяж 2 тэмдэгт байна." }
            val cleanQuestions = questions.filter { it.text.isNotBlank() }.take(30)
            require(cleanQuestions.isNotEmpty()) { "Дор хаяж 1 асуулт нэмнэ үү." }
            cleanQuestions.forEachIndexed { i, q ->
                require(q.options.all { it.isNotBlank() }) {
                    "${i + 1}-р асуултын 4 хариултыг бүгдийг бөглөнө үү."
                }
            }

            val ref = if (existingId.isNullOrBlank()) {
                db.collection("quizzes").document()
            } else {
                db.collection("quizzes").document(existingId)
            }
            path = ref.path
            val questionMaps = cleanQuestions.map { it.toMap() }
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "ownerId" to uid,
                        "ownerName" to ownerName.trim().take(60).ifBlank { "Сурагч" },
                        "title" to cleanTitle,
                        "description" to description.trim().take(300),
                        "category" to category.trim().take(40).ifBlank { "Ерөнхий" },
                        "colorHex" to colorHex.trim().take(10).ifBlank { "#46178F" },
                        "sharedPublic" to sharedPublic,
                        "questionCount" to questionMaps.size,
                        "questions" to questionMaps,
                        "playsCount" to 0,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "ownerName" to ownerName.trim().take(60).ifBlank { "Сурагч" },
                        "title" to cleanTitle,
                        "description" to description.trim().take(300),
                        "category" to category.trim().take(40).ifBlank { "Ерөнхий" },
                        "colorHex" to colorHex.trim().take(10).ifBlank { "#46178F" },
                        "sharedPublic" to sharedPublic,
                        "questionCount" to questionMaps.size,
                        "questions" to questionMaps,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (existingId.isNullOrBlank()) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteQuiz(quizId: String): Result<Unit> {
        val path = "quizzes/$quizId"
        return try {
            requireUserId()
            db.collection("quizzes").document(quizId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun incrementPlayCount(quiz: Quiz): Result<Unit> {
        if (quiz.starterDeck || quiz.id.startsWith("starter_")) return Result.success(Unit)
        val path = "quizzes/${quiz.id}"
        return try {
            requireUserId()
            db.collection("quizzes").document(quiz.id).update(
                mapOf(
                    "playsCount" to FieldValue.increment(1L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Live Multiplayer Rooms ---
    fun observeMyRooms(userId: String): Flow<List<GameRoom>> = flow {
        val path = "rooms"
        emitAll(
            db.collection("rooms")
                .whereArrayContains("memberUids", userId)
                .snapshots()
                .map { snap ->
                    snap.documents.mapNotNull { docToRoom(it) }
                        .sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeRoom(pin: String): Flow<GameRoom?> = flow {
        val path = "rooms/$pin"
        emitAll(
            db.collection("rooms").document(pin)
                .snapshots()
                .map { snap -> if (snap.exists()) docToRoom(snap) else null }
                .catch { error ->
                    logFlowError(error, OperationType.GET, path, auth.currentUser?.uid)
                    throw error
                }
        )
    }

    private fun docToRoom(doc: DocumentSnapshot): GameRoom? {
        val data = doc.data ?: return null
        val rawQuestions = (data["questions"] as? List<*>) ?: emptyList<Any>()
        val parsedQuestions = rawQuestions.mapNotNull { item ->
            @Suppress("UNCHECKED_CAST")
            (item as? Map<String, Any?>)?.let { QuizQuestion.fromMap(it) }
        }
        val rawMembers = (data["memberUids"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
        val rawPlayers = (data["players"] as? Map<*, *>) ?: emptyMap<Any?, Any?>()
        val parsedPlayers = buildMap {
            for ((k, v) in rawPlayers) {
                val uid = k?.toString() ?: continue
                @Suppress("UNCHECKED_CAST")
                val playerMap = v as? Map<String, Any?> ?: continue
                put(uid, RoomPlayer.fromMap(playerMap))
            }
        }
        return GameRoom(
            id = doc.id,
            pin = data["pin"]?.toString().orEmpty().ifBlank { doc.id },
            hostId = data["hostId"]?.toString().orEmpty(),
            hostName = data["hostName"]?.toString().orEmpty().ifBlank { "Хөтлөгч" },
            quizId = data["quizId"]?.toString().orEmpty(),
            quizTitle = data["quizTitle"]?.toString().orEmpty(),
            category = data["category"]?.toString().orEmpty().ifBlank { "Ерөнхий" },
            status = data["status"]?.toString().orEmpty().ifBlank { RoomStatus.WAITING.value },
            currentQuestionIndex = (data["currentQuestionIndex"] as? Number)?.toInt() ?: 0,
            questionCount = (data["questionCount"] as? Number)?.toInt() ?: parsedQuestions.size,
            questions = parsedQuestions,
            memberUids = rawMembers,
            players = parsedPlayers,
            questionStartedAt = doc.getTimestamp("questionStartedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        )
    }

    suspend fun createLiveRoom(
        quiz: Quiz,
        hostName: String,
        hostAvatarIndex: Int,
    ): Result<String> {
        var path = "rooms"
        return try {
            val uid = requireUserId()
            require(quiz.questions.isNotEmpty()) { "Энэ сорилд асуулт алга байна." }

            // Generate an unused 6-digit PIN
            var chosenPin = ""
            repeat(5) {
                val candidate = Random.nextInt(100000, 999999).toString()
                val existing = db.collection("rooms").document(candidate).get().await()
                if (!existing.exists()) {
                    chosenPin = candidate
                    return@repeat
                }
            }
            if (chosenPin.isBlank()) {
                chosenPin = Random.nextInt(100000, 999999).toString()
            }

            val ref = db.collection("rooms").document(chosenPin)
            path = ref.path
            val hostPlayer = RoomPlayer(
                displayName = hostName.trim().take(60).ifBlank { "Хөтлөгч" },
                avatarIndex = hostAvatarIndex,
            )
            val questionMaps = quiz.questions.take(30).map { it.toMap() }
            ref.set(
                mapOf(
                    "pin" to chosenPin,
                    "hostId" to uid,
                    "hostName" to hostPlayer.displayName,
                    "quizId" to quiz.id.take(128).ifBlank { "quiz" },
                    "quizTitle" to quiz.title.trim().take(100).ifBlank { "Сорил" },
                    "category" to quiz.category.trim().take(40).ifBlank { "Ерөнхий" },
                    "status" to RoomStatus.WAITING.value,
                    "currentQuestionIndex" to 0,
                    "questionCount" to questionMaps.size,
                    "questions" to questionMaps,
                    "memberUids" to listOf(uid),
                    "players" to mapOf(uid to hostPlayer.toMap()),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(chosenPin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinRoomByPin(
        pin: String,
        displayName: String,
        avatarIndex: Int,
    ): Result<String> {
        val cleanPin = pin.trim().filter { it.isDigit() }
        val path = "rooms/$cleanPin"
        return try {
            val uid = requireUserId()
            require(cleanPin.length == 6) { "6 оронтой PIN код оруулна уу." }
            val ref = db.collection("rooms").document(cleanPin)
            val snap = ref.get().await()
            if (!snap.exists()) {
                return Result.failure(IllegalArgumentException("$cleanPin дугаартай өрөө олдсонгүй."))
            }
            val room = docToRoom(snap)
                ?: return Result.failure(IllegalStateException("Өрөөний мэдээлэл уншиж чадсангүй."))

            if (uid !in room.memberUids) {
                if (room.roomStatus != RoomStatus.WAITING) {
                    return Result.failure(IllegalStateException("Энэ өрөө аль хэдийн эхэлсэн эсвэл дууссан байна."))
                }
                if (room.memberUids.size >= 50) {
                    return Result.failure(IllegalStateException("Өрөө дүүрсэн байна (дээд тал нь 50 тоглогч)."))
                }
                val newPlayer = RoomPlayer(
                    displayName = displayName.trim().take(60).ifBlank { "Сурагч" },
                    avatarIndex = avatarIndex,
                )
                ref.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "players.$uid" to newPlayer.toMap(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(cleanPin)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun hostUpdateRoomState(
        pin: String,
        status: RoomStatus,
        questionIndex: Int,
    ): Result<Unit> {
        val path = "rooms/$pin"
        return try {
            requireUserId()
            val payload = mutableMapOf<String, Any>(
                "status" to status.value,
                "currentQuestionIndex" to questionIndex.coerceIn(0, 30),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (status == RoomStatus.PLAYING) {
                payload["questionStartedAt"] = FieldValue.serverTimestamp()
            }
            db.collection("rooms").document(pin).update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitRoomAnswer(
        pin: String,
        updatedPlayer: RoomPlayer,
    ): Result<Unit> {
        val path = "rooms/$pin"
        return try {
            val uid = requireUserId()
            db.collection("rooms").document(pin).update(
                mapOf(
                    "players.$uid" to updatedPlayer.toMap(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoom(pin: String): Result<Unit> {
        val path = "rooms/$pin"
        return try {
            requireUserId()
            db.collection("rooms").document(pin).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
