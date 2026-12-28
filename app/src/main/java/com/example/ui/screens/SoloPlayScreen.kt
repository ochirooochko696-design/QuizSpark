package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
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
import com.example.ui.components.AnswerTileButton
import com.example.ui.components.SparkTimerBar
import com.example.ui.theme.FeedbackCorrect
import com.example.ui.theme.FeedbackWrong
import com.example.ui.theme.SparkGold
import com.example.ui.theme.SparkPurpleBright
import com.example.ui.theme.SparkPurpleDeep
import com.example.ui.theme.SparkPurplePrimary
import com.example.viewmodel.SoloGameState
import com.example.viewmodel.SoloPhase

@Composable
fun SoloPlayScreen(
    state: SoloGameState,
    onSelectAnswer: (Int) -> Unit,
    onNextQuestion: () -> Unit,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    BackHandler(onBack = onExit)
    val haptics = LocalHapticFeedback.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(SparkPurpleDeep, SparkPurplePrimary, Color(0xFF210B55))
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.TopCenter,
    ) {
        when (state.phase) {
            SoloPhase.COUNTDOWN -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = state.quiz.title,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(28.dp))
                    AnimatedContent(
                        targetState = state.countdownSec,
                        transitionSpec = {
                            (scaleIn(spring(dampingRatio = 0.5f)) + fadeIn()) togetherWith fadeOut()
                        },
                        label = "countdown",
                    ) { num ->
                        Surface(
                            shape = CircleShape,
                            color = SparkGold,
                            modifier = Modifier.size(132.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$num",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = Color(0xFF2B1C00),
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(20.dp))
                    Text(
                        text = "Бэлдээрэй!",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White.copy(alpha = 0.85f),
                    )
                }
            }

            SoloPhase.QUESTION, SoloPhase.REVEAL -> {
                val question = state.currentQuestion ?: return
                val isRevealed = state.phase == SoloPhase.REVEAL

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Header bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onExit, modifier = Modifier.testTag("solo_exit_button")) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.cd_back),
                                tint = Color.White,
                            )
                        }
                        Surface(
                            color = Color.White.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = "${state.questionIndex + 1} / ${state.quiz.questions.size}",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (state.streak >= 2) {
                                Surface(
                                    color = Color(0xFFFF6B00),
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.LocalFireDepartment,
                                            contentDescription = "Streak",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${state.streak}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color.White,
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = SparkGold,
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Text(
                                    text = "${state.totalScore}",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = Color(0xFF2B1C00),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }

                    SparkTimerBar(
                        remainingMs = state.remainingMs,
                        totalMs = state.totalMs,
                    )

                    // Question Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (question.points >= 1500) {
                                Surface(
                                    color = SparkPurpleBright,
                                    shape = RoundedCornerShape(99.dp),
                                ) {
                                    Text(
                                        text = "★ ${question.points} ОНОО",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            Text(
                                text = question.text,
                                style = MaterialTheme.typography.headlineMedium,
                                color = SparkPurpleDeep,
                                textAlign = TextAlign.Center,
                            )
                        }
                    }

                    // 2x2 Geometric Answer Grid
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AnswerTileButton(
                                index = 0,
                                text = question.options.getOrElse(0) { "" },
                                isRevealed = isRevealed,
                                isSelected = state.selectedOptionIndex == 0,
                                isCorrect = question.correctIndex == 0,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectAnswer(0)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            AnswerTileButton(
                                index = 1,
                                text = question.options.getOrElse(1) { "" },
                                isRevealed = isRevealed,
                                isSelected = state.selectedOptionIndex == 1,
                                isCorrect = question.correctIndex == 1,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectAnswer(1)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            AnswerTileButton(
                                index = 2,
                                text = question.options.getOrElse(2) { "" },
                                isRevealed = isRevealed,
                                isSelected = state.selectedOptionIndex == 2,
                                isCorrect = question.correctIndex == 2,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectAnswer(2)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            AnswerTileButton(
                                index = 3,
                                text = question.options.getOrElse(3) { "" },
                                isRevealed = isRevealed,
                                isSelected = state.selectedOptionIndex == 3,
                                isCorrect = question.correctIndex == 3,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onSelectAnswer(3)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    // Instant Feedback Banner
                    if (isRevealed) {
                        val bannerColor = when {
                            state.lastCorrect -> FeedbackCorrect
                            else -> FeedbackWrong
                        }
                        Surface(
                            color = bannerColor,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = when {
                                                state.lastCorrect -> Icons.Rounded.CheckCircle
                                                state.timedOut -> Icons.Rounded.TimerOff
                                                else -> Icons.Rounded.Close
                                            },
                                            contentDescription = null,
                                            tint = Color.White,
                                        )
                                        Text(
                                            text = when {
                                                state.lastCorrect -> stringResource(R.string.correct_label)
                                                state.timedOut -> stringResource(R.string.timeout_label)
                                                else -> stringResource(R.string.wrong_label)
                                            },
                                            style = MaterialTheme.typography.titleLarge,
                                            color = Color.White,
                                        )
                                    }
                                    if (state.lastCorrect) {
                                        Text(
                                            text = "+${state.lastPointsEarned}",
                                            style = MaterialTheme.typography.headlineMedium,
                                            color = SparkGold,
                                        )
                                    }
                                }
                                if (question.explanation.isNotBlank()) {
                                    Text(
                                        text = question.explanation,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = Color.White.copy(alpha = 0.92f),
                                    )
                                }
                            }
                        }
                        Button(
                            onClick = onNextQuestion,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = SparkPurpleDeep,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 54.dp)
                                .testTag("solo_next_button"),
                        ) {
                            Text(
                                text = if (state.questionIndex + 1 >= state.quiz.questions.size) {
                                    stringResource(R.string.btn_show_results)
                                } else {
                                    stringResource(R.string.btn_next_question)
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            )
                            Spacer(Modifier.width(6.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null)
                        }
                    }
                }
            }

            SoloPhase.FINISHED -> {
                SoloResultSummary(
                    state = state,
                    onPlayAgain = onPlayAgain,
                    onExit = onExit,
                )
            }
        }
    }
}

