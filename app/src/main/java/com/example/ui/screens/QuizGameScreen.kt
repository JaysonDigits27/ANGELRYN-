package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AiQuizGame
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LavenderAccent
import com.example.ui.theme.LiteraryGold
import com.example.ui.theme.PureWhite
import com.example.ui.theme.RosePoetry
import com.example.viewmodel.QuizUiState

private val QUIZ_TOPIC_PRESETS = listOf(
    "Filipino Poetry & Makata",
    "Tagalog Literary Figures",
    "World Romantic Poets",
    "Figures of Speech & Rhyme",
    "Shakespeare & Classic Sonnets",
    "Spoken Word & Haiku"
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuizGameScreen(
    quizState: QuizUiState,
    onGenerateQuiz: (topic: String, difficulty: String, questionCount: Int) -> Unit,
    onResetQuiz: () -> Unit,
    onBack: () -> Unit
) {
    var topicInput by remember { mutableStateOf("Filipino Poetry & Makata") }
    var difficulty by remember { mutableStateOf("Medium") }
    var questionCount by remember { mutableIntStateOf(5) }

    BackHandler { onBack() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
            Column(modifier = Modifier.weight(1f)) {
                Text("AI Poetry Quiz Game", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = "Generate custom interactive literature & poetry quizzes with AI",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        when (quizState) {
            QuizUiState.Idle -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(Brush.linearGradient(listOf(DeepNavy, Color(0xFF39276E))))
                        .padding(18.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Quiz, contentDescription = null, tint = LiteraryGold)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "ANGELRYN LITERARY ARENA",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color(0xFFD5C8FF)
                            )
                        }
                        Text(
                            text = "Challenge your poetic mind!",
                            style = MaterialTheme.typography.titleLarge,
                            color = PureWhite,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Pick any topic—or type your own poem theme, author, or literary style—and AI builds an instant interactive quiz with explanations.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFE7DFFF)
                        )
                    }
                }

                Text("Choose or Customize Topic", style = MaterialTheme.typography.titleSmall)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    QUIZ_TOPIC_PRESETS.forEach { preset ->
                        FilterChip(
                            selected = topicInput == preset,
                            onClick = { topicInput = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                OutlinedTextField(
                    value = topicInput,
                    onValueChange = { topicInput = it },
                    label = { Text("Quiz Topic (any poetry style, author, or theme)") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_topic_input")
                )

                Text("Difficulty", style = MaterialTheme.typography.titleSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("Easy", "Medium", "Hard").forEach { level ->
                        FilterChip(
                            selected = difficulty == level,
                            onClick = { difficulty = level },
                            label = { Text(level) }
                        )
                    }
                }

                Text("Number of Questions", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(3, 5, 8).forEach { count ->
                        FilterChip(
                            selected = questionCount == count,
                            onClick = { questionCount = count },
                            label = { Text("$count Questions") }
                        )
                    }
                }

                Button(
                    onClick = {
                        onGenerateQuiz(
                            topicInput.trim().ifBlank { "Poetry & Literature" },
                            difficulty,
                            questionCount
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("quiz_generate_button")
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null)
                    Spacer(Modifier.width(8.dp))
                    Text("Create Quiz with AI")
                }
            }

            QuizUiState.Loading -> {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        CircularProgressIndicator()
                        Text("Crafting your $difficulty quiz on \"$topicInput\"...", style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = "Writing $questionCount poetic questions & literary explanations...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            is QuizUiState.Error -> {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Could not create quiz",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = quizState.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = {
                                onGenerateQuiz(
                                    topicInput.trim().ifBlank { "Poetry & Literature" },
                                    difficulty,
                                    questionCount
                                )
                            }) {
                                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Try Again")
                            }
                            OutlinedButton(onClick = onResetQuiz) {
                                Text("Change Settings")
                            }
                        }
                    }
                }
            }

            is QuizUiState.Ready -> {
                QuizGameplayContent(
                    game = quizState.game,
                    onPlayAgainSameSettings = {
                        onGenerateQuiz(quizState.game.topic, quizState.game.difficulty, quizState.game.questions.size)
                    },
                    onNewQuiz = onResetQuiz
                )
            }
        }
    }
}

