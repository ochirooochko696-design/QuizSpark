package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.Quiz
import com.example.ui.theme.AnswerAmber
import com.example.ui.theme.AnswerAmberShadow
import com.example.ui.theme.AnswerBlue
import com.example.ui.theme.AnswerBlueShadow
import com.example.ui.theme.AnswerGreen
import com.example.ui.theme.AnswerGreenShadow
import com.example.ui.theme.AnswerRed
import com.example.ui.theme.AnswerRedShadow
import com.example.ui.theme.AvatarColors
import com.example.ui.theme.FeedbackCorrect
import com.example.ui.theme.FeedbackWrong
import com.example.ui.theme.SparkGold
import com.example.ui.theme.SparkPurpleBright
import com.example.ui.theme.SparkPurpleDeep
import com.example.ui.theme.SparkPurplePrimary

data class AnswerTileStyle(
    val color: Color,
    val shadow: Color,
    val label: String,
)

val AnswerTileStyles = listOf(
    AnswerTileStyle(AnswerRed, AnswerRedShadow, "Гурвалжин"),
    AnswerTileStyle(AnswerBlue, AnswerBlueShadow, "Ромбо"),
    AnswerTileStyle(AnswerAmber, AnswerAmberShadow, "Тойрог"),
    AnswerTileStyle(AnswerGreen, AnswerGreenShadow, "Дөрвөлжин"),
)

fun parseColorHex(hex: String, fallback: Color = SparkPurplePrimary): Color {
    return try {
        val clean = hex.trim().removePrefix("#")
        val parsed = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or parsed)
            8 -> Color(parsed)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

@Composable
fun GeometricShapeIcon(
    index: Int,
    color: Color = Color.White,
    modifier: Modifier = Modifier.size(20.dp),
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val pad = w * 0.08f
        when (index % 4) {
            0 -> { // Triangle
                val path = Path().apply {
                    moveTo(w / 2f, pad)
                    lineTo(w - pad, h - pad)
                    lineTo(pad, h - pad)
                    close()
                }
                drawPath(path, color = color)
            }
            1 -> { // Diamond
                val path = Path().apply {
                    moveTo(w / 2f, pad)
                    lineTo(w - pad, h / 2f)
                    lineTo(w / 2f, h - pad)
                    lineTo(pad, h / 2f)
                    close()
                }
                drawPath(path, color = color)
            }
            2 -> { // Circle
                drawCircle(
                    color = color,
                    radius = (minOf(w, h) / 2f) - pad,
                    center = Offset(w / 2f, h / 2f),
                )
            }
            else -> { // Rounded Square
                drawRoundRect(
                    color = color,
                    topLeft = Offset(pad, pad),
                    size = Size(w - pad * 2f, h - pad * 2f),
                    cornerRadius = CornerRadius(w * 0.14f, w * 0.14f),
                )
            }
        }
    }
}

