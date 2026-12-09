package dev.abhishekan.pulse.feature.quests

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.DailyQuest
import dev.abhishekan.pulse.core.domain.model.QuestDay
import dev.abhishekan.pulse.core.domain.model.QuestOverview
import dev.abhishekan.pulse.core.domain.model.QuestProgress
import dev.abhishekan.pulse.core.ui.PulseBrandColors
import dev.abhishekan.pulse.core.ui.PulseElevation
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonStyle
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.components.textStyle
import java.text.NumberFormat
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.TextStyle
import kotlin.math.roundToInt

@Composable
internal fun rememberQuestNumberFormat(): NumberFormat {
    val locale = LocalLocale.current.platformLocale
    return remember(locale) { NumberFormat.getIntegerInstance(locale) }
}

@Composable
internal fun QuestIcon(
    @DrawableRes icon: Int,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
) {
    Icon(painterResource(icon), null, modifier.size(size), tint = tint)
}

/** Web `PanelHeading`: a soft accent icon tile beside the panel title and subtitle. */
@Composable
internal fun QuestPanelHeading(
    @DrawableRes icon: Int,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val quest = questColors
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            Modifier.size(44.dp).background(quest.accent.copy(alpha = 0.14f), QuestShapes.iconTile),
            contentAlignment = Alignment.Center,
        ) { QuestIcon(icon, quest.blue) }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PulseText(title, Modifier.semantics { heading() }, style = PulseTextStyle.Title2)
            PulseText(subtitle, style = PulseTextStyle.BodySmall, color = PulseTheme.colors.textSecondary)
        }
    }
}

// region Streak

private val StreakGlow = Color(0xFFFF9B3D)

@Composable
internal fun QuestStreak(
    streak: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val ink = PulseBrandColors.onGold
    val shape = PulseTheme.shapes.card
    val padding = if (compact) 16.dp else 24.dp
    val number = rememberQuestNumberFormat()
    Row(
        modifier
            .heightIn(min = 210.dp)
            .shadow(PulseElevation.card, shape, ambientColor = StreakGlow, spotColor = StreakGlow)
            .clip(shape)
            .background(QuestGoldGradient)
            .padding(padding)
            .semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            Modifier.weight(1f).heightIn(min = 210.dp - padding * 2),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PulseText(
                    stringResource(R.string.pulse_quests_streak),
                    Modifier.semantics { heading() },
                    style = PulseTextStyle.BodyBaseStrong,
                    color = ink,
                )
                PulseText(
                    pluralStringResource(R.plurals.pulse_quests_days, streak, number.format(streak)),
                    style = if (compact) PulseTextStyle.Title2 else PulseTextStyle.Title1,
                    color = ink,
                )
            }
            PulseText(
                stringResource(R.string.pulse_quests_streak_description),
                Modifier.widthIn(max = 180.dp).padding(top = 14.dp),
                style = PulseTextStyle.BodyBaseStrong,
                color = ink,
            )
        }
        FloatingMedal(Modifier.width(if (compact) 92.dp else 112.dp))
    }
}

@Composable
private fun FloatingMedal(modifier: Modifier) {
    // Web `quest-medal-float`: a 6px bob over five seconds, still when animations are off.
    val motionScale = rememberCoroutineScope().coroutineContext[MotionDurationScale]
    val transition = rememberInfiniteTransition(label = "Streak medal")
    val float by transition.animateFloat(
        initialValue = 0f,
        targetValue = -6f,
        animationSpec = infiniteRepeatable(tween(2_500, easing = CubicBezierEasing(0.42f, 0f, 0.58f, 1f)), RepeatMode.Reverse),
        label = "Medal float",
    )
    Image(
        painterResource(R.drawable.quest_streak_medal),
        contentDescription = null,
        modifier =
            modifier.aspectRatio(120f / 140f).graphicsLayer {
                translationY = if (motionScale?.scaleFactor == 0f) 0f else float.dp.toPx()
            },
    )
}

// endregion

// region Week

