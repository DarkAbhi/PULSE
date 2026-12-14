package dev.abhishekan.pulse.feature.garage.maintenance.work

import dev.abhishekan.pulse.core.domain.model.MaintenanceAction
import dev.abhishekan.pulse.feature.garage.editor.GarageDraft
import dev.abhishekan.pulse.feature.garage.editor.GarageForm

/*
 * The "Add work performed" screen edits one pending entry stored in the maintenance draft, so it
 * survives rotation and process death like the rest of the form. Keys deliberately avoid the
 * `work` prefix that [GarageDraft.withMaintenanceActions] rewrites.
 */
private const val EDITING = "editingWork"
private const val COMPONENT = "editingWorkComponent"
private const val ACTION = "editingWorkAction"
private const val DESCRIPTION = "editingWorkDescription"
private const val NEW = "new"
private val editingKeys = listOf(EDITING, COMPONENT, ACTION, DESCRIPTION)

internal const val MAX_MAINTENANCE_WORK = 100

private val newWork = MaintenanceAction("engine_oil", "replaced")

/** True while the dedicated work-performed screen is showing. */
internal val GarageDraft.editingWork get() = kind == GarageForm.Care && fields.containsKey(EDITING)

/** Index of the entry being edited, or null when adding a new one. */
internal val GarageDraft.editingWorkIndex get() = get(EDITING).toIntOrNull()?.takeIf { it in maintenanceActions.indices }

internal val GarageDraft.pendingWork get() = MaintenanceAction(get(COMPONENT), get(ACTION), get(DESCRIPTION))

internal val GarageDraft.pendingWorkValid get() =
    pendingWork.component.isNotBlank() && pendingWork.component != "custom" && pendingWork.action.isNotBlank()

internal val GarageDraft.pendingWorkChanged get() =
    editingWork && pendingWork != (editingWorkIndex?.let(maintenanceActions::get) ?: newWork)

internal fun GarageDraft.openWork(index: Int?): GarageDraft {
    val existing = index?.let(maintenanceActions::getOrNull)
    val key = if (existing != null) index.toString() else NEW
    return copy(fields = fields + (existing ?: newWork).pendingFields() + (EDITING to key))
}

/** Pending edits only become part of the record (and mark it dirty) once saved. */
internal fun GarageDraft.updatePendingWork(work: MaintenanceAction) = copy(fields = fields + work.pendingFields())

internal fun GarageDraft.closeWork() = copy(fields = fields - editingKeys.toSet())

internal fun GarageDraft.savePendingWork(): GarageDraft {
    if (!pendingWorkValid) return this
    val actions = maintenanceActions
    val index = editingWorkIndex
    val updated = if (index != null) actions.toMutableList().also { it[index] = pendingWork } else actions + pendingWork
    return closeWork().withMaintenanceActions(updated.take(MAX_MAINTENANCE_WORK))
}

internal fun GarageDraft.removeWork(index: Int) =
    closeWork().withMaintenanceActions(maintenanceActions.filterIndexed { i, _ -> i != index })

private fun MaintenanceAction.pendingFields() = mapOf(COMPONENT to component, ACTION to action, DESCRIPTION to description)
