package de.moritz.braintraining.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import de.moritz.braintraining.game.BrainColor

/**
 * Colours that are specific to BrainTraining and have no Material role.
 *
 * Every container is paired with the content colour that must be used on top of it so no surface
 * can be styled without also declaring readable text. Pairs are covered by `ContrastTest`, which
 * enforces the WCAG AA thresholds.
 *
 * @property backgroundGradient The vertical screen gradient stops, from top to bottom.
 * @property heroContainer Background of the home-screen intro card.
 * @property onHeroContainer Text colour used on [heroContainer].
 * @property promptContainer Background of the large task prompt cards.
 * @property onPromptContainer Text colour used on [promptContainer].
 * @property cardContainer Background of the regular content cards.
 * @property onCardContainer Primary text colour used on [cardContainer].
 * @property onCardContainerVariant Secondary text colour used on [cardContainer].
 * @property successContainer Background of positive round feedback.
 * @property onSuccessContainer Text colour used on [successContainer].
 * @property failureContainer Background of negative round feedback.
 * @property onFailureContainer Text colour used on [failureContainer].
 * @property modeAccents Accent colour per home-screen mode card, in list order.
 * @property onModeAccent Text colour used on any of the [modeAccents].
 * @property stroopStage Background of the colour-mode card that the ink word is drawn on.
 * @property onStroopStage Text colour used on [stroopStage] for anything but the ink word.
 * @property stroopInk Colour-mode ink colour for every [BrainColor].
 * @property onStroopInk Text colour used on a [stroopInk] button background.
 */
@Immutable
data class BrainPalette(
    val backgroundGradient: List<Color>,
    val heroContainer: Color,
    val onHeroContainer: Color,
    val promptContainer: Color,
    val onPromptContainer: Color,
    val cardContainer: Color,
    val onCardContainer: Color,
    val onCardContainerVariant: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val failureContainer: Color,
    val onFailureContainer: Color,
    val modeAccents: List<Color>,
    val onModeAccent: Color,
    val stroopStage: Color,
    val onStroopStage: Color,
    val stroopInk: Map<BrainColor, Color>,
    val onStroopInk: Color
) {
    /**
     * Returns the ink colour used to render a colour-mode answer.
     *
     * @param color The domain colour to render.
     * @return The palette colour for [color] in the active theme.
     */
    fun ink(color: BrainColor): Color = stroopInk.getValue(color)
}

internal val LightColors = lightColorScheme(
    primary = Color(0xFF0F5B56),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFB8E5DF),
    onPrimaryContainer = Color(0xFF04302C),
    secondary = Color(0xFFB3400C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFDCC7),
    onSecondaryContainer = Color(0xFF4A1A02),
    tertiary = Color(0xFF6D28D9),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE4D9FF),
    onTertiaryContainer = Color(0xFF2C0F63),
    background = Color(0xFFF6F1E8),
    onBackground = Color(0xFF14181F),
    surface = Color(0xFFFFFDF8),
    onSurface = Color(0xFF14181F),
    surfaceVariant = Color(0xFFE7E1D6),
    onSurfaceVariant = Color(0xFF3B4453),
    outline = Color(0xFF6B7280),
    outlineVariant = Color(0xFFC7CCD4),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFBDEDB),
    onErrorContainer = Color(0xFF8C1D18)
)

internal val DarkColors = darkColorScheme(
    primary = Color(0xFF5EEAD4),
    onPrimary = Color(0xFF04302C),
    primaryContainer = Color(0xFF0C4A45),
    onPrimaryContainer = Color(0xFFA7F3E8),
    secondary = Color(0xFFFDBA74),
    onSecondary = Color(0xFF40190A),
    secondaryContainer = Color(0xFF67300F),
    onSecondaryContainer = Color(0xFFFFDCC7),
    tertiary = Color(0xFFC4B5FD),
    onTertiary = Color(0xFF2C0F63),
    tertiaryContainer = Color(0xFF44239B),
    onTertiaryContainer = Color(0xFFE4D9FF),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFE9EEF6),
    surface = Color(0xFF161F2E),
    onSurface = Color(0xFFE9EEF6),
    surfaceVariant = Color(0xFF26303F),
    onSurfaceVariant = Color(0xFFBAC5D6),
    outline = Color(0xFF8894A8),
    outlineVariant = Color(0xFF3A4557),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFFFDAD6)
)