@Composable
internal fun QuestWeek(
    overview: QuestOverview,
    loading: Boolean,
    compact: Boolean,
    onWeek: (java.time.LocalDate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val title =
        if (overview.nextWeek == null || overview.week.isEmpty()) {
            stringResource(R.string.pulse_quests_week)
        } else {
            val start = overview.week.first().date
            val end = overview.week.last().date
            val pattern =
                android.text.format.DateFormat
                    .getBestDateTimePattern(locale, "MMMd")
            val format = DateTimeFormatter.ofPattern(pattern, locale)
            val endLabel =
                if (start.month == end.month && pattern.trimStart().startsWith("M")) {
                    end.dayOfMonth.toString()
                } else {
                    end.format(format)
                }
            stringResource(R.string.pulse_quests_week_range, start.format(format), endLabel)
        }
    val muted = PulseTheme.colors.textSecondary
    QuestPanel(compact, modifier) {
        Row(Modifier.fillMaxWidth().heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically) {
            PulseText(title, Modifier.weight(1f).semantics { heading() }, style = PulseTextStyle.Title2)
            Row(Modifier.offset(x = 8.dp)) {
                PulseButton(
                    stringResource(R.string.pulse_quests_previous_week),
                    { overview.previousWeek?.let(onWeek) },
                    Modifier.weekArrowAlpha(overview.previousWeek != null),
                    enabled = overview.previousWeek != null && !loading,
                    style = PulseButtonStyle.Icon,
                    icon = { QuestIcon(R.drawable.quest_chevron_left, muted) },
                )
                PulseButton(
                    stringResource(R.string.pulse_quests_next_week),
                    { overview.nextWeek?.let(onWeek) },
                    Modifier.weekArrowAlpha(overview.nextWeek != null),
                    enabled = overview.nextWeek != null && !loading,
                    style = PulseButtonStyle.Icon,
                    icon = { QuestIcon(R.drawable.quest_chevron_right, muted) },
                )
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)) {
            overview.week.forEach { day -> QuestWeekDay(day, overview.today, Modifier.weight(1f)) }
        }
    }
}

private fun Modifier.weekArrowAlpha(available: Boolean) = if (available) this else graphicsLayer { alpha = 0.35f }

@Composable
private fun QuestWeekDay(
    day: QuestDay,
    today: java.time.LocalDate,
    modifier: Modifier,
) {
    val colors = PulseTheme.colors
    val quest = questColors
    val locale = LocalLocale.current.platformLocale
    val isToday = day.date == today
    val status =
        stringResource(
            when (day.status) {
                "complete" -> R.string.pulse_quests_day_complete
                "pending" -> R.string.pulse_quests_day_pending
                "missed" -> R.string.pulse_quests_day_missed
                "rest" -> R.string.pulse_quests_day_rest
                "future" -> R.string.pulse_quests_day_future
                else -> R.string.pulse_quests_day_unavailable
            },
        )
    val date = day.date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))
    val description =
        if (day.total > 0) {
            stringResource(R.string.pulse_quests_day_status_count, date, status, day.completed, day.total)
        } else {
            stringResource(R.string.pulse_quests_day_status, date, status)
        }
    val todayLabel = stringResource(R.string.pulse_quests_today)
    Column(
        modifier.clearAndSetSemantics {
            contentDescription = description
            if (isToday) stateDescription = todayLabel
        },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PulseText(
            day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, locale),
            style = PulseTextStyle.BodySmallStrong,
            color = colors.textSecondary,
            maxLines = 1,
        )
        Box(Modifier.fillMaxWidth().widthIn(max = 60.dp).aspectRatio(1f)) {
            val tile =
                if (isToday) {
                    Modifier
                        .shadow(6.dp, QuestShapes.day, ambientColor = PulseBrandColors.purple, spotColor = PulseBrandColors.purple)
                        .background(QuestGradient, QuestShapes.day)
                } else {
                    Modifier.background(colors.chip, QuestShapes.day)
                }
            Box(Modifier.fillMaxSize().then(tile).padding(bottom = 4.dp), contentAlignment = Alignment.Center) {
                PulseText(
                    day.date.dayOfMonth.toString(),
                    style = PulseTextStyle.BodyBaseStrong,
                    color =
                        when {
                            isToday -> Color.White
                            day.date < today -> colors.textSecondary
                            else -> colors.textPrimary
                        },
                    maxLines = 1,
                )
                if (day.completed > 0) {
                    Box(
                        Modifier
                            .align(Alignment.BottomCenter)
                            .size(6.dp)
                            .background(if (isToday) Color.White else quest.green, CircleShape),
                    )
                }
            }
            if (day.status == "complete") {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .offset(4.dp, (-4).dp)
                        .size(14.dp)
                        .background(colors.surface, CircleShape)
                        .padding(2.dp)
                        .background(quest.gold, CircleShape),
                )
            }
        }
    }
}

