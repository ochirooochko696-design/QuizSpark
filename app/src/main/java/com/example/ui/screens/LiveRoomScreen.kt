package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.GameRoom
import com.example.data.RoomStatus
import com.example.data.UiState
import com.example.ui.components.AnswerTileButton
import com.example.ui.components.AvatarBadge
import com.example.ui.components.SparkTimerBar
import com.example.ui.theme.FeedbackCorrect
import com.example.ui.theme.SparkBronze
import com.example.ui.theme.SparkGold
import com.example.ui.theme.SparkPurpleDeep
import com.example.ui.theme.SparkPurplePrimary
import com.example.ui.theme.SparkSilver
import kotlinx.coroutines.delay

@Composable
fun LiveRoomScreen(
    roomState: UiState<GameRoom?>,
    currentUserId: String,
    onHostStart: (String) -> Unit,
    onHostReveal: (String, Int) -> Unit,
    onHostAdvance: (GameRoom) -> Unit,
    onSubmitAnswer: (GameRoom, Int, Long) -> Unit,
    onLeave: () -> Unit,
) {
    BackHandler(onBack = onLeave)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(listOf(SparkPurpleDeep, SparkPurplePrimary, Color(0xFF1F0A4F)))
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (roomState) {
            is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = SparkGold)
            }
            is UiState.Error -> Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(roomState.message, color = Color.White, textAlign = TextAlign.Center)
                Button(onClick = onLeave) { Text("Буцах") }
            }
            is UiState.Success -> {
                val room = roomState.data
                if (room == null) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text("Өрөө хаагдсан эсвэл олдсонгүй.", color = Color.White)
                        Button(onClick = onLeave) { Text("Буцах") }
                    }
                    return@Box
                }
                val isHost = room.hostId == currentUserId
                when (room.roomStatus) {
                    RoomStatus.WAITING -> WaitingLobbyView(
                        room = room,
                        isHost = isHost,
                        onStart = { onHostStart(room.pin) },
                        onLeave = onLeave,
                    )
                    RoomStatus.PLAYING -> LiveQuestionView(
                        room = room,
                        currentUserId = currentUserId,
                        isHost = isHost,
                        onSubmitAnswer = { idx, rem -> onSubmitAnswer(room, idx, rem) },
                        onHostReveal = { onHostReveal(room.pin, room.currentQuestionIndex) },
                        onLeave = onLeave,
                    )
                    RoomStatus.QUESTION_RESULT -> LiveStandingsView(
                        room = room,
                        isHost = isHost,
                        onNext = { onHostAdvance(room) },
                        onLeave = onLeave,
                    )
                    RoomStatus.FINISHED -> LiveFinalPodiumView(
                        room = room,
                        onLeave = onLeave,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitingLobbyView(
    room: GameRoom,
    isHost: Boolean,
    onStart: () -> Unit,
    onLeave: () -> Unit,
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(onClick = onLeave) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
            }
            Text("Хүлээлгийн өрөө", style = MaterialTheme.typography.titleLarge, color = Color.White)
            Spacer(Modifier.size(48.dp))
        }

        // Giant PIN Card
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(26.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Өрөөний PIN код",
                    style = MaterialTheme.typography.titleSmall,
                    color = SparkPurplePrimary,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = room.pin.chunked(3).joinToString(" "),
                        style = MaterialTheme.typography.displayLarge,
                        color = SparkPurpleDeep,
                    )
                    IconButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("QuizSpark PIN", room.pin))
                            Toast.makeText(context, "PIN код хуулагдлаа!", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.testTag("copy_pin_button"),
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = "PIN хуулах", tint = SparkPurplePrimary)
                    }
                }
                Text(
                    text = room.quizTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF4F4668),
                    textAlign = TextAlign.Center,
                )
                Text(
                    text = "${room.questions.size} асуулт • Хөтлөгч: ${room.hostName}",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFF6B6285),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Groups, contentDescription = null, tint = SparkGold)
                Text(
                    text = "Тоглогчид (${room.players.size})",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            itemsIndexed(room.rankedPlayers, key = { _, p -> p.first }) { _, (uid, player) ->
                Surface(
                    color = Color.White.copy(alpha = 0.14f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AvatarBadge(name = player.displayName, avatarIndex = player.avatarIndex, size = 40.dp)
                        Text(
                            text = player.displayName + if (uid == room.hostId) " (Хөтлөгч)" else "",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                    }
                }
            }
        }

        if (isHost) {
            Button(
                onClick = onStart,
                colors = ButtonDefaults.buttonColors(containerColor = SparkGold, contentColor = Color(0xFF2B1C00)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .testTag("start_live_game_button"),
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.btn_start_game),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
            }
        } else {
            Surface(
                color = Color.White.copy(alpha = 0.14f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = "Хөтлөгч тоглолтыг эхлүүлэхийг хүлээж байна...",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LiveQuestionView(
    room: GameRoom,
    currentUserId: String,
    isHost: Boolean,
    onSubmitAnswer: (Int, Long) -> Unit,
    onHostReveal: () -> Unit,
    onLeave: () -> Unit,
) {
    val qIdx = room.currentQuestionIndex
    val question = room.questions.getOrNull(qIdx) ?: return
    val totalMs = question.timeLimitSec.coerceIn(5, 60) * 1000L
    val me = room.players[currentUserId]
    val alreadyAnswered = me?.lastQuestionIndex == qIdx
    val answeredCount = room.players.values.count { it.lastQuestionIndex == qIdx }
    val haptics = LocalHapticFeedback.current

    var remainingMs by remember(qIdx, room.questionStartedAt) { mutableLongStateOf(totalMs) }

    LaunchedEffect(qIdx, room.questionStartedAt) {
        val startMillis = room.questionStartedAt?.toDate()?.time ?: System.currentTimeMillis()
        while (true) {
            val elapsed = (System.currentTimeMillis() - startMillis).coerceAtLeast(0L)
            remainingMs = (totalMs - elapsed).coerceAtLeast(0L)
            if (remainingMs <= 0L) break
            delay(100L)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onLeave) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
            }
            Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                Text(
                    text = "${qIdx + 1} / ${room.questions.size}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
            Surface(color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(99.dp)) {
                Text(
                    text = "$answeredCount/${room.players.size} хариулсан",
                    style = MaterialTheme.typography.labelLarge,
                    color = SparkGold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
            }
        }

        SparkTimerBar(remainingMs = remainingMs, totalMs = totalMs)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
        ) {
            Text(
                text = question.text,
                style = MaterialTheme.typography.headlineMedium,
                color = SparkPurpleDeep,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 26.dp),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnswerTileButton(
                    index = 0,
                    text = question.options.getOrElse(0) { "" },
                    enabled = !alreadyAnswered && remainingMs > 0L,
                    isSelected = alreadyAnswered && me?.lastAnswerIndex == 0,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSubmitAnswer(0, remainingMs)
                    },
                    modifier = Modifier.weight(1f),
                )
                AnswerTileButton(
                    index = 1,
                    text = question.options.getOrElse(1) { "" },
                    enabled = !alreadyAnswered && remainingMs > 0L,
                    isSelected = alreadyAnswered && me?.lastAnswerIndex == 1,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSubmitAnswer(1, remainingMs)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                AnswerTileButton(
                    index = 2,
                    text = question.options.getOrElse(2) { "" },
                    enabled = !alreadyAnswered && remainingMs > 0L,
                    isSelected = alreadyAnswered && me?.lastAnswerIndex == 2,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSubmitAnswer(2, remainingMs)
                    },
                    modifier = Modifier.weight(1f),
                )
                AnswerTileButton(
                    index = 3,
                    text = question.options.getOrElse(3) { "" },
                    enabled = !alreadyAnswered && remainingMs > 0L,
                    isSelected = alreadyAnswered && me?.lastAnswerIndex == 3,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSubmitAnswer(3, remainingMs)
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        if (alreadyAnswered) {
            Surface(
                color = FeedbackCorrect.copy(alpha = 0.25f),
                border = BorderStroke(1.dp, FeedbackCorrect),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = Color(0xFF6EF096))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Хариулт илгээгдлээ! Бусдыгаа хүлээж байна...",
                        style = MaterialTheme.typography.titleSmall,
                        color = Color.White,
                    )
                }
            }
        }

        if (isHost) {
            Button(
                onClick = onHostReveal,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = SparkPurpleDeep),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("host_reveal_button"),
            ) {
                Text("Хариу болон дүн харуулах")
            }
        }
    }
}

