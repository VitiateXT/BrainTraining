package de.moritz.braintraining

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.moritz.braintraining.game.BrainColor
import de.moritz.braintraining.game.ColorChallenge
import de.moritz.braintraining.game.generateCalculationTask
import de.moritz.braintraining.game.generateColorChallenge
import de.moritz.braintraining.game.generateRememberingSequence
import de.moritz.braintraining.ui.BrainTrainingTheme
import kotlinx.coroutines.delay
import kotlin.math.max

/** Hosts the single-activity Compose entry point for the application. */
class MainActivity : ComponentActivity() {
    /**
     * Initializes the activity and renders the root Compose tree.
     *
     * @param savedInstanceState Android state restored after process recreation.
     */
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            BrainTrainingTheme {
                BrainTrainingApp()
            }
        }
    }
}

private enum class TrainingMode(val title: String, val description: String) {
    CALCULATOR(
        title = "Calculator Mode",
        description = "Solve quick arithmetic tasks up to 1000 with addition, subtraction, multiplication, and exact division."
    ),
    REMEMBERING(
        title = "Remembering Mode",
        description = "Watch five numbers flash one after another, then type them back in the same order."
    ),
    COLOUR(
        title = "Colour Mode",
        description = "Read the colour word, ignore the distraction, and tap the button that matches the text colour."
    )
}

private enum class RememberingPhase {
    IDLE,
    SHOWING,
    INPUT
}

private enum class AppScreen {
    HOME,
    ABOUT
}

/**
 * Renders the root app shell and switches between the home screen and active mode.
 */
@Composable
private fun BrainTrainingApp() {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var currentMode by rememberSaveable { mutableStateOf<TrainingMode?>(null) }

    Surface(color = MaterialTheme.colorScheme.background) {
        // Active training modes take precedence so users can return from a mode directly to home.
        currentMode?.let { mode ->
            ModeHost(mode = mode, onBack = { currentMode = null })
        } ?: when (currentScreen) {
            AppScreen.HOME -> HomeScreen(
                onOpenMode = { currentMode = it },
                onOpenAbout = { currentScreen = AppScreen.ABOUT }
            )

            AppScreen.ABOUT -> AboutScreen(onBack = { currentScreen = AppScreen.HOME })
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/**
 * Displays the release-facing landing screen with the three game modes.
 *
 * @param onOpenMode Callback invoked when the user starts a mode.
 * @param onOpenAbout Callback invoked when the user opens the about screen.
 */
@Composable
private fun HomeScreen(onOpenMode: (TrainingMode) -> Unit, onOpenAbout: () -> Unit) {
    val gradient = rememberBackgroundBrush()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = "BrainTraining", fontWeight = FontWeight.Bold)
                        Text(
                            text = "Three focused mini-games inspired by brainjogging.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                },
                actions = {
                    TextButton(onClick = onOpenAbout) {
                        Text(text = "About")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            IntroCard()
            TrainingMode.entries.forEachIndexed { index, mode ->
                ModeCard(
                    mode = mode,
                    accent = modeAccent(index),
                    onOpen = { onOpenMode(mode) }
                )
            }
        }
    }
}

/**
 * Displays release, licensing, and project context inside the app.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun AboutScreen(onBack: () -> Unit) {
    ModeScaffold(
        title = "About",
        subtitle = "Project background, license, and release details.",
        onBack = onBack
    ) {
        InfoCard(
            title = "BrainTraining",
            body = "Version ${BuildConfig.VERSION_NAME}\n\nBrainTraining is a native Android app for short daily practice in arithmetic speed, ordered recall, and attention control."
        )
        InfoCard(
            title = "Game Modes",
            body = "Calculator Mode trains arithmetic up to 1000. Remembering Mode flashes five digits that must be replayed in order. Colour Mode is a Stroop-style challenge where the ink colour is the correct answer."
        )
        InfoCard(
            title = "License",
            body = "This project is released under the GNU General Public License v3. It is free software and is distributed without warranty."
        )
        InfoCard(
            title = "Acknowledgements",
            body = "Inspired by the brainjogging project and implemented here as a Kotlin and Jetpack Compose Android application."
        )
    }
}

/** Shows the top-level marketing copy for the app. */
@Composable
private fun IntroCard() {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFFBF5)),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
        shape = RoundedCornerShape(28.dp)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Train speed, memory, and attention.",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Calculator mode sharpens arithmetic, Remembering mode tests sequence recall, and Colour mode adds a Stroop-style reaction challenge.",
                style = MaterialTheme.typography.bodyLarge
            )
        }
    }
}

