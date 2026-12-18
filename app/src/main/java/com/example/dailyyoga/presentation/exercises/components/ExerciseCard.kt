package com.example.dailyyoga.presentation.exercises.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Card
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.dailyyoga.R
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.ui.formatDuration
import com.example.dailyyoga.core.ui.labelRes
import com.example.dailyyoga.domain.model.YogaExercise

object ExerciseCardTestTags {
    fun card(id: Long) = "exercise_card_$id"
    fun viewDetails(id: Long) = "exercise_view_details_$id"
}

/** Grid card for one exercise: image, name, difficulty, recommended duration and a details button. */
@Composable
fun ExerciseCard(
    exercise: YogaExercise,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(onClick = onViewDetails, modifier = modifier.testTag(ExerciseCardTestTags.card(exercise.id))) {
        ExerciseImage(
            imageUrl = exercise.imageUrl,
            contentDescription = stringResource(R.string.workouts_image_description, exercise.name),
            modifier = Modifier.padding(start = 8.dp, top = 8.dp, end = 8.dp),
        )
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                exercise.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            DifficultyChip(exercise.difficulty)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                MetaItem(Icons.Outlined.Timer, formatDuration(exercise.durationSeconds))
                MetaItem(
                    Icons.Outlined.Repeat,
                    pluralStringResource(R.plurals.repetition_count, exercise.recommendedRepetitions, exercise.recommendedRepetitions),
                )
            }
            FilledTonalButton(
                onClick = onViewDetails,
                modifier = Modifier.fillMaxWidth().testTag(ExerciseCardTestTags.viewDetails(exercise.id)),
            ) {
                Text(stringResource(R.string.workouts_view_details))
            }
        }
    }
}

/** A read-only difficulty label, coloured by level. */
@Composable
fun DifficultyChip(difficulty: Difficulty, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    val (container, content) = when (difficulty) {
        Difficulty.BEGINNER -> colors.primaryContainer to colors.onPrimaryContainer
        Difficulty.INTERMEDIATE -> colors.secondaryContainer to colors.onSecondaryContainer
        Difficulty.ADVANCED -> colors.tertiaryContainer to colors.onTertiaryContainer
    }
    Surface(color = container, contentColor = content, shape = RoundedCornerShape(8.dp), modifier = modifier) {
        Text(
            stringResource(difficulty.labelRes),
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
        )
    }
}

@Composable
private fun MetaItem(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
