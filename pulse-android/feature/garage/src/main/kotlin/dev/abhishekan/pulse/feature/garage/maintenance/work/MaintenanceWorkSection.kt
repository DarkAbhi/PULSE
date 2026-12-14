package dev.abhishekan.pulse.feature.garage.maintenance.work

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.MaintenanceAction
import dev.abhishekan.pulse.core.ui.PulseTheme
import dev.abhishekan.pulse.core.ui.PulseTokens
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonVariant
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextStyle
import dev.abhishekan.pulse.feature.garage.R
import dev.abhishekan.pulse.feature.garage.editor.GarageEditorAction
import dev.abhishekan.pulse.feature.garage.maintenance.MaintenanceSection
import dev.abhishekan.pulse.feature.garage.shared.garageOption

/** Work-performed section of the maintenance form: a summary list with an entry point to [MaintenanceWorkScreen]. */
@Composable
internal fun MaintenanceWorkSection(
    actions: List<MaintenanceAction>,
    enabled: Boolean,
    onAction: (GarageEditorAction.Work) -> Unit,
) {
    val focus = LocalFocusManager.current
    val open: (Int?) -> Unit = { index ->
        focus.clearFocus()
        onAction(GarageEditorAction.Work.Open(index))
    }
    MaintenanceSection(R.string.pulse_garage_work_performed, R.string.pulse_garage_work_section_hint, R.drawable.garage_service) {
        if (actions.isEmpty()) {
            PulseText(
                stringResource(R.string.pulse_garage_work_empty),
                style = PulseTextStyle.BodySmall,
                color = PulseTheme.colors.textSecondary,
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(PulseTokens.small)) {
                actions.forEachIndexed { index, work ->
                    MaintenanceWorkRow(
                        work,
                        enabled,
                        Modifier.testTag("maintenance-work-$index"),
                        edit = { open(index) },
                        remove = { onAction(GarageEditorAction.Work.Remove(index)) },
                    )
                }
            }
        }
        PulseButton(
            stringResource(R.string.pulse_garage_add_work),
            { open(null) },
            Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("maintenance-add-work"),
            enabled = enabled && actions.size < MAX_MAINTENANCE_WORK,
            variant = PulseButtonVariant.Secondary,
            leadingIcon = { Icon(painterResource(R.drawable.garage_add), null, Modifier.size(20.dp)) },
        )
    }
}

@Composable
private fun MaintenanceWorkRow(
    work: MaintenanceAction,
    enabled: Boolean,
    modifier: Modifier,
    edit: () -> Unit,
    remove: () -> Unit,
) {
    val colors = PulseTheme.colors
    val removeLabel = stringResource(R.string.pulse_garage_remove_work)
    Surface(
        modifier
            .fillMaxWidth()
            .clickable(
                enabled = enabled,
                role = Role.Button,
                onClickLabel = stringResource(R.string.pulse_garage_edit_work),
                onClick = edit,
            ).semantics {
                if (enabled) {
                    customActions =
                        listOf(
                            CustomAccessibilityAction(removeLabel) {
                                remove()
                                true
                            },
                        )
                }
            },
        shape = PulseTokens.controlShape,
        color = colors.surfaceMuted,
        border = BorderStroke(1.dp, colors.border),
    ) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                PulseText(
                    stringResource(R.string.pulse_garage_work_performed_action, garageOption(work.component), garageOption(work.action)),
                    style = PulseTextStyle.BodySmallStrong,
                )
                if (work.description.isNotBlank()) {
                    PulseText(
                        work.description,
                        style = PulseTextStyle.BodySmall,
                        color = colors.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Icon(painterResource(R.drawable.garage_chevron_right), null, Modifier.size(24.dp), tint = colors.textSecondary)
        }
    }
}
