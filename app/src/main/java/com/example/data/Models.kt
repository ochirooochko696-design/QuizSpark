package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class GameMode(val value: String) {
    SOLO("SOLO"),
    LIVE("LIVE"),
}

enum class RoomStatus(val value: String) {
    WAITING("waiting"),
    PLAYING("playing"),
    QUESTION_RESULT("question_result"),
    FINISHED("finished");

    companion object {
        fun fromRaw(raw: String?): RoomStatus =
            entries.firstOrNull { it.value == raw } ?: WAITING
    }
}

object QuizCategories {
    const val ALL = "Бүгд"
    val items = listOf(
        "Математик",
        "Шинжлэх ухаан",
        "Түүх",
        "Англи хэл",
        "Програмчлал",
        "Ерөнхий",
    )
    val paletteHexes = listOf(
        "#E21B3C",
        "#1368CE",
        "#6B2FD9",
        "#26890C",
        "#D89E00",
        "#FF2E7E",
    )
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val avatarIndex: Int = 0,
    val totalGames: Int = 0,
    val totalWins: Int = 0,
    val totalScore: Int = 0,
    val bestStreak: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class MatchResult(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val category: String = "",
    val mode: String = GameMode.SOLO.value,
    val score: Int = 0,
    val correctCount: Int = 0,
    val totalQuestions: Int = 1,
    val bestStreak: Int = 0,
    val rank: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class QuizQuestion(
    val text: String = "",
    val options: List<String> = listOf("", "", "", ""),
    val correctIndex: Int = 0,
    val timeLimitSec: Int = 20,
    val points: Int = 1000,
    val explanation: String = "",
) {
    fun toMap(): Map<String, Any> = mapOf(
        "text" to text.trim(),
        "options" to options.map { it.trim() }.take(4),
        "correctIndex" to correctIndex.coerceIn(0, 3),
        "timeLimitSec" to timeLimitSec.coerceIn(5, 60),
        "points" to points.coerceIn(500, 2000),
        "explanation" to explanation.trim(),
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): QuizQuestion {
            val rawOptions = (map["options"] as? List<*>)?.mapNotNull { it?.toString() } ?: emptyList()
            val paddedOptions = if (rawOptions.size >= 4) {
                rawOptions.take(4)
            } else {
                rawOptions + List(4 - rawOptions.size) { "" }
            }
            return QuizQuestion(
                text = map["text"]?.toString().orEmpty(),
                options = paddedOptions,
                correctIndex = ((map["correctIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 3),
                timeLimitSec = ((map["timeLimitSec"] as? Number)?.toInt() ?: 20).coerceIn(5, 60),
                points = ((map["points"] as? Number)?.toInt() ?: 1000).coerceIn(500, 2000),
                explanation = map["explanation"]?.toString().orEmpty(),
            )
        }
    }
}

@Keep
@IgnoreExtraProperties
data class Quiz(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val title: String = "",
    val description: String = "",
    val category: String = "Ерөнхий",
    val colorHex: String = "#46178F",
    val sharedPublic: Boolean = true,
    val questionCount: Int = 0,
    val questions: List<QuizQuestion> = emptyList(),
    val playsCount: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val starterDeck: Boolean = false,
)

@Keep
@IgnoreExtraProperties
data class RoomPlayer(
    val displayName: String = "",
    val avatarIndex: Int = 0,
    val score: Int = 0,
    val streak: Int = 0,
    val correctCount: Int = 0,
    val lastAnswerIndex: Int = -1,
    val lastQuestionIndex: Int = -1,
    val lastPointsEarned: Int = 0,
) {
    fun toMap(): Map<String, Any> = mapOf(
        "displayName" to displayName.trim().take(60).ifBlank { "Сурагч" },
        "avatarIndex" to avatarIndex.coerceIn(0, 7),
        "score" to score.coerceAtLeast(0),
        "streak" to streak.coerceAtLeast(0),
        "correctCount" to correctCount.coerceAtLeast(0),
        "lastAnswerIndex" to lastAnswerIndex,
        "lastQuestionIndex" to lastQuestionIndex,
        "lastPointsEarned" to lastPointsEarned.coerceAtLeast(0),
    )

    companion object {
        fun fromMap(map: Map<String, Any?>): RoomPlayer = RoomPlayer(
            displayName = map["displayName"]?.toString().orEmpty().ifBlank { "Сурагч" },
            avatarIndex = ((map["avatarIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 7),
            score = ((map["score"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            streak = ((map["streak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            correctCount = ((map["correctCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            lastAnswerIndex = (map["lastAnswerIndex"] as? Number)?.toInt() ?: -1,
            lastQuestionIndex = (map["lastQuestionIndex"] as? Number)?.toInt() ?: -1,
            lastPointsEarned = ((map["lastPointsEarned"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
        )
    }
}

@Keep
@IgnoreExtraProperties
data class GameRoom(
    @DocumentId val id: String = "",
    val pin: String = "",
    val hostId: String = "",
    val hostName: String = "",
    val quizId: String = "",
    val quizTitle: String = "",
    val category: String = "",
    val status: String = RoomStatus.WAITING.value,
    val currentQuestionIndex: Int = 0,
    val questionCount: Int = 0,
    val questions: List<QuizQuestion> = emptyList(),
    val memberUids: List<String> = emptyList(),
    val players: Map<String, RoomPlayer> = emptyMap(),
    @ServerTimestamp val questionStartedAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val roomStatus: RoomStatus
        get() = RoomStatus.fromRaw(status)

    val rankedPlayers: List<Pair<String, RoomPlayer>>
        get() = players.entries
            .map { it.key to it.value }
            .sortedWith(compareByDescending<Pair<String, RoomPlayer>> { it.second.score }.thenByDescending { it.second.correctCount })
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
