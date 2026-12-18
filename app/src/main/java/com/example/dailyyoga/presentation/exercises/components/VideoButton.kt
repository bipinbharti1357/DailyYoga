package com.example.dailyyoga.presentation.exercises.components

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.SmartDisplay
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.example.dailyyoga.R

object VideoTestTags {
    const val WATCH_VIDEO = "watch_video"
    const val THUMBNAIL = "video_thumbnail"
}

private const val YOUTUBE_PACKAGE = "com.google.android.youtube"

/**
 * Opens [url] in the YouTube app when it is installed, otherwise in any app that can view it
 * (usually the browser). Returns false when no app can open it.
 */
fun Context.openVideo(url: String): Boolean {
    val uri = url.toUri()
    val candidates = listOf(
        Intent(Intent.ACTION_VIEW, uri).setPackage(YOUTUBE_PACKAGE),
        Intent(Intent.ACTION_VIEW, uri),
    )
    for (intent in candidates) {
        try {
            startActivity(intent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Try the next option.
        }
    }
    return false
}

/** Returns a callback that opens a video URL and calls [onUnavailable] if nothing can play it. */
@Composable
fun rememberVideoLauncher(onUnavailable: () -> Unit): (String) -> Unit {
    val context = LocalContext.current
    return remember(context, onUnavailable) {
        { url -> if (!context.openVideo(url)) onUnavailable() }
    }
}

@Composable
fun WatchVideoButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    OutlinedButton(onClick = onClick, modifier = modifier.testTag(VideoTestTags.WATCH_VIDEO)) {
        Icon(Icons.Outlined.SmartDisplay, contentDescription = null)
        Text(stringResource(R.string.workouts_watch_video), Modifier.padding(start = 8.dp))
    }
}

/**
 * The video's YouTube thumbnail with a play badge. When the thumbnail can't load (for example offline)
 * the bundled exercise illustration is shown instead.
 */
@Composable
fun VideoThumbnail(
    thumbnailUrl: String?,
    fallbackImageUrl: String,
    exerciseName: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val description = stringResource(R.string.workouts_video_thumbnail, exerciseName)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .clip(ExerciseImageShape)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .clickable(role = Role.Button, onClick = onClick)
                .testTag(VideoTestTags.THUMBNAIL),
            contentAlignment = Alignment.Center,
        ) {
            val fallback: @Composable () -> Unit = {
                ExerciseImage(fallbackImageUrl, contentDescription = null, aspectRatio = 16f / 9f)
            }
            if (thumbnailUrl != null) {
                RemoteImage(thumbnailUrl, description, ContentScale.Crop, fallback = fallback)
            } else {
                fallback()
            }
            Box(
                Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.6f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = Color.White, modifier = Modifier.size(40.dp))
            }
            Icon(
                Icons.AutoMirrored.Outlined.OpenInNew,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
                    .padding(6.dp)
                    .size(16.dp),
            )
        }
    }
}
