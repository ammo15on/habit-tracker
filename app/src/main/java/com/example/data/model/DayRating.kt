package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RatingType(val label: String, val emoji: String) {
  BEST("Best", "😊"),
  AVERAGE("Average", "😐"),
  WORST("Worst", "😞")
}

data class EffectiveDayRating(
  val rating: RatingType?,
  val isAuto: Boolean
)

object DayRatingAutoRules {
  const val AVERAGE_THRESHOLD_SECONDS = 3600L // > 1 hour
  const val BEST_THRESHOLD_SECONDS = 14400L   // > 4 hours

  fun resolve(manualRating: RatingType?, totalSeconds: Long): EffectiveDayRating {
    if (manualRating != null) return EffectiveDayRating(manualRating, isAuto = false)
    return when {
      totalSeconds > BEST_THRESHOLD_SECONDS -> EffectiveDayRating(RatingType.BEST, isAuto = true)
      totalSeconds > AVERAGE_THRESHOLD_SECONDS -> EffectiveDayRating(RatingType.AVERAGE, isAuto = true)
      else -> EffectiveDayRating(null, isAuto = false)
    }
  }
}

@Entity(tableName = "day_ratings")
data class DayRating(
  @PrimaryKey
  val date: String, // Format: YYYY-MM-DD
  val rating: String // BEST, AVERAGE, WORST
) {
  val ratingType: RatingType?
    get() = try {
      RatingType.valueOf(rating)
    } catch (_: Exception) {
      null
    }
}
