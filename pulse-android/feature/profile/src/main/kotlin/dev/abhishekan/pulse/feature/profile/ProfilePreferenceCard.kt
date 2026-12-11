package dev.abhishekan.pulse.feature.profile

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import dev.abhishekan.pulse.core.domain.model.Profile
import dev.abhishekan.pulse.core.domain.model.UserCurrency
import dev.abhishekan.pulse.core.domain.model.UserTimeZone
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.components.PulseBottomSheet
import dev.abhishekan.pulse.core.ui.components.PulseCard
import dev.abhishekan.pulse.core.ui.components.PulseHorizontalDivider
import dev.abhishekan.pulse.core.ui.components.PulseRadioButton
import dev.abhishekan.pulse.core.ui.components.PulseSearchField
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.core.ui.R as CoreUiR

internal enum class ProfilePreference(
    val title: Int,
    val selectLabel: Int,
    val searchLabel: Int,
    val emptyLabel: Int,
) {
    Currency(
        R.string.pulse_profile_currency,
        R.string.pulse_profile_currency_select,
        R.string.pulse_profile_currency_search,
        R.string.pulse_profile_currency_empty,
    ),
    TimeZone(
        R.string.pulse_profile_timezone,
        R.string.pulse_profile_timezone_select,
        R.string.pulse_profile_timezone_search,
        R.string.pulse_profile_timezone_empty,
    ),
    ;

    val options: List<String>
        get() =
            when (this) {
                Currency -> UserCurrency.available
                TimeZone -> UserTimeZone.available
            }

    fun value(state: ProfileUiState): String =
        when (this) {
            Currency -> state.profile?.currency ?: UserCurrency.DEFAULT
            TimeZone -> state.profile?.timezone ?: "UTC"
        }

    fun label(value: String): String =
        when (this) {
            Currency -> UserCurrency.label(value)
            TimeZone -> value.replace('_', ' ')
        }
}

/** Time zone and currency as settings rows: label, current value, and a chevron that opens the picker. */
@Composable
internal fun ProfilePreferencesCard(
    state: ProfileUiState,
    modifier: Modifier = Modifier,
    onSelect: (ProfilePreference) -> Unit,
) {
    PulseCard(modifier.fillMaxWidth(), contentPadding = PulseTokens.small) {
        ProfilePreferenceRow(ProfilePreference.TimeZone, state) { onSelect(ProfilePreference.TimeZone) }
        PulseHorizontalDivider(Modifier.padding(horizontal = PulseTokens.small))
        ProfilePreferenceRow(ProfilePreference.Currency, state) { onSelect(ProfilePreference.Currency) }
    }
}

@Composable
private fun ProfilePreferenceRow(
    preference: ProfilePreference,
    state: ProfileUiState,
    onSelect: () -> Unit,
) {
    val enabled = state.canEditPreferences
    val error =
        when (preference) {
            ProfilePreference.Currency -> state.currencyError
            ProfilePreference.TimeZone -> state.timeZoneError
        }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = PulseTokens.target)
                .clip(PulseTokens.controlShape)
                .clickable(
                    enabled = enabled,
                    onClickLabel = stringResource(preference.selectLabel),
                    role = Role.Button,
                    onClick = onSelect,
                ).padding(horizontal = PulseTokens.small, vertical = PulseTheme.spacing.compact),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(PulseTokens.small),
        ) {
            PulseText(stringResource(preference.title), style = PulseTextStyle.BodyBaseStrong)
            PulseText(
                preference.label(preference.value(state)),
                Modifier.weight(1f),
                color = PulseTheme.colors.textSecondary,
                textAlign = TextAlign.End,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                painterResource(CoreUiR.drawable.pulse_chevron_right),
                contentDescription = null,
                tint = if (enabled) PulseTheme.colors.textSecondary else PulseTheme.colors.border,
            )
        }
        error?.let {
            PulseText(
                it,
                Modifier.padding(horizontal = PulseTokens.small),
                color = PulseTheme.colors.error,
            )
        }
    }
}

/** Opens fully expanded so the search field and the whole option list are visible at once. */
@Composable
internal fun ProfilePreferenceSheet(
    preference: ProfilePreference,
    current: String,
    canSave: Boolean,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var search by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf(current) }
    val spacing = PulseTheme.spacing
    PulseBottomSheet(stringResource(preference.title), onDismiss, fullScreen = true) {
        Column(
            Modifier.fillMaxWidth().weight(1f).padding(horizontal = spacing.medium),
            verticalArrangement = Arrangement.spacedBy(spacing.compact),
        ) {
            PulseSearchField(search, { search = it }, stringResource(preference.searchLabel), Modifier.fillMaxWidth())
            val matches =
                remember(preference, search) {
                    val query = search.trim().replace('_', ' ')
                    preference.options.filter { preference.label(it).contains(query, ignoreCase = true) }
                }
            if (matches.isEmpty()) PulseText(stringResource(preference.emptyLabel))
            LazyColumn(Modifier.weight(1f).fillMaxWidth().selectableGroup()) {
                items(matches, key = { it }) { option ->
                    PulseRadioButton(selected == option, { selected = option }, preference.label(option), Modifier.fillMaxWidth())
                }
            }
        }
        PulseFormActions(
            primary =
                PulseFormAction(
                    stringResource(CoreUiR.string.pulse_ui_save),
                    { onSave(selected) },
                    enabled = canSave && selected != current,
                ),
            secondary = PulseFormAction(stringResource(CoreUiR.string.pulse_ui_cancel), onDismiss),
            modifier = Modifier.fillMaxWidth().padding(spacing.medium),
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun ProfilePreferencesCardPreview() {
    PulseTheme {
        ProfilePreferencesCard(
            ProfileUiState(profileLoad = ProfileLoad.Loaded(Profile(name = "Asha"))),
            onSelect = {},
        )
    }
}
