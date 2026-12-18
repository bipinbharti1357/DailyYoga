package com.example.dailyyoga.presentation.exercises.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.compose.AsyncImagePainter
import com.example.dailyyoga.R
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.ImageCredit

/** Every image in the workout section uses the same 4:3 frame so lists and details line up. */
const val EXERCISE_IMAGE_ASPECT_RATIO = 4f / 3f

val ExerciseImageShape = RoundedCornerShape(16.dp)

object ExerciseImageTestTags {
    const val LOADING = "exercise_image_loading"
    const val ERROR = "exercise_image_error"
    const val CREDIT = "exercise_image_credit"
}

/** Attribution line for a licensed photo, with tappable links to its source page and licence. */
@Composable
fun ImageCreditText(credit: ImageCredit, modifier: Modifier = Modifier) {
    val linkStyle = TextLinkStyles(
        style = SpanStyle(color = MaterialTheme.colorScheme.primary, textDecoration = TextDecoration.Underline),
    )
    val source = stringResource(R.string.workouts_image_credit_source)
    val license = stringResource(R.string.workouts_image_credit_license)
    val text = buildAnnotatedString {
        append(credit.text)
        append(" ")
        withLink(LinkAnnotation.Url(credit.sourceUrl, linkStyle)) { append(source) }
        credit.licenseUrl?.let { url ->
            append(" · ")
            withLink(LinkAnnotation.Url(url, linkStyle)) { append(license) }
        }
    }
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.testTag(ExerciseImageTestTags.CREDIT),
    )
}

/**
 * Shows an exercise or category image.
 *
 * Bundled illustrations (`android.resource://…/drawable/<name>`) render synchronously and work offline.
 * Any other URL is loaded with Coil, which caches it on disk, behind loading and error placeholders.
 */
@Composable
fun ExerciseImage(
    imageUrl: String,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    aspectRatio: Float = EXERCISE_IMAGE_ASPECT_RATIO,
    shape: Shape = ExerciseImageShape,
    contentScale: ContentScale = ContentScale.Crop,
) {
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(aspectRatio)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center,
    ) {
        val bundled = BundledImage.drawableName(imageUrl)
        if (bundled != null) {
            val drawable = BundledExerciseImages.drawableFor(bundled)
            if (drawable != null) {
                Image(
                    painter = painterResource(drawable),
                    contentDescription = contentDescription,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = contentScale,
                )
            } else {
                ImageErrorPlaceholder()
            }
        } else {
            RemoteImage(imageUrl, contentDescription, contentScale)
        }
    }
}

@Composable
internal fun RemoteImage(
    url: String,
    contentDescription: String?,
    contentScale: ContentScale,
    modifier: Modifier = Modifier,
    fallback: (@Composable () -> Unit)? = null,
) {
    var state by remember(url) { mutableStateOf<AsyncImagePainter.State>(AsyncImagePainter.State.Empty) }
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        AsyncImage(
            model = url,
            contentDescription = contentDescription,
            modifier = Modifier.fillMaxSize(),
            contentScale = contentScale,
            onState = { state = it },
        )
        when (state) {
            is AsyncImagePainter.State.Empty, is AsyncImagePainter.State.Loading -> ImageLoadingPlaceholder()
            is AsyncImagePainter.State.Error -> fallback?.invoke() ?: ImageErrorPlaceholder()
            is AsyncImagePainter.State.Success -> Unit
        }
    }
}

@Composable
private fun ImageLoadingPlaceholder() {
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .testTag(ExerciseImageTestTags.LOADING),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator(Modifier.size(28.dp), strokeWidth = 3.dp)
    }
}

@Composable
private fun ImageErrorPlaceholder() {
    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .testTag(ExerciseImageTestTags.ERROR),
        verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            Icons.Outlined.BrokenImage,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(32.dp),
        )
        Text(
            stringResource(R.string.workouts_image_error),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Maps bundled image names stored in the database to drawables. Referencing each drawable here keeps
 * it in the APK even with resource shrinking, and avoids looking resources up by name at runtime.
 */
object BundledExerciseImages {
    private val drawables: Map<String, Int> = mapOf(
        "category_yoga_with_stick" to R.drawable.category_yoga_with_stick,
        "category_cardio_jumping_jack" to R.drawable.category_cardio_jumping_jack,
        "category_push_up_workout" to R.drawable.category_push_up_workout,
        "category_surya_namaskar" to R.drawable.category_surya_namaskar,
        "workout_stick_shoulder_rotation" to R.drawable.workout_stick_shoulder_rotation,
        "workout_stick_side_bend" to R.drawable.workout_stick_side_bend,
        "workout_stick_overhead_stretch" to R.drawable.workout_stick_overhead_stretch,
        "workout_stick_back_stretch" to R.drawable.workout_stick_back_stretch,
        "workout_stick_forward_bend" to R.drawable.workout_stick_forward_bend,
        "workout_cross_jack" to R.drawable.workout_cross_jack,
        "workout_low_impact_jumping_jack" to R.drawable.workout_low_impact_jumping_jack,
        "workout_half_jumping_jack" to R.drawable.workout_half_jumping_jack,
        "workout_knee_push_up" to R.drawable.workout_knee_push_up,
        "workout_wide_grip_push_up" to R.drawable.workout_wide_grip_push_up,
        "workout_diamond_push_up" to R.drawable.workout_diamond_push_up,
        "workout_surya_prayer_pose" to R.drawable.workout_surya_prayer_pose,
        "workout_surya_raised_arms_pose" to R.drawable.workout_surya_raised_arms_pose,
        "workout_surya_hand_to_foot_pose" to R.drawable.workout_surya_hand_to_foot_pose,
        "workout_surya_equestrian_pose" to R.drawable.workout_surya_equestrian_pose,
        "workout_surya_plank_pose" to R.drawable.workout_surya_plank_pose,
        "workout_surya_eight_limbed_salute" to R.drawable.workout_surya_eight_limbed_salute,
        "workout_surya_cobra_pose" to R.drawable.workout_surya_cobra_pose,
        "workout_surya_downward_dog" to R.drawable.workout_surya_downward_dog,
        "workout_surya_full_round" to R.drawable.workout_surya_full_round,
        // Licensed photos (Wikimedia Commons, Flickr); attribution is stored with each exercise.
        "photo_jumping_jack" to R.drawable.photo_jumping_jack,
        "photo_standard_push_up" to R.drawable.photo_standard_push_up,
        "photo_incline_push_up" to R.drawable.photo_incline_push_up,
        "photo_star_jump" to R.drawable.photo_star_jump,
    )

    @DrawableRes
    fun drawableFor(name: String): Int? = drawables[name]

    fun contains(imageUrl: String): Boolean = BundledImage.drawableName(imageUrl)?.let(drawables::containsKey) == true
}
