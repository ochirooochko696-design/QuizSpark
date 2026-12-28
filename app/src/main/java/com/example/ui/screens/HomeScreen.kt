package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Quiz
import com.example.data.QuizCategories
import com.example.data.StarterQuizzes
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.AvatarBadge
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PinEntryCard
import com.example.ui.components.QuizDeckCard
import com.example.ui.components.StatPill
import com.example.ui.theme.SparkGold
import com.example.ui.theme.SparkPurpleDeep

@Composable
fun HomeScreen(
    displayName: String,
    profileState: UiState<UserProfile?>,
    publicQuizzesState: UiState<List<Quiz>>,
    busyAction: Boolean,
    onPlaySolo: (Quiz) -> Unit,
    onHostLive: (Quiz) -> Unit,
    onJoinByPin: (String) -> Unit,
    onGoToCreate: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedCategory by rememberSaveable { mutableStateOf(QuizCategories.ALL) }
    var pinInput by rememberSaveable { mutableStateOf("") }

    val profile = (profileState as? UiState.Success)?.data
    val shownName = profile?.displayName?.takeIf { it.isNotBlank() } ?: displayName.ifBlank { "Сурагч" }
    val avatarIndex = profile?.avatarIndex ?: 0

    val allCategories = remember { listOf(QuizCategories.ALL) + QuizCategories.items }
    val communityQuizzes = (publicQuizzesState as? UiState.Success)?.data.orEmpty()

    val filteredStarters = remember(selectedCategory) {
        if (selectedCategory == QuizCategories.ALL) StarterQuizzes.all
        else StarterQuizzes.all.filter { it.category == selectedCategory }
    }
    val filteredCommunity = remember(selectedCategory, communityQuizzes) {
        if (selectedCategory == QuizCategories.ALL) communityQuizzes
        else communityQuizzes.filter { it.category == selectedCategory }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Greeting Bar
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Сайн байна уу, $shownName!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Өнөөдөр юугаар өрсөлдөх вэ?",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    AvatarBadge(name = shownName, avatarIndex = avatarIndex, size = 46.dp)
                }
            }

            // Hero Arena Banner
            item {
                val previewPainter = if (LocalInspectionMode.current) {
                    painterResource(R.drawable.img_hero_arena)
                } else null

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(26.dp)),
                ) {
                    AsyncImage(
                        model = R.drawable.img_hero_arena,
                        contentDescription = stringResource(R.string.cd_hero_banner),
                        placeholder = previewPainter,
                        error = previewPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        SparkPurpleDeep.copy(alpha = 0.88f),
                                        SparkPurpleDeep.copy(alpha = 0.35f),
                                        Color.Transparent,
                                    )
                                )
                            ),
                    )
                    Column(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .fillMaxWidth(0.68f)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            color = SparkGold,
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bolt,
                                    contentDescription = null,
                                    tint = Color(0xFF2B1C00),
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "QuizSpark",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF2B1C00),
                                )
                            }
                        }
                        Text(
                            text = "Хурдан сэтгэж,\nтэргүүлэгч бол!",
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatPill(
                                label = "Нийт оноо",
                                value = "${profile?.totalScore ?: 0}",
                                iconTint = SparkGold,
                                isTrophy = true,
                            )
                            StatPill(
                                label = "Streak",
                                value = "${profile?.bestStreak ?: 0}",
                                iconTint = Color(0xFFFF6B6B),
                                isTrophy = false,
                            )
                        }
                    }
                }
            }

            // PIN Entry Card
            item {
                PinEntryCard(
                    pin = pinInput,
                    onPinChange = { pinInput = it },
                    busy = busyAction,
                    onJoinClick = {
                        onJoinByPin(pinInput)
                        pinInput = ""
                    },
                )
            }

            // Category Filter Chips
            item {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(allCategories) { cat ->
                        val selected = selectedCategory == cat
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = cat,
                                    style = MaterialTheme.typography.labelLarge,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = Color.White,
                            ),
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .defaultMinSize(minHeight = 48.dp)
                                .testTag("category_chip_$cat"),
                        )
                    }
                }
            }

            // Featured Starter Decks
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = stringResource(R.string.section_featured),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            if (filteredStarters.isEmpty() && filteredCommunity.isEmpty()) {
                item {
                    EmptyStateCard(
                        title = "Энэ ангилалд сорил алга байна",
                        subtitle = "Өөрөө анхны сорилоо бүтээж найзуудтайгаа хуваалцаарай!",
                        actionLabel = "Шинэ сорил бүтээх",
                        onAction = onGoToCreate,
                    )
                }
            } else {
                items(filteredStarters, key = { it.id }) { quiz ->
                    QuizDeckCard(
                        quiz = quiz,
                        onPlaySolo = { onPlaySolo(quiz) },
                        onHostLive = { onHostLive(quiz) },
                    )
                }
            }

            // Community Quizzes from Firestore
            if (filteredCommunity.isNotEmpty()) {
                item {
                    Text(
                        text = stringResource(R.string.section_community),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(filteredCommunity, key = { "pub_${it.id}" }) { quiz ->
                    QuizDeckCard(
                        quiz = quiz,
                        onPlaySolo = { onPlaySolo(quiz) },
                        onHostLive = { onHostLive(quiz) },
                    )
                }
            }
        }
    }
}