/**
 * Colour-mode inks, shared by both themes.
 *
 * Colour mode always renders on a dark stage so one vivid, well-separated set works everywhere.
 * A theme-specific set would have to be dark enough for a light card, which collapses red, orange,
 * and yellow into near-identical muddy tones and makes the Stroop task guesswork.
 */
private val StroopInk = mapOf(
    BrainColor.RED to Color(0xFFF87171),
    BrainColor.BLUE to Color(0xFF60A5FA),
    BrainColor.GREEN to Color(0xFF4ADE80),
    BrainColor.YELLOW to Color(0xFFFACC15),
    BrainColor.ORANGE to Color(0xFFFB923C),
    BrainColor.PURPLE to Color(0xFFA78BFA)
)

/** Label colour for a button filled with any [StroopInk] colour. */
private val OnStroopInk = Color(0xFF10151F)

internal val LightPalette = BrainPalette(
    backgroundGradient = listOf(
        Color(0xFFF6F1E8),
        Color(0xFFEAF3FA),
        Color(0xFFFDF3E6)
    ),
    heroContainer = Color(0xFFFFFDF8),
    onHeroContainer = Color(0xFF14181F),
    promptContainer = Color(0xFFFCF2E2),
    onPromptContainer = Color(0xFF19140B),
    cardContainer = Color(0xFFFFFFFF),
    onCardContainer = Color(0xFF14181F),
    onCardContainerVariant = Color(0xFF3B4453),
    successContainer = Color(0xFFD7F2E3),
    onSuccessContainer = Color(0xFF0B4A2B),
    failureContainer = Color(0xFFFBDEDB),
    onFailureContainer = Color(0xFF8C1D18),
    modeAccents = listOf(
        Color(0xFF0F5B56),
        Color(0xFFB3400C),
        Color(0xFF6D28D9)
    ),
    onModeAccent = Color(0xFFFFFFFF),
    stroopStage = Color(0xFF16202E),
    onStroopStage = Color(0xFFF1F5FA),
    stroopInk = StroopInk,
    onStroopInk = OnStroopInk
)

internal val DarkPalette = BrainPalette(
    backgroundGradient = listOf(
        Color(0xFF0B1220),
        Color(0xFF0E1A2B),
        Color(0xFF141426)
    ),
    heroContainer = Color(0xFF192435),
    onHeroContainer = Color(0xFFE9EEF6),
    promptContainer = Color(0xFF322A1C),
    onPromptContainer = Color(0xFFF3EEE4),
    cardContainer = Color(0xFF161F2E),
    onCardContainer = Color(0xFFE9EEF6),
    onCardContainerVariant = Color(0xFFBAC5D6),
    successContainer = Color(0xFF123726),
    onSuccessContainer = Color(0xFFA8E6C4),
    failureContainer = Color(0xFF43201E),
    onFailureContainer = Color(0xFFFFC9C4),
    modeAccents = listOf(
        Color(0xFF5EEAD4),
        Color(0xFFFDBA74),
        Color(0xFFC4B5FD)
    ),
    onModeAccent = Color(0xFF10151F),
    stroopStage = Color(0xFF0D1522),
    onStroopStage = Color(0xFFE9EEF6),
    stroopInk = StroopInk,
    onStroopInk = OnStroopInk
)

private val LocalBrainPalette = staticCompositionLocalOf { LightPalette }

/** Accessor for the app-specific palette of the active theme. */
val brainPalette: BrainPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalBrainPalette.current

@Composable
/**
 * Applies the app-wide Material 3 theme and the matching BrainTraining palette.
 *
 * @param darkTheme Whether the dark palette should be used.
 * @param content The UI content rendered inside the selected colour scheme.
 */
fun BrainTrainingTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(LocalBrainPalette provides if (darkTheme) DarkPalette else LightPalette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content
        )
    }
}
