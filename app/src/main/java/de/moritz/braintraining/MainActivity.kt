package de.moritz.braintraining

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import de.moritz.braintraining.game.BrainColor
import de.moritz.braintraining.game.CalculationOperation
import de.moritz.braintraining.game.CalculationTask
import de.moritz.braintraining.game.ColorChallenge
import de.moritz.braintraining.game.generateCalculationTask
import de.moritz.braintraining.game.generateColorChallenge
import de.moritz.braintraining.game.generateRememberingSequence
import de.moritz.braintraining.ui.BrainTrainingTheme
import de.moritz.braintraining.ui.brainPalette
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

/** Pause before the first digit of a remembering round appears. */
private const val START_DELAY_MS = 500L

/** How long a digit takes to fade in. */
private const val DIGIT_FADE_IN_MS = 350

/** How long a digit stays fully visible. */
private const val DIGIT_HOLD_MS = 550L

/** How long a digit takes to fade out. */
private const val DIGIT_FADE_OUT_MS = 350

/** Blank pause between one digit fading out and the next fading in. */
private const val DIGIT_GAP_MS = 150L

private enum class AppScreen {
    HOME,
    ABOUT
}

/**
 * Result message shown after a round.
 *
 * The tone is carried alongside the text so the feedback card never has to infer success by
 * inspecting the wording.
 *
 * @property message The text shown to the player.
 * @property positive Whether the round was answered correctly.
 */
internal data class RoundFeedback(val message: String, val positive: Boolean)

/** Saver that keeps round feedback across configuration changes and process death. */
internal val RoundFeedbackSaver = listSaver<RoundFeedback?, Any>(
    save = { feedback -> feedback?.let { listOf(it.message, it.positive) } ?: emptyList() },
    restore = { stored ->
        stored.takeIf { it.isNotEmpty() }
            ?.let { RoundFeedback(message = it[0] as String, positive = it[1] as Boolean) }
    }
)

/** Saver for the active calculator task, so a rebuilt screen keeps the task on screen. */
internal val CalculationTaskSaver = listSaver<CalculationTask, Any>(
    save = { listOf(it.leftOperand, it.rightOperand, it.operation.name, it.answer) },
    restore = {
        CalculationTask(
            leftOperand = it[0] as Int,
            rightOperand = it[1] as Int,
            operation = CalculationOperation.valueOf(it[2] as String),
            answer = it[3] as Int
        )
    }
)

/** Saver for the digits of a remembering round, so the answer is graded against what was shown. */
internal val SequenceSaver = listSaver<List<Int>, Int>(
    save = { it.toList() },
    restore = { it.toList() }
)

/** Saver for the active colour challenge, so the prompt survives a rebuilt screen. */
internal val ColorChallengeSaver = listSaver<ColorChallenge, String>(
    save = { listOf(it.promptName.name, it.inkColor.name) + it.options.map(BrainColor::name) },
    restore = {
        ColorChallenge(
            promptName = BrainColor.valueOf(it[0]),
            inkColor = BrainColor.valueOf(it[1]),
            options = it.drop(2).map(BrainColor::valueOf)
        )
    }
)

/**
 * Renders the root app shell and switches between the home screen and active mode.
 */
@Composable
private fun BrainTrainingApp() {
    var currentScreen by rememberSaveable { mutableStateOf(AppScreen.HOME) }
    var currentMode by rememberSaveable { mutableStateOf<TrainingMode?>(null) }

    // Navigation lives in local state, so the system back gesture has to be routed here explicitly.
    // Without this it leaves the app instead of returning to the screen the in-app Back button does.
    BackHandler(enabled = currentMode != null || currentScreen != AppScreen.HOME) {
        if (currentMode != null) {
            currentMode = null
        } else {
            currentScreen = AppScreen.HOME
        }
    }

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
                    // TopAppBar has a fixed height, so anything that wraps here is sheared off at
                    // larger font scales. The subtitle lives in the scrolling content instead.
                    Text(
                        text = "BrainTraining",
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    actionIconContentColor = MaterialTheme.colorScheme.primary
                ),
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
            ScreenSubtitle(text = "Three focused mini-games inspired by brainjogging.")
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
    val palette = brainPalette

    Card(
        colors = CardDefaults.cardColors(
            containerColor = palette.heroContainer,
            contentColor = palette.onHeroContainer
        ),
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
    val palette = brainPalette

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.cardContainer,
            contentColor = palette.onCardContainer
        )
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
                    Text(
                        text = mode.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.onCardContainerVariant
                    )
                }
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .background(accent, RoundedCornerShape(50))
                )
            }
            Button(
                onClick = onOpen,
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = palette.onModeAccent
                )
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
    var task by rememberSaveable(stateSaver = CalculationTaskSaver) {
        mutableStateOf(generateCalculationTask())
    }
    var answerText by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var feedback by rememberSaveable(stateSaver = RoundFeedbackSaver) {
        mutableStateOf<RoundFeedback?>(null)
    }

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
                    feedback = RoundFeedback("Enter a valid number before checking.", positive = false)
                    return@Button
                }

                // Update score and streak first, then immediately rotate in a new task.
                if (enteredAnswer == task.answer) {
                    score += 1
                    streak += 1
                    feedback = RoundFeedback("Correct. ${task.prompt} = ${task.answer}.", positive = true)
                } else {
                    score = max(0, score - 1)
                    streak = 0
                    feedback = RoundFeedback("Not quite. ${task.prompt} = ${task.answer}.", positive = false)
                }

                answerText = ""
                task = generateCalculationTask()
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Check answer")
        }
        feedback?.let { FeedbackCard(feedback = it) }
    }
}

/**
 * Renders remembering mode and manages the flash-then-recall flow.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun RememberingModeScreen(onBack: () -> Unit) {
    // The sequence must be saved alongside the phase, otherwise a rebuilt screen would grade the
    // player against digits that were never shown.
    var sequence by rememberSaveable(stateSaver = SequenceSaver) {
        mutableStateOf(generateRememberingSequence())
    }
    var shownNumber by remember { mutableStateOf<Int?>(null) }
    val digitAlpha = remember { Animatable(0f) }
    var answerText by rememberSaveable { mutableStateOf("") }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var phase by rememberSaveable { mutableStateOf(RememberingPhase.IDLE) }
    var roundId by rememberSaveable { mutableIntStateOf(0) }
    var feedback by rememberSaveable(stateSaver = RoundFeedbackSaver) {
        mutableStateOf<RoundFeedback?>(null)
    }

    // Re-run the reveal whenever a new round is started.
    LaunchedEffect(roundId) {
        if (phase != RememberingPhase.SHOWING) {
            return@LaunchedEffect
        }

        digitAlpha.snapTo(0f)
        delay(START_DELAY_MS)
        sequence.forEach { number ->
            // The digit stays set for the whole step and only its opacity changes, so the prompt
            // never falls back to other text while one digit hands over to the next.
            shownNumber = number
            digitAlpha.animateTo(1f, tween(DIGIT_FADE_IN_MS))
            delay(DIGIT_HOLD_MS)
            digitAlpha.animateTo(0f, tween(DIGIT_FADE_OUT_MS))
            delay(DIGIT_GAP_MS)
        }
        shownNumber = null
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
            // Only the idle phase may prompt for a start; while digits are showing the slot belongs
            // to the digit, even at the moments when it has faded out completely.
            title = when (phase) {
                RememberingPhase.IDLE -> "Press start"
                RememberingPhase.SHOWING -> shownNumber?.toString().orEmpty()
                RememberingPhase.INPUT -> "Type the sequence"
            },
            supportingText = when (phase) {
                RememberingPhase.IDLE ->
                    "Five digits will appear one after another. Press start when you are ready."

                RememberingPhase.SHOWING -> "Memorise the digits as they appear."
                RememberingPhase.INPUT ->
                    "Enter the five digits in the order they appeared, without spaces."
            },
            titleAlpha = { if (phase == RememberingPhase.SHOWING) digitAlpha.value else 1f }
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
                    // Match calculator mode: an empty field is a prompt to type, not a wrong answer.
                    if (answerText.isEmpty()) {
                        feedback = RoundFeedback(
                            message = "Enter the sequence before submitting.",
                            positive = false
                        )
                        return@Button
                    }

                    // Compare the raw digit string so ordering must match exactly.
                    val expected = sequence.joinToString(separator = "")
                    if (answerText == expected) {
                        score += 1
                        streak += 1
                        feedback = RoundFeedback("Correct. The sequence was $expected.", positive = true)
                    } else {
                        score = max(0, score - 1)
                        streak = 0
                        feedback = RoundFeedback("Incorrect. The sequence was $expected.", positive = false)
                    }
                    answerText = ""
                    phase = RememberingPhase.IDLE
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Submit sequence")
            }
        }

        feedback?.let { FeedbackCard(feedback = it) }
    }
}

/**
 * Renders colour mode and evaluates Stroop-style button selections.
 *
 * @param onBack Callback that returns to the home screen.
 */
