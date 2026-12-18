package com.example.dailyyoga.navigation

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.dailyyoga.feature.calendar.CalendarScreen
import com.example.dailyyoga.feature.dashboard.DashboardScreen
import com.example.dailyyoga.feature.exercisedetail.ExerciseDetailScreen
import com.example.dailyyoga.feature.history.HistoryScreen
import com.example.dailyyoga.feature.library.LibraryScreen
import com.example.dailyyoga.feature.onboarding.OnboardingScreen
import com.example.dailyyoga.feature.progress.ProgressScreen
import com.example.dailyyoga.feature.reminder.ReminderScreen
import com.example.dailyyoga.feature.routine.RoutineEditorScreen
import com.example.dailyyoga.feature.routine.RoutinesScreen
import com.example.dailyyoga.feature.session.SessionScreen
import com.example.dailyyoga.feature.splash.SplashScreen
import com.example.dailyyoga.feature.splash.StartDestination
import com.example.dailyyoga.presentation.categories.YogaCategoriesScreen
import com.example.dailyyoga.presentation.exercises.ExerciseDetailsScreen
import com.example.dailyyoga.presentation.exercises.ExerciseListScreen
import com.example.dailyyoga.presentation.weight.WeightScreen

@Composable
fun YogaNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
) {
    NavHost(navController = navController, startDestination = SplashRoute, modifier = modifier) {
        composable<SplashRoute> {
            SplashScreen(
                onNavigate = { destination ->
                    val route: Any = when (destination) {
                        StartDestination.ONBOARDING -> OnboardingRoute
                        StartDestination.DASHBOARD -> DashboardRoute
                    }
                    navController.navigate(route) { popUpTo<SplashRoute> { inclusive = true } }
                },
            )
        }
        composable<OnboardingRoute> {
            OnboardingScreen(
                onFinished = {
                    navController.navigate(DashboardRoute) { popUpTo<OnboardingRoute> { inclusive = true } }
                },
            )
        }
        composable<DashboardRoute> {
            DashboardScreen(
                onStartDailyFlow = { navController.navigate(SessionRoute()) },
                onStartRoutine = { navController.navigate(SessionRoute(routineId = it)) },
                onOpenExercise = { navController.navigate(ExerciseDetailRoute(it)) },
                onOpenRoutines = { navController.navigateToTopLevel(TopLevelDestination.ROUTINES) },
                onOpenHistory = { navController.navigate(HistoryRoute) },
                onOpenCalendar = { navController.navigateToTopLevel(TopLevelDestination.CALENDAR) },
                onOpenReminders = { navController.navigate(ReminderRoute) },
                onOpenCategories = { navController.navigate(YogaCategoriesRoute) },
                onOpenWeight = { navController.navigate(WeightRoute) },
            )
        }
        composable<LibraryRoute> {
            LibraryScreen(
                onOpenExercise = { navController.navigate(ExerciseDetailRoute(it)) },
                onOpenCategories = { navController.navigate(YogaCategoriesRoute) },
            )
        }
        composable<ExerciseDetailRoute> {
            ExerciseDetailScreen(
                onBack = navController::navigateUp,
                onPractice = { navController.navigate(SessionRoute(exerciseId = it)) },
            )
        }
        composable<SessionRoute> {
            SessionScreen(onClose = navController::navigateUp)
        }
        composable<RoutinesRoute> {
            RoutinesScreen(
                onCreateRoutine = { navController.navigate(RoutineEditorRoute()) },
                onEditRoutine = { navController.navigate(RoutineEditorRoute(it)) },
                onStartRoutine = { navController.navigate(SessionRoute(routineId = it)) },
            )
        }
        composable<RoutineEditorRoute> {
            RoutineEditorScreen(onBack = navController::navigateUp)
        }
        composable<ProgressRoute> {
            ProgressScreen(
                onOpenHistory = { navController.navigate(HistoryRoute) },
                onOpenCalendar = { navController.navigateToTopLevel(TopLevelDestination.CALENDAR) },
                onOpenWeight = { navController.navigate(WeightRoute) },
            )
        }
        composable<HistoryRoute> {
            HistoryScreen(onBack = navController::navigateUp)
        }
        composable<CalendarRoute> {
            CalendarScreen()
        }
        composable<ReminderRoute> {
            ReminderScreen(onBack = navController::navigateUp)
        }
        composable<YogaCategoriesRoute> {
            YogaCategoriesScreen(
                onBack = navController::navigateUp,
                onOpenCategory = { navController.navigate(CategoryExercisesRoute(it)) },
            )
        }
        composable<CategoryExercisesRoute> {
            ExerciseListScreen(
                onBack = navController::navigateUp,
                onOpenExercise = { navController.navigate(WorkoutExerciseRoute(it)) },
            )
        }
        composable<WorkoutExerciseRoute> {
            ExerciseDetailsScreen(
                onBack = navController::navigateUp,
                onStartExercise = { navController.navigate(SessionRoute(workoutExerciseId = it)) },
            )
        }
        composable<WeightRoute> {
            WeightScreen(onBack = navController::navigateUp)
        }
    }
}
