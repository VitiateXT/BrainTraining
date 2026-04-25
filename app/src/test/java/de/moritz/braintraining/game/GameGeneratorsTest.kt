package de.moritz.braintraining.game

import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Verifies that the random task generators stay within the documented game rules. */
class GameGeneratorsTest {

    @Test
    /** Ensures arithmetic tasks always stay within the requested answer bounds. */
    fun generatedCalculationTasksStayInsideRequestedBounds() {
        val random = Random(42)

        repeat(500) {
            val task = generateCalculationTask(random)

            assertTrue(task.leftOperand in 0..1000)
            assertTrue(task.rightOperand in 1..1000)
            assertTrue(task.answer in 0..1000)

            when (task.operation) {
                CalculationOperation.ADDITION -> {
                    assertEquals(task.leftOperand + task.rightOperand, task.answer)
                    assertTrue(task.answer <= 1000)
                }

                CalculationOperation.SUBTRACTION -> {
                    assertEquals(task.leftOperand - task.rightOperand, task.answer)
                    assertTrue(task.answer >= 0)
                }

                CalculationOperation.MULTIPLICATION -> {
                    assertEquals(task.leftOperand * task.rightOperand, task.answer)
                    assertTrue(task.answer <= 1000)
                }

                CalculationOperation.DIVISION -> {
                    assertEquals(0, task.leftOperand % task.rightOperand)
                    assertEquals(task.leftOperand / task.rightOperand, task.answer)
                }
            }
        }
    }

    @Test
    /** Ensures remembering mode produces the requested number of decimal digits. */
    fun rememberingSequenceHasExpectedLengthAndDigits() {
        val sequence = generateRememberingSequence(length = 5, random = Random(7))

        assertEquals(5, sequence.size)
        assertTrue(sequence.all { it in 0..9 })
    }

    @Test
    /** Ensures colour mode always includes one correct answer and no duplicate options. */
    fun colorChallengeAlwaysContainsTheCorrectAnswer() {
        val challenge = generateColorChallenge(random = Random(11), optionCount = 4)

        assertEquals(4, challenge.options.size)
        assertTrue(challenge.options.contains(challenge.correctAnswer))
        assertTrue(challenge.options.distinct().size == challenge.options.size)
        assertTrue(challenge.promptName != challenge.inkColor)
    }
}