package de.moritz.braintraining.ui

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import de.moritz.braintraining.game.BrainColor
import kotlin.math.abs
import kotlin.math.min
import kotlin.test.Test
import kotlin.test.assertTrue

/** WCAG AA threshold for body text and UI components. */
private const val NORMAL_TEXT_RATIO = 4.5

/** WCAG AA threshold for text at or above 24sp, such as the colour-mode prompt. */
private const val LARGE_TEXT_RATIO = 3.0

/** Hue separation that makes two colour-mode inks tellable apart at a glance. */
private const val MIN_HUE_GAP_DEGREES = 15.0

/** Brightness gap that makes two colour-mode inks tellable apart even at a similar hue. */
private const val MIN_INK_LUMINANCE_RATIO = 1.4

/**
 * Guards the palettes against contrast regressions.
 *
 * Every colour pair the UI actually renders is asserted here, so a future palette tweak that makes
 * text unreadable fails the build instead of shipping.
 */
class ContrastTest {

    @Test
    fun `light color scheme keeps material roles readable`() {
        assertSchemeContrast("light", LightColors)
    }

    @Test
    fun `dark color scheme keeps material roles readable`() {
        assertSchemeContrast("dark", DarkColors)
    }

    @Test
    fun `light palette keeps app surfaces readable`() {
        assertPaletteContrast("light", LightPalette, LightColors)
    }

    @Test
    fun `dark palette keeps app surfaces readable`() {
        assertPaletteContrast("dark", DarkPalette, DarkColors)
    }

    @Test
    fun `stroop ink colours stay distinguishable from each other`() {
        listOf("light" to LightPalette, "dark" to DarkPalette).forEach { (theme, palette) ->
            val inks = BrainColor.entries.map { it to palette.ink(it) }
            inks.forEachIndexed { index, (leftColor, left) ->
                inks.drop(index + 1).forEach { (rightColor, right) ->
                    // Two answer colours that render alike turn the Stroop task into guesswork.
                    // A clear hue separation or a clear brightness gap is enough to tell them apart.
                    val hueGap = hueDistanceDegrees(left, right)
                    val ratio = contrastRatio(left, right)
                    assertTrue(
                        hueGap >= MIN_HUE_GAP_DEGREES || ratio >= MIN_INK_LUMINANCE_RATIO,
                        "$theme ink $leftColor and $rightColor are too similar " +
                            "(hue gap ${hueGap.rounded()}deg, luminance ratio ${ratio.rounded()})"
                    )
                }
            }
        }
    }

    /**
     * Asserts the Material colour roles the app renders text with.
     *
     * @param theme The theme name used in assertion messages.
     * @param scheme The colour scheme under test.
     */
    private fun assertSchemeContrast(theme: String, scheme: ColorScheme) {
        assertReadable(theme, "onBackground on background", scheme.onBackground, scheme.background)
        assertReadable(theme, "onSurface on surface", scheme.onSurface, scheme.surface)
        assertReadable(theme, "onSurfaceVariant on surface", scheme.onSurfaceVariant, scheme.surface)
        assertReadable(
            theme,
            "onSurfaceVariant on surfaceVariant",
            scheme.onSurfaceVariant,
            scheme.surfaceVariant
        )
        assertReadable(theme, "onPrimary on primary", scheme.onPrimary, scheme.primary)
        assertReadable(theme, "onSecondary on secondary", scheme.onSecondary, scheme.secondary)
        assertReadable(theme, "onTertiary on tertiary", scheme.onTertiary, scheme.tertiary)
        assertReadable(theme, "onError on error", scheme.onError, scheme.error)
        assertReadable(
            theme,
            "onPrimaryContainer on primaryContainer",
            scheme.onPrimaryContainer,
            scheme.primaryContainer
        )
        assertReadable(
            theme,
            "onSecondaryContainer on secondaryContainer",
            scheme.onSecondaryContainer,
            scheme.secondaryContainer
        )
        assertReadable(
            theme,
            "onTertiaryContainer on tertiaryContainer",
            scheme.onTertiaryContainer,
            scheme.tertiaryContainer
        )
        assertReadable(
            theme,
            "onErrorContainer on errorContainer",
            scheme.onErrorContainer,
            scheme.errorContainer
        )
        // Outlines are non-text UI components, so the 3:1 component threshold applies.
        assertReadable(theme, "outline on surface", scheme.outline, scheme.surface, LARGE_TEXT_RATIO)
    }

