package dev.abhishekan.pulse

import dev.abhishekan.pulse.navigation.AppDestination
import dev.abhishekan.pulse.navigation.isTabRoot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AppDestinationTest {
    @Test fun onlyRootScreensUseTabTransitions() {
        AppDestination.tabs.forEach { assertTrue(isTabRoot(it)) }
        assertFalse(isTabRoot(AppDestination.Profile, fromHome = true))
        assertFalse(isTabRoot(AppDestination.EditName))
        assertFalse(isTabRoot(AppDestination.ChangePassword))
        assertFalse(isTabRoot(AppDestination.Vehicle))
        assertFalse(isTabRoot(AppDestination.WorkoutExercise))
        assertFalse(isTabRoot(AppDestination.Notifications))
    }

    @Test fun accountEditorsBelongToTheProfileTab() {
        assertEquals(AppDestination.Profile, AppDestination.EditName.tab)
        assertEquals(AppDestination.Profile, AppDestination.ChangePassword.tab)
    }

    @Test fun exerciseEditorBelongsToTheWorkoutAndFitnessTab() {
        val destination = AppDestination.WorkoutExercise
        assertEquals(AppDestination.Fitness, destination.tab)
        assertEquals(AppDestination.Workout.withId(100L) + "/exercise", destination.withId(100L))
    }
}