@Composable
private fun LiveStandingsView(
    room: GameRoom,
    isHost: Boolean,
    onNext: () -> Unit,
    onLeave: () -> Unit,
) {
    val question = room.questions.getOrNull(room.currentQuestionIndex)
    val correctText = question?.options?.getOrElse(question.correctIndex) { "" }.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onLeave) {
                Icon(Icons.Rounded.Close, contentDescription = stringResource(R.string.cd_back), tint = Color.White)
            }
            Text("Одоогийн жагсаалт", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            Spacer(Modifier.size(48.dp))
        }

        if (correctText.isNotBlank()) {
            Surface(
                color = FeedbackCorrect,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Зөв хариулт:", style = MaterialTheme.typography.labelMedium, color = Color.White.copy(alpha = 0.85f))
                    Text(correctText, style = MaterialTheme.typography.titleLarge, color = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            itemsIndexed(room.rankedPlayers, key = { _, p -> p.first }) { idx, (_, player) ->
                val rankColor = when (idx) {
                    0 -> SparkGold
                    1 -> SparkSilver
                    2 -> SparkBronze
                    else -> Color.White.copy(alpha = 0.14f)
                }
                Surface(
                    color = if (idx < 3) rankColor.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = "${idx + 1}",
                            style = MaterialTheme.typography.titleLarge,
                            color = if (idx < 3) rankColor else Color.White,
                        )
                        AvatarBadge(name = player.displayName, avatarIndex = player.avatarIndex, size = 38.dp)
                        Text(
                            text = player.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${player.score} оноо",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = SparkGold,
                        )
                    }
                }
            }
        }

        if (isHost) {
            val isLast = room.currentQuestionIndex + 1 >= room.questions.size
            Button(
                onClick = onNext,
                colors = ButtonDefaults.buttonColors(containerColor = SparkGold, contentColor = Color(0xFF2B1C00)),
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 56.dp)
                    .testTag("host_next_button"),
            ) {
                Text(
                    text = if (isLast) "Ялагчдыг зарлах!" else stringResource(R.string.btn_next_question),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                )
                Spacer(Modifier.width(6.dp))
                Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
            }
        } else {
            Text(
                text = "Хөтлөгч дараагийн асуултыг эхлүүлэхийг хүлээж байна...",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun LiveFinalPodiumView(
    room: GameRoom,
    onLeave: () -> Unit,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_trophy_podium)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 720.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(24.dp)),
            ) {
                AsyncImage(
                    model = R.drawable.img_trophy_podium,
                    contentDescription = stringResource(R.string.cd_trophy_podium),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(listOf(Color.Transparent, SparkPurpleDeep.copy(alpha = 0.85f)))),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("Тоглолт өндөрлөлөө!", style = MaterialTheme.typography.headlineLarge, color = SparkGold)
                    Text(room.quizTitle, style = MaterialTheme.typography.titleMedium, color = Color.White)
                }
            }
        }

        itemsIndexed(room.rankedPlayers, key = { _, p -> p.first }) { idx, (_, player) ->
            val medal = when (idx) {
                0 -> SparkGold
                1 -> SparkSilver
                2 -> SparkBronze
                else -> Color.White.copy(alpha = 0.25f)
            }
            Surface(
                color = Color.White.copy(alpha = if (idx < 3) 0.18f else 0.1f),
                shape = RoundedCornerShape(18.dp),
                border = if (idx == 0) BorderStroke(1.5.dp, SparkGold) else null,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = medal, modifier = Modifier.size(26.dp))
                    AvatarBadge(name = player.displayName, avatarIndex = player.avatarIndex, size = 44.dp)
                    Column(modifier = Modifier.weight(1f)) {
                        Text(player.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            text = "${player.correctCount}/${room.questionCount} зөв • #${idx + 1}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.78f),
                        )
                    }
                    Text(
                        text = "${player.score}",
                        style = MaterialTheme.typography.headlineMedium,
                        color = SparkGold,
                    )
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onLeave,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.55f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("live_finish_home_button"),
            ) {
                Icon(Icons.Rounded.Home, contentDescription = null, tint = Color.White)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.btn_back_home), color = Color.White)
            }
        }
    }
}
