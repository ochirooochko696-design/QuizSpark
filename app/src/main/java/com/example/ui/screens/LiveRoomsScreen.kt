package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.GameRoom
import com.example.data.Quiz
import com.example.data.RoomStatus
import com.example.data.StarterQuizzes
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.PinEntryCard
import com.example.ui.theme.FeedbackCorrect
import com.example.ui.theme.SparkGold

@Composable
fun LiveRoomsScreen(
    currentUserId: String,
    roomsState: UiState<List<GameRoom>>,
    myQuizzesState: UiState<List<Quiz>>,
    busyAction: Boolean,
    onJoinByPin: (String) -> Unit,
    onCreateRoom: (Quiz) -> Unit,
    onEnterRoom: (String) -> Unit,
    onDeleteRoom: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var pinInput by rememberSaveable { mutableStateOf("") }
    var showPickQuizDialog by remember { mutableStateOf(false) }

    val availableQuizzes = remember(myQuizzesState) {
        val mine = (myQuizzesState as? UiState.Success)?.data.orEmpty()
        mine + StarterQuizzes.all
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Шууд өрөөнүүд",
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        Text(
                            text = "Найзуудтайгаа бодит цагт өрсөлдөөрэй",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Button(
                        onClick = { showPickQuizDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("open_new_room_button"),
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Шинэ өрөө")
                    }
                }
            }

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

            item {
                Text(
                    text = stringResource(R.string.section_active_rooms),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }

            when (roomsState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        title = "Өрөөнүүд ачаалж чадсангүй",
                        subtitle = roomsState.message,
                    )
                }
                is UiState.Success -> {
                    val rooms = roomsState.data
                    if (rooms.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Одоогоор өрөө алга",
                                subtitle = stringResource(R.string.empty_rooms),
                                actionLabel = "Анхны өрөөгөө нээх",
                                onAction = { showPickQuizDialog = true },
                            )
                        }
                    } else {
                        items(rooms, key = { it.pin }) { room ->
                            RoomRowCard(
                                room = room,
                                isHost = room.hostId == currentUserId,
                                onEnter = { onEnterRoom(room.pin) },
                                onDelete = { onDeleteRoom(room.pin) },
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPickQuizDialog) {
        AlertDialog(
            onDismissRequest = { showPickQuizDialog = false },
            title = { Text("Өрөөнд тоглох сорил сонгох") },
            text = {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    items(availableQuizzes, key = { it.id }) { quiz ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 52.dp)
                                .clickable {
                                    showPickQuizDialog = false
                                    onCreateRoom(quiz)
                                },
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Quiz,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = quiz.title,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${quiz.category} • ${quiz.questions.size} асуулт",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPickQuizDialog = false }) {
                    Text("Хаах")
                }
            },
        )
    }
}

@Composable
private fun RoomRowCard(
    room: GameRoom,
    isHost: Boolean,
    onEnter: () -> Unit,
    onDelete: () -> Unit,
) {
    val (statusLabel, statusColor) = when (room.roomStatus) {
        RoomStatus.WAITING -> "Хүлээж байна" to SparkGold
        RoomStatus.PLAYING -> "Тоглож байна" to FeedbackCorrect
        RoomStatus.QUESTION_RESULT -> "Дүн гарч байна" to MaterialTheme.colorScheme.secondary
        RoomStatus.FINISHED -> "Дууссан" to MaterialTheme.colorScheme.outline
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onEnter)
            .testTag("room_card_${room.pin}"),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                shape = RoundedCornerShape(14.dp),
            ) {
                Text(
                    text = room.pin,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = room.quizTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        color = statusColor.copy(alpha = 0.2f),
                        shape = RoundedCornerShape(99.dp),
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (statusColor == SparkGold) Color(0xFF6B4C00) else statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${room.players.size} тоглогч",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            if (isHost) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_room_${room.pin}"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
