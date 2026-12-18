package com.example.dailyyoga.presentation.exercises

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.formatDuration
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.YogaExercise
import com.example.dailyyoga.presentation.exercises.components.DifficultyChip
import com.example.dailyyoga.presentation.exercises.components.ExerciseImage
import com.example.dailyyoga.presentation.exercises.components.ImageCreditText
import com.example.dailyyoga.presentation.exercises.components.VideoThumbnail
import com.example.dailyyoga.presentation.exercises.components.WatchVideoButton
import com.example.dailyyoga.presentation.exercises.components.rememberVideoLauncher
import kotlinx.coroutines.launch

object ExerciseDetailsTestTags {
    const val START = "exercise_details_start"
    const val INSTRUCTIONS = "exercise_details_instructions"
    const val SAFETY = "exercise_details_safety"
}

@Composable
fun ExerciseDetailsScreen(
    onBack: () -> Unit,
    onStartExercise: (Long) -> Unit,
    viewModel: ExerciseDetailsViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val unavailableMessage = stringResource(R.string.workouts_video_unavailable)
    val openVideo = rememberVideoLauncher(
        onUnavailable = { scope.launch { snackbarHostState.showSnackbar(unavailableMessage) } },
    )
    ExerciseDetailsContent(
        uiState = uiState,
        onBack = onBack,
        onWatchVideo = openVideo,
        onStartExercise = onStartExercise,
        onRetry = viewModel::retry,
        snackbarHostState = snackbarHostState,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailsContent(
    uiState: ExerciseDetailsUiState,
    onBack: () -> Unit,
    onWatchVideo: (String) -> Unit,
    onStartExercise: (Long) -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
) {
    val exercise = (uiState as? ExerciseDetailsUiState.Success)?.exercise
    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text(exercise?.name.orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
        bottomBar = {
            if (exercise != null) {
                BottomAppBar {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        WatchVideoButton(onClick = { onWatchVideo(exercise.videoUrl) }, modifier = Modifier.weight(1f))
                        Button(
                            onClick = { onStartExercise(exercise.id) },
                            modifier = Modifier.weight(1f).testTag(ExerciseDetailsTestTags.START),
                        ) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = null)
                            Text(stringResource(R.string.workouts_start_exercise), Modifier.padding(start = 8.dp))
                        }
                    }
                }
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                ExerciseDetailsUiState.Loading -> LoadingContent()
                is ExerciseDetailsUiState.Error -> ErrorContent(uiState.message, onRetry = onRetry)
                ExerciseDetailsUiState.NotFound -> EmptyContent(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.exercise_not_found_title),
                    message = stringResource(R.string.exercise_not_found_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                )
                is ExerciseDetailsUiState.Success -> ExerciseDetailsBody(
                    exercise = uiState.exercise,
                    onWatchVideo = { onWatchVideo(uiState.exercise.videoUrl) },
                )
            }
        }
    }
}

@Composable
private fun ExerciseDetailsBody(exercise: YogaExercise, onWatchVideo: () -> Unit) {
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val hero: @Composable (Modifier) -> Unit = { modifier ->
            Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                ExerciseImage(
                    imageUrl = exercise.imageUrl,
                    contentDescription = stringResource(R.string.workouts_image_description, exercise.name),
                )
                exercise.imageCredit?.let { ImageCreditText(it) }
            }
        }
        if (maxWidth >= 600.dp) {
            // Landscape / large screens: image on the left, scrolling details on the right.
            Row(Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                Column(Modifier.weight(0.45f).verticalScroll(rememberScrollState())) {
                    hero(Modifier)
                }
                Column(
                    Modifier.weight(0.55f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(20.dp),
                ) {
                    DetailsSections(exercise, onWatchVideo)
                }
            }
        } else {
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                hero(Modifier.widthIn(max = 560.dp))
                DetailsSections(exercise, onWatchVideo)
            }
        }
    }
}

@Composable
private fun DetailsSections(exercise: YogaExercise, onWatchVideo: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(exercise.name, style = MaterialTheme.typography.headlineSmall)
        DifficultyChip(exercise.difficulty)
    }
    RecommendedCard(exercise)
    Section(stringResource(R.string.workouts_description)) {
        Text(exercise.description, style = MaterialTheme.typography.bodyLarge)
    }
    Section(stringResource(R.string.workouts_video_tutorial)) {
        VideoThumbnail(
            thumbnailUrl = exercise.videoThumbnailUrl,
            fallbackImageUrl = exercise.imageUrl,
            exerciseName = exercise.name,
            onClick = onWatchVideo,
        )
    }
    Section(stringResource(R.string.workouts_benefits)) {
        exercise.benefits.forEach { benefit ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(benefit, style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
    Section(stringResource(R.string.workouts_instructions), Modifier.testTag(ExerciseDetailsTestTags.INSTRUCTIONS)) {
        exercise.instructions.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(shape = CircleShape, color = MaterialTheme.colorScheme.primaryContainer, modifier = Modifier.size(28.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Text("${index + 1}", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
        modifier = Modifier.fillMaxWidth().testTag(ExerciseDetailsTestTags.SAFETY),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                Text(
                    stringResource(R.string.workouts_safety_tips),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                )
            }
            exercise.safetyTips.forEach { tip ->
                Text("• $tip", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
            }
        }
    }
    Text(
        stringResource(R.string.workouts_calories_disclaimer),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun RecommendedCard(exercise: YogaExercise) {
    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.workouts_recommended), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                Stat(Icons.Outlined.Timer, stringResource(R.string.workouts_duration), formatDuration(exercise.durationSeconds))
                Stat(
                    Icons.Outlined.Repeat,
                    stringResource(R.string.workouts_repetitions),
                    pluralStringResource(R.plurals.repetition_count, exercise.recommendedRepetitions, exercise.recommendedRepetitions),
                )
                Stat(
                    Icons.Outlined.LocalFireDepartment,
                    stringResource(R.string.workouts_calories),
                    stringResource(R.string.workouts_calories_value, exercise.approxCalories),
                )
            }
        }
    }
}

@Composable
private fun Stat(icon: ImageVector, label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
        Text(value, style = MaterialTheme.typography.titleMedium)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun Section(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        content()
    }
}

@Preview(showBackground = true, heightDp = 1400)
@Composable
private fun ExerciseDetailsPreview() {
    DailyYogaTheme {
        ExerciseDetailsContent(
            uiState = ExerciseDetailsUiState.Success(
                YogaExercise(
                    id = 301, categoryId = 3, name = "Standard Push-Up",
                    description = "Lower and raise your body from a straight-arm plank.",
                    imageUrl = BundledImage.uri("photo_standard_push_up"),
                    videoUrl = "https://www.youtube.com/watch?v=WDIpL0pjun0",
                    difficulty = Difficulty.INTERMEDIATE, durationSeconds = 40, recommendedRepetitions = 10,
                    benefits = listOf("Builds upper-body strength"),
                    instructions = listOf("Start in a high plank.", "Lower your chest.", "Push back up."),
                    safetyTips = listOf("Don't let your hips sag."),
                    approxCaloriesPerMinute = 7.0,
                ),
            ),
            onBack = {}, onWatchVideo = {}, onStartExercise = {}, onRetry = {},
        )
    }
}
