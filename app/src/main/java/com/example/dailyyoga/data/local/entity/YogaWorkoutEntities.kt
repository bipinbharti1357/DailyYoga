package com.example.dailyyoga.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.dailyyoga.core.model.Difficulty
import com.example.dailyyoga.domain.model.ImageCredit
import com.example.dailyyoga.domain.model.YogaCategory
import com.example.dailyyoga.domain.model.YogaExercise

@Entity(tableName = "yoga_categories")
data class YogaCategoryEntity(
    @PrimaryKey val id: Long,
    val name: String,
    val description: String,
    val imageUrl: String,
)

@Entity(
    tableName = "yoga_exercises",
    foreignKeys = [
        ForeignKey(
            entity = YogaCategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["categoryId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("categoryId")],
)
data class YogaExerciseEntity(
    @PrimaryKey val id: Long,
    val categoryId: Long,
    val name: String,
    val description: String,
    val imageUrl: String,
    val videoUrl: String,
    /** Name of a [Difficulty] constant. */
    val difficulty: String,
    val durationSeconds: Int,
    val recommendedRepetitions: Int,
    /** List fields are stored one item per line. */
    val benefits: String,
    val instructions: String,
    val safetyTips: String,
    @ColumnInfo(defaultValue = "0") val approxCaloriesPerMinute: Double,
    /** Position of the exercise inside its category. */
    @ColumnInfo(defaultValue = "0") val sortOrder: Int,
    /** Attribution for third-party photos; empty for the app's own illustrations. */
    @ColumnInfo(defaultValue = "") val imageCredit: String = "",
    @ColumnInfo(defaultValue = "") val imageSourceUrl: String = "",
    @ColumnInfo(defaultValue = "") val imageLicenseUrl: String = "",
)

/** Version of the built-in content stored in the database, so changed content is applied once. */
@Entity(tableName = "content_versions")
data class ContentVersionEntity(
    @PrimaryKey val key: String,
    val version: Int,
)

/** Result row for category queries that also count exercises. */
data class YogaCategoryWithCount(
    @Embedded val category: YogaCategoryEntity,
    val exerciseCount: Int,
)

private const val LIST_SEPARATOR = "\n"

internal fun List<String>.joinLines(): String = joinToString(LIST_SEPARATOR)

internal fun String.splitLines(): List<String> = split(LIST_SEPARATOR).map(String::trim).filter(String::isNotEmpty)

fun YogaCategoryWithCount.asDomain() = YogaCategory(
    id = category.id,
    name = category.name,
    description = category.description,
    imageUrl = category.imageUrl,
    exerciseCount = exerciseCount,
)

fun YogaExerciseEntity.asDomain() = YogaExercise(
    id = id,
    categoryId = categoryId,
    name = name,
    description = description,
    imageUrl = imageUrl,
    videoUrl = videoUrl,
    difficulty = Difficulty.entries.firstOrNull { it.name == difficulty } ?: Difficulty.BEGINNER,
    durationSeconds = durationSeconds,
    recommendedRepetitions = recommendedRepetitions,
    benefits = benefits.splitLines(),
    instructions = instructions.splitLines(),
    safetyTips = safetyTips.splitLines(),
    approxCaloriesPerMinute = approxCaloriesPerMinute,
    imageCredit = imageCredit.takeIf { it.isNotBlank() }?.let {
        ImageCredit(text = it, sourceUrl = imageSourceUrl, licenseUrl = imageLicenseUrl.ifBlank { null })
    },
)
