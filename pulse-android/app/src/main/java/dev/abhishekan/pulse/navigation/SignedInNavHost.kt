package dev.abhishekan.pulse.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import dev.abhishekan.pulse.R
import dev.abhishekan.pulse.appearance.AppearanceUiState
import dev.abhishekan.pulse.core.domain.model.NotificationTarget
import dev.abhishekan.pulse.core.domain.model.ThemePreference
import dev.abhishekan.pulse.core.ui.PulseActivityTransitions
import dev.abhishekan.pulse.debugtools.DebugGalleryAction
import dev.abhishekan.pulse.debugtools.debugGalleryDestination
import dev.abhishekan.pulse.feature.home.HomeRoute
import dev.abhishekan.pulse.feature.horizon.HorizonRoute
import dev.abhishekan.pulse.feature.mealplan.MealPlanRoute
import dev.abhishekan.pulse.feature.notifications.NotificationsRoute
import dev.abhishekan.pulse.feature.profile.ProfileChildResult
import dev.abhishekan.pulse.feature.profile.ProfileChildResults
import dev.abhishekan.pulse.feature.profile.ProfileRoute
import dev.abhishekan.pulse.feature.profile.ProfileSetupPrompt
import dev.abhishekan.pulse.feature.profile.apikey.CreateAPIKeyResult
import dev.abhishekan.pulse.feature.profile.apikey.CreateAPIKeyRoute
import dev.abhishekan.pulse.feature.profile.name.EditNameResult
import dev.abhishekan.pulse.feature.profile.name.EditNameRoute
import dev.abhishekan.pulse.feature.profile.name.EditNameViewModel
import dev.abhishekan.pulse.feature.profile.password.ChangePasswordResult
import dev.abhishekan.pulse.feature.profile.password.ChangePasswordRoute
import dev.abhishekan.pulse.feature.quests.QuestRoute
import dev.abhishekan.pulse.shell.OnboardingPrompt
import dev.abhishekan.pulse.shell.ShellState

