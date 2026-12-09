package dev.abhishekan.pulse.feature.quests

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.ui.PulseBrandColors
import dev.abhishekan.pulse.core.ui.PulseDarkColors
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.components.PulseCard
import dev.abhishekan.pulse.core.ui.components.PulseCardPadding

/**
 * Quest accents from `features/quests/styles/quest-theme.css`. Canvas, panel, inset, text,
 * muted and chip map to the shared Pulse roles; only the quest-specific accents live here.
 */
@Immutable
internal data class QuestColors(
    val accent: Color,
    val blue: Color,
    val gold: Color,
    val amber: Color,
    val pink: Color,
    val green: Color,
    val check: Color,
    val border: Color,
)

private val LightQuestColors =
    QuestColors(
        accent = PulseBrandColors.blue,
        blue = Color(0xFF3A51C7),
        gold = Color(0xFFE8A90A),
        amber = Color(0xFFB26A00),
        pink = Color(0xFFE32460),
        green = Color(0xFF0E8A66),
        check = Color.White,
        border = Color(0x291A1740),
    )

private val DarkQuestColors =
    QuestColors(
        accent = PulseBrandColors.blue,
        blue = Color(0xFFA3AFFF),
        gold = PulseBrandColors.gold,
        amber = PulseBrandColors.gold,
        pink = Color(0xFFFF6F9E),
        green = PulseDarkColors.success,
        check = PulseDarkColors.background,
        border = Color(0x30F4F1FF),
    )

internal val questColors: QuestColors
    @Composable get() = if (PulseTheme.isDark) DarkQuestColors else LightQuestColors

/** Web `--quest-gradient`: the same indigo-to-violet in light and dark. */
internal val QuestGradient = Brush.linearGradient(listOf(Color(0xFF3A2CD9), PulseBrandColors.violet))

/** XP track fill, cyan through blue to violet. */
internal val QuestXpGradient =
    Brush.horizontalGradient(listOf(PulseBrandColors.cyan, PulseBrandColors.blue, PulseBrandColors.violet))

/** Gold streak tile and earned medals. */
internal val QuestGoldGradient =
    Brush.linearGradient(0f to Color(0xFFFFE9A0), 0.55f to PulseBrandColors.gold, 1f to Color(0xFFFF9B3D))
internal val QuestMedalGradient = Brush.linearGradient(listOf(Color(0xFFFFE9A0), PulseBrandColors.gold))

internal object QuestShapes {
    val tile = RoundedCornerShape(20.dp)
    val iconTile = RoundedCornerShape(14.dp)
    val check = RoundedCornerShape(10.dp)
    val day = RoundedCornerShape(12.dp)
    val checkpoint = RoundedCornerShape(8.dp)
}

internal val QuestPanelGap = 18.dp

/** Web quest `panel`: a raised 28dp card with 16dp padding on phones and 24dp elsewhere. */
@Composable
internal fun QuestPanel(
    compact: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    PulseCard(modifier, contentPadding = if (compact) PulseCardPadding.small else PulseCardPadding.medium) {
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(QuestPanelGap), content = content)
    }
}
