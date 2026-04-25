package de.moritz.braintraining.game

import kotlin.random.Random

/** Supported arithmetic operators for calculator mode tasks. */
enum class CalculationOperation(val symbol: String) {
    ADDITION("+"),
    SUBTRACTION("-"),
    MULTIPLICATION("x"),
    DIVISION("/")
}

/**
 * Represents a single arithmetic prompt and its precomputed result.
 *
 * @property leftOperand The left side of the arithmetic expression.
 * @property rightOperand The right side of the arithmetic expression.
 * @property operation The operator used for the task.
 * @property answer The correct result for the generated task.
 */
data class CalculationTask(
    val leftOperand: Int,
    val rightOperand: Int,
    val operation: CalculationOperation,
    val answer: Int
) {
    /** Returns the UI-ready arithmetic expression shown to the player. */
    val prompt: String
        get() = "$leftOperand ${operation.symbol} $rightOperand"
}

/** Palette entries used by the Stroop-style colour mode. */
enum class BrainColor(val label: String) {
    RED("Red"),
    BLUE("Blue"),
    GREEN("Green"),
    YELLOW("Yellow"),
    ORANGE("Orange"),
    PURPLE("Purple")
}

/**
 * Represents one colour challenge consisting of prompt text, ink colour, and selectable answers.
 *
 * @property promptName The colour name rendered as text.
 * @property inkColor The actual colour of the rendered prompt text.
 * @property options The answer buttons presented to the player.
 */
data class ColorChallenge(
    val promptName: BrainColor,
    val inkColor: BrainColor,
    val options: List<BrainColor>
) {
    /** Returns the correct answer for the current challenge. */
    val correctAnswer: BrainColor
        get() = inkColor
}

/**
 * Generates a bounded arithmetic task for calculator mode.
 *
 * @param random The random source used to build the task.
 * @return A task whose result stays within the 0 to 1000 range.
 */
fun generateCalculationTask(random: Random = Random.Default): CalculationTask = when (random.nextInt(4)) {
    0 -> generateAdditionTask(random)
    1 -> generateSubtractionTask(random)
    2 -> generateMultiplicationTask(random)
    else -> generateDivisionTask(random)
}

/**
 * Generates a remembering-mode digit sequence.
 *
 * @param length The number of digits to generate.
 * @param random The random source used to build the sequence.
 * @return A list of decimal digits for the player to memorise.
 */
fun generateRememberingSequence(length: Int = 5, random: Random = Random.Default): List<Int> {
    require(length > 0) { "length must be positive" }
    return List(length) { random.nextInt(0, 10) }
}

/**
 * Generates a Stroop-style colour challenge.
 *
 * @param random The random source used to build the challenge.
 * @param optionCount The number of answer buttons to show.
 * @return A challenge whose correct answer is always present exactly once.
 */
fun generateColorChallenge(
    random: Random = Random.Default,
    optionCount: Int = 4
): ColorChallenge {
    require(optionCount in 2..BrainColor.entries.size) { "optionCount must fit the palette" }

    val promptName = BrainColor.entries.random(random)
    var inkColor = BrainColor.entries.random(random)
    // Keep prompt text and ink colour different so the player must resolve the conflict.
    while (inkColor == promptName) {
        inkColor = BrainColor.entries.random(random)
    }

    val distractors = BrainColor.entries
        .filterNot { it == inkColor }
        .shuffled(random)
        .take(optionCount - 1)

    val options = (distractors + inkColor).shuffled(random)
    return ColorChallenge(promptName = promptName, inkColor = inkColor, options = options)
}

/**
 * Generates an addition task capped at 1000.
 *
 * @param random The random source used to build the task.
 * @return A valid addition task for calculator mode.
 */
private fun generateAdditionTask(random: Random): CalculationTask {
    val leftOperand = random.nextInt(10, 751)
    val rightOperand = random.nextInt(1, 1001 - leftOperand)
    return CalculationTask(
        leftOperand = leftOperand,
        rightOperand = rightOperand,
        operation = CalculationOperation.ADDITION,
        answer = leftOperand + rightOperand
    )
}

/**
 * Generates a subtraction task with a non-negative result.
 *
 * @param random The random source used to build the task.
 * @return A valid subtraction task for calculator mode.
 */
private fun generateSubtractionTask(random: Random): CalculationTask {
    val leftOperand = random.nextInt(50, 1001)
    val rightOperand = random.nextInt(1, leftOperand + 1)
    return CalculationTask(
        leftOperand = leftOperand,
        rightOperand = rightOperand,
        operation = CalculationOperation.SUBTRACTION,
        answer = leftOperand - rightOperand
    )
}

/**
 * Generates a multiplication task with a product capped at 1000.
 *
 * @param random The random source used to build the task.
 * @return A valid multiplication task for calculator mode.
 */
private fun generateMultiplicationTask(random: Random): CalculationTask {
    val leftOperand = random.nextInt(2, 26)
    val maxRightOperand = (1000 / leftOperand).coerceAtLeast(2)
    val rightOperand = random.nextInt(2, maxRightOperand + 1)
    return CalculationTask(
        leftOperand = leftOperand,
        rightOperand = rightOperand,
        operation = CalculationOperation.MULTIPLICATION,
        answer = leftOperand * rightOperand
    )
}

/**
 * Generates a division task with no remainder.
 *
 * @param random The random source used to build the task.
 * @return A valid exact-division task for calculator mode.
 */
private fun generateDivisionTask(random: Random): CalculationTask {
    val rightOperand = random.nextInt(2, 21)
    val quotient = random.nextInt(2, (1000 / rightOperand) + 1)
    val leftOperand = quotient * rightOperand
    return CalculationTask(
        leftOperand = leftOperand,
        rightOperand = rightOperand,
        operation = CalculationOperation.DIVISION,
        answer = quotient
    )
}
