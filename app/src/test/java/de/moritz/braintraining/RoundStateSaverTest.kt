package de.moritz.braintraining

import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import de.moritz.braintraining.game.BrainColor
import de.moritz.braintraining.game.CalculationOperation
import de.moritz.braintraining.game.CalculationTask
import de.moritz.braintraining.game.ColorChallenge
import de.moritz.braintraining.game.generateCalculationTask
import de.moritz.braintraining.game.generateColorChallenge
import de.moritz.braintraining.game.generateRememberingSequence
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

/** Accepts every value, matching what the Compose runtime allows into a Bundle. */
private val AlwaysSave: SaverScope = SaverScope { true }

/**
 * Runs a value through the same save and restore the Compose runtime performs.
 *
 * @param value The value to round-trip.
 * @return The restored value, or null if the saver dropped it.
 */
private fun <Original, Saveable : Any> Saver<Original, Saveable>.roundTrip(
    value: Original
): Original? = with(AlwaysSave) { save(value) }?.let { restore(it) }

/**
 * Guards the round state that a rebuilt screen has to restore.
 *
 * When a screen loses its round state but keeps the player's answer, the app grades that answer
 * against a task or sequence the player never saw. That failure is silent in normal use, so each
 * saver is round-tripped here.
 */
class RoundStateSaverTest {

    @Test
    fun `calculation task survives a save and restore`() {
        val task = CalculationTask(
            leftOperand = 353,
            rightOperand = 288,
            operation = CalculationOperation.SUBTRACTION,
            answer = 65
        )

        assertEquals(task, CalculationTaskSaver.roundTrip(task))
    }

    @Test
    fun `every generated calculation task survives a save and restore`() {
        val random = Random(20260821)
        repeat(200) {
            val task = generateCalculationTask(random)
            val restored = CalculationTaskSaver.roundTrip(task)

            assertEquals(task, restored, "task $task did not round-trip")
            // The prompt and answer are what the player sees and is graded against.
            assertEquals(task.prompt, restored?.prompt)
        }
    }

    @Test
    fun `remembering sequence survives a save and restore`() {
        val random = Random(7)
        repeat(50) {
            val sequence = generateRememberingSequence(random = random)

            assertEquals(sequence, SequenceSaver.roundTrip(sequence), "sequence $sequence failed")
        }
    }

    @Test
    fun `colour challenge survives a save and restore`() {
        val random = Random(99)
        repeat(100) {
            val challenge = generateColorChallenge(random)
            val restored = ColorChallengeSaver.roundTrip(challenge)

            assertEquals(challenge, restored, "challenge $challenge did not round-trip")
            // The correct answer is derived from the ink colour, so it must survive intact.
            assertEquals(challenge.correctAnswer, restored?.correctAnswer)
        }
    }

    @Test
    fun `colour challenge keeps its option order`() {
        val challenge = ColorChallenge(
            promptName = BrainColor.RED,
            inkColor = BrainColor.BLUE,
            options = listOf(BrainColor.GREEN, BrainColor.BLUE, BrainColor.YELLOW, BrainColor.PURPLE)
        )

        assertEquals(challenge.options, ColorChallengeSaver.roundTrip(challenge)?.options)
    }

    @Test
    fun `round feedback survives a save and restore`() {
        listOf(
            RoundFeedback("Correct. 353 - 288 = 65.", positive = true),
            RoundFeedback("Enter a valid number before checking.", positive = false)
        ).forEach { feedback ->
            assertEquals(feedback, RoundFeedbackSaver.roundTrip(feedback))
        }
    }

    @Test
    fun `absent round feedback stores nothing and restores as absent`() {
        // listSaver turns an empty list into null, so nothing is written to the bundle and the
        // restored state falls back to the initial value, which is also absent feedback.
        val saved = with(RoundFeedbackSaver) { with(AlwaysSave) { save(null) } }

        assertNull(saved, "absent feedback should not be written to the bundle")
        assertNull(RoundFeedbackSaver.roundTrip(null))
    }
}