// endregion

// region Today's XP

@Composable
internal fun QuestTodayXp(
    progress: QuestProgress,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PulseTheme.colors
    val number = rememberQuestNumberFormat()
    val title = stringResource(R.string.pulse_quests_today_xp)
    QuestPanel(compact, modifier) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            QuestLevelBadge(progress.level)
            Column(Modifier.weight(1f)) {
                PulseText(
                    title,
                    Modifier.semantics { heading() },
                    style = PulseTextStyle.BodyBaseStrong,
                    color = colors.textSecondary,
                )
                val suffix = stringResource(R.string.pulse_quests_xp_target, number.format(progress.todayXpTarget))
                val small =
                    PulseTextStyle.BodySmallStrong.textStyle
                        .toSpanStyle()
                        .copy(color = colors.textSecondary)
                PulseText(
                    buildAnnotatedString {
                        append(number.format(progress.todayXp))
                        append(" ")
                        withStyle(small) { append(suffix) }
                    },
                    style = PulseTextStyle.Title2.textStyle,
                )
            }
        }
        if (progress.todayXpTarget > 0) {
            QuestXpTrack(
                progress.todayXp,
                progress.todayXpTarget,
                stringResource(
                    R.string.pulse_quests_xp_progress,
                    number.format(progress.todayXp),
                    number.format(progress.todayXpTarget),
                ),
            )
        }
    }
}

@Composable
private fun QuestLevelBadge(level: Int) {
    val label = stringResource(R.string.pulse_quests_level, level)
    Box(
        Modifier
            .size(92.dp)
            .clearAndSetSemantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Image(painterResource(R.drawable.quest_level_badge), null, Modifier.fillMaxSize())
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            PulseText(
                stringResource(R.string.pulse_quests_level_short),
                style = PulseTextStyle.BodyExtraSmallStrong,
                color = Color.White,
            )
            PulseText(level.toString(), style = PulseTextStyle.Title2, color = Color.White, maxLines = 1)
        }
    }
}

private val checkpoints = listOf(20, 40, 60, 80, 100)

/** Web XP bar: a gradient track with five checkpoints that light up as today's XP passes them. */
@Composable
private fun QuestXpTrack(
    xp: Int,
    target: Int,
    description: String,
) {
    val colors = PulseTheme.colors
    val quest = questColors
    val number = rememberQuestNumberFormat()
    val percent = (xp.toFloat() / target * 100f).coerceIn(0f, 100f)
    val fill by animateFloatAsState(percent / 100f, tween(500), label = "XP fill")
    Layout(
        content = {
            Box(Modifier.fillMaxWidth().height(8.dp).background(colors.chip, CircleShape)) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        .fillMaxWidth(fill)
                        .background(QuestXpGradient, CircleShape),
                )
            }
            checkpoints.forEach { checkpoint ->
                val reached = percent >= checkpoint
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        Modifier
                            .size(22.dp)
                            .then(
                                if (reached) {
                                    Modifier.background(QuestGradient, QuestShapes.checkpoint)
                                } else {
                                    Modifier
                                        .background(colors.surface, QuestShapes.checkpoint)
                                        .border(BorderStroke(2.dp, quest.border), QuestShapes.checkpoint)
                                },
                            ),
                    )
                    PulseText(
                        number.format((target * checkpoint / 100f).roundToInt()),
                        style = PulseTextStyle.BodyExtraSmallStrong,
                        color = colors.textSecondary,
                        maxLines = 1,
                    )
                }
            }
        },
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(bottom = 8.dp)
                .clearAndSetSemantics {
                    contentDescription = description
                    progressBarRangeInfo = ProgressBarRangeInfo(xp.coerceAtMost(target).toFloat(), 0f..target.toFloat())
                },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val track = measurables.first().measure(constraints.copy(minWidth = width, maxWidth = width))
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val markers = measurables.drop(1).map { it.measure(loose) }
        val markerTop = 2.dp.roundToPx()
        val trackTop = 10.dp.roundToPx()
        val height = maxOf(trackTop + track.height, markerTop + (markers.maxOfOrNull { it.height } ?: 0))
        layout(width, height) {
            track.place(0, trackTop)
            markers.forEachIndexed { index, marker ->
                val center = (width * checkpoints[index] / 100f).roundToInt()
                marker.place(center - marker.width / 2, markerTop)
            }
        }
    }
}