@Composable
private fun SoloResultSummary(
    state: SoloGameState,
    onPlayAgain: () -> Unit,
    onExit: () -> Unit,
) {
    val totalQ = state.quiz.questions.size.coerceAtLeast(1)
    val accuracy = (state.correctCount * 100) / totalQ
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
                        .background(
                            Brush.verticalGradient(listOf(Color.Transparent, SparkPurpleDeep.copy(alpha = 0.85f)))
                        ),
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "Гайхалтай!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = SparkGold,
                    )
                    Text(
                        text = "${state.totalScore} оноо",
                        style = MaterialTheme.typography.displayMedium,
                        color = Color.White,
                    )
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryBadge("Зөв хариулт", "${state.correctCount}/$totalQ", FeedbackCorrect, Modifier.weight(1f))
                SummaryBadge("Оновч", "$accuracy%", Color(0xFF00C2FF), Modifier.weight(1f))
                SummaryBadge("Дээд Streak", "${state.bestStreak}", SparkGold, Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onPlayAgain,
                    colors = ButtonDefaults.buttonColors(containerColor = SparkGold, contentColor = Color(0xFF2B1C00)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("play_again_button"),
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.btn_play_again))
                }
                OutlinedButton(
                    onClick = onExit,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("result_home_button"),
                ) {
                    Icon(Icons.Rounded.Home, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(6.dp))
                    Text("Нүүр", color = Color.White)
                }
            }
        }
        item {
            Text(
                text = "Асуултуудын тойм",
                style = MaterialTheme.typography.titleLarge,
                color = Color.White,
                modifier = Modifier.padding(top = 4.dp),
            )
        }
        itemsIndexed(state.history) { idx, rec ->
            Surface(
                color = Color.White.copy(alpha = 0.12f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (rec.correct) Icons.Rounded.CheckCircle else Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (rec.correct) Color(0xFF2ED573) else Color(0xFFFF6B6B),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "${idx + 1}. ${rec.question.text}",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                        )
                        Text(
                            text = "Зөв: ${rec.question.options.getOrElse(rec.question.correctIndex) { "" }}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                        )
                    }
                    if (rec.pointsEarned > 0) {
                        Text(
                            text = "+${rec.pointsEarned}",
                            style = MaterialTheme.typography.labelLarge,
                            color = SparkGold,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBadge(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = Color.White.copy(alpha = 0.12f),
        shape = RoundedCornerShape(16.dp),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(text = value, style = MaterialTheme.typography.titleLarge, color = Color.White)
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = Color.White.copy(alpha = 0.78f))
        }
    }
}
