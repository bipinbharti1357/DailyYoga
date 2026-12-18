package com.example.dailyyoga.feature.session

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.data.repository.ExerciseRepository
import com.example.dailyyoga.core.data.repository.RoutineRepository
import com.example.dailyyoga.core.data.repository.SessionRepository
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ExerciseCategory
import com.example.dailyyoga.core.model.WorkoutSession
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.domain.usecase.GetYogaExerciseUseCase
import com.example.dailyyoga.navigation.NO_ID
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.Instant
import javax.inject.Inject
import kotlin.math.roundToInt

enum class SessionPhase { GET_READY, HOLD }

@Immutable
data class ActiveSession(
    val title: String,
    val exercises: List<Exercise>,
    val currentIndex: Int = 0,
    val phase: SessionPhase = SessionPhase.GET_READY,
    val remainingSeconds: Int = SessionViewModel.GET_READY_SECONDS,
    val isRunning: Boolean = false,
    val hasStarted: Boolean = false,
    val elapsedSeconds: Int = 0,
) {
    val currentExercise: Exercise get() = exercises[currentIndex]
    val nextExercise: Exercise? get() = exercises.getOrNull(currentIndex + 1)
    val isFirst: Boolean get() = currentIndex == 0
    val isLast: Boolean get() = currentIndex == exercises.lastIndex
    val totalSeconds: Int get() = exercises.sumOf { it.durationSeconds }

    val phaseTotalSeconds: Int
        get() = if (phase == SessionPhase.GET_READY) SessionViewModel.GET_READY_SECONDS else currentExercise.durationSeconds

    /** Progress through the current phase, 0..1. */
    val phaseProgress: Float
        get() = if (phaseTotalSeconds == 0) 1f else 1f - remainingSeconds.toFloat() / phaseTotalSeconds
}

@Immutable
data class SessionSummary(
    val title: String,
    val durationSeconds: Int,
    val exercisesPracticed: Int,
    val calories: Int,
    val saved: Boolean,
    val saveError: String? = null,
)

sealed interface SessionUiState {
    data object Loading : SessionUiState
    data object Empty : SessionUiState
    data class Error(val message: String?) : SessionUiState
    data class Active(val session: ActiveSession) : SessionUiState
    data class Completed(val summary: SessionSummary) : SessionUiState
}

