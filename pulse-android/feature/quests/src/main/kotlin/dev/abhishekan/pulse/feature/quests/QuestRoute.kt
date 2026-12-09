package dev.abhishekan.pulse.feature.quests

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.abhishekan.pulse.core.domain.model.QuestOverview
import dev.abhishekan.pulse.core.ui.LocalPulseContentPadding
import dev.abhishekan.pulse.core.ui.PulseAdaptiveLayout
import dev.abhishekan.pulse.core.ui.PulseBrandColors
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.PulseWindowSize
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonStyle
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.message
import dev.abhishekan.pulse.core.ui.pagePadding
import dev.abhishekan.pulse.core.ui.patterns.PulseCenteredLoadingState
import dev.abhishekan.pulse.core.ui.patterns.PulseErrorState
import dev.abhishekan.pulse.core.ui.patterns.PulseScreenScaffold
import org.koin.androidx.compose.koinViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Web quest gap between panels (`gap-5`). */
private val QuestGap = 20.dp

@Composable
fun QuestRoute(
    onBack: () -> Unit,
    onWorkoutDays: () -> Unit,
    onMealPlan: () -> Unit,
) {
    val viewModel: QuestViewModel = koinViewModel()
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { viewModel.refresh() }

    var showGoals by rememberSaveable { mutableStateOf(false) }
    var observedSave by remember { mutableIntStateOf(state.goalSaveVersion) }
    LaunchedEffect(state.goalSaveVersion) {
        if (state.goalSaveVersion > observedSave) {
            observedSave = state.goalSaveVersion
            showGoals = false
        }
    }
    val openGoals = {
        viewModel.clearSaveFailure()
        showGoals = true
    }

    PulseScreenScaffold(
        title = "",
        backLabel = stringResource(R.string.pulse_quests_back),
        onBack = onBack,
    ) {
        PulseAdaptiveLayout(Modifier.fillMaxSize().padding(LocalPulseContentPadding.current)) { size ->
            val data = state.overview
            if (data == null && state.loading) {
                PulseCenteredLoadingState(stringResource(R.string.pulse_quests_loading))
            } else {
                val fontScale = LocalDensity.current.fontScale
                val layout = size.takeIf { fontScale < 1.35f } ?: PulseWindowSize.Compact
                Column(
                    Modifier
                        .widthIn(max = PulseTokens.contentWidth)
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(size.pagePadding),
                    verticalArrangement = Arrangement.spacedBy(QuestGap),
                ) {
                    QuestHeader(data, state.loading || state.saving, openGoals)
                    state.failure?.let {
                        QuestPanel(layout == PulseWindowSize.Compact, Modifier.fillMaxWidth()) {
                            PulseErrorState(it.message, viewModel::refresh)
                        }
                    }
                    data?.let {
                        QuestContent(it, layout, state.loading || state.saving, openGoals, onWorkoutDays, viewModel::selectWeek)
                    }
                }
            }
        }
    }
    val settings = state.overview?.settings
    if (showGoals && settings != null) {
        QuestGoalsSheet(
            settings,
            state,
            viewModel::save,
            { showGoals = false },
            onWorkoutDays,
            onMealPlan,
        )
    }
}

