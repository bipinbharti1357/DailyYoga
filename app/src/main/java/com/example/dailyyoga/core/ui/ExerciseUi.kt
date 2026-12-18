package com.example.dailyyoga.core.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Accessibility
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Chair
import androidx.compose.material.icons.outlined.ChangeCircle
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.dailyyoga.R
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.core.model.Exercise
import com.example.dailyyoga.core.model.ExerciseCategory

val ExerciseCategory.icon: ImageVector
    get() = when (this) {
        ExerciseCategory.STANDING -> Icons.Outlined.Accessibility
        ExerciseCategory.SEATED -> Icons.Outlined.Chair
        ExerciseCategory.BALANCE -> Icons.Outlined.Balance
        ExerciseCategory.BACKBEND -> Icons.Outlined.Spa
        ExerciseCategory.FORWARD_BEND -> Icons.Outlined.SelfImprovement
        ExerciseCategory.TWIST -> Icons.Outlined.ChangeCircle
        ExerciseCategory.INVERSION -> Icons.Outlined.SwapVert
        ExerciseCategory.RELAXATION -> Icons.Outlined.Bedtime
        ExerciseCategory.BREATHING -> Icons.Outlined.Air
        ExerciseCategory.WORKOUT -> Icons.Outlined.FitnessCenter
    }

@get:StringRes
val ExerciseCategory.labelRes: Int
    get() = when (this) {
        ExerciseCategory.STANDING -> R.string.category_standing
        ExerciseCategory.SEATED -> R.string.category_seated
        ExerciseCategory.BALANCE -> R.string.category_balance
        ExerciseCategory.BACKBEND -> R.string.category_backbend
        ExerciseCategory.FORWARD_BEND -> R.string.category_forward_bend
        ExerciseCategory.TWIST -> R.string.category_twist
        ExerciseCategory.INVERSION -> R.string.category_inversion
        ExerciseCategory.RELAXATION -> R.string.category_relaxation
        ExerciseCategory.BREATHING -> R.string.category_breathing
        ExerciseCategory.WORKOUT -> R.string.category_workout
    }

@get:StringRes
val Difficulty.labelRes: Int
    get() = when (this) {
        Difficulty.BEGINNER -> R.string.difficulty_beginner
        Difficulty.INTERMEDIATE -> R.string.difficulty_intermediate
        Difficulty.ADVANCED -> R.string.difficulty_advanced
    }

/** "1:05" style clock text. */
fun formatClock(totalSeconds: Int): String {
    val safe = totalSeconds.coerceAtLeast(0)
    return "%d:%02d".format(safe / 60, safe % 60)
}

@Composable
fun formatDuration(totalSeconds: Int): String {
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return when {
        minutes == 0 -> stringResource(R.string.duration_seconds, seconds)
        seconds == 0 -> stringResource(R.string.duration_minutes, minutes)
        else -> stringResource(R.string.duration_minutes_seconds, minutes, seconds)
    }
}

@Composable
fun CategoryIcon(category: ExerciseCategory, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(MaterialTheme.colorScheme.secondaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
fun ExerciseListItem(
    exercise: Exercise,
    modifier: Modifier = Modifier,
    trailing: @Composable (() -> Unit)? = null,
) {
    ListItem(
        modifier = modifier,
        leadingContent = { CategoryIcon(exercise.category) },
        headlineContent = { Text(exercise.name) },
        supportingContent = {
            Column {
                Text(exercise.sanskritName, style = MaterialTheme.typography.bodySmall)
                Text(
                    "${stringResource(exercise.difficulty.labelRes)} · ${formatDuration(exercise.durationSeconds)}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        },
        trailingContent = trailing,
    )
}

@Composable
fun ExerciseTags(exercise: Exercise, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        SuggestionChip(onClick = {}, label = { Text(stringResource(exercise.category.labelRes)) })
        SuggestionChip(onClick = {}, label = { Text(stringResource(exercise.difficulty.labelRes)) })
        SuggestionChip(onClick = {}, label = { Text(formatDuration(exercise.durationSeconds)) })
    }
}
