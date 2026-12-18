package com.example.dailyyoga.domain.model

import androidx.compose.runtime.Immutable
import com.example.dailyyoga.core.model.Difficulty
import kotlin.math.roundToInt

/**
 * An exercise inside a [YogaCategory].
 *
 * [imageUrl] is either a bundled drawable (see [BundledImage]) or a remote image URL.
 * [videoUrl] is a YouTube watch URL for the exercise's tutorial.
 */
@Immutable
data class YogaExercise(
    val id: Long,
    val categoryId: Long,
    val name: String,
    val description: String,
    val imageUrl: String,
    val videoUrl: String,
    val difficulty: Difficulty,
    val durationSeconds: Int,
    val recommendedRepetitions: Int,
    val benefits: List<String>,
    val instructions: List<String>,
    val safetyTips: List<String>,
    /** Approximate energy use; an estimate for an average adult, not a measurement. */
    val approxCaloriesPerMinute: Double,
    /** Required attribution when [imageUrl] is a third-party photo; null for the app's own illustrations. */
    val imageCredit: ImageCredit? = null,
) {
    /** Approximate calories for one set at the recommended duration. */
    val approxCalories: Int
        get() = (approxCaloriesPerMinute * durationSeconds / 60.0).roundToInt()

    /** Thumbnail for [videoUrl], or null when the URL is not a recognised YouTube link. */
    val videoThumbnailUrl: String?
        get() = YouTube.videoId(videoUrl)?.let(YouTube::thumbnailUrl)
}

/** Attribution for a licensed photo: shown under the image, linking to its source and licence. */
@Immutable
data class ImageCredit(
    val text: String,
    val sourceUrl: String,
    val licenseUrl: String?,
)