@HiltViewModel
class SessionViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val exerciseRepository: ExerciseRepository,
    private val routineRepository: RoutineRepository,
    private val sessionRepository: SessionRepository,
    private val getYogaExercise: GetYogaExerciseUseCase,
    private val clock: Clock,
) : ViewModel() {

    // Argument names match the properties of SessionRoute.
    private val routineId: Long = savedStateHandle["routineId"] ?: NO_ID
    private val exerciseId: String? = savedStateHandle["exerciseId"]
    private val workoutExerciseId: Long = savedStateHandle["workoutExerciseId"] ?: NO_ID

    private val _uiState = MutableStateFlow<SessionUiState>(SessionUiState.Loading)
    val uiState: StateFlow<SessionUiState> = _uiState.asStateFlow()

    private var tickerJob: Job? = null
    private var startedAt: Instant? = null
    private val heldSecondsByIndex = mutableMapOf<Int, Int>()

    init {
        load()
    }

    fun load() {
        _uiState.value = SessionUiState.Loading
        viewModelScope.launch {
            runCatching { resolvePlan() }
                .onSuccess { (title, exercises) ->
                    _uiState.value = if (exercises.isEmpty()) {
                        SessionUiState.Empty
                    } else {
                        SessionUiState.Active(ActiveSession(title = title, exercises = exercises))
                    }
                }
                .onFailure { _uiState.value = SessionUiState.Error(it.message) }
        }
    }

    private suspend fun resolvePlan(): Pair<String, List<Exercise>> = when {
        workoutExerciseId != NO_ID -> {
            val exercise = getYogaExercise(workoutExerciseId).first()
            if (exercise == null) "" to emptyList() else exercise.name to listOf(exercise.asSessionExercise())
        }
        exerciseId != null -> {
            val exercises = exerciseRepository.getExercises(listOf(exerciseId))
            (exercises.firstOrNull()?.name ?: "") to exercises
        }
        routineId != NO_ID -> {
            val routine = routineRepository.observeRoutine(routineId).first()
            if (routine == null) "" to emptyList()
            else routine.name to exerciseRepository.getExercises(routine.exerciseIds)
        }
        else -> DAILY_FLOW_TITLE to exerciseRepository.getExercises(ExerciseCatalog.dailyFlowIds)
    }

    fun togglePlayPause() {
        val session = active() ?: return
        if (session.isRunning) pause() else resume()
    }

    private fun resume() {
        if (startedAt == null) startedAt = Instant.now(clock)
        updateActive { it.copy(isRunning = true, hasStarted = true) }
        tickerJob?.cancel()
        tickerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000)
                tick()
            }
        }
    }

    private fun pause() {
        tickerJob?.cancel()
        tickerJob = null
        updateActive { it.copy(isRunning = false) }
    }

    private fun tick() {
        val session = active() ?: return
        var updated = session.copy(remainingSeconds = session.remainingSeconds - 1)
        if (session.phase == SessionPhase.HOLD) {
            heldSecondsByIndex.merge(session.currentIndex, 1, Int::plus)
            updated = updated.copy(elapsedSeconds = session.elapsedSeconds + 1)
        }
        if (updated.remainingSeconds > 0) {
            _uiState.value = SessionUiState.Active(updated)
            return
        }
        when {
            updated.phase == SessionPhase.GET_READY -> _uiState.value = SessionUiState.Active(
                updated.copy(phase = SessionPhase.HOLD, remainingSeconds = updated.currentExercise.durationSeconds),
            )
            updated.isLast -> {
                _uiState.value = SessionUiState.Active(updated)
                finish()
            }
            else -> _uiState.value = SessionUiState.Active(updated.moveTo(updated.currentIndex + 1))
        }
    }

    fun skipToNext() {
        val session = active() ?: return
        if (session.isLast) finish() else updateActive { it.moveTo(it.currentIndex + 1) }
    }

    fun skipToPrevious() {
        val session = active() ?: return
        if (!session.isFirst) updateActive { it.moveTo(it.currentIndex - 1) }
    }

    /** Ends the session, saving it to history if any time was practiced. */
    fun finish() {
        val session = active() ?: return
        tickerJob?.cancel()
        tickerJob = null
        val practicedIndices = heldSecondsByIndex.filterValues { it > 0 }.keys.sorted()
        val calories = heldSecondsByIndex.entries.sumOf { (index, seconds) ->
            session.exercises[index].caloriesPerMinute * seconds / 60.0
        }.roundToInt()
        val summary = SessionSummary(
            title = session.title,
            durationSeconds = session.elapsedSeconds,
            exercisesPracticed = practicedIndices.size,
            calories = calories,
            saved = false,
        )
        if (session.elapsedSeconds <= 0) {
            _uiState.value = SessionUiState.Completed(summary)
            return
        }
        viewModelScope.launch {
            val result = runCatching {
                sessionRepository.saveSession(
                    WorkoutSession(
                        title = session.title,
                        startedAt = startedAt ?: Instant.now(clock),
                        durationSeconds = session.elapsedSeconds,
                        exerciseIds = practicedIndices.map { session.exercises[it].id },
                        calories = calories,
                    ),
                )
            }
            _uiState.value = SessionUiState.Completed(
                summary.copy(saved = result.isSuccess, saveError = result.exceptionOrNull()?.message),
            )
        }
    }

    private fun ActiveSession.moveTo(index: Int) = copy(
        currentIndex = index,
        phase = SessionPhase.GET_READY,
        remainingSeconds = GET_READY_SECONDS,
    )

    private fun active(): ActiveSession? = (_uiState.value as? SessionUiState.Active)?.session

    private inline fun updateActive(transform: (ActiveSession) -> ActiveSession) {
        active()?.let { _uiState.value = SessionUiState.Active(transform(it)) }
    }

    companion object {
        /** Prefix for workout exercise IDs saved in session history, keeping them apart from pose IDs. */
        const val WORKOUT_ID_PREFIX = "workout:"
        const val GET_READY_SECONDS = 5
        const val DAILY_FLOW_TITLE = "Daily Flow"
    }
}

/** Adapts a workout-category exercise to the session player's exercise model. */
internal fun YogaExercise.asSessionExercise() = Exercise(
    id = SessionViewModel.WORKOUT_ID_PREFIX + id,
    name = name,
    sanskritName = "",
    category = ExerciseCategory.WORKOUT,
    difficulty = difficulty,
    durationSeconds = durationSeconds,
    caloriesPerMinute = approxCaloriesPerMinute,
    description = description,
    steps = instructions,
    benefits = benefits,
)