// endregion

// region Today's quests

@Composable
internal fun QuestDaily(
    overview: QuestOverview,
    compact: Boolean,
    loading: Boolean,
    onGoals: () -> Unit,
    onWorkoutDays: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = PulseTheme.colors
    val quests = overview.todayQuests.filter { it.content != null }
    val configured = overview.settings.configured
    QuestPanel(compact, modifier) {
        FlowRow(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(12.dp),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            QuestPanelHeading(
                R.drawable.quest_target,
                stringResource(R.string.pulse_quests_daily),
                stringResource(R.string.pulse_quests_daily_subtitle),
            )
            if (quests.isNotEmpty()) {
                PulseText(
                    stringResource(R.string.pulse_quests_completion, overview.progress.todayComplete, quests.size),
                    Modifier
                        .background(colors.chip, PulseTheme.shapes.pill)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    style = PulseTextStyle.BodySmallStrong,
                )
            }
        }
        if (quests.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quests.forEach { QuestRow(it, compact) }
            }
        } else {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(colors.surfaceMuted, QuestShapes.tile)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                PulseText(
                    stringResource(if (configured) R.string.pulse_quests_no_daily else R.string.pulse_quests_setup_message),
                    style = PulseTextStyle.BodySmall,
                    color = colors.textSecondary,
                )
                if (!configured) {
                    PulseButton(
                        stringResource(R.string.pulse_quests_set_goals),
                        onGoals,
                        enabled = !loading,
                        leadingIcon = { QuestIcon(R.drawable.quest_settings, colors.onPrimary) },
                    )
                }
            }
        }
        if (configured && overview.settings.settings.gymWorkout && !overview.settings.hasWorkoutDays) {
            val link = stringResource(R.string.pulse_quests_add_workout_days)
            val message = stringResource(R.string.pulse_quests_add_workout_days_message, link)
            PulseText(
                questLinkText(message, link, onWorkoutDays),
                style = PulseTextStyle.BodySmall.textStyle,
                color = colors.textSecondary,
            )
        }
    }
}

/** Underlines [link] inside [message] as a tappable quest-blue link, like the web `Link`s. */
@Composable
internal fun questLinkText(
    message: String,
    link: String,
    onClick: () -> Unit,
) = buildAnnotatedString {
    val styles =
        TextLinkStyles(
            SpanStyle(color = questColors.blue, fontWeight = FontWeight.Medium, textDecoration = TextDecoration.Underline),
        )
    val start = message.indexOf(link)
    if (start < 0) {
        append(message)
        return@buildAnnotatedString
    }
    append(message.substring(0, start))
    withLink(LinkAnnotation.Clickable(link, styles) { onClick() }) { append(link) }
    append(message.substring(start + link.length))
}

private class QuestContent(
    @param:StringRes val title: Int,
    @param:DrawableRes val icon: Int,
)

private val DailyQuest.content: QuestContent?
    get() =
        when (id) {
            "gym_workout" -> QuestContent(R.string.pulse_quests_workout, R.drawable.quest_dumbbell)
            "daily_steps" -> QuestContent(R.string.pulse_quests_steps, R.drawable.quest_footprints)
            "activity_rings" -> QuestContent(R.string.pulse_quests_activity_rings, R.drawable.quest_circle)
            "sleep_goal" -> QuestContent(R.string.pulse_quests_sleep, R.drawable.quest_bed_double)
            "daily_meals" -> QuestContent(R.string.pulse_quests_meals, R.drawable.quest_utensils)
            else -> null
        }

@Composable
private fun DailyQuest.description(): String {
    val number = rememberQuestNumberFormat()
    return when (id) {
        "gym_workout" -> stringResource(if (completed) R.string.pulse_quests_workout_done else R.string.pulse_quests_workout_todo)
        "daily_steps" -> stringResource(R.string.pulse_quests_steps_progress, number.format(progress), number.format(target))
        "activity_rings" -> stringResource(R.string.pulse_quests_rings_progress, progress)
        "sleep_goal" -> stringResource(R.string.pulse_quests_sleep_progress, sleepDuration(progress), sleepDuration(target))
        else -> pluralStringResource(R.plurals.pulse_quests_meals_progress, target, progress, target)
    }
}

