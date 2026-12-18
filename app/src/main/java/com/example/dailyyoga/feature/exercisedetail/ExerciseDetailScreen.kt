package com.example.dailyyoga.feature.exercisedetail

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.dailyyoga.R
import com.example.dailyyoga.core.data.catalog.ExerciseCatalog
import com.example.dailyyoga.core.designsystem.DailyYogaTheme
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.ui.EmptyContent
import com.example.dailyyoga.core.ui.ErrorContent
import com.example.dailyyoga.core.ui.ExerciseTags
import com.example.dailyyoga.core.ui.LoadingContent
import com.example.dailyyoga.core.ui.icon

object ExerciseDetailTestTags {
    const val PRACTICE = "exercise_detail_practice"
}

@Composable
fun ExerciseDetailScreen(
    onBack: () -> Unit,
    onPractice: (String) -> Unit,
    viewModel: ExerciseDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ExerciseDetailContent(uiState = uiState, onBack = onBack, onPractice = onPractice)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExerciseDetailContent(
    uiState: ExerciseDetailUiState,
    onBack: () -> Unit,
    onPractice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text((uiState as? ExerciseDetailUiState.Success)?.exercise?.name.orEmpty()) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.action_back))
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState is ExerciseDetailUiState.Success) {
                ExtendedFloatingActionButton(
                    onClick = { onPractice(uiState.exercise.id) },
                    icon = { Icon(Icons.Filled.PlayArrow, contentDescription = null) },
                    text = { Text(stringResource(R.string.exercise_practice)) },
                    modifier = Modifier.testTag(ExerciseDetailTestTags.PRACTICE),
                )
            }
        },
    ) { padding ->
        Box(Modifier.padding(padding).fillMaxSize()) {
            when (uiState) {
                ExerciseDetailUiState.Loading -> LoadingContent()
                is ExerciseDetailUiState.Error -> ErrorContent(uiState.message)
                ExerciseDetailUiState.NotFound -> EmptyContent(
                    icon = Icons.Outlined.SearchOff,
                    title = stringResource(R.string.exercise_not_found_title),
                    message = stringResource(R.string.exercise_not_found_message),
                    actionLabel = stringResource(R.string.action_back),
                    onAction = onBack,
                )
                is ExerciseDetailUiState.Success -> ExerciseDetailBody(uiState.exercise)
            }
        }
    }
}

@Composable
private fun ExerciseDetailBody(exercise: Exercise) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(180.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                exercise.category.icon,
                contentDescription = null,
                modifier = Modifier.size(96.dp),
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        Text(exercise.sanskritName, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
        ExerciseTags(exercise)
        Text(exercise.description, style = MaterialTheme.typography.bodyLarge)

        Text(stringResource(R.string.exercise_how_to), style = MaterialTheme.typography.titleMedium)
        exercise.steps.forEachIndexed { index, step ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.size(28.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("${index + 1}", style = MaterialTheme.typography.labelLarge)
                }
                Text(step, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            }
        }

        Text(stringResource(R.string.exercise_benefits), style = MaterialTheme.typography.titleMedium)
        exercise.benefits.forEach { benefit ->
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CheckCircle, null, tint = MaterialTheme.colorScheme.primary)
                Text(benefit, style = MaterialTheme.typography.bodyMedium)
            }
        }
        // Leave room so the FAB doesn't cover the last item.
        Box(Modifier.height(72.dp))
    }
}

@Preview(showBackground = true)
@Composable
private fun ExerciseDetailPreview() = DailyYogaTheme {
    ExerciseDetailContent(
        uiState = ExerciseDetailUiState.Success(ExerciseCatalog.exercises.first()),
        onBack = {},
        onPractice = {},
    )
}