    /**
     * Asserts the app-specific containers and their declared content colours.
     *
     * @param theme The theme name used in assertion messages.
     * @param palette The palette under test.
     * @param scheme The colour scheme paired with [palette].
     */
    private fun assertPaletteContrast(theme: String, palette: BrainPalette, scheme: ColorScheme) {
        assertReadable(theme, "onHeroContainer", palette.onHeroContainer, palette.heroContainer)
        assertReadable(theme, "onPromptContainer", palette.onPromptContainer, palette.promptContainer)
        assertReadable(theme, "onCardContainer", palette.onCardContainer, palette.cardContainer)
        assertReadable(
            theme,
            "onCardContainerVariant",
            palette.onCardContainerVariant,
            palette.cardContainer
        )
        assertReadable(
            theme,
            "onSuccessContainer",
            palette.onSuccessContainer,
            palette.successContainer
        )
        assertReadable(
            theme,
            "onFailureContainer",
            palette.onFailureContainer,
            palette.failureContainer
        )
        // The prompt badge is drawn with the Material primary colour on the prompt card.
        assertReadable(theme, "primary badge on prompt", scheme.primary, palette.promptContainer)
        assertReadable(theme, "onStroopStage", palette.onStroopStage, palette.stroopStage)

        palette.modeAccents.forEachIndexed { index, accent ->
            assertReadable(theme, "onModeAccent on accent $index", palette.onModeAccent, accent)
            // The accent dot is a non-text indicator sitting on the card.
            assertReadable(
                theme,
                "accent $index dot on card",
                accent,
                palette.cardContainer,
                LARGE_TEXT_RATIO
            )
        }

        BrainColor.entries.forEach { color ->
            val ink = palette.ink(color)
            assertReadable(theme, "$color button label", palette.onStroopInk, ink)
            assertReadable(theme, "$color ink on stage", ink, palette.stroopStage)
        }

        // Screen backgrounds must carry body text at every gradient stop.
        palette.backgroundGradient.forEachIndexed { index, stop ->
            assertReadable(theme, "onBackground on gradient stop $index", scheme.onBackground, stop)
        }
    }

    /**
     * Asserts that a foreground colour reaches the required ratio on a background.
     *
     * @param theme The theme name used in the assertion message.
     * @param label The pair name used in the assertion message.
     * @param foreground The text or component colour.
     * @param background The colour rendered behind [foreground].
     * @param minimumRatio The WCAG ratio the pair must reach.
     */
    private fun assertReadable(
        theme: String,
        label: String,
        foreground: Color,
        background: Color,
        minimumRatio: Double = NORMAL_TEXT_RATIO
    ) {
        val ratio = contrastRatio(foreground, background)
        assertTrue(
            ratio >= minimumRatio,
            "$theme: $label has contrast ${ratio.rounded()}, needs $minimumRatio"
        )
    }
}

/**
 * Computes the WCAG 2.1 contrast ratio between two opaque colours.
 *
 * @param foreground The foreground colour.
 * @param background The background colour.
 * @return The contrast ratio, between 1.0 and 21.0.
 */
private fun contrastRatio(foreground: Color, background: Color): Double {
    val first = foreground.luminance().toDouble() + 0.05
    val second = background.luminance().toDouble() + 0.05
    return maxOf(first, second) / minOf(first, second)
}

/**
 * Computes the shortest distance between two colours on the hue circle.
 *
 * @param first The first colour.
 * @param second The second colour.
 * @return The hue distance in degrees, between 0.0 and 180.0.
 */
private fun hueDistanceDegrees(first: Color, second: Color): Double {
    val delta = abs(hueDegrees(first) - hueDegrees(second))
    return min(delta, 360.0 - delta)
}

/**
 * Computes the HSV hue of a colour.
 *
 * @return The hue in degrees, between 0.0 and 360.0.
 */
private fun hueDegrees(color: Color): Double {
    val red = color.red.toDouble()
    val green = color.green.toDouble()
    val blue = color.blue.toDouble()
    val high = maxOf(red, green, blue)
    val low = minOf(red, green, blue)
    val span = high - low
    if (span == 0.0) {
        return 0.0
    }

    val hue = when (high) {
        red -> 60.0 * (((green - blue) / span) % 6.0)
        green -> 60.0 * (((blue - red) / span) + 2.0)
        else -> 60.0 * (((red - green) / span) + 4.0)
    }
    return (hue + 360.0) % 360.0
}

/** Rounds a ratio to two decimals for readable assertion messages. */
private fun Double.rounded(): String = "%.2f".format(this)
