package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Quiz
import com.example.data.QuizCategories
import com.example.data.QuizQuestion
import com.example.data.UiState
import com.example.ui.components.AnswerTileStyles
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.GeometricShapeIcon
import com.example.ui.components.parseColorHex

@Composable
fun CreatorScreen(
    myQuizzesState: UiState<List<Quiz>>,
    busyAction: Boolean,
    onSaveQuiz: (
        existingId: String?,
        title: String,
        description: String,
        category: String,
        colorHex: String,
        sharedPublic: Boolean,
        questions: List<QuizQuestion>,
        onSaved: () -> Unit,
    ) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onPlaySolo: (Quiz) -> Unit,
    onHostLive: (Quiz) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editingQuiz by remember { mutableStateOf<Quiz?>(null) }
    var isEditorOpen by rememberSaveable { mutableStateOf(false) }

    if (isEditorOpen) {
        QuizEditorView(
            initial = editingQuiz,
            busy = busyAction,
            onCancel = {
                isEditorOpen = false
                editingQuiz = null
            },
            onSave = { existingId, title, desc, category, colorHex, sharedPublic, questions ->
                onSaveQuiz(existingId, title, desc, category, colorHex, sharedPublic, questions) {
                    isEditorOpen = false
                    editingQuiz = null
                }
            },
            modifier = modifier,
        )
        return
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 92.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Column {
                    Text(
                        text = stringResource(R.string.section_my_quizzes),
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "Өөрийн асуулт хариултын сорилаа үүсгэж бусадтай хуваалцаарай",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            when (myQuizzesState) {
                is UiState.Loading -> item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center,
                    ) { CircularProgressIndicator() }
                }
                is UiState.Error -> item {
                    EmptyStateCard(
                        title = "Сорил ачаалж чадсангүй",
                        subtitle = myQuizzesState.message,
                    )
                }
                is UiState.Success -> {
                    val list = myQuizzesState.data
                    if (list.isEmpty()) {
                        item {
                            EmptyStateCard(
                                title = "Таны анхны сорил энд харагдана",
                                subtitle = stringResource(R.string.empty_quizzes),
                                actionLabel = "Шинэ сорил бүтээх",
                                onAction = {
                                    editingQuiz = null
                                    isEditorOpen = true
                                },
                            )
                        }
                    } else {
                        items(list, key = { it.id }) { quiz ->
                            MyQuizRowCard(
                                quiz = quiz,
                                onPlay = { onPlaySolo(quiz) },
                                onHost = { onHostLive(quiz) },
                                onEdit = {
                                    editingQuiz = quiz
                                    isEditorOpen = true
                                },
                                onDelete = { onDeleteQuiz(quiz.id) },
                            )
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingQuiz = null
                isEditorOpen = true
            },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("create_quiz_fab"),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = stringResource(R.string.btn_new_quiz))
        }
    }
}

@Composable
private fun MyQuizRowCard(
    quiz: Quiz,
    onPlay: () -> Unit,
    onHost: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    val accent = parseColorHex(quiz.colorHex)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(accent),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = quiz.title,
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "${quiz.category} • ${quiz.questions.size} асуулт • " +
                            if (quiz.sharedPublic) "Нээлттэй" else "Хувийн",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit, modifier = Modifier.testTag("edit_quiz_${quiz.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = stringResource(R.string.cd_edit),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_quiz_${quiz.id}")) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = stringResource(R.string.cd_delete),
                        tint = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onPlay,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Тоглох")
                }
                OutlinedButton(
                    onClick = onHost,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Rounded.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Өрөө нээх")
                }
            }
        }
    }
}