@Composable
private fun sleepDuration(seconds: Int): String {
    val minutes = seconds / 60
    val remaining = minutes % 60
    return if (remaining == 0) {
        stringResource(R.string.pulse_quests_hours, minutes / 60)
    } else {
        stringResource(R.string.pulse_quests_hours_minutes, minutes / 60, remaining)
    }
}

@Composable
private fun QuestRow(
    quest: DailyQuest,
    compact: Boolean,
) {
    val content = quest.content ?: return
    val colors = PulseTheme.colors
    val palette = questColors
    val status = stringResource(if (quest.completed) R.string.pulse_quests_completed else R.string.pulse_quests_in_progress)
    val background =
        if (quest.completed) palette.green.copy(alpha = 0.09f).compositeOver(colors.surfaceMuted) else colors.surfaceMuted
    val border = if (quest.completed) palette.green.copy(alpha = 0.55f) else Color.Transparent
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .background(background, QuestShapes.tile)
            .border(1.dp, border, QuestShapes.tile)
            .padding(horizontal = if (compact) 12.dp else 14.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) { stateDescription = status },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 16.dp),
    ) {
        Box(
            Modifier
                .size(44.dp)
                .background(if (quest.completed) palette.green else colors.surface, QuestShapes.iconTile),
            contentAlignment = Alignment.Center,
        ) {
            QuestIcon(
                if (quest.completed) R.drawable.quest_check else content.icon,
                if (quest.completed) palette.check else palette.blue,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            PulseText(stringResource(content.title), style = PulseTextStyle.BodyBaseStrong)
            PulseText(quest.description(), style = PulseTextStyle.BodySmall, color = colors.textSecondary)
            if (compact) QuestRewards(quest, PulseTextStyle.BodySmallStrong, Modifier.padding(top = 4.dp))
        }
        if (!compact) QuestRewards(quest, PulseTextStyle.BodyBaseStrong)
        QuestCheck(quest.completed, Modifier.padding(horizontal = if (compact) 0.dp else 8.dp))
    }
}

@Composable
private fun QuestRewards(
    quest: DailyQuest,
    style: PulseTextStyle,
    modifier: Modifier = Modifier,
) {
    val palette = questColors
    val hearts = pluralStringResource(R.plurals.pulse_quests_hearts, quest.hearts, quest.hearts)
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            QuestIcon(R.drawable.quest_zap, palette.gold)
            PulseText(stringResource(R.string.pulse_quests_xp, quest.xp), style = style, maxLines = 1)
        }
        Row(
            Modifier.clearAndSetSemantics { contentDescription = hearts },
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            QuestIcon(R.drawable.quest_heart, palette.pink)
            PulseText(quest.hearts.toString(), style = style, maxLines = 1)
        }
    }
}

/** The 28dp rounded check box used by quest rows and goal toggles. */
@Composable
internal fun QuestCheck(
    checked: Boolean,
    modifier: Modifier = Modifier,
    checkedFill: QuestCheckFill = QuestCheckFill.Green,
) {
    val palette = questColors
    val box = modifier.size(28.dp)
    if (checked) {
        val fill =
            when (checkedFill) {
                QuestCheckFill.Green -> box.background(palette.green, QuestShapes.check)
                QuestCheckFill.Gradient -> box.background(QuestGradient, QuestShapes.check)
            }
        Box(fill, contentAlignment = Alignment.Center) {
            QuestIcon(
                R.drawable.quest_check,
                if (checkedFill == QuestCheckFill.Green) palette.check else Color.White,
                size = 16.dp,
            )
        }
    } else {
        Box(
            box
                .background(PulseTheme.colors.surface, QuestShapes.check)
                .border(2.dp, palette.border, QuestShapes.check),
        )
    }
}

internal enum class QuestCheckFill { Green, Gradient }

// endregion

// region Medals and progress

private val milestones = listOf(3, 7, 14, 30)