/**
 * Displays one tappable training mode card on the home screen.
 *
 * @param mode The mode metadata shown on the card.
 * @param accent The accent colour used for the card CTA.
 * @param onOpen Callback invoked when the card button is pressed.
 */
@Composable
private fun ModeCard(mode: TrainingMode, accent: Color, onOpen: () -> Unit) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = mode.title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(text = mode.description, style = MaterialTheme.typography.bodyMedium)
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(accent, RoundedCornerShape(50))
                )
            }
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(containerColor = accent)
            ) {
                Text(text = "Start")
            }
        }
    }
}

/**
 * Routes to the selected training mode screen.
 *
 * @param mode The active training mode.
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun ModeHost(mode: TrainingMode, onBack: () -> Unit) {
    when (mode) {
        TrainingMode.CALCULATOR -> CalculatorModeScreen(onBack = onBack)
        TrainingMode.REMEMBERING -> RememberingModeScreen(onBack = onBack)
        TrainingMode.COLOUR -> ColourModeScreen(onBack = onBack)
    }
}

/**
 * Renders calculator mode and validates player answers.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun CalculatorModeScreen(onBack: () -> Unit) {
    var task by remember { mutableStateOf(generateCalculationTask()) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    ModeScaffold(
        title = TrainingMode.CALCULATOR.title,
        subtitle = TrainingMode.CALCULATOR.description,
        onBack = onBack
    ) {
        ScoreBoard(score = score, streak = streak, highlight = "Target range: 0 - 1000")
        PromptCard(
            badge = "Task",
            title = task.prompt,
            supportingText = "Enter the result. Division questions are always exact."
        )
        OutlinedTextField(
            value = answerText,
            onValueChange = { answerText = it.filter { char -> char.isDigit() || char == '-' } },
            label = { Text("Your answer") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Number,
                imeAction = ImeAction.Done
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Button(
            onClick = {
                // Guard against empty or malformed input before scoring the round.
                val enteredAnswer = answerText.toIntOrNull()
                if (enteredAnswer == null) {
                    feedback = "Enter a valid number before checking."
                    return@Button
                }

                // Update score and streak first, then immediately rotate in a new task.
                if (enteredAnswer == task.answer) {
                    score += 1
                    streak += 1
                    feedback = "Correct. ${task.prompt} = ${task.answer}."
                } else {
                    score = max(0, score - 1)
                    streak = 0
                    feedback = "Not quite. ${task.prompt} = ${task.answer}."
                }

                answerText = ""
                task = generateCalculationTask()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Check answer")
        }
        feedback?.let {
            FeedbackCard(message = it, positive = it.startsWith("Correct"))
        }
    }
}

/**
 * Renders remembering mode and manages the flash-then-recall flow.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun RememberingModeScreen(onBack: () -> Unit) {
    var sequence by remember { mutableStateOf(generateRememberingSequence()) }
    var shownNumber by remember { mutableStateOf<Int?>(null) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var phase by rememberSaveable { mutableStateOf(RememberingPhase.IDLE) }
    var roundId by rememberSaveable { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    // Re-run the flashing sequence whenever a new round is started.
    LaunchedEffect(roundId) {
        if (phase != RememberingPhase.SHOWING) {
            return@LaunchedEffect
        }

        shownNumber = null
        delay(300)
        // Alternate visibility and pause timing so the player sees one digit at a time.
        sequence.forEach { number ->
            shownNumber = number
            delay(650)
            shownNumber = null
            delay(250)
        }
        phase = RememberingPhase.INPUT
    }

    ModeScaffold(
        title = TrainingMode.REMEMBERING.title,
        subtitle = TrainingMode.REMEMBERING.description,
        onBack = onBack
    ) {
        ScoreBoard(score = score, streak = streak, highlight = "Round length: 5 digits")
        PromptCard(
            badge = when (phase) {
                RememberingPhase.IDLE -> "Ready"
                RememberingPhase.SHOWING -> "Watch"
                RememberingPhase.INPUT -> "Recall"
            },
            title = shownNumber?.toString() ?: if (phase == RememberingPhase.INPUT) "Type the sequence" else "Press start",
            supportingText = "Numbers flash one by one. Enter the full sequence without spaces."
        )

        if (phase == RememberingPhase.IDLE) {
            Button(
                onClick = {
                    // Reset round-local state before starting the next flash sequence.
                    feedback = null
                    answerText = ""
                    sequence = generateRememberingSequence()
                    phase = RememberingPhase.SHOWING
                    roundId += 1
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Start round")
            }
        }

        if (phase == RememberingPhase.INPUT) {
            OutlinedTextField(
                value = answerText,
                onValueChange = { answerText = it.filter(Char::isDigit) },
                label = { Text("Sequence") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Number,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    // Compare the raw digit string so ordering must match exactly.
                    val expected = sequence.joinToString(separator = "")
                    if (answerText == expected) {
                        score += 1
                        streak += 1
                        feedback = "Correct. The sequence was $expected."
                    } else {
                        score = max(0, score - 1)
                        streak = 0
                        feedback = "Incorrect. The sequence was $expected."
                    }
                    answerText = ""
                    phase = RememberingPhase.IDLE
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit sequence")
            }
        }

        if (phase == RememberingPhase.SHOWING) {
            Text(
                text = "Memorise the digits as they appear.",
                style = MaterialTheme.typography.bodyMedium
            )
        }

        feedback?.let {
            FeedbackCard(message = it, positive = it.startsWith("Correct"))
        }
    }
}

/**
 * Renders colour mode and evaluates Stroop-style button selections.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun ColourModeScreen(onBack: () -> Unit) {
    var challenge by remember { mutableStateOf(generateColorChallenge()) }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var feedback by remember { mutableStateOf<String?>(null) }

    ModeScaffold(
        title = TrainingMode.COLOUR.title,
        subtitle = TrainingMode.COLOUR.description,
        onBack = onBack
    ) {
        ScoreBoard(score = score, streak = streak, highlight = "Tap the ink colour, not the written word")
        ColourPromptCard(challenge = challenge)
        ColourOptionGrid(
            options = challenge.options,
            onSelect = { selectedColor ->
                // Score using the ink colour rather than the displayed word itself.
                if (selectedColor == challenge.correctAnswer) {
                    score += 1
                    streak += 1
                    feedback = "Correct. The ink colour was ${challenge.correctAnswer.label}."
                } else {
                    score = max(0, score - 1)
                    streak = 0
                    feedback = "Incorrect. The ink colour was ${challenge.correctAnswer.label}."
                }
                challenge = generateColorChallenge()
            }
        )
        feedback?.let {
            FeedbackCard(message = it, positive = it.startsWith("Correct"))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
/**
 * Provides the shared scaffold used by every training mode.
 *
 * @param title The current screen title.
 * @param subtitle The supporting text shown below the title.
 * @param onBack Callback invoked when the user leaves the mode.
 * @param content The mode-specific content rendered inside the scaffold body.
 */
