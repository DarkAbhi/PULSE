package dev.abhishekan.pulse.feature.mealplan.planner

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.MealPreferences
import dev.abhishekan.pulse.core.domain.model.MealTime
import dev.abhishekan.pulse.core.domain.model.PlannedMeal
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonStyle
import dev.abhishekan.pulse.core.ui.components.PulseCheckbox
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.feature.mealplan.R
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle

private val mealRangeTime = DateTimeFormatter.ofPattern("h:mm a")

@Composable
internal fun MealAgenda(
    date: LocalDate,
    today: LocalDate,
    meals: List<PlannedMeal>,
    enabled: Boolean,
    onEdit: (PlannedMeal) -> Unit,
    onToggle: (PlannedMeal) -> Unit,
    onDelete: (PlannedMeal) -> Unit,
    modifier: Modifier = Modifier,
    times: List<MealTime> = emptyList(),
    preferences: MealPreferences? = null,
    onAdd: ((MealTime) -> Unit)? = null,
) {
    BoxWithConstraints(modifier) {
        val columns = if (maxWidth / LocalDensity.current.fontScale >= 680.dp) 2 else 1
        val compact = maxWidth < 600.dp
        val compactCard = (maxWidth - 24.dp * (columns - 1)) / columns < 400.dp || LocalDensity.current.fontScale > 1.3f
        val mealsByTime = meals.groupBy(PlannedMeal::timeId)
        val visibleTimes = times.filter { preferences?.allows(it) != false || !mealsByTime[it.id].isNullOrEmpty() }
        val timeIds = visibleTimes.map(MealTime::id).toSet()
        val slots =
            visibleTimes.map { MealAgendaSlot(it, mealsByTime[it.id].orEmpty()) } +
                meals
                    .filter { it.timeId !in timeIds }
                    .sortedWith(compareBy<PlannedMeal> { it.start == null }.thenBy { it.start }.thenBy { it.id })
                    .groupBy { Triple(it.timeId, it.start, it.end) }
                    .values
                    .map { MealAgendaSlot(null, it) }
        Column(verticalArrangement = Arrangement.spacedBy(24.dp)) {
            if (slots.isEmpty()) {
                Column(
                    Modifier.fillMaxWidth().padding(vertical = if (compact) 8.dp else 24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Image(
                        painterResource(R.drawable.meal_empty),
                        null,
                        Modifier.widthIn(max = 560.dp).fillMaxWidth().heightIn(max = if (compact) 180.dp else 320.dp),
                        contentScale = ContentScale.Fit,
                    )
                    PulseText(
                        stringResource(if (date == today) R.string.pulse_mealplan_empty_today else R.string.pulse_mealplan_empty_day),
                        Modifier.fillMaxWidth().semantics { heading() },
                        style = if (compact) PulseTextStyle.Title2 else PulseTextStyle.Title2,
                        textAlign = TextAlign.Center,
                    )
                    PulseText(
                        stringResource(R.string.pulse_mealplan_empty_help),
                        Modifier.fillMaxWidth(),
                        style = PulseTextStyle.BodyBase,
                        color = PulseTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                val locale = LocalLocale.current.platformLocale
                Column(verticalArrangement = Arrangement.spacedBy(PulseTheme.spacing.tiny)) {
                    PulseText(
                        date.dayOfWeek.getDisplayName(TextStyle.FULL, locale),
                        Modifier.semantics { heading() },
                        style = PulseTextStyle.Title2,
                    )
                    val emptyLabel = if (date == today) R.string.pulse_mealplan_empty_today else R.string.pulse_mealplan_empty_day
                    PulseText(
                        if (meals.isEmpty()) {
                            stringResource(emptyLabel)
                        } else {
                            stringResource(R.string.pulse_mealplan_meals_eaten, meals.count(PlannedMeal::consumed), meals.size)
                        },
                        color = PulseTheme.colors.textSecondary,
                    )
                }
                slots.chunked(columns).forEach { row ->
                    Row(
                        Modifier.fillMaxWidth().then(if (columns == 2) Modifier.height(IntrinsicSize.Min) else Modifier),
                        horizontalArrangement = Arrangement.spacedBy(24.dp),
                    ) {
                        row.forEach { slot ->
                            val time = slot.time
                            val add =
                                if (time != null && preferences?.allows(time) != false && onAdd != null) {
                                    { onAdd(time) }
                                } else {
                                    null
                                }
                            MealIllustratedCard(
                                slot,
                                add,
                                compactCard,
                                enabled,
                                onEdit,
                                onToggle,
                                onDelete,
                                Modifier.weight(1f).then(if (columns == 2) Modifier.fillMaxHeight() else Modifier),
                            )
                        }
                        if (row.size < columns) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

private data class MealAgendaSlot(
    val time: MealTime?,
    val meals: List<PlannedMeal>,
)

@Composable
private fun MealIllustratedCard(
    slot: MealAgendaSlot,
    add: (() -> Unit)?,
    compact: Boolean,
    enabled: Boolean,
    edit: (PlannedMeal) -> Unit,
    toggle: (PlannedMeal) -> Unit,
    delete: (PlannedMeal) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PulseTheme.colors
    val timeFormat = mealRangeTime.withLocale(LocalLocale.current.platformLocale)
    val meals = slot.meals
    val meal = meals.firstOrNull()
    val start = slot.time?.start ?: meal?.start
    val end = slot.time?.end ?: meal?.end
    val name = slot.time?.name ?: meal?.timeName ?: stringResource(R.string.pulse_mealplan_other_meals)
    val hour = start?.hour
    val artwork =
        when {
            hour == null -> R.drawable.meal_lunch
            hour < 11 -> R.drawable.meal_breakfast
            hour < 15 -> R.drawable.meal_lunch
            hour < 19 -> R.drawable.meal_snack
            else -> R.drawable.meal_dinner
        }
    val tint =
        when (artwork) {
            R.drawable.meal_breakfast -> colors.primary
            R.drawable.meal_snack -> colors.sage
            R.drawable.meal_dinner -> colors.lavender
            else -> colors.coral
        }
    Surface(
        modifier.testTag(meal?.let { "meal-card-${it.id}" } ?: "meal-slot-${slot.time?.id}"),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(listOf(tint.copy(alpha = 0.14f), Color.Transparent)),
                ).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (LocalDensity.current.fontScale <= 1.5f) {
                Image(painterResource(artwork), null, Modifier.size(if (compact) 80.dp else 132.dp), contentScale = ContentScale.Fit)
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PulseText(name, style = PulseTextStyle.Title4)
                if (start != null && end != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(painterResource(R.drawable.meal_clock), null, Modifier.size(16.dp), tint = colors.textSecondary)
                        PulseText(
                            stringResource(
                                if (end <
                                    start
                                ) {
                                    R.string.pulse_mealplan_overnight_time_range
                                } else {
                                    R.string.pulse_mealplan_time_range
                                },
                                start.format(timeFormat),
                                end.format(timeFormat),
                            ),
                            style = PulseTextStyle.BodySmall,
                            color = colors.textSecondary,
                        )
                    }
                }
                if (meals.isEmpty()) {
                    PulseText(
                        stringResource(R.string.pulse_mealplan_nothing_planned),
                        style = PulseTextStyle.BodySmall,
                        color = colors.textSecondary,
                    )
                }
                meals.forEach { item ->
                    val consumptionLabel =
                        stringResource(
                            R.string.pulse_mealplan_meal_consumption_label,
                            stringResource(if (item.consumed) R.string.pulse_mealplan_consumed else R.string.pulse_mealplan_planned),
                            item.name,
                        )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        PulseCheckbox(
                            item.consumed,
                            { toggle(item) },
                            item.name,
                            Modifier.weight(1f).semantics { contentDescription = consumptionLabel },
                            enabled = enabled,
                        )
                        PulseButton(
                            stringResource(R.string.pulse_mealplan_edit_1_s, item.name),
                            { edit(item) },
                            Modifier
                                .background(colors.surfaceMuted.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .border(1.dp, colors.border.copy(alpha = 0.5f), RoundedCornerShape(12.dp)),
                            enabled = enabled,
                            style = PulseButtonStyle.Icon,
                        ) {
                            Icon(painterResource(R.drawable.meal_edit), null)
                        }
                        PulseButton(
                            stringResource(R.string.pulse_mealplan_delete_1_s, item.name),
                            { delete(item) },
                            enabled = enabled,
                            style = PulseButtonStyle.Icon,
                        ) {
                            Icon(painterResource(R.drawable.meal_delete), null, tint = colors.error)
                        }
                    }
                }
                if (add != null) {
                    PulseButton(
                        stringResource(R.string.pulse_mealplan_add_to_slot, name),
                        add,
                        enabled = enabled,
                        style = PulseButtonStyle.Text,
                    )
                }
            }
        }
    }
}