@Composable
internal fun QuestMedals(
    bestStreak: Int,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PulseTheme.colors
    val palette = questColors
    val next = milestones.firstOrNull { it > bestStreak }
    QuestPanel(compact, modifier) {
        QuestPanelHeading(
            R.drawable.quest_medal,
            stringResource(R.string.pulse_quests_medals),
            if (next != null) {
                pluralStringResource(R.plurals.pulse_quests_best_streak, bestStreak, bestStreak, next)
            } else {
                stringResource(R.string.pulse_quests_all_medals)
            },
        )
        QuestGrid(milestones, columns = if (compact) 2 else 4) { milestone, cell ->
            val earned = bestStreak >= milestone
            val isNext = milestone == next
            val days = pluralStringResource(R.plurals.pulse_quests_medal, milestone, milestone)
            val label =
                stringResource(if (earned) R.string.pulse_quests_medal_earned else R.string.pulse_quests_medal_locked, days)
            Column(
                cell
                    .heightIn(min = 108.dp)
                    .clip(QuestShapes.tile)
                    .then(
                        if (earned) {
                            Modifier.background(QuestMedalGradient)
                        } else {
                            Modifier
                                .background(colors.surfaceMuted)
                                .border(1.dp, if (isNext) palette.accent else Color.Transparent, QuestShapes.tile)
                        },
                    ).padding(horizontal = 6.dp, vertical = 12.dp)
                    .clearAndSetSemantics { contentDescription = label },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
            ) {
                Box(
                    Modifier
                        .size(40.dp)
                        .background(if (earned) Color.White.copy(alpha = 0.6f) else colors.chip, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    QuestIcon(R.drawable.quest_award, if (earned) Color(0xFF9A5A00) else colors.textSecondary)
                }
                PulseText(
                    days,
                    style = PulseTextStyle.BodySmallStrong,
                    color = if (earned) PulseBrandColors.onGold else colors.textPrimary,
                    textAlign = TextAlign.Center,
                )
                if (isNext) {
                    PulseText(
                        stringResource(R.string.pulse_quests_medal_next),
                        Modifier.offset(y = (-4).dp),
                        style = PulseTextStyle.BodyExtraSmallStrong,
                        color = palette.blue,
                    )
                }
            }
        }
    }
}

private class QuestStat(
    @param:StringRes val label: Int,
    val value: String,
    @param:DrawableRes val icon: Int,
    val tint: Color,
)

@Composable
internal fun QuestWeekProgress(
    overview: QuestOverview,
    compact: Boolean,
    modifier: Modifier = Modifier,
) {
    val colors = PulseTheme.colors
    val palette = questColors
    val number = rememberQuestNumberFormat()
    val progress = overview.progress
    val stats =
        listOf(
            QuestStat(R.string.pulse_quests_xp_earned, number.format(progress.weekXp), R.drawable.quest_zap, palette.gold),
            QuestStat(R.string.pulse_quests_hearts_earned, number.format(progress.weekHearts), R.drawable.quest_heart, palette.pink),
            QuestStat(
                R.string.pulse_quests_days_active,
                stringResource(R.string.pulse_quests_week_active, progress.weekActive),
                R.drawable.quest_calendar,
                palette.blue,
            ),
            QuestStat(
                R.string.pulse_quests_current_level,
                stringResource(R.string.pulse_quests_level_value, number.format(progress.level)),
                R.drawable.quest_trophy,
                palette.amber,
            ),
        )
    QuestPanel(compact, modifier) {
        QuestPanelHeading(
            R.drawable.quest_chart,
            stringResource(R.string.pulse_quests_week_progress),
            stringResource(if (overview.nextWeek != null) R.string.pulse_quests_selected_week else R.string.pulse_quests_week),
        )
        QuestGrid(stats, columns = if (compact) 2 else 4) { stat, cell ->
            Column(
                cell
                    .heightIn(min = 124.dp)
                    .background(colors.surfaceMuted, QuestShapes.tile)
                    .padding(horizontal = 6.dp, vertical = 14.dp)
                    .semantics(mergeDescendants = true) {},
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
            ) {
                QuestIcon(stat.icon, stat.tint)
                PulseText(
                    stat.value,
                    Modifier.padding(top = 4.dp),
                    style = if (compact) PulseTextStyle.Title5 else PulseTextStyle.Title3,
                    textAlign = TextAlign.Center,
                )
                PulseText(
                    stringResource(stat.label),
                    style = PulseTextStyle.BodySmallStrong,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** A grid of equal-height cells, [columns] wide, with the web's 10dp gap. */
@Composable
private fun <T> QuestGrid(
    items: List<T>,
    columns: Int,
    cell: @Composable (item: T, modifier: Modifier) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        items.chunked(columns).forEach { row ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { cell(it, Modifier.weight(1f).fillMaxHeight()) }
            }
        }
    }
}

// endregion
