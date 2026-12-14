package dev.abhishekan.pulse.feature.garage.maintenance.work

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.abhishekan.pulse.core.domain.model.MaintenanceAction
import dev.abhishekan.pulse.core.domain.model.garageMaintenanceActions
import dev.abhishekan.pulse.core.domain.model.garageMaintenanceComponents
import dev.abhishekan.pulse.core.ui.components.PulseButton
import dev.abhishekan.pulse.core.ui.components.PulseButtonVariant
import dev.abhishekan.pulse.core.ui.components.PulseSelectionField
import dev.abhishekan.pulse.core.ui.components.PulseText
import dev.abhishekan.pulse.core.ui.components.PulseTextField
import dev.abhishekan.pulse.core.ui.patterns.PulseFormAction
import dev.abhishekan.pulse.core.ui.patterns.PulseFormActions
import dev.abhishekan.pulse.feature.garage.R
import dev.abhishekan.pulse.feature.garage.editor.GarageEditorAction
import dev.abhishekan.pulse.feature.garage.maintenance.MaintenanceSection
import dev.abhishekan.pulse.feature.garage.shared.garageOption
import java.util.Locale
import dev.abhishekan.pulse.core.ui.R as CoreUiR

private val workScreenWidth = 760.dp

/**
 * Dedicated "Add / Edit work performed" screen. Stateless: renders the pending [work] and emits
 * [GarageEditorAction.Work] intents. The host (GarageEditorLayout) supplies the top bar and footer.
 */
@Composable
internal fun MaintenanceWorkScreen(
    work: MaintenanceAction,
    editingIndex: Int?,
    enabled: Boolean,
    onAction: (GarageEditorAction.Work) -> Unit,
) {
    val update: (MaintenanceAction) -> Unit = { onAction(GarageEditorAction.Work.Update(it)) }
    val components = (garageMaintenanceComponents + listOfNotNull(work.component.takeIf(String::isNotBlank))).distinct() + "custom"
    Column(
        Modifier.widthIn(max = workScreenWidth).fillMaxWidth().testTag("maintenance-work-editor"),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        MaintenanceSection(R.string.pulse_garage_work_details, R.string.pulse_garage_work_hint, R.drawable.garage_service) {
            PulseSelectionField(
                stringResource(R.string.pulse_garage_component),
                garageOption(work.component),
                components.map { garageOption(it) },
                { selected ->
                    val component = components[selected]
                    update(work.copy(component = component, action = if (component == "general_service") "completed" else work.action))
                },
                enabled = enabled,
                triggerModifier = Modifier.testTag("maintenance-work-component"),
            )
            if (work.component == "custom" || work.component !in garageMaintenanceComponents) {
                PulseTextField(
                    work.component.takeUnless { it == "custom" }.orEmpty(),
                    { update(work.copy(component = it.lowercase(Locale.ROOT).replace(' ', '_'))) },
                    stringResource(R.string.pulse_garage_custom_component),
                    Modifier.fillMaxWidth().testTag("maintenance-work-custom"),
                    enabled = enabled,
                    supportingText = { PulseText(stringResource(R.string.pulse_garage_custom_component_hint)) },
                )
            }
            PulseSelectionField(
                stringResource(R.string.pulse_garage_work_action),
                garageOption(work.action),
                garageMaintenanceActions.map { garageOption(it) },
                { update(work.copy(action = garageMaintenanceActions[it])) },
                enabled = enabled,
                triggerModifier = Modifier.testTag("maintenance-work-action"),
            )
            PulseTextField(
                work.description,
                { update(work.copy(description = it)) },
                stringResource(R.string.pulse_garage_work_description),
                Modifier.fillMaxWidth().testTag("maintenance-work-description"),
                enabled = enabled,
                singleLine = false,
                minLines = 2,
                maxLines = 4,
            )
        }
        if (editingIndex != null) {
            PulseButton(
                stringResource(R.string.pulse_garage_remove_work),
                { onAction(GarageEditorAction.Work.Remove(editingIndex)) },
                Modifier.fillMaxWidth().testTag("maintenance-work-remove"),
                enabled = enabled,
                variant = PulseButtonVariant.DestructiveSoft,
            )
        }
    }
}

/** Sticky Save / Cancel actions for [MaintenanceWorkScreen]. */
@Composable
internal fun MaintenanceWorkFooter(
    canSave: Boolean,
    busy: Boolean,
    onSave: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val focus = LocalFocusManager.current
    PulseFormActions(
        PulseFormAction(
            stringResource(CoreUiR.string.pulse_ui_save),
            {
                focus.clearFocus()
                onSave()
            },
            enabled = !busy && canSave,
            modifier = Modifier.testTag("maintenance-work-save"),
        ),
        PulseFormAction(
            stringResource(CoreUiR.string.pulse_ui_cancel),
            {
                focus.clearFocus()
                onCancel()
            },
            enabled = !busy,
        ),
        modifier.widthIn(max = workScreenWidth),
    )
}
