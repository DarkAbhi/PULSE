package dev.abhishekan.pulse.feature.mealplan.planner

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.MealTime
import dev.abhishekan.pulse.core.domain.model.PlannedMeal
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.PulseWindowSize
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonStyle
import dev.abhishekan.pulse.core.ui.components.PulseDatePickerDialog
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.pulseWindowSize
import dev.abhishekan.pulse.feature.mealplan.R
import dev.abhishekan.pulse.feature.mealplan.shared.mealDate
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit

// The edge heading toward the new day leads and the other trails, so the pill stretches as it travels.
private val pillLead = spring<Float>(dampingRatio = 0.8f, stiffness = Spring.StiffnessMedium)
private val pillTrail = spring<Float>(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow)

private enum class CalendarMealSlot(
    val tint: Color,
) {
    Breakfast(Color(0xFFFFC83D)),
    Lunch(Color(0xFFF0603A)),
    EveningSnack(Color(0xFFD91CAB)),
    Dinner(Color(0xFF5B2CE0)),
    Custom(Color(0xFF3E59BC)),
}

private fun MealTime.calendarSlot(): CalendarMealSlot =
    if (!isDefault) {
        CalendarMealSlot.Custom
    } else {
        when (name) {
            "Breakfast" -> CalendarMealSlot.Breakfast
            "Lunch" -> CalendarMealSlot.Lunch
            "Evening Snacks" -> CalendarMealSlot.EveningSnack
            "Dinner" -> CalendarMealSlot.Dinner
            else -> CalendarMealSlot.Custom
        }
    }

private val firstMealWeek = LocalDate.of(1, 1, 1)
private val mealWeekCount = ChronoUnit.WEEKS.between(firstMealWeek, LocalDate.of(9999, 12, 31).minusDays(6)).toInt() + 1

