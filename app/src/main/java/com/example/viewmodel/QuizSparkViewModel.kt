package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameMode
import com.example.data.GameRoom
import com.example.data.MatchResult
import com.example.data.Quiz
import com.example.data.QuizQuestion
import com.example.data.QuizRepository
import com.example.data.RoomPlayer
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.friendlyErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SoloPhase {
    COUNTDOWN,
    QUESTION,
    REVEAL,
    FINISHED,
}

data class SoloAnswerRecord(
    val question: QuizQuestion,
    val selectedIndex: Int,
    val correct: Boolean,
    val pointsEarned: Int,
)

data class SoloGameState(
    val quiz: Quiz,
    val phase: SoloPhase = SoloPhase.COUNTDOWN,
    val countdownSec: Int = 3,
    val questionIndex: Int = 0,
    val remainingMs: Long = 15000L,
    val totalMs: Long = 15000L,
    val selectedOptionIndex: Int = -1,
    val lastPointsEarned: Int = 0,
    val lastCorrect: Boolean = false,
    val timedOut: Boolean = false,
    val totalScore: Int = 0,
    val streak: Int = 0,
    val bestStreak: Int = 0,
    val correctCount: Int = 0,
    val history: List<SoloAnswerRecord> = emptyList(),
) {
    val currentQuestion: QuizQuestion?
        get() = quiz.questions.getOrNull(questionIndex)
}

