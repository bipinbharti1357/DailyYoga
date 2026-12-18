package com.example.dailyyoga.domain

import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.data.local.entity.YogaExerciseEntity
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.ImageCredit
import com.example.dailyyoga.domain.model.YouTube
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkoutModelTest {

    @Test fun youTubeVideoId_acceptsCommonUrlForms() {
        listOf(
            "https://www.youtube.com/watch?v=uLVt6u15L98",
            "https://youtube.com/watch?v=uLVt6u15L98&t=10s",
            "https://m.youtube.com/watch?feature=share&v=uLVt6u15L98",
            "https://youtu.be/uLVt6u15L98",
            "https://www.youtube.com/shorts/uLVt6u15L98",
            "https://www.youtube.com/embed/uLVt6u15L98?rel=0",
        ).forEach { assertEquals(it, "uLVt6u15L98", YouTube.videoId(it)) }
    }

    @Test fun youTubeVideoId_rejectsOtherUrls() {
        listOf(
            "https://example.com/watch?v=uLVt6u15L98",
            "https://www.youtube.com/watch?v=short",
            "https://www.youtube.com/results?search_query=jumping+jack",
            "",
        ).forEach { assertNull(it, YouTube.videoId(it)) }
        assertFalse(YouTube.isValidVideoId("bad id!"))
    }

    @Test fun youTubeThumbnailAndWatchUrls() {
        assertEquals("https://img.youtube.com/vi/abcdefghijk/hqdefault.jpg", YouTube.thumbnailUrl("abcdefghijk"))
        assertEquals("abcdefghijk", YouTube.videoId(YouTube.watchUrl("abcdefghijk")))
    }

    @Test fun bundledImageUri_roundTrips() {
        val uri = BundledImage.uri("workout_star_jump")
        assertTrue(uri.startsWith("android.resource://"))
        assertEquals("workout_star_jump", BundledImage.drawableName(uri))
        assertNull(BundledImage.drawableName("https://example.com/image.png"))
    }

    @Test fun entityMapping_splitsListsAndEstimatesCalories() {
        val exercise = YogaExerciseEntity(
            id = 1, categoryId = 1, name = "Test", description = "d",
            imageUrl = BundledImage.uri("x"), videoUrl = YouTube.watchUrl("abcdefghijk"),
            difficulty = "ADVANCED", durationSeconds = 90, recommendedRepetitions = 5,
            benefits = "One\nTwo\n", instructions = "Step 1\n\n Step 2 ", safetyTips = "Careful",
            approxCaloriesPerMinute = 8.0, sortOrder = 0,
        ).asDomain()

        assertEquals(listOf("One", "Two"), exercise.benefits)
        assertEquals(listOf("Step 1", "Step 2"), exercise.instructions)
        assertEquals(Difficulty.ADVANCED, exercise.difficulty)
        assertEquals(12, exercise.approxCalories) // 8 kcal/min * 1.5 min
        assertEquals("https://img.youtube.com/vi/abcdefghijk/hqdefault.jpg", exercise.videoThumbnailUrl)
    }

    @Test fun entityMapping_unknownDifficultyFallsBackToBeginner() {
        val exercise = YogaExerciseEntity(
            id = 1, categoryId = 1, name = "Test", description = "d", imageUrl = "", videoUrl = "",
            difficulty = "EXPERT", durationSeconds = 30, recommendedRepetitions = 5,
            benefits = "", instructions = "", safetyTips = "", approxCaloriesPerMinute = 1.0, sortOrder = 0,
        ).asDomain()
        assertEquals(Difficulty.BEGINNER, exercise.difficulty)
        assertNull(exercise.videoThumbnailUrl)
    }

    @Test fun entityMapping_imageCredit() {
        val base = YogaExerciseEntity(
            id = 1, categoryId = 1, name = "Test", description = "d", imageUrl = "", videoUrl = "",
            difficulty = "BEGINNER", durationSeconds = 30, recommendedRepetitions = 5,
            benefits = "", instructions = "", safetyTips = "", approxCaloriesPerMinute = 1.0, sortOrder = 0,
        )
        assertNull(base.asDomain().imageCredit)

        val credited = base.copy(
            imageCredit = "Photo by A, CC BY 3.0",
            imageSourceUrl = "https://commons.wikimedia.org/wiki/File:A.jpg",
            imageLicenseUrl = "https://creativecommons.org/licenses/by/3.0/",
        ).asDomain().imageCredit
        assertEquals(
            ImageCredit("Photo by A, CC BY 3.0", "https://commons.wikimedia.org/wiki/File:A.jpg", "https://creativecommons.org/licenses/by/3.0/"),
            credited,
        )
        assertNull(base.copy(imageCredit = "PD photo", imageSourceUrl = "https://x").asDomain().imageCredit!!.licenseUrl)
    }
}