@Composable
private fun QuizEditorView(
    initial: Quiz?,
    busy: Boolean,
    onCancel: () -> Unit,
    onSave: (
        existingId: String?,
        title: String,
        description: String,
        category: String,
        colorHex: String,
        sharedPublic: Boolean,
        questions: List<QuizQuestion>,
    ) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onCancel)

    var title by rememberSaveable { mutableStateOf(initial?.title.orEmpty()) }
    var description by rememberSaveable { mutableStateOf(initial?.description.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(initial?.category ?: QuizCategories.items.first()) }
    var colorHex by rememberSaveable { mutableStateOf(initial?.colorHex ?: QuizCategories.paletteHexes.first()) }
    var sharedPublic by rememberSaveable { mutableStateOf(initial?.sharedPublic ?: true) }
    val questions = remember {
        mutableStateListOf<QuizQuestion>().apply {
            if (initial != null && initial.questions.isNotEmpty()) {
                addAll(initial.questions)
            } else {
                add(QuizQuestion())
            }
        }
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(onClick = onCancel, modifier = Modifier.testTag("editor_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.cd_back))
                    }
                    Text(
                        text = if (initial == null) "Шинэ сорил бүтээх" else "Сорил засах",
                        style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = {
                            val cleanTitle = title.trim()
                            when {
                                cleanTitle.length < 2 -> validationError = "Сорилын нэр дор хаяж 2 тэмдэгт байна."
                                questions.any { it.text.isBlank() } -> validationError = "Бүх асуултын текстийг бөглөнө үү."
                                questions.any { q -> q.options.any { it.isBlank() } } ->
                                    validationError = "Асуулт бүрийн 4 хариултыг бүгдийг нь бөглөнө үү."
                                else -> {
                                    validationError = null
                                    onSave(
                                        initial?.id,
                                        cleanTitle,
                                        description.trim(),
                                        category,
                                        colorHex,
                                        sharedPublic,
                                        questions.toList(),
                                    )
                                }
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .defaultMinSize(minHeight = 48.dp)
                            .testTag("save_quiz_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (busy) "..." else "Хадгалах")
                    }
                }
            }

            if (validationError != null) {
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = validationError.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it.take(100) },
                            label = { Text("Сорилын нэр") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_title_input"),
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it.take(300) },
                            label = { Text("Тайлбар (заавал биш)") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text("Ангилал", style = MaterialTheme.typography.labelLarge)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QuizCategories.items) { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat) },
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                )
                            }
                        }
                        Text("Өнгө", style = MaterialTheme.typography.labelLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            QuizCategories.paletteHexes.forEach { hex ->
                                val col = parseColorHex(hex)
                                val selected = colorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .clickable { colorHex = hex },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (selected) {
                                        Icon(Icons.Rounded.Check, contentDescription = null, tint = Color.White)
                                    }
                                }
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Бүх сурагчдад нээлттэй", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "Нүүр хуудасны олон нийтийн хэсэгт харагдана",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(checked = sharedPublic, onCheckedChange = { sharedPublic = it })
                        }
                    }
                }
            }

            itemsIndexed(questions) { idx, q ->
                QuestionEditorCard(
                    index = idx,
                    question = q,
                    canRemove = questions.size > 1,
                    onUpdate = { questions[idx] = it },
                    onRemove = { questions.removeAt(idx) },
                )
            }

            item {
                OutlinedButton(
                    onClick = { if (questions.size < 30) questions.add(QuizQuestion()) },
                    enabled = questions.size < 30,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                        .testTag("add_question_button"),
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Асуулт нэмэх (${questions.size}/30)")
                }
            }
        }
    }
}

@Composable
private fun QuestionEditorCard(
    index: Int,
    question: QuizQuestion,
    canRemove: Boolean,
    onUpdate: (QuizQuestion) -> Unit,
    onRemove: () -> Unit,
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "${index + 1}-р асуулт",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary,
                )
                if (canRemove) {
                    IconButton(onClick = onRemove) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Асуулт устгах",
                            tint = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
            OutlinedTextField(
                value = question.text,
                onValueChange = { onUpdate(question.copy(text = it.take(220))) },
                label = { Text("Асуултын текст") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("question_text_$index"),
            )
            Text(
                text = "Зөв хариултыг дугуй товчоор сонгоно уу:",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            for (optIdx in 0..3) {
                val style = AnswerTileStyles[optIdx]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(style.color),
                        contentAlignment = Alignment.Center,
                    ) {
                        GeometricShapeIcon(index = optIdx, modifier = Modifier.size(14.dp))
                    }
                    OutlinedTextField(
                        value = question.options.getOrElse(optIdx) { "" },
                        onValueChange = { text ->
                            val next = question.options.toMutableList()
                            while (next.size < 4) next.add("")
                            next[optIdx] = text.take(100)
                            onUpdate(question.copy(options = next))
                        },
                        placeholder = { Text("Хариулт ${optIdx + 1}") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    RadioButton(
                        selected = question.correctIndex == optIdx,
                        onClick = { onUpdate(question.copy(correctIndex = optIdx)) },
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Хугацаа:", style = MaterialTheme.typography.labelMedium)
                listOf(10, 15, 20, 30).forEach { sec ->
                    FilterChip(
                        selected = question.timeLimitSec == sec,
                        onClick = { onUpdate(question.copy(timeLimitSec = sec)) },
                        label = { Text("${sec}с") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Оноо:", style = MaterialTheme.typography.labelMedium)
                listOf(1000, 1500, 2000).forEach { pts ->
                    FilterChip(
                        selected = question.points == pts,
                        onClick = { onUpdate(question.copy(points = pts)) },
                        label = { Text("$pts") },
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    )
                }
            }
        }
    }
}