class QuizSparkViewModel(
    private val repository: QuizRepository,
    val currentUserId: String,
    private val authDisplayName: String,
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastMessage: SharedFlow<String> = _toastMessage.asSharedFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    private fun <T> kotlinx.coroutines.flow.Flow<T>.asUiState(tag: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "$tag stream error", rootError)
                emit(UiState.Error(friendlyErrorMessage(rootError)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading,
            )

    val userProfile: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).asUiState("userProfile")

    val matchResults: StateFlow<UiState<List<MatchResult>>> =
        repository.observeMatchResults(currentUserId).asUiState("matchResults")

    val publicQuizzes: StateFlow<UiState<List<Quiz>>> =
        repository.observePublicQuizzes(currentUserId).asUiState("publicQuizzes")

    val myQuizzes: StateFlow<UiState<List<Quiz>>> =
        repository.observeMyQuizzes(currentUserId).asUiState("myQuizzes")

    val myRooms: StateFlow<UiState<List<GameRoom>>> =
        repository.observeMyRooms(currentUserId).asUiState("myRooms")

    // --- Solo Game Session ---
    private val _soloGame = MutableStateFlow<SoloGameState?>(null)
    val soloGame: StateFlow<SoloGameState?> = _soloGame.asStateFlow()
    private var soloTimerJob: Job? = null

    // --- Live Multiplayer Room Session ---
    private val _activeRoomPin = MutableStateFlow<String?>(null)
    val activeRoomPin: StateFlow<String?> = _activeRoomPin.asStateFlow()

    private val _activeRoom = MutableStateFlow<UiState<GameRoom?>>(UiState.Loading)
    val activeRoom: StateFlow<UiState<GameRoom?>> = _activeRoom.asStateFlow()
    private var roomObserveJob: Job? = null
    private val savedRoomPins = mutableSetOf<String>()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(authDisplayName)
        }
    }

    private fun currentDisplayName(): String {
        val profile = (userProfile.value as? UiState.Success)?.data
        return profile?.displayName?.takeIf { it.isNotBlank() }
            ?: authDisplayName.ifBlank { "Сурагч" }
    }

    private fun currentAvatarIndex(): Int {
        val profile = (userProfile.value as? UiState.Success)?.data
        return profile?.avatarIndex ?: 0
    }

    fun calculatePoints(question: QuizQuestion, remainingMs: Long, totalMs: Long, newStreak: Int): Int {
        val ratio = if (totalMs > 0) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
        val base = (question.points * (0.5f + 0.5f * ratio)).toInt()
        val streakBonus = (newStreak.coerceAtMost(6) - 1).coerceAtLeast(0) * 100
        return base + streakBonus
    }

    // --- Solo Game Controls ---
    fun startSoloQuiz(quiz: Quiz) {
        if (quiz.questions.isEmpty()) {
            _toastMessage.tryEmit("Энэ сорилд асуулт алга байна.")
            return
        }
        soloTimerJob?.cancel()
        val firstTotalMs = (quiz.questions.first().timeLimitSec.coerceIn(5, 60) * 1000L)
        _soloGame.value = SoloGameState(
            quiz = quiz,
            phase = SoloPhase.COUNTDOWN,
            countdownSec = 3,
            remainingMs = firstTotalMs,
            totalMs = firstTotalMs,
        )
        viewModelScope.launch {
            repository.incrementPlayCount(quiz)
        }
        runSoloCountdown()
    }

    private fun runSoloCountdown() {
        soloTimerJob?.cancel()
        soloTimerJob = viewModelScope.launch {
            for (sec in 3 downTo 1) {
                _soloGame.value = _soloGame.value?.copy(phase = SoloPhase.COUNTDOWN, countdownSec = sec)
                delay(750L)
            }
            beginCurrentSoloQuestion()
        }
    }

    private fun beginCurrentSoloQuestion() {
        val state = _soloGame.value ?: return
        val question = state.currentQuestion ?: run {
            finishSoloGame()
            return
        }
        val totalMs = question.timeLimitSec.coerceIn(5, 60) * 1000L
        _soloGame.value = state.copy(
            phase = SoloPhase.QUESTION,
            remainingMs = totalMs,
            totalMs = totalMs,
            selectedOptionIndex = -1,
            lastPointsEarned = 0,
            lastCorrect = false,
            timedOut = false,
        )
        soloTimerJob?.cancel()
        soloTimerJob = viewModelScope.launch {
            var remaining = totalMs
            val stepMs = 100L
            while (remaining > 0L) {
                delay(stepMs)
                remaining = (remaining - stepMs).coerceAtLeast(0L)
                val cur = _soloGame.value ?: return@launch
                if (cur.phase != SoloPhase.QUESTION) return@launch
                _soloGame.value = cur.copy(remainingMs = remaining)
            }
            handleSoloTimeout()
        }
    }

    private fun handleSoloTimeout() {
        val state = _soloGame.value ?: return
        if (state.phase != SoloPhase.QUESTION) return
        val question = state.currentQuestion ?: return
        val record = SoloAnswerRecord(question, -1, false, 0)
        _soloGame.value = state.copy(
            phase = SoloPhase.REVEAL,
            selectedOptionIndex = -1,
            lastCorrect = false,
            timedOut = true,
            lastPointsEarned = 0,
            streak = 0,
            history = state.history + record,
        )
    }

    fun submitSoloAnswer(optionIndex: Int) {
        val state = _soloGame.value ?: return
        if (state.phase != SoloPhase.QUESTION) return
        soloTimerJob?.cancel()
        val question = state.currentQuestion ?: return
        val correct = optionIndex == question.correctIndex
        val newStreak = if (correct) state.streak + 1 else 0
        val earned = if (correct) calculatePoints(question, state.remainingMs, state.totalMs, newStreak) else 0
        val record = SoloAnswerRecord(question, optionIndex, correct, earned)
        _soloGame.value = state.copy(
            phase = SoloPhase.REVEAL,
            selectedOptionIndex = optionIndex,
            lastCorrect = correct,
            timedOut = false,
            lastPointsEarned = earned,
            totalScore = state.totalScore + earned,
            streak = newStreak,
            bestStreak = maxOf(state.bestStreak, newStreak),
            correctCount = state.correctCount + if (correct) 1 else 0,
            history = state.history + record,
        )
    }

    fun nextSoloQuestion() {
        val state = _soloGame.value ?: return
        val nextIndex = state.questionIndex + 1
        if (nextIndex >= state.quiz.questions.size) {
            finishSoloGame()
        } else {
            _soloGame.value = state.copy(questionIndex = nextIndex)
            beginCurrentSoloQuestion()
        }
    }

    private fun finishSoloGame() {
        soloTimerJob?.cancel()
        val state = _soloGame.value ?: return
        _soloGame.value = state.copy(phase = SoloPhase.FINISHED)
        viewModelScope.launch {
            val res = repository.saveMatchResultAndStats(
                quizId = state.quiz.id,
                quizTitle = state.quiz.title,
                category = state.quiz.category,
                mode = GameMode.SOLO,
                score = state.totalScore,
                correctCount = state.correctCount,
                totalQuestions = state.quiz.questions.size.coerceAtLeast(1),
                bestStreak = state.bestStreak,
                rank = 1,
                fallbackDisplayName = authDisplayName,
            )
            if (res.isFailure) {
                _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
            }
        }
    }

    fun exitSoloGame() {
        soloTimerJob?.cancel()
        _soloGame.value = null
    }

    // --- Live Multiplayer Room Controls ---
    fun createLiveRoom(quiz: Quiz, onSuccess: (String) -> Unit = {}) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = repository.createLiveRoom(quiz, currentDisplayName(), currentAvatarIndex())
            _busyAction.value = false
            res.onSuccess { pin ->
                repository.incrementPlayCount(quiz)
                enterRoom(pin)
                onSuccess(pin)
            }.onFailure { err ->
                _toastMessage.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun joinLiveRoom(pin: String, onSuccess: (String) -> Unit = {}) {
        val cleanPin = pin.trim().filter { it.isDigit() }
        if (cleanPin.length != 6) {
            _toastMessage.tryEmit("6 оронтой PIN код оруулна уу.")
            return
        }
        viewModelScope.launch {
            _busyAction.value = true
            val res = repository.joinRoomByPin(cleanPin, currentDisplayName(), currentAvatarIndex())
            _busyAction.value = false
            res.onSuccess { joinedPin ->
                enterRoom(joinedPin)
                onSuccess(joinedPin)
            }.onFailure { err ->
                _toastMessage.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun enterRoom(pin: String) {
        _activeRoomPin.value = pin
        _activeRoom.value = UiState.Loading
        roomObserveJob?.cancel()
        roomObserveJob = viewModelScope.launch {
            repository.observeRoom(pin)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val rootError = firestoreError ?: error
                    _activeRoom.value = UiState.Error(friendlyErrorMessage(rootError))
                }
                .collect { room ->
                    _activeRoom.value = UiState.Success(room)
                    if (room != null && room.roomStatus == RoomStatus.FINISHED && room.pin !in savedRoomPins) {
                        savedRoomPins.add(room.pin)
                        saveLiveResultForCurrentUser(room)
                    }
                }
        }
    }

    private suspend fun saveLiveResultForCurrentUser(room: GameRoom) {
        val myPlayer = room.players[currentUserId] ?: return
        val myRank = (room.rankedPlayers.indexOfFirst { it.first == currentUserId } + 1).coerceAtLeast(1)
        repository.saveMatchResultAndStats(
            quizId = room.quizId,
            quizTitle = room.quizTitle,
            category = room.category,
            mode = GameMode.LIVE,
            score = myPlayer.score,
            correctCount = myPlayer.correctCount,
            totalQuestions = room.questionCount.coerceAtLeast(1),
            bestStreak = myPlayer.streak,
            rank = myRank,
            fallbackDisplayName = authDisplayName,
        )
    }

    fun leaveRoom() {
        roomObserveJob?.cancel()
        _activeRoomPin.value = null
        _activeRoom.value = UiState.Loading
    }

    fun hostStartLiveGame(pin: String) {
        viewModelScope.launch {
            val res = repository.hostUpdateRoomState(pin, RoomStatus.PLAYING, 0)
            if (res.isFailure) _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
        }
    }

    fun hostRevealLiveResult(pin: String, questionIndex: Int) {
        viewModelScope.launch {
            val res = repository.hostUpdateRoomState(pin, RoomStatus.QUESTION_RESULT, questionIndex)
            if (res.isFailure) _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
        }
    }

    fun hostAdvanceOrFinish(room: GameRoom) {
        val nextIndex = room.currentQuestionIndex + 1
        viewModelScope.launch {
            val res = if (nextIndex >= room.questions.size) {
                repository.hostUpdateRoomState(room.pin, RoomStatus.FINISHED, room.currentQuestionIndex)
            } else {
                repository.hostUpdateRoomState(room.pin, RoomStatus.PLAYING, nextIndex)
            }
            if (res.isFailure) _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
        }
    }

    fun submitLiveAnswer(room: GameRoom, optionIndex: Int, remainingMs: Long) {
        val qIdx = room.currentQuestionIndex
        val question = room.questions.getOrNull(qIdx) ?: return
        val existing = room.players[currentUserId] ?: RoomPlayer(
            displayName = currentDisplayName(),
            avatarIndex = currentAvatarIndex(),
        )
        if (existing.lastQuestionIndex == qIdx) return // already answered

        val totalMs = question.timeLimitSec.coerceIn(5, 60) * 1000L
        val correct = optionIndex == question.correctIndex
        val newStreak = if (correct) existing.streak + 1 else 0
        val earned = if (correct) calculatePoints(question, remainingMs, totalMs, newStreak) else 0
        val updated = existing.copy(
            displayName = existing.displayName.ifBlank { currentDisplayName() },
            score = existing.score + earned,
            streak = newStreak,
            correctCount = existing.correctCount + if (correct) 1 else 0,
            lastAnswerIndex = optionIndex,
            lastQuestionIndex = qIdx,
            lastPointsEarned = earned,
        )
        viewModelScope.launch {
            val res = repository.submitRoomAnswer(room.pin, updated)
            if (res.isFailure) {
                _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
            }
        }
    }

    fun deleteRoom(pin: String) {
        viewModelScope.launch {
            val res = repository.deleteRoom(pin)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Өрөөг устгалаа.")
                if (_activeRoomPin.value == pin) leaveRoom()
            } else {
                _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
            }
        }
    }

    // --- Quiz Creator Actions ---
    fun saveQuiz(
        existingId: String?,
        title: String,
        description: String,
        category: String,
        colorHex: String,
        sharedPublic: Boolean,
        questions: List<QuizQuestion>,
        onSaved: () -> Unit,
    ) {
        viewModelScope.launch {
            _busyAction.value = true
            val res = repository.saveQuiz(
                existingId = existingId,
                ownerName = currentDisplayName(),
                title = title,
                description = description,
                category = category,
                colorHex = colorHex,
                sharedPublic = sharedPublic,
                questions = questions,
            )
            _busyAction.value = false
            res.onSuccess {
                _toastMessage.tryEmit(if (existingId.isNullOrBlank()) "Сорил амжилттай хадгалагдлаа!" else "Сорилыг шинэчиллээ!")
                onSaved()
            }.onFailure { err ->
                _toastMessage.tryEmit(friendlyErrorMessage(err))
            }
        }
    }

    fun deleteQuiz(quizId: String) {
        viewModelScope.launch {
            val res = repository.deleteQuiz(quizId)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Сорилыг устгалаа.")
            } else {
                _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
            }
        }
    }

    // --- Profile Actions ---
    fun updateAvatar(avatarIndex: Int) {
        viewModelScope.launch {
            val res = repository.updateAvatar(avatarIndex)
            if (res.isFailure) _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
        }
    }

    fun updateDisplayName(newName: String) {
        viewModelScope.launch {
            val res = repository.updateDisplayName(newName)
            if (res.isSuccess) {
                _toastMessage.tryEmit("Нэрийг шинэчиллээ.")
            } else {
                _toastMessage.tryEmit(friendlyErrorMessage(res.exceptionOrNull()))
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        soloTimerJob?.cancel()
        roomObserveJob?.cancel()
    }

    private companion object {
        const val TAG = "QuizSparkVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