@Composable
internal fun SignedInNavHost(
    nav: NavHostController,
    username: String,
    shell: ShellState,
    usesNavigationRail: Boolean,
    appearance: AppearanceUiState,
    onTheme: (ThemePreference) -> Unit,
    loggingOut: Boolean,
    otherDraftsOpen: Boolean,
    onLogout: () -> Unit,
    onSelectTab: (AppDestination) -> Unit,
    backToNotifications: String?,
    modifier: Modifier = Modifier,
) {
    // Keep route registration stable while destination content reads the latest shell inputs.
    // The rail lists Profile as a tab, so Profile needs no Home shortcut or back label there.
    val profileIsTab by rememberUpdatedState(usesNavigationRail)
    val currentAppearance = rememberUpdatedState(appearance)
    val updateTheme by rememberUpdatedState(onTheme)
    val logoutRunning by rememberUpdatedState(loggingOut)
    val hasOtherDrafts by rememberUpdatedState(otherDraftsOpen)
    val logout by rememberUpdatedState(onLogout)
    val selectTab by rememberUpdatedState(onSelectTab)
    val notificationBackLabel = rememberUpdatedState(backToNotifications)
    val transitions = PulseActivityTransitions(LocalLayoutDirection.current)
    val backEnter: AnimatedContentTransitionScope<NavBackStackEntry>.() -> EnterTransition = {
        if (isTabTransition(initialState, targetState)) {
            EnterTransition.None
        } else {
            transitions.backEnter
        }
    }
    val backExit: AnimatedContentTransitionScope<NavBackStackEntry>.() -> ExitTransition = {
        if (isTabTransition(initialState, targetState)) {
            ExitTransition.None
        } else {
            transitions.backExit
        }
    }
    NavHost(
        nav,
        startDestination = AppDestination.Home.route,
        modifier = modifier,
        enterTransition = {
            if (isTabTransition(initialState, targetState)) {
                EnterTransition.None
            } else {
                transitions.forwardEnter
            }
        },
        exitTransition = {
            if (isTabTransition(initialState, targetState)) {
                ExitTransition.None
            } else {
                transitions.forwardExit
            }
        },
        popEnterTransition = backEnter,
        popExitTransition = backExit,
        predictivePopEnterTransition = { backEnter() },
        predictivePopExitTransition = { backExit() },
    ) {
        composable(AppDestination.Home.route) { home ->
            HomeRoute(
                username,
                { selectTab(AppDestination.Horizon) },
                onFitness = { selectTab(AppDestination.Fitness) },
                onNotifications = { nav.navigateSingleTop(AppDestination.Notifications.path) },
                onGarage = { selectTab(AppDestination.Garage) },
                onMealPlan = { selectTab(AppDestination.MealPlan) },
                onQuests = { if (nav.currentBackStackEntry == home) nav.navigateSingleTop(AppDestination.Quests.path) },
                onProfile =
                    if (profileIsTab) {
                        null
                    } else {
                        {
                            if (nav.currentBackStackEntry == home) {
                                nav.navigateSingleTop("${AppDestination.Profile.path}?fromHome=true")
                            }
                        }
                    },
                onMissingProfile = shell::offerOnboarding,
            )
            if (shell.onboarding == OnboardingPrompt.Showing) {
                ProfileSetupPrompt({
                    shell.dismissOnboarding()
                    if (nav.currentBackStackEntry == home) {
                        // Open the editor over the profile so finishing or cancelling lands there.
                        nav.navigateSingleTop("${AppDestination.Profile.path}?fromHome=true")
                        nav.navigateSingleTop(AppDestination.EditName.withName(""))
                    }
                }, shell::dismissOnboarding)
            }
        }
        composable(AppDestination.Quests.route) {
            QuestRoute(
                onBack = { nav.popBackStack() },
                onWorkoutDays = { selectTab(AppDestination.Fitness) },
                onMealPlan = { selectTab(AppDestination.MealPlan) },
            )
        }
        composable(AppDestination.MealPlan.route) {
            MealPlanRoute()
        }
        garageDestinations(nav, notificationBackLabel)
        composable(AppDestination.Horizon.route) {
            HorizonRoute()
        }
        fitnessDestinations(nav, notificationBackLabel)
        composable(
            AppDestination.Profile.route,
            arguments =
                listOf(
                    navArgument("fromHome") {
                        type = NavType.BoolType
                        defaultValue = false
                    },
                ),
        ) { profileEntry ->
            val results = profileEntry.savedStateHandle
            val createKeyResult by results.getStateFlow<String?>(CREATE_KEY_RESULT, null).collectAsStateWithLifecycle()
            val editNameResult by results.getStateFlow<String?>(EDIT_NAME_RESULT, null).collectAsStateWithLifecycle()
            val passwordResult by results.getStateFlow<String?>(CHANGE_PASSWORD_RESULT, null).collectAsStateWithLifecycle()
            val openFromProfile = { route: String ->
                if (nav.currentBackStackEntry == profileEntry) nav.navigateSingleTop(route)
            }
            ProfileRoute(
                username,
                currentAppearance.value.theme,
                currentAppearance.value.error,
                { updateTheme(it) },
                logoutRunning,
                hasOtherDrafts,
                { logout() },
                onEditName = { openFromProfile(AppDestination.EditName.withName(it)) },
                onChangePassword = { openFromProfile(AppDestination.ChangePassword.path) },
                onCreateKey = { openFromProfile(AppDestination.CreateAPIKey.path) },
                results =
                    ProfileChildResults(
                        createKey = createKeyResult?.let(CreateAPIKeyResult::valueOf),
                        editName = editNameResult?.let(EditNameResult::valueOf),
                        changePassword = passwordResult?.let(ChangePasswordResult::valueOf),
                    ),
                onResultConsumed = { consumed ->
                    results.remove<String>(
                        when (consumed) {
                            ProfileChildResult.CreateKey -> CREATE_KEY_RESULT
                            ProfileChildResult.EditName -> EDIT_NAME_RESULT
                            ProfileChildResult.ChangePassword -> CHANGE_PASSWORD_RESULT
                        },
                    )
                },
                backLabel = if (profileIsTab) null else stringResource(R.string.pulse_app_back_to_home),
            ) { DebugGalleryAction { nav.navigateSingleTop(AppDestination.Gallery.path) } }
        }
        composable(
            AppDestination.EditName.route,
            arguments =
                listOf(
                    navArgument(EditNameViewModel.INITIAL_NAME) {
                        type = NavType.StringType
                        defaultValue = ""
                    },
                ),
        ) { editName ->
            EditNameRoute(
                onBack = { if (nav.currentBackStackEntry == editName) nav.popBackStack() },
                onFinished = { result -> nav.finishWithResult(editName, EDIT_NAME_RESULT, result.name) },
            )
        }
        composable(AppDestination.ChangePassword.route) { changePassword ->
            ChangePasswordRoute(
                onBack = { if (nav.currentBackStackEntry == changePassword) nav.popBackStack() },
                onFinished = { result -> nav.finishWithResult(changePassword, CHANGE_PASSWORD_RESULT, result.name) },
            )
        }
        composable(AppDestination.CreateAPIKey.route) { createKey ->
            CreateAPIKeyRoute(
                onBack = { if (nav.currentBackStackEntry == createKey) nav.popBackStack() },
                onFinished = { result -> nav.finishWithResult(createKey, CREATE_KEY_RESULT, result.name) },
            )
        }
        composable(AppDestination.Notifications.route) { notifications ->
            NotificationsRoute(
                onOpen = { target ->
                    // Keep Notifications underneath the destination it opened.
                    val route =
                        when (target) {
                            NotificationTarget.Fitness -> AppDestination.Fitness.path
                            NotificationTarget.Horizon -> AppDestination.Horizon.path
                            NotificationTarget.Garage -> AppDestination.Garage.path
                            NotificationTarget.MealPlan -> AppDestination.MealPlan.path
                            is NotificationTarget.Workout -> AppDestination.Workout.withId(target.id)
                            is NotificationTarget.Vehicle -> AppDestination.Vehicle.withId(target.id)
                        }
                    if (nav.currentBackStackEntry == notifications) nav.navigateSingleTop(route)
                },
                backLabel = stringResource(R.string.pulse_app_back_to_home),
            )
        }
        debugGalleryDestination(currentAppearance, { updateTheme(it) }) { nav.popBackStack() }
    }
}

/** Hands [value] to the screen underneath [entry] and pops it, if [entry] is still on top. */
private fun NavHostController.finishWithResult(
    entry: NavBackStackEntry,
    key: String,
    value: String,
) {
    if (currentBackStackEntry != entry) return
    previousBackStackEntry?.savedStateHandle?.set(key, value)
    popBackStack()
}

private const val CREATE_KEY_RESULT = "createApiKeyResult"
private const val EDIT_NAME_RESULT = "editNameResult"
private const val CHANGE_PASSWORD_RESULT = "changePasswordResult"