@Composable
private fun ColourModeScreen(onBack: () -> Unit) {
    var challenge by rememberSaveable(stateSaver = ColorChallengeSaver) {
        mutableStateOf(generateColorChallenge())
    }
    var score by rememberSaveable { mutableIntStateOf(0) }
    var streak by rememberSaveable { mutableIntStateOf(0) }
    var feedback by rememberSaveable(stateSaver = RoundFeedbackSaver) {
        mutableStateOf<RoundFeedback?>(null)
    }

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
                val inkLabel = challenge.correctAnswer.label
                if (selectedColor == challenge.correctAnswer) {
                    score += 1
                    streak += 1
                    feedback = RoundFeedback("Correct. The ink colour was $inkLabel.", positive = true)
                } else {
                    score = max(0, score - 1)
                    streak = 0
                    feedback = RoundFeedback("Incorrect. The ink colour was $inkLabel.", positive = false)
                }
                challenge = generateColorChallenge()
            }
        )
        feedback?.let { FeedbackCard(feedback = it) }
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
                    // Kept to one line for the same reason as the home screen: the bar cannot grow.
                    Text(
                        text = title,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                    navigationIconContentColor = MaterialTheme.colorScheme.primary
                ),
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            ScreenSubtitle(text = subtitle)
            content()
        }
    }
}

/**
 * Displays the supporting line of a screen below the app bar.
 *
 * @param text The supporting copy for the current screen.
 */
@Composable
private fun ScreenSubtitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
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
    val palette = brainPalette

    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.cardContainer,
            contentColor = palette.onCardContainer
        )
    ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                StatColumn(label = "Score", value = score.toString())
                StatColumn(label = "Streak", value = streak.toString())
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Text(
                text = highlight,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.onCardContainerVariant
            )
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
 * @param titleAlpha Opacity of the title, read during drawing so an animation does not recompose
 *   the whole card on every frame.
 */
@Composable
private fun PromptCard(
    badge: String,
    title: String,
    supportingText: String,
    titleAlpha: () -> Float = { 1f }
) {
    val palette = brainPalette

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.promptContainer,
            contentColor = palette.onPromptContainer
        )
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
                fontWeight = FontWeight.Bold,
                // An empty title still reserves its line, so the card keeps a stable height while
                // a digit is faded out.
                modifier = Modifier
                    .heightIn(min = 42.dp)
                    .graphicsLayer { alpha = titleAlpha() }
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
    val palette = brainPalette

    // Colour mode always runs on a dark stage so the vivid ink colours stay legible in both themes.
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.stroopStage,
            contentColor = palette.onStroopStage
        )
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
                color = palette.ink(challenge.inkColor),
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
    val palette = brainPalette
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
                            containerColor = palette.ink(option),
                            contentColor = palette.onStroopInk
                        ),
                        // A vivid fill can sit close to the card behind it, so outline the control.
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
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
 * @param feedback The result message and tone to render.
 */
@Composable
private fun FeedbackCard(feedback: RoundFeedback) {
    val palette = brainPalette
    val positive = feedback.positive

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (positive) palette.successContainer else palette.failureContainer,
            contentColor = if (positive) palette.onSuccessContainer else palette.onFailureContainer
        )
    ) {
        Text(
            text = feedback.message,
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
    val palette = brainPalette

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = palette.cardContainer,
            contentColor = palette.onCardContainer
        )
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

@Composable
/**
 * Returns the accent colour used for a home-screen mode card.
 *
 * @param index The index of the mode card in the home list.
 * @return The accent colour for that mode card in the active theme.
 */
private fun modeAccent(index: Int): Color {
    val accents = brainPalette.modeAccents
    return accents[index % accents.size]
}

@Composable
/**
 * Builds the shared vertical background gradient used across screens.
 *
 * @return A soft gradient brush for screen backgrounds.
 */
private fun rememberBackgroundBrush(): Brush = Brush.verticalGradient(
    colors = brainPalette.backgroundGradient
)