@Composable
private fun QuizGameplayContent(
    game: AiQuizGame,
    onPlayAgainSameSettings: () -> Unit,
    onNewQuiz: () -> Unit
) {
    val total = game.questions.size
    var currentIndex by remember(game) { mutableIntStateOf(0) }
    var score by remember(game) { mutableIntStateOf(0) }
    var streak by remember(game) { mutableIntStateOf(0) }
    var bestStreak by remember(game) { mutableIntStateOf(0) }
    val selectedAnswers = remember(game) { mutableStateMapOf<Int, Int>() }
    var finished by remember(game) { mutableStateOf(false) }

    if (finished || total == 0) {
        val pct = if (total > 0) (score * 100) / total else 0
        Card(
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, LiteraryGold.copy(alpha = 0.5f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = LiteraryGold,
                    modifier = Modifier.size(56.dp)
                )
                Text(
                    text = when {
                        pct >= 80 -> "Makata Master!"
                        pct >= 50 -> "Rising Wordsmith!"
                        else -> "Keep Exploring Verse!"
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = LavenderAccent
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$score / $total", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Score ($pct%)", style = MaterialTheme.typography.labelMedium)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$bestStreak", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Best Streak", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onNewQuiz,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New Topic")
                    }
                    Button(
                        onClick = onPlayAgainSameSettings,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("New AI Round")
                    }
                }
            }
        }
        return
    }

    val q = game.questions[currentIndex]
    val chosenIdx = selectedAnswers[currentIndex]
    val isAnswered = chosenIdx != null

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(game.title, style = MaterialTheme.typography.labelLarge, color = LavenderAccent, modifier = Modifier.weight(1f))
                Text("${currentIndex + 1} / $total • Score $score", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
            }
            LinearProgressIndicator(
                progress = { (currentIndex + 1).toFloat() / total.toFloat() },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            if (streak >= 2) {
                Text("🔥 $streak answer streak!", style = MaterialTheme.typography.labelMedium, color = LiteraryGold)
            }
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = q.question,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold
            )

            q.options.forEachIndexed { idx, optText ->
                val isSelected = chosenIdx == idx
                val isCorrectOption = idx == q.correctIndex
                val containerColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                    isCorrectOption -> EmeraldSuccess.copy(alpha = 0.2f)
                    isSelected -> RosePoetry.copy(alpha = 0.2f)
                    else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
                }
                val borderColor = when {
                    !isAnswered -> MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)
                    isCorrectOption -> EmeraldSuccess
                    isSelected -> RosePoetry
                    else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                }

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = containerColor,
                    border = BorderStroke(1.5.dp, borderColor),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !isAnswered) {
                            selectedAnswers[currentIndex] = idx
                            if (idx == q.correctIndex) {
                                score += 1
                                streak += 1
                                if (streak > bestStreak) bestStreak = streak
                            } else {
                                streak = 0
                            }
                        }
                        .testTag("quiz_option_$idx")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "${'A' + idx}. $optText",
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f)
                        )
                        if (isAnswered) {
                            if (isCorrectOption) {
                                Icon(Icons.Default.CheckCircle, contentDescription = "Correct", tint = EmeraldSuccess)
                            } else if (isSelected) {
                                Icon(Icons.Default.Close, contentDescription = "Wrong", tint = RosePoetry)
                            }
                        }
                    }
                }
            }

            if (isAnswered) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (chosenIdx == q.correctIndex) "✓ Correct!" else "✗ Not quite — Correct: ${'A' + q.correctIndex}",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (chosenIdx == q.correctIndex) EmeraldSuccess else RosePoetry
                        )
                        Text(q.explanation, style = MaterialTheme.typography.bodySmall)
                    }
                }

                Button(
                    onClick = {
                        if (currentIndex + 1 < total) {
                            currentIndex += 1
                        } else {
                            finished = true
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quiz_next_button")
                ) {
                    Text(if (currentIndex + 1 < total) "Next Question" else "See Final Score")
                }
            }
        }
    }
}
