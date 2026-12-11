package dev.abhishekan.pulse.feature.garage.maintenance.work

import dev.abhishekan.pulse.core.domain.model.MaintenanceAction
import dev.abhishekan.pulse.feature.garage.editor.GarageDraft
import dev.abhishekan.pulse.feature.garage.editor.GarageForm
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaintenanceWorkDraftTest {
    @Test fun workScreenAddsEditsAndCancelsWithoutTouchingSavedWork() {
        val start = GarageDraft.new(GarageForm.Care, 7)
        val adding = start.openWork(null)
        assertTrue(adding.editingWork)
        assertNull(adding.editingWorkIndex)
        assertFalse(adding.dirty)
        assertFalse(adding.pendingWorkChanged)

        val typed = adding.updatePendingWork(adding.pendingWork.copy(description = "Motul 7100"))
        assertTrue(typed.pendingWorkChanged)
        assertEquals(emptyList<MaintenanceAction>(), typed.maintenanceActions)
        assertEquals(start.fields, typed.closeWork().fields)

        val restored = GarageDraft.restore(typed.saved())
        assertTrue(restored.editingWork)
        assertEquals("Motul 7100", restored.pendingWork.description)

        val saved = restored.savePendingWork()
        assertFalse(saved.editingWork)
        assertTrue(saved.dirty)
        assertEquals(listOf(MaintenanceAction("engine_oil", "replaced", "Motul 7100")), saved.maintenanceActions)

        val editing = saved.openWork(0)
        assertEquals(0, editing.editingWorkIndex)
        val edited = editing.updatePendingWork(editing.pendingWork.copy(action = "topped_up")).savePendingWork()
        assertEquals(listOf(MaintenanceAction("engine_oil", "topped_up", "Motul 7100")), edited.maintenanceActions)
        assertEquals(emptyList<MaintenanceAction>(), edited.openWork(0).removeWork(0).maintenanceActions)
    }

    @Test fun incompleteCustomWorkCannotBeSaved() {
        val draft = GarageDraft.new(GarageForm.Care, 7).openWork(null)
        val custom = draft.updatePendingWork(MaintenanceAction("custom", "replaced"))
        assertFalse(custom.pendingWorkValid)
        assertEquals(custom, custom.savePendingWork())
        val named = custom.updatePendingWork(MaintenanceAction("left_switch", "replaced"))
        assertEquals(listOf(MaintenanceAction("left_switch", "replaced")), named.savePendingWork().maintenanceActions)
    }
}
