package com.example.dailyyoga.navigation

import kotlinx.serialization.Serializable

const val NO_ID = -1L

@Serializable data object SplashRoute
@Serializable data object OnboardingRoute
@Serializable data object DashboardRoute
@Serializable data object LibraryRoute
@Serializable data class ExerciseDetailRoute(val exerciseId: String)

/**
 * Starts a guided session. With no argument set the default Daily Flow is used;
 * [routineId] plays a custom routine; [exerciseId] practices a single yoga pose;
 * [workoutExerciseId] practices a single exercise from the workout categories.
 */
@Serializable data class SessionRoute(
    val routineId: Long = NO_ID,
    val exerciseId: String? = null,
    val workoutExerciseId: Long = NO_ID,
)
@Serializable data object RoutinesRoute
@Serializable data class RoutineEditorRoute(val routineId: Long = NO_ID)
@Serializable data object ProgressRoute
@Serializable data object HistoryRoute
@Serializable data object CalendarRoute
@Serializable data object ReminderRoute

// Workout categories (stick yoga, cardio, push-ups)
@Serializable data object YogaCategoriesRoute
@Serializable data class CategoryExercisesRoute(val categoryId: Long)
@Serializable data class WorkoutExerciseRoute(val exerciseId: Long)

// Daily weight log with weekly and monthly charts
@Serializable data object WeightRoute