/** Web header: the gradient gamepad mark and title, then lifetime XP, hearts and goal settings. */
@Composable
private fun QuestHeader(
    data: QuestOverview?,
    busy: Boolean,
    onGoals: () -> Unit,
) {
    FlowRow(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val mark = RoundedCornerShape(16.dp)
            Box(
                Modifier
                    .size(48.dp)
                    .shadow(8.dp, mark, ambientColor = PulseBrandColors.purple, spotColor = PulseBrandColors.purple)
                    .background(QuestGradient, mark),
                contentAlignment = Alignment.Center,
            ) { QuestIcon(R.drawable.quest_gamepad, Color.White, size = 28.dp) }
            PulseText(
                stringResource(R.string.pulse_quests_title),
                Modifier.semantics { heading() },
                style = PulseTextStyle.Title2,
            )
        }
        if (data != null) {
            val number = rememberQuestNumberFormat()
            val palette = questColors
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                itemVerticalAlignment = Alignment.CenterVertically,
            ) {
                QuestRewardPill(
                    R.drawable.quest_zap,
                    palette.gold,
                    stringResource(R.string.pulse_quests_xp_label),
                    number.format(data.progress.lifetimeXp),
                    stringResource(R.string.pulse_quests_lifetime_xp, number.format(data.progress.lifetimeXp)),
                )
                QuestRewardPill(
                    R.drawable.quest_heart,
                    palette.pink,
                    stringResource(R.string.pulse_quests_hearts_label),
                    number.format(data.progress.hearts),
                    stringResource(R.string.pulse_quests_lifetime_hearts, number.format(data.progress.hearts)),
                )
                if (data.settings.configured) {
                    Box(Modifier.size(PulseTokens.target).questShadow(CircleShape).background(PulseTheme.colors.surface, CircleShape)) {
                        PulseButton(
                            stringResource(R.string.pulse_quests_edit_goals),
                            onGoals,
                            enabled = !busy,
                            style = PulseButtonStyle.Icon,
                            icon = { QuestIcon(R.drawable.quest_settings, PulseTheme.colors.textPrimary) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuestRewardPill(
    @DrawableRes icon: Int,
    tint: Color,
    label: String,
    value: String,
    description: String,
) {
    val shape = PulseTheme.shapes.pill
    Row(
        Modifier
            .heightIn(min = 44.dp)
            .questShadow(shape)
            .background(PulseTheme.colors.surface, shape)
            .padding(start = 14.dp, end = 18.dp)
            .clearAndSetSemantics { contentDescription = description },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        QuestIcon(icon, tint)
        PulseText(label, style = PulseTextStyle.BodyBaseStrong, color = PulseTheme.colors.textSecondary)
        PulseText(value, style = PulseTextStyle.Title5, maxLines = 1)
    }
}

/** Web `--quest-shadow`: a soft brand-tinted lift in light mode and a dark drop in dark mode. */
@Composable
private fun Modifier.questShadow(shape: Shape): Modifier {
    val dark = PulseTheme.isDark
    val spot = if (dark) Color.Black.copy(alpha = 0.8f) else PulseBrandColors.blue.copy(alpha = 0.4f)
    val ambient = if (dark) Color.Black.copy(alpha = 0.3f) else PulseTheme.colors.textPrimary.copy(alpha = 0.06f)
    return shadow(4.dp, shape, clip = false, ambientColor = ambient, spotColor = spot)
}

@Composable
private fun QuestContent(
    data: QuestOverview,
    size: PulseWindowSize,
    loading: Boolean,
    onGoals: () -> Unit,
    onWorkoutDays: () -> Unit,
    onWeek: (LocalDate) -> Unit,
) {
    val compact = size == PulseWindowSize.Compact
    data.settings.effective?.takeIf { it > data.today }?.let {
        val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(LocalLocale.current.platformLocale)
        PulseText(
            stringResource(R.string.pulse_quests_settings_effective, it.format(format)),
            style = PulseTextStyle.BodySmall,
            color = PulseTheme.colors.textSecondary,
        )
    }

    val gap = Arrangement.spacedBy(QuestGap)
    val equalHeight = Modifier.fillMaxWidth().height(IntrinsicSize.Min)
    when (size) {
        PulseWindowSize.Compact -> {
            QuestStreak(data.progress.streak, compact, Modifier.fillMaxWidth())
            QuestWeek(data, loading, compact, onWeek, Modifier.fillMaxWidth())
            QuestTodayXp(data.progress, compact, Modifier.fillMaxWidth())
        }
        PulseWindowSize.Medium -> {
            QuestStreak(data.progress.streak, compact, Modifier.fillMaxWidth())
            Row(equalHeight, horizontalArrangement = gap) {
                QuestWeek(data, loading, compact, onWeek, Modifier.weight(1f).fillMaxHeight())
                QuestTodayXp(data.progress, compact, Modifier.weight(1f).fillMaxHeight())
            }
        }
        PulseWindowSize.Expanded -> {
            Row(equalHeight, horizontalArrangement = gap) {
                QuestStreak(data.progress.streak, compact, Modifier.weight(1f).fillMaxHeight())
                QuestWeek(data, loading, compact, onWeek, Modifier.weight(1f).fillMaxHeight())
                QuestTodayXp(data.progress, compact, Modifier.weight(1f).fillMaxHeight())
            }
        }
    }
    if (size == PulseWindowSize.Expanded) {
        Row(equalHeight, horizontalArrangement = gap) {
            QuestDaily(data, compact, loading, onGoals, onWorkoutDays, Modifier.weight(1.7f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = gap) {
                QuestMedals(data.progress.bestStreak, compact, Modifier.fillMaxWidth())
                QuestWeekProgress(data, compact, Modifier.fillMaxWidth().weight(1f))
            }
        }
    } else {
        QuestDaily(data, compact, loading, onGoals, onWorkoutDays, Modifier.fillMaxWidth())
        QuestMedals(data.progress.bestStreak, compact, Modifier.fillMaxWidth())
        QuestWeekProgress(data, compact, Modifier.fillMaxWidth())
    }
}
