package dev.abhishekan.pulse.feature.quests

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.QuestSettings
import dev.abhishekan.pulse.core.domain.model.QuestSettingsView
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.components.PulseBottomSheet
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonVariant
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextField
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.components.textStyle
import dev.abhishekan.pulse.core.ui.message
import dev.abhishekan.pulse.core.ui.R as CoreUiR

private const val MAX_STEPS = 100_000

/**
 * Quest goals editor in a [PulseBottomSheet], matching the web's phone layout: three quest
 * toggles, then step and sleep targets that switch their quest off when left blank.
 */
@Composable
internal fun QuestGoalsSheet(
    view: QuestSettingsView,
    state: QuestUiState,
    onSave: (QuestSettings) -> Unit,
    onClose: () -> Unit,
    onWorkoutDays: () -> Unit,
    onMealPlan: () -> Unit,
) {
    val settings = view.settings
    var gym by rememberSaveable { mutableStateOf(settings.gymWorkout) }
    var rings by rememberSaveable { mutableStateOf(settings.activityRings) }
    var meals by rememberSaveable { mutableStateOf(settings.dailyMeals) }
    var steps by rememberSaveable { mutableStateOf(settings.stepTarget?.toString().orEmpty()) }
    var sleep by rememberSaveable { mutableStateOf(settings.sleepMinutes?.let(::formatSleepGoal).orEmpty()) }
    val stepValue = steps.trim().toIntOrNull()?.takeIf { it in 1..MAX_STEPS }
    val sleepValue = parseSleepGoal(sleep)
    val stepsInvalid = steps.isNotBlank() && stepValue == null
    val sleepInvalid = sleep.isNotBlank() && sleepValue == null
    val saving = state.saving
    val colors = PulseTheme.colors
    val leave = {
        if (!saving) onClose()
    }

    PulseBottomSheet(
        title = stringResource(R.string.pulse_quests_goals),
        onDismissRequest = leave,
        fitContent = true,
        titleTextAlign = TextAlign.Start,
        titleStyle = PulseTextStyle.Title4,
        dismissEnabled = !saving,
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(22.dp),
        ) {
            PulseText(
                stringResource(if (view.configured) R.string.pulse_quests_goals_configured else R.string.pulse_quests_goals_new),
                color = colors.textSecondary,
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val workoutLink = stringResource(R.string.pulse_quests_goal_workout_link)
                val workoutMessage =
                    stringResource(
                        if (view.hasWorkoutDays) R.string.pulse_quests_goal_workout_ready else R.string.pulse_quests_goal_workout_missing,
                    )
                QuestGoalToggle(
                    R.drawable.quest_dumbbell,
                    stringResource(R.string.pulse_quests_goal_workout),
                    questLinkText("$workoutMessage $workoutLink", workoutLink) {
                        if (!saving) {
                            onClose()
                            onWorkoutDays()
                        }
                    },
                    gym,
                    !saving,
                ) { gym = it }
                QuestGoalToggle(
                    R.drawable.quest_target,
                    stringResource(R.string.pulse_quests_goal_rings),
                    AnnotatedString(stringResource(R.string.pulse_quests_goal_rings_description)),
                    rings,
                    !saving,
                ) { rings = it }
                val mealLink = stringResource(R.string.pulse_quests_goal_meals_link)
                QuestGoalToggle(
                    R.drawable.quest_utensils,
                    stringResource(R.string.pulse_quests_goal_meals),
                    questLinkText(stringResource(R.string.pulse_quests_goal_meals_description, mealLink), mealLink) {
                        if (!saving) {
                            onClose()
                            onMealPlan()
                        }
                    },
                    meals,
                    !saving,
                ) { meals = it }
            }

            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                PulseText(
                    stringResource(R.string.pulse_quests_goal_blank_hint),
                    style = PulseTextStyle.BodyBaseStrong,
                    color = colors.textSecondary,
                )
                BoxWithConstraints {
                    val stepsField: @Composable (Modifier) -> Unit = {
                        QuestTargetField(
                            R.drawable.quest_footprints,
                            stringResource(R.string.pulse_quests_goal_steps),
                            steps,
                            { value -> steps = value.filter(Char::isDigit).take(6) },
                            if (stepsInvalid) R.string.pulse_quests_step_error else null,
                            !saving,
                            KeyboardType.Number,
                            it,
                        )
                    }
                    val sleepField: @Composable (Modifier) -> Unit = {
                        QuestTargetField(
                            R.drawable.quest_bed,
                            stringResource(R.string.pulse_quests_goal_sleep),
                            sleep,
                            { value -> sleep = value.take(5) },
                            if (sleepInvalid) R.string.pulse_quests_sleep_error else null,
                            !saving,
                            KeyboardType.Text,
                            it,
                            placeholder = stringResource(R.string.pulse_quests_goal_sleep_placeholder),
                            accessibilityHint = stringResource(R.string.pulse_quests_sleep_hint),
                        )
                    }
                    if (maxWidth >= 480.dp) {
                        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            stepsField(Modifier.weight(1f))
                            sleepField(Modifier.weight(1f))
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                            stepsField(Modifier.fillMaxWidth())
                            sleepField(Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            state.saveFailure?.let {
                PulseText(
                    it.message,
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = PulseTextStyle.BodySmall,
                    color = colors.error,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                PulseButton(
                    stringResource(CoreUiR.string.pulse_ui_cancel),
                    leave,
                    Modifier.weight(1f).heightIn(min = 54.dp),
                    enabled = !saving,
                    variant = PulseButtonVariant.Outline,
                )
                PulseButton(
                    stringResource(R.string.pulse_quests_save_goals),
                    { onSave(QuestSettings(gym, stepValue, rings, sleepValue, meals)) },
                    Modifier.weight(1f).heightIn(min = 54.dp),
                    enabled = !stepsInvalid && !sleepInvalid,
                    loading = saving,
                )
            }
        }
    }
}

@Composable
private fun QuestGoalToggle(
    @DrawableRes icon: Int,
    title: String,
    description: AnnotatedString,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val colors = PulseTheme.colors
    val palette = questColors
    val shape = QuestShapes.tile
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(if (checked) palette.accent.copy(alpha = 0.08f).compositeOver(colors.surfaceMuted) else colors.surfaceMuted)
            .border(1.5.dp, if (checked) palette.accent.copy(alpha = 0.55f) else Color.Transparent, shape)
            .toggleable(checked, enabled = enabled, role = Role.Checkbox, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            Modifier.size(44.dp).background(colors.surface, RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center,
        ) { QuestIcon(icon, palette.blue) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PulseText(title, style = PulseTextStyle.BodyBaseStrong)
            PulseText(description, style = PulseTextStyle.BodySmall.textStyle, color = colors.textSecondary)
        }
        QuestCheck(checked, checkedFill = QuestCheckFill.Gradient)
    }
}

@Composable
private fun QuestTargetField(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    onValueChange: (String) -> Unit,
    error: Int?,
    enabled: Boolean,
    keyboardType: KeyboardType,
    modifier: Modifier,
    placeholder: String? = null,
    accessibilityHint: String? = null,
) {
    val palette = questColors
    val off = value.isBlank()
    Column(modifier) {
        PulseTextField(
            value,
            onValueChange,
            label,
            Modifier.fillMaxWidth(),
            enabled = enabled,
            error = error?.let { UiText.Resource(it) },
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
            leadingIcon = { QuestIcon(icon, palette.blue, size = 18.dp) },
            placeholder = placeholder?.let { { PulseText(it) } },
            supportingText = {
                PulseText(
                    stringResource(if (off) R.string.pulse_quests_goal_off else R.string.pulse_quests_goal_on),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    style = PulseTextStyle.BodyExtraSmallStrong,
                    color = if (off) PulseTheme.colors.textSecondary else palette.green,
                )
            },
            labelAbove = true,
            accessibilityLabel = listOfNotNull(label, accessibilityHint).joinToString(". "),
        )
    }
}

private val sleepGoalPattern = Regex("""([0-9]{1,2})(?::([0-5][0-9]))?""")

/** Minutes for "8" or "7:30", from 0:01 to 24:00; null when blank or invalid. */
internal fun parseSleepGoal(input: String): Int? {
    val match = sleepGoalPattern.matchEntire(input.trim()) ?: return null
    val minutes = match.groupValues[1].toInt() * 60 + (match.groupValues[2].toIntOrNull() ?: 0)
    return minutes.takeIf { it in 1..1440 }
}

private fun formatSleepGoal(minutes: Int): String {
    val remainder = minutes % 60
    return if (remainder == 0) (minutes / 60).toString() else "${minutes / 60}:${remainder.toString().padStart(2, '0')}"
}
