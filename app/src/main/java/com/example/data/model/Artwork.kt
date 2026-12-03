package com.example.data.model

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import com.example.R

@Immutable
data class Artwork(
    val id: Int,
    val title: String,
    val artistDisplayName: String,
    val artistDisplayBio: String = "",
    val objectDate: String = "",
    val medium: String = "",
    val dimensions: String = "",
    val department: String = "",
    val creditLine: String = "",
    val accessionNumber: String = "",
    val imageUrl: String,
    val thumbnailUrl: String = imageUrl,
    val culture: String = "",
    val period: String = "",
    val isHighlight: Boolean = true,
    val isFavorite: Boolean = false,
    val description: String = ""
)

enum class SoundscapeType(
    @param:StringRes val displayNameRes: Int,
    @param:StringRes val descriptionRes: Int
) {
    MUTE(R.string.sound_mute, R.string.sound_mute_desc),
    MUSEUM_HALL(R.string.sound_museum_hall, R.string.sound_museum_hall_desc),
    RAIN_SKYLIGHT(R.string.sound_rain, R.string.sound_rain_desc),
    GENTLE_PIANO(R.string.sound_piano, R.string.sound_piano_desc),
    HEARTH_FIRE(R.string.sound_hearth, R.string.sound_hearth_desc),
    OCEAN_BREEZE(R.string.sound_ocean, R.string.sound_ocean_desc)
}

enum class CategoryType {
    ALL, FAVORITES, DEPARTMENT, MOVEMENT
}

@Immutable
data class MuseumCategory(
    val id: String,
    val title: String,
    val categoryType: CategoryType,
    val departmentId: Int? = null,
    val query: String = "",
    val thumbnailUrl: String,
    val description: String
)

@Immutable
data class SlideshowConfig(
    val intervalSeconds: Int = 15,
    val autoHidePlacard: Boolean = true,
    val placardTimeoutSeconds: Int = 12,
    val showClock: Boolean = true,
    val soundscape: SoundscapeType = SoundscapeType.MUTE,
    val departmentFilter: String = "",
    val activeCategory: MuseumCategory? = null,
    val favoritesOnly: Boolean = false,
    val kenBurnsEffect: Boolean = true,
    val deskStandMode: Boolean = false,
    val showMuseumLogo: Boolean = true,
    val ambientBacklight: Boolean = true,
    val ambientGlowIntensity: Float = 0.75f,
    val museumFrameMatte: Boolean = true,
    val shakeToNext: Boolean = true,
    val shakeThresholdG: Float = 2.3f
)