@Composable
private fun ModeScaffold(
    title: String,
    subtitle: String,
    onBack: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val gradient = rememberBackgroundBrush()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(text = title, fontWeight = FontWeight.Bold)
                        Text(text = subtitle, style = MaterialTheme.typography.bodySmall)
                    }
                },
                navigationIcon = {
                    TextButton(onClick = onBack) {
                        Text("Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(gradient)
                .padding(innerPadding)
                .padding(horizontal = 20.dp, vertical = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content
        )
    }
}

/**
 * Displays the shared score, streak, and hint banner.
 *
 * @param score The total score for the current mode.
 * @param streak The current consecutive success count.
 * @param highlight Supporting text shown below the stats.
 */
@Composable
private fun ScoreBoard(score: Int, streak: Int, highlight: String) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f))
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatColumn(label = "Score", value = score.toString())
                StatColumn(label = "Streak", value = streak.toString())
            }
            HorizontalDivider()
            Text(text = highlight, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

/**
 * Displays a single statistic within the shared score board.
 *
 * @param label The label for the statistic.
 * @param value The formatted statistic value.
 */
@Composable
private fun StatColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = label, style = MaterialTheme.typography.labelLarge)
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/**
 * Displays a prominent prompt card for calculator and remembering modes.
 *
 * @param badge The small label above the main prompt.
 * @param title The main prompt text.
 * @param supportingText Secondary explanatory text.
 */