@Composable
fun AnswerTileButton(
    index: Int,
    text: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    isRevealed: Boolean = false,
    isSelected: Boolean = false,
    isCorrect: Boolean = false,
    onClick: () -> Unit,
) {
    val style = AnswerTileStyles[index.coerceIn(0, 3)]
    val targetBg = when {
        isRevealed && isCorrect -> FeedbackCorrect
        isRevealed && isSelected && !isCorrect -> FeedbackWrong
        isRevealed -> style.color.copy(alpha = 0.28f)
        else -> style.color
    }
    val targetShadow = when {
        isRevealed && isCorrect -> Color(0xFF126B30)
        isRevealed && isSelected && !isCorrect -> Color(0xFF9C1620)
        isRevealed -> Color.Transparent
        else -> style.shadow
    }
    val bgColor by animateColorAsState(targetBg, label = "tile_bg")
    val scale by animateFloatAsState(
        targetValue = if (isRevealed && isCorrect) 1.03f else if (isRevealed && !isSelected) 0.97f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 400f),
        label = "tile_scale",
    )

    Box(
        modifier = modifier
            .scale(scale)
            .defaultMinSize(minHeight = 96.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(targetShadow)
            .padding(bottom = if (isRevealed && !isCorrect && !isSelected) 0.dp else 5.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(bgColor)
            .clickable(enabled = enabled && !isRevealed, onClick = onClick)
            .testTag("answer_tile_$index")
            .padding(horizontal = 14.dp, vertical = 14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.Black.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center,
                ) {
                    GeometricShapeIcon(
                        index = index,
                        color = Color.White.copy(alpha = if (isRevealed && !isCorrect && !isSelected) 0.65f else 1f),
                        modifier = Modifier.size(16.dp),
                    )
                }
                if (isRevealed && isCorrect) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Зөв хариулт",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                } else if (isRevealed && isSelected && !isCorrect) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Буруу хариулт",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Text(
                text = text,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = Color.White.copy(alpha = if (isRevealed && !isCorrect && !isSelected) 0.65f else 1f),
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun SparkTimerBar(
    remainingMs: Long,
    totalMs: Long,
    modifier: Modifier = Modifier,
) {
    val progress = if (totalMs > 0L) (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f) else 0f
    val animatedProgress by animateFloatAsState(targetValue = progress, label = "timer_progress")
    val barColor by animateColorAsState(
        targetValue = when {
            progress > 0.5f -> Color(0xFF2ED573)
            progress > 0.25f -> SparkGold
            else -> FeedbackWrong
        },
        label = "timer_color",
    )
    val secondsLeft = ((remainingMs + 999L) / 1000L).toInt().coerceAtLeast(0)

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            shape = CircleShape,
            color = barColor,
            modifier = Modifier.size(46.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(
                    text = "$secondsLeft",
                    style = MaterialTheme.typography.titleLarge,
                    color = if (progress in 0.25f..0.5f) Color(0xFF231600) else Color.White,
                )
            }
        }
        Box(
            modifier = Modifier
                .weight(1f)
                .height(14.dp)
                .clip(RoundedCornerShape(99.dp))
                .background(Color.White.copy(alpha = 0.22f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(animatedProgress)
                    .height(14.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(barColor),
            )
        }
    }
}

@Composable
fun PinEntryCard(
    pin: String,
    onPinChange: (String) -> Unit,
    busy: Boolean,
    onJoinClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            Brush.linearGradient(listOf(SparkPurplePrimary, SparkPurpleBright))
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tag,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column {
                    Text(
                        text = "PIN кодоор нэгдэх",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "Багш эсвэл найзынхаа 6 оронтой кодыг оруулна уу",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = pin,
                    onValueChange = { raw ->
                        onPinChange(raw.filter { it.isDigit() }.take(6))
                    },
                    placeholder = {
                        Text(
                            text = "123 456",
                            style = MaterialTheme.typography.titleMedium,
                        )
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Go,
                    ),
                    keyboardActions = KeyboardActions(onGo = { if (pin.length == 6 && !busy) onJoinClick() }),
                    textStyle = MaterialTheme.typography.titleLarge.copy(textAlign = TextAlign.Center),
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pin_input"),
                )
                Button(
                    onClick = onJoinClick,
                    enabled = pin.length == 6 && !busy,
                    shape = RoundedCornerShape(16.dp),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 56.dp)
                        .testTag("join_room_button"),
                ) {
                    Text(
                        text = if (busy) "..." else "Нэгдэх",
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
fun QuizDeckCard(
    quiz: Quiz,
    onPlaySolo: () -> Unit,
    onHostLive: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = parseColorHex(quiz.colorHex, SparkPurplePrimary)
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(accent, accent.copy(alpha = 0.78f))
                        )
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp),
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
                        Surface(
                            color = Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(99.dp),
                        ) {
                            Text(
                                text = quiz.category,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                        if (quiz.starterDeck) {
                            Surface(
                                color = SparkGold,
                                shape = RoundedCornerShape(99.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AutoAwesome,
                                        contentDescription = null,
                                        tint = Color(0xFF2B1C00),
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(Modifier.width(3.dp))
                                    Text(
                                        text = "Бэлэн",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color(0xFF2B1C00),
                                    )
                                }
                            }
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Quiz,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "${quiz.questions.size} асуулт",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = quiz.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (quiz.description.isNotBlank()) {
                    Text(
                        text = quiz.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onPlaySolo,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = accent),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("play_solo_${quiz.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Тоглох",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    FilledTonalButton(
                        onClick = onHostLive,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("host_live_${quiz.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Өрөө нээх",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun AvatarBadge(
    name: String,
    avatarIndex: Int,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier,
) {
    val bg = AvatarColors[avatarIndex.coerceIn(0, AvatarColors.lastIndex)]
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "S"
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(bg),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
            color = Color.White,
        )
    }
}

@Composable
fun StatPill(
    label: String,
    value: String,
    iconTint: Color,
    isTrophy: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = SparkPurpleDeep.copy(alpha = 0.72f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = if (isTrophy) Icons.Rounded.EmojiEvents else Icons.Rounded.Bolt,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(20.dp),
            )
            Column {
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color.White,
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.78f),
                )
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.Quiz,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(40.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
