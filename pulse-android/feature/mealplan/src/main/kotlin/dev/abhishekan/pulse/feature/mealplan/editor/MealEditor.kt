package dev.abhishekan.pulse.feature.mealplan.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.MealRecipePage
import dev.abhishekan.pulse.core.domain.model.MealTime
import dev.abhishekan.pulse.core.domain.model.Outcome
import dev.abhishekan.pulse.core.domain.model.UserTimeZone
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.UiText
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonVariant
import dev.abhishekan.pulse.core.ui.components.PulseCard
import dev.abhishekan.pulse.core.ui.components.PulseDatePickerDialog
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextField
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.feature.mealplan.R
import dev.abhishekan.pulse.feature.mealplan.shared.mealDate
import java.time.LocalDate
import dev.abhishekan.pulse.core.ui.R as CoreUiR

@Composable
internal fun MealEditor(
    draft: MealDraft,
    times: List<MealTime>,
    busy: Boolean,
    error: UiText?,
    onUpdate: (MealDraft) -> Unit,
    onSave: () -> Unit,
    flat: Boolean = false,
    searchRecipes: (suspend (String, Int) -> Outcome<MealRecipePage>)? = null,
) {
    var datePicker by rememberSaveable { mutableStateOf(false) }
    var recipePicker by rememberSaveable { mutableStateOf(false) }
    val focus = LocalFocusManager.current
    val content: @Composable ColumnScope.() -> Unit = {
        MealEditorHeader()
        Spacer(Modifier.height(8.dp))
        PulseTextField(
            draft.name,
            {
                onUpdate(draft.copy(name = it, recipeId = null))
            },
            stringResource(R.string.pulse_mealplan_meal_name),
            Modifier.fillMaxWidth(),
            enabled = !busy,
            error = error,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions =
                KeyboardActions(onDone = {
                    focus.clearFocus()
                    onSave()
                }),
            trailingIcon = { Icon(painterResource(R.drawable.meal_edit), null, Modifier.size(20.dp)) },
        )
        if (draft.id == null && searchRecipes != null) {
            PulseButton(
                text =
                    stringResource(
                        if (draft.recipeId == null) {
                            R.string.pulse_mealplan_recipe_catalog
                        } else {
                            R.string.pulse_mealplan_change_recipe
                        },
                    ),
                onClick = {
                    focus.clearFocus()
                    recipePicker = true
                },
                variant = PulseButtonVariant.Secondary,
                enabled = !busy,
            )
        }
        if (draft.name.isEmpty()) {
            PulseText(
                stringResource(R.string.pulse_mealplan_name_example),
                style = PulseTextStyle.BodySmall,
                color = PulseTheme.colors.textSecondary,
            )
        }
        Spacer(Modifier.height(8.dp))
        PulseText(stringResource(R.string.pulse_mealplan_meal_date), style = PulseTextStyle.BodySmallStrong)
        val locale = LocalLocale.current.platformLocale
        val formattedDate = runCatching { LocalDate.parse(draft.date).format(mealDate.withLocale(locale)) }.getOrDefault(draft.date)
        val dateLabel = stringResource(R.string.pulse_mealplan_meal_date_1_s, formattedDate)
        PulseButton(
            text = formattedDate,
            onClick = {
                focus.clearFocus()
                datePicker = true
            },
            modifier = Modifier.fillMaxWidth().testTag("meal-date").semantics { contentDescription = dateLabel },
            enabled = !busy,
            variant = PulseButtonVariant.Secondary,
            leadingIcon = { Icon(painterResource(R.drawable.meal_date), null, Modifier.size(24.dp)) },
        )
        Spacer(Modifier.height(8.dp))
        PulseText(stringResource(R.string.pulse_mealplan_meal_time), style = PulseTextStyle.BodySmallStrong)
        MealTimeChips(times, draft.timeId, !busy) {
            focus.clearFocus()
            onUpdate(draft.copy(timeId = it.id))
        }
        if (draft.originalTimeId !=
            null
        ) {
            PulseText(
                stringResource(
                    R.string.pulse_mealplan_you_can_change_the_assigned_time_removing_it_from,
                ),
            )
        }
    }
    val modifier = Modifier.widthIn(max = PulseTokens.readingWidth).fillMaxWidth()
    if (flat) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(PulseTokens.small), content = content)
    } else {
        PulseCard(modifier, content = content)
    }
    if (recipePicker && searchRecipes != null) {
        MealRecipePicker(
            searchRecipes,
            onSelect = {
                onUpdate(draft.copy(name = it.name, recipeId = it.id))
                recipePicker = false
            },
            onDismiss = { recipePicker = false },
        )
    }
    if (datePicker) {
        PulseDatePickerDialog(
            runCatching {
                LocalDate.parse(draft.date)
            }.getOrDefault(LocalDate.now(UserTimeZone.zone)),
            {
                onUpdate(draft.copy(date = it.toString()))
                datePicker = false
            },
            { datePicker = false },
        )
    }
}

@Composable
internal fun MealEditorFooter(
    busy: Boolean,
    blocked: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    PulseFormActions(
        primary =
            PulseFormAction(
                stringResource(CoreUiR.string.pulse_ui_save),
                {
                    focus.clearFocus()
                    onSave()
                },
                enabled = !blocked,
                loading = busy,
            ),
        secondary =
            PulseFormAction(
                stringResource(CoreUiR.string.pulse_ui_cancel),
                {
                    focus.clearFocus()
                    onCancel()
                },
                enabled = !busy,
            ),
        modifier = modifier.widthIn(max = PulseTokens.readingWidth),
    )
}