@Composable
internal fun MealCalendar(
    week: LocalDate,
    selected: LocalDate,
    today: LocalDate,
    enabled: Boolean,
    previous: () -> Unit,
    next: () -> Unit,
    select: (LocalDate) -> Unit,
    jumpToToday: () -> Unit,
    onPreferences: (() -> Unit)? = null,
    meals: List<PlannedMeal> = emptyList(),
    times: List<MealTime> = emptyList(),
) {
    val colors = PulseTheme.colors
    val mealsByDay = remember(meals) { meals.groupBy(PlannedMeal::date) }
    val slotsByTime = remember(times) { times.associate { it.id to it.calendarSlot() } }
    val calendarSlots =
        remember(meals, slotsByTime) {
            CalendarMealSlot.entries.filter {
                it != CalendarMealSlot.Custom ||
                    meals.any { meal ->
                        (slotsByTime[meal.timeId] ?: CalendarMealSlot.Custom) == CalendarMealSlot.Custom
                    }
            }
        }
    var pickingDate by rememberSaveable { mutableStateOf(false) }
    val locale = LocalLocale.current.platformLocale
    val weekStartFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMM", locale) }
    val weekEndFormat = remember(locale) { DateTimeFormatter.ofPattern("d MMM yyyy", locale) }
    val accessibleDateFormat = remember(locale) { mealDate.withLocale(locale) }
    val weekPage = ChronoUnit.WEEKS.between(firstMealWeek, week).toInt()
    // The selected date already survives recreation. Start on its week even if a swipe was interrupted.
    val pager = remember { PagerState(currentPage = weekPage) { mealWeekCount } }
    val onSelect by rememberUpdatedState(select)
    LaunchedEffect(pager, weekPage, selected, enabled) {
        if (pager.currentPage != weekPage || pager.currentPageOffsetFraction != 0f || pager.isScrollInProgress) {
            pager.scrollToPage(weekPage)
        }
        if (enabled) {
            snapshotFlow { pager.settledPage }.collect { page ->
                if (page != weekPage) onSelect(selected.plusWeeks((page - weekPage).toLong()))
            }
        }
    }
    val weekButton = Modifier.background(colors.surface, CircleShape).border(1.dp, colors.border, CircleShape)
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val compact = pulseWindowSize(maxWidth) == PulseWindowSize.Compact
        val fontScale = LocalDensity.current.fontScale.coerceAtLeast(1f)
        val calendarWidth = minOf(maxWidth, if (compact) 476.dp else 680.dp)
        val daySpacing = if (compact) 4.dp else 12.dp
        val dayWidth =
            with(LocalDensity.current) {
                val available = (calendarWidth.roundToPx() - 6 * daySpacing.roundToPx()).coerceAtLeast(0)
                minOf(if (compact) 48.dp * fontScale else 80.dp, (available / 7).toDp())
            }
        val weekdayStyle = if (dayWidth < 36.dp * fontScale) TextStyle.NARROW else TextStyle.SHORT
        val dayNumberStyle =
            when {
                dayWidth < 32.dp * fontScale -> PulseTextStyle.BodySmall
                compact -> PulseTextStyle.Title5
                else -> PulseTextStyle.Title4
            }
        val wide = maxWidth / LocalDensity.current.fontScale >= 840.dp
        Column(
            Modifier.fillMaxWidth().padding(vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                Modifier.widthIn(max = 680.dp).fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = if (wide) colors.background else colors.surface.copy(alpha = 0.6f),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(if (wide) 0.dp else 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.width(PulseTokens.target)) {
                        if (selected != today) {
                            PulseButton(
                                stringResource(R.string.pulse_mealplan_today_label),
                                jumpToToday,
                                weekButton,
                                enabled = enabled,
                                style = PulseButtonStyle.Icon,
                            ) {
                                Icon(painterResource(R.drawable.meal_today), null, Modifier.size(20.dp))
                            }
                        }
                    }
                    PulseButton(
                        stringResource(R.string.pulse_mealplan_previous_week),
                        previous,
                        weekButton,
                        enabled = enabled,
                        style = PulseButtonStyle.Icon,
                    ) {
                        Icon(painterResource(R.drawable.meal_next), null, Modifier.rotate(180f))
                    }
                    PulseButton(
                        text =
                            stringResource(
                                R.string.pulse_mealplan_week_range,
                                week.format(weekStartFormat),
                                week.plusDays(6).format(weekEndFormat),
                            ),
                        onClick = { pickingDate = true },
                        modifier = Modifier.weight(1f).heightIn(min = PulseTokens.target),
                        enabled = enabled,
                        style = PulseButtonStyle.Text,
                        contentPadding = PaddingValues(vertical = PulseTokens.tiny),
                        textAlign = TextAlign.Center,
                    )
                    PulseButton(
                        stringResource(R.string.pulse_mealplan_next_week),
                        next,
                        weekButton,
                        enabled = enabled,
                        style = PulseButtonStyle.Icon,
                    ) {
                        Icon(painterResource(R.drawable.meal_next), null)
                    }
                    Box(Modifier.width(PulseTokens.target)) {
                        onPreferences?.let { openPreferences ->
                            PulseButton(
                                stringResource(R.string.meal_setup_preferences),
                                openPreferences,
                                weekButton,
                                style = PulseButtonStyle.Icon,
                            ) {
                                Icon(painterResource(R.drawable.meal_preferences), null, tint = colors.action)
                            }
                        }
                    }
                }
            }
            HorizontalPager(
                state = pager,
                modifier = Modifier.width(calendarWidth).testTag("meal-week-pager"),
                userScrollEnabled = enabled,
            ) { page ->
                val pageWeek = firstMealWeek.plusWeeks(page.toLong())
                val selectedIndex =
                    ChronoUnit.DAYS
                        .between(pageWeek, selected)
                        .toInt()
                        .takeIf { it in 0..6 }
                // Edges are in day-index units. A week that gains the selection starts with the pill in place;
                // a change of day within the week slides it.
                val pillStart = remember(selectedIndex != null) { Animatable((selectedIndex ?: 0).toFloat()) }
                val pillEnd = remember(selectedIndex != null) { Animatable((selectedIndex ?: 0).toFloat()) }
                LaunchedEffect(pillStart, selectedIndex) {
                    val target = selectedIndex?.toFloat() ?: return@LaunchedEffect
                    val forward = target >= pillStart.value
                    coroutineScope {
                        launch { pillStart.animateTo(target, if (forward) pillTrail else pillLead) }
                        launch { pillEnd.animateTo(target, if (forward) pillLead else pillTrail) }
                    }
                }
                val dayShape = if (compact) 12.dp else 20.dp
                Row(
                    Modifier.fillMaxWidth().drawBehind {
                        val cell = dayWidth.roundToPx().toFloat()
                        val stride = cell + daySpacing.roundToPx()
                        val first = (size.width - (7 * cell + 6 * daySpacing.roundToPx())) / 2
                        val radius = CornerRadius(dayShape.toPx())
                        val stroke = 1.dp.toPx()

                        fun x(
                            index: Float,
                            width: Float,
                        ) = if (layoutDirection == LayoutDirection.Rtl) {
                            size.width - first - index * stride - width
                        } else {
                            first + index * stride
                        }
                        repeat(7) { index ->
                            val topLeft = Offset(x(index.toFloat(), cell), 0f)
                            drawRoundRect(colors.surface, topLeft, Size(cell, size.height), radius)
                            drawRoundRect(
                                colors.border,
                                topLeft + Offset(stroke / 2, stroke / 2),
                                Size(cell - stroke, size.height - stroke),
                                CornerRadius(radius.x - stroke / 2),
                                Stroke(stroke),
                            )
                        }
                        if (selectedIndex != null) {
                            val start = minOf(pillStart.value, pillEnd.value)
                            val width = (maxOf(pillStart.value, pillEnd.value) - start) * stride + cell
                            drawRoundRect(colors.primary, Offset(x(start, width), 0f), Size(width, size.height), radius)
                        }
                    },
                    horizontalArrangement = Arrangement.spacedBy(daySpacing, Alignment.CenterHorizontally),
                ) {
                    repeat(7) { offset ->
                        val day = pageWeek.plusDays(offset.toLong())
                        val active = day == selected
                        val activeness by animateFloatAsState(
                            if (active) 1f else 0f,
                            spring(stiffness = Spring.StiffnessMediumLow),
                            label = "meal day selection",
                        )
                        val dayMeals = mealsByDay[day].orEmpty()
                        val plannedSlots = dayMeals.map { slotsByTime[it.timeId] ?: CalendarMealSlot.Custom }.toSet()
                        val dateDescription =
                            if (day == today) {
                                stringResource(R.string.pulse_mealplan_today_date_description, day.format(accessibleDateFormat))
                            } else {
                                day.format(accessibleDateFormat)
                            }
                        val description =
                            if (dayMeals.isEmpty()) {
                                dateDescription
                            } else {
                                pluralStringResource(
                                    R.plurals.pulse_mealplan_day_with_meals,
                                    dayMeals.size,
                                    dateDescription,
                                    dayMeals.size,
                                )
                            }
                        Surface(
                            onClick = { select(day) },
                            modifier =
                                Modifier.width(dayWidth).semantics {
                                    this.selected = active
                                    contentDescription = description
                                },
                            enabled = enabled && page == weekPage,
                            // The row draws the day backgrounds and the sliding selection pill behind these cells.
                            shape = RoundedCornerShape(dayShape),
                            color = Color.Transparent,
                            contentColor = lerp(colors.textPrimary, colors.onPrimary, activeness),
                        ) {
                            Column(
                                Modifier.padding(vertical = if (compact) 8.dp else 12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                PulseText(
                                    day.dayOfWeek.getDisplayName(weekdayStyle, locale),
                                    style = if (compact) PulseTextStyle.BodyExtraSmall else PulseTextStyle.BodySmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                PulseText(
                                    day.dayOfMonth.toString(),
                                    style = dayNumberStyle,
                                    maxLines = 1,
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                    calendarSlots.forEach { slot ->
                                        val alpha = if (slot in plannedSlots) 1f else 0.22f
                                        val dotColor =
                                            lerp(slot.tint.copy(alpha = alpha), colors.onPrimary.copy(alpha = alpha), activeness)
                                        Box(Modifier.size(3.dp).background(dotColor, CircleShape))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
    if (pickingDate && enabled) {
        PulseDatePickerDialog(selected, {
            select(it)
            pickingDate = false
        }, { pickingDate = false })
    }
}