@Composable
private fun PromptCard(badge: String, title: String, supportingText: String) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFCF2E2))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = badge.uppercase(),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = title,
                fontSize = 36.sp,
                lineHeight = 42.sp,
                fontWeight = FontWeight.Bold
            )
            Text(text = supportingText, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Displays the active colour challenge prompt.
 *
 * @param challenge The colour challenge currently shown to the player.
 */
@Composable
private fun ColourPromptCard(challenge: ColorChallenge) {
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFCF2E2))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Read the word, then choose the colour of the text below.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center
            )
            Text(
                text = challenge.promptName.label,
                color = challenge.inkColor.toComposeColor(),
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Renders the selectable colour buttons for colour mode.
 *
 * @param options The colour options to show as buttons.
 * @param onSelect Callback invoked with the selected colour.
 */
@Composable
private fun ColourOptionGrid(options: List<BrainColor>, onSelect: (BrainColor) -> Unit) {
    val rows = options.chunked(2)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                row.forEach { option ->
                    Button(
                        onClick = { onSelect(option) },
                        modifier = Modifier.weight(1f).height(64.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = option.toComposeColor(),
                            contentColor = option.contentColor()
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(text = option.label, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}

/**
 * Displays round feedback after a correct or incorrect answer.
 *
 * @param message The feedback text shown to the player.
 * @param positive Whether the feedback represents a successful action.
 */
@Composable
private fun FeedbackCard(message: String, positive: Boolean) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (positive) Color(0xFFDDF6E8) else Color(0xFFFDE4E2)
        )
    ) {
        Text(
            text = message,
            modifier = Modifier.padding(18.dp),
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

/**
 * Displays a simple informational card used by the about screen.
 *
 * @param title The title of the information block.
 * @param body The descriptive text shown in the card.
 */
@Composable
private fun InfoCard(title: String, body: String) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White.copy(alpha = 0.92f))
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(text = body, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/**
 * Returns the accent colour used for a home-screen mode card.
 *
 * @param index The index of the mode card in the home list.
 * @return The accent colour for that mode card.
 */
private fun modeAccent(index: Int): Color = when (index) {
    0 -> Color(0xFF115E59)
    1 -> Color(0xFFF97316)
    else -> Color(0xFF7C3AED)
}

@Composable
/**
 * Builds the shared vertical background gradient used across screens.
 *
 * @return A soft gradient brush for screen backgrounds.
 */
private fun rememberBackgroundBrush(): Brush = Brush.verticalGradient(
    colors = listOf(Color(0xFFF8F3EA), Color(0xFFF0F9FF), Color(0xFFFFF7ED))
)

/**
 * Maps a domain colour to a Compose display colour.
 *
 * @return The Compose [Color] used for rendering the current domain colour.
 */
private fun BrainColor.toComposeColor(): Color = when (this) {
    BrainColor.RED -> Color(0xFFDC2626)
    BrainColor.BLUE -> Color(0xFF2563EB)
    BrainColor.GREEN -> Color(0xFF16A34A)
    BrainColor.YELLOW -> Color(0xFFFACC15)
    BrainColor.ORANGE -> Color(0xFFEA580C)
    BrainColor.PURPLE -> Color(0xFF7C3AED)
}

/**
 * Returns a readable text colour for a coloured button background.
 *
 * @return The content colour that keeps the label legible.
 */
private fun BrainColor.contentColor(): Color = when (this) {
    BrainColor.YELLOW -> Color(0xFF111827)
    else -> Color.White
}

