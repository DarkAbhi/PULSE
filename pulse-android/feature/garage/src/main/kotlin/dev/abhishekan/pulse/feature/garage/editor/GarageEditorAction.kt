package dev.abhishekan.pulse.feature.garage.editor

import dev.abhishekan.pulse.core.domain.model.MaintenanceAction

internal sealed interface GarageEditorAction {
    data object Refresh : GarageEditorAction

    data object ReviewRecords : GarageEditorAction

    data object Discard : GarageEditorAction

    data object Save : GarageEditorAction

    data object RetryCatalog : GarageEditorAction

    data object ConsumeMessage : GarageEditorAction

    data class UpdateDraft(
        val draft: GarageDraft,
    ) : GarageEditorAction

    /** Intents from the maintenance work-performed list and its dedicated add/edit screen. */
    sealed interface Work : GarageEditorAction {
        /** Opens the work screen for the entry at [index], or for a new entry when null. */
        data class Open(
            val index: Int?,
        ) : Work

        data class Update(
            val work: MaintenanceAction,
        ) : Work

        /** Commits the pending entry to the record and returns to the maintenance form. */
        data object Save : Work

        /** Leaves the work screen without keeping the pending changes. */
        data object Close : Work

        data class Remove(
            val index: Int,
        ) : Work
    }
}
