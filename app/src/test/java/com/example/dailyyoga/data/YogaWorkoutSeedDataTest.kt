package com.example.dailyyoga.data

import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.data.local.database.YogaWorkoutSeedData
import com.example.dailyyoga.data.local.entity.asDomain
import com.example.dailyyoga.domain.model.BundledImage
import com.example.dailyyoga.domain.model.YouTube
import com.example.dailyyoga.presentation.exercises.components.BundledExerciseImages
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Guards the content rules: 3 categories, 5 exercises each, unique images and valid video links. */
class YogaWorkoutSeedDataTest {
    private val categories = YogaWorkoutSeedData.categories
    private val exercises = YogaWorkoutSeedData.exercises

    @Test fun hasTheExpectedCategoriesInOrder() {
        assertEquals(
            listOf("Yoga with Stick", "Cardio / Jumping Jack", "Push-Up Workout", "Surya Namaskar (Sun Salutation)"),
            categories.map { it.name },
        )
        assertEquals(categories.size, categories.map { it.id }.toSet().size)
    }

    @Test fun everyCategoryHasItsExercisesInTheSpecifiedOrder() {
        val expected = mapOf(
            YogaWorkoutSeedData.STICK_CATEGORY_ID to listOf(
                "Stick Shoulder Rotation", "Stick Side Bend", "Stick Overhead Stretch", "Stick Back Stretch", "Stick Forward Bend",
            ),
            YogaWorkoutSeedData.CARDIO_CATEGORY_ID to listOf(
                "Jumping Jack", "Cross Jack", "Low Impact Jumping Jack", "Half Jumping Jack", "Star Jump",
            ),
            YogaWorkoutSeedData.PUSH_UP_CATEGORY_ID to listOf(
                "Standard Push-Up", "Knee Push-Up", "Wide Grip Push-Up", "Incline Push-Up", "Diamond Push-Up",
            ),
            YogaWorkoutSeedData.SURYA_NAMASKAR_CATEGORY_ID to listOf(
                "Prayer Pose (Pranamasana)", "Raised Arms Pose (Hasta Uttanasana)", "Hand to Foot Pose (Hasta Padasana)",
                "Equestrian Pose (Ashwa Sanchalanasana)", "Plank Pose (Dandasana)", "Eight-Limbed Salute (Ashtanga Namaskara)",
                "Cobra Pose (Bhujangasana)", "Downward Dog (Adho Mukha Svanasana)", "Complete Surya Namaskar Round",
            ),
        )
        assertEquals(24, exercises.size)
        expected.forEach { (categoryId, names) ->
            assertEquals(names, exercises.filter { it.categoryId == categoryId }.sortedBy { it.sortOrder }.map { it.name })
        }
    }

    @Test fun idsAreUniqueAndEveryExerciseBelongsToAKnownCategory() {
        assertEquals(exercises.size, exercises.map { it.id }.toSet().size)
        val categoryIds = categories.map { it.id }.toSet()
        assertTrue(exercises.all { it.categoryId in categoryIds })
    }

    @Test fun everyExerciseHasItsOwnBundledImage() {
        val images = exercises.map { it.imageUrl } + categories.map { it.imageUrl }
        assertEquals("images must not be reused", images.size, images.toSet().size)
        images.forEach { url ->
            assertTrue("$url is not a bundled drawable", BundledExerciseImages.contains(url))
        }
    }

    @Test fun everyExerciseHasItsOwnValidYouTubeVideo() {
        val urls = exercises.map { it.videoUrl }
        assertEquals("videos must not be reused", urls.size, urls.toSet().size)
        urls.forEach { url ->
            val id = YouTube.videoId(url)
            assertNotNull("$url is not a YouTube video URL", id)
            assertTrue(YouTube.isValidVideoId(id!!))
        }
    }

    @Test fun everyExerciseHasCompleteInformation() {
        exercises.map { it.asDomain() }.forEach { exercise ->
            val label = exercise.name
            assertTrue(label, exercise.description.isNotBlank())
            assertTrue(label, exercise.benefits.size >= 2)
            assertTrue(label, exercise.instructions.size >= 3)
            assertTrue(label, exercise.safetyTips.size >= 2)
            assertTrue(label, exercise.durationSeconds in 10..300)
            assertTrue(label, exercise.recommendedRepetitions > 0)
            assertTrue(label, exercise.approxCaloriesPerMinute > 0)
            assertNotNull(label, exercise.videoThumbnailUrl)
        }
        assertTrue(exercises.all { entity -> Difficulty.entries.any { it.name == entity.difficulty } })
    }

    @Test fun photosCarryCompleteAttributionAndIllustrationsNeedNone() {
        val photos = exercises.filter { BundledImage.drawableName(it.imageUrl)!!.startsWith("photo_") }
        assertEquals(listOf(201L, 205L, 301L, 304L), photos.map { it.id })
        photos.forEach { photo ->
            assertTrue(photo.name, photo.imageCredit.isNotBlank())
            assertTrue(photo.name, photo.imageSourceUrl.startsWith("https://"))
            val publicDomain = "Public domain" in photo.imageCredit
            assertEquals(photo.name, publicDomain, photo.imageLicenseUrl.isBlank())
            if (!publicDomain) assertTrue(photo.name, photo.imageLicenseUrl.startsWith("https://creativecommons.org/licenses/"))
        }
        (exercises - photos.toSet()).forEach { illustration ->
            assertTrue(illustration.name, illustration.imageCredit.isEmpty())
            assertTrue(illustration.name, BundledImage.drawableName(illustration.imageUrl)!!.startsWith("workout_"))
        }
    }

    @Test fun contentVersionIsSet() {
        assertTrue(YogaWorkoutSeedData.CONTENT_VERSION >= 3)
    }

    @Test fun suryaNamaskarCoversAllTwelveStepsWithBreathing() {
        val surya = exercises.filter { it.categoryId == YogaWorkoutSeedData.SURYA_NAMASKAR_CATEGORY_ID }.map { it.asDomain() }
        // Every one of steps 1-12 is named by exactly one pose.
        val stepsByPose = surya.dropLast(1).map { pose ->
            Regex("""Steps? (\d+)(?: and (\d+))?""").find(pose.description)!!.groupValues.drop(1).filter { it.isNotEmpty() }.map(String::toInt)
        }
        assertEquals((1..12).toList(), stepsByPose.flatten().sorted())

        val round = surya.last()
        assertEquals("Complete Surya Namaskar Round", round.name)
        assertEquals(13, round.instructions.size) // 12 steps + repeat on the other side
        round.instructions.take(12).forEach { step ->
            assertTrue(step, step.endsWith("Breathe in.") || step.endsWith("Breathe out."))
        }
        assertTrue(round.recommendedRepetitions >= 3)
    }
}
