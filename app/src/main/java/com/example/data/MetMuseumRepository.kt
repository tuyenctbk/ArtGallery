package com.example.data

import android.content.Context
import com.example.R
import com.example.data.db.ArtGalleryDatabase
import com.example.data.db.CachedArtworkEntity
import com.example.data.db.FavoriteArtworkEntity
import com.example.data.model.Artwork
import com.example.data.model.CategoryType
import com.example.data.model.MuseumCategory
import com.example.data.model.SlideshowConfig
import com.example.data.model.SoundscapeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class MetMuseumRepository(private val context: Context) {

    companion object {
        private const val MET_API_BASE = "https://collectionapi.metmuseum.org/public/collection/v1"
        const val USER_AGENT = "ArtGalleryTV/1.3 (Android; Metropolitan Museum Open Access Client)"
    }

    private val db = ArtGalleryDatabase.getInstance(context)
    private val favoriteDao = db.favoriteArtworkDao()
    private val prefs = context.getSharedPreferences("art_gallery_patron_prefs", Context.MODE_PRIVATE)
    private val configPrefs = context.getSharedPreferences("art_gallery_config_prefs", Context.MODE_PRIVATE)

    private val _isPatron = MutableStateFlow(prefs.getBoolean("is_patron", false))
    val isPatron: StateFlow<Boolean> = _isPatron.asStateFlow()

    private val _patronTier = MutableStateFlow(prefs.getString("patron_tier", "") ?: "")
    val patronTier: StateFlow<String> = _patronTier.asStateFlow()

    private val _slideCount = MutableStateFlow(prefs.getInt("slide_count", 0))
    val slideCount: StateFlow<Int> = _slideCount.asStateFlow()

    private val _hasDismissedMilestone = MutableStateFlow(prefs.getBoolean("dismissed_milestone", false))
    val hasDismissedMilestone: StateFlow<Boolean> = _hasDismissedMilestone.asStateFlow()

    fun setPatronStatus(isPatron: Boolean, tier: String) {
        _isPatron.value = isPatron
        _patronTier.value = tier
        prefs.edit()
            .putBoolean("is_patron", isPatron)
            .putString("patron_tier", tier)
            .putBoolean("dismissed_milestone", true)
            .apply()
    }

    fun incrementSlideCount() {
        val count = _slideCount.value + 1
        _slideCount.value = count
        prefs.edit().putInt("slide_count", count).apply()
    }

    fun dismissMilestone() {
        _hasDismissedMilestone.value = true
        prefs.edit().putBoolean("dismissed_milestone", true).apply()
    }

    fun loadSlideshowConfig(): SlideshowConfig {
        val soundscapeName = configPrefs.getString("soundscape", SoundscapeType.MUTE.name)
        val soundscape = SoundscapeType.entries.find { it.name == soundscapeName } ?: SoundscapeType.MUTE
        val savedCatId = configPrefs.getString("active_category_id", "all") ?: "all"
        val savedCategory = baseCategories.find { it.id == savedCatId } ?: baseCategories.first()
        return SlideshowConfig(
            intervalSeconds = configPrefs.getInt("interval_seconds", 15).coerceIn(10, 600),
            autoHidePlacard = configPrefs.getBoolean("auto_hide_placard", true),
            placardTimeoutSeconds = configPrefs.getInt("placard_timeout_seconds", 12),
            showClock = configPrefs.getBoolean("show_clock", true),
            soundscape = soundscape,
            departmentFilter = configPrefs.getString("department_filter", savedCategory.title) ?: savedCategory.title,
            activeCategory = savedCategory,
            favoritesOnly = savedCatId == "favorites",
            kenBurnsEffect = configPrefs.getBoolean("ken_burns_effect", true),
            deskStandMode = configPrefs.getBoolean("desk_stand_mode", false),
            showMuseumLogo = configPrefs.getBoolean("show_museum_logo", true),
            ambientBacklight = configPrefs.getBoolean("ambient_backlight", true),
            ambientGlowIntensity = configPrefs.getFloat("ambient_glow_intensity", 0.75f).coerceIn(0.2f, 1.0f),
            museumFrameMatte = configPrefs.getBoolean("museum_frame_matte", true),
            shakeToNext = configPrefs.getBoolean("shake_to_next", true),
            shakeThresholdG = configPrefs.getFloat("shake_threshold_g", 2.3f)
        )
    }

    fun saveSlideshowConfig(config: SlideshowConfig) {
        configPrefs.edit()
            .putInt("interval_seconds", config.intervalSeconds)
            .putBoolean("auto_hide_placard", config.autoHidePlacard)
            .putInt("placard_timeout_seconds", config.placardTimeoutSeconds)
            .putBoolean("show_clock", config.showClock)
            .putString("soundscape", config.soundscape.name)
            .putString("department_filter", config.departmentFilter)
            .putString("active_category_id", config.activeCategory?.id ?: "all")
            .putBoolean("ken_burns_effect", config.kenBurnsEffect)
            .putBoolean("desk_stand_mode", config.deskStandMode)
            .putBoolean("show_museum_logo", config.showMuseumLogo)
            .putBoolean("ambient_backlight", config.ambientBacklight)
            .putFloat("ambient_glow_intensity", config.ambientGlowIntensity)
            .putBoolean("museum_frame_matte", config.museumFrameMatte)
            .putBoolean("shake_to_next", config.shakeToNext)
            .putFloat("shake_threshold_g", config.shakeThresholdG)
            .apply()
    }

    fun loadSavedCategoryId(): String {
        return configPrefs.getString("active_category_id", "all") ?: "all"
    }

    val favoriteIds: Flow<Set<Int>> = favoriteDao.getFavoriteIdsFlow().map { it.toSet() }
    val favoriteArtworksFlow: Flow<List<Artwork>> = favoriteDao.getAllFavorites().map { list ->
        list.map { it.toArtwork() }
    }

    suspend fun toggleFavorite(artwork: Artwork): Boolean = withContext(Dispatchers.IO) {
        val isFav = favoriteDao.isFavorite(artwork.id)
        if (isFav) {
            favoriteDao.deleteFavoriteById(artwork.id)
            false
        } else {
            favoriteDao.insertFavorite(FavoriteArtworkEntity.fromArtwork(artwork))
            true
        }
    }

    suspend fun isFavorite(artworkId: Int): Boolean = withContext(Dispatchers.IO) {
        favoriteDao.isFavorite(artworkId)
    }

    // Base navigation & movement search filters (titles/descriptions localized; thumbnails & departments populated live from the Met API)
    val baseCategories: List<MuseumCategory> = listOf(
        MuseumCategory(
            id = "all",
            title = context.getString(R.string.cat_all_title),
            categoryType = CategoryType.ALL,
            query = "painting",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_all_desc)
        ),
        MuseumCategory(
            id = "favorites",
            title = context.getString(R.string.cat_favorites_title),
            categoryType = CategoryType.FAVORITES,
            thumbnailUrl = "",
            description = context.getString(R.string.cat_favorites_desc)
        ),
        MuseumCategory(
            id = "mv_impressionism",
            title = context.getString(R.string.cat_impressionism_title),
            categoryType = CategoryType.MOVEMENT,
            query = "Impressionism",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_impressionism_desc)
        ),
        MuseumCategory(
            id = "mv_post_impressionism",
            title = context.getString(R.string.cat_post_impressionism_title),
            categoryType = CategoryType.MOVEMENT,
            query = "Post-Impressionism",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_post_impressionism_desc)
        ),
        MuseumCategory(
            id = "mv_renaissance",
            title = context.getString(R.string.cat_renaissance_title),
            categoryType = CategoryType.MOVEMENT,
            query = "Renaissance",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_renaissance_desc)
        ),
        MuseumCategory(
            id = "mv_dutch_golden_age",
            title = context.getString(R.string.cat_dutch_title),
            categoryType = CategoryType.MOVEMENT,
            query = "Dutch Golden Age",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_dutch_desc)
        ),
        MuseumCategory(
            id = "mv_baroque",
            title = context.getString(R.string.cat_baroque_title),
            categoryType = CategoryType.MOVEMENT,
            query = "Baroque",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_baroque_desc)
        ),
        MuseumCategory(
            id = "mv_ukiyo_e",
            title = context.getString(R.string.cat_ukiyoe_title),
            categoryType = CategoryType.MOVEMENT,
            query = "woodblock print",
            thumbnailUrl = "",
            description = context.getString(R.string.cat_ukiyoe_desc)
        )
    )

    suspend fun fetchDepartmentsFromMetApi(): List<MuseumCategory> = withContext(Dispatchers.IO) {
        val dynamicDepartments = mutableListOf<MuseumCategory>()
        var conn: HttpURLConnection? = null
        try {
            conn = URL("$MET_API_BASE/departments").openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            if (conn.responseCode == 200) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                val root = JSONObject(json)
                val departmentsArray = root.optJSONArray("departments")
                if (departmentsArray != null) {
                    for (i in 0 until departmentsArray.length()) {
                        val deptObj = departmentsArray.optJSONObject(i) ?: continue
                        val deptId = deptObj.optInt("departmentId", -1)
                        val displayName = deptObj.optString("displayName", "")
                        if (deptId > 0 && displayName.isNotBlank()) {
                            dynamicDepartments.add(
                                MuseumCategory(
                                    id = "dept_$deptId",
                                    title = displayName,
                                    categoryType = CategoryType.DEPARTMENT,
                                    departmentId = deptId,
                                    query = displayName,
                                    thumbnailUrl = "",
                                    description = context.getString(R.string.cat_met_department_desc, deptId)
                                )
                            )
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Return base categories if offline
        } finally {
            conn?.disconnect()
        }
        baseCategories + dynamicDepartments
    }

    suspend fun getCachedArtworksForCategory(category: MuseumCategory): List<Artwork> = withContext(Dispatchers.IO) {
        val favSet = favoriteIds.first()
        if (category.categoryType == CategoryType.FAVORITES) {
            return@withContext favoriteArtworksFlow.first()
        }
        val cachedByCat = favoriteDao.getCachedArtworksByCategory(category.id)
        val entities = if (cachedByCat.isNotEmpty()) {
            cachedByCat
        } else if (category.categoryType == CategoryType.ALL) {
            favoriteDao.getAllCachedArtworks()
        } else {
            emptyList()
        }
        entities.map { it.toArtwork(isFavorite = favSet.contains(it.id)) }
    }

    suspend fun fetchArtworksFromMetApi(category: MuseumCategory): List<Artwork> = withContext(Dispatchers.IO) {
        val favSet = favoriteIds.first()
        if (category.categoryType == CategoryType.FAVORITES) {
            return@withContext favoriteArtworksFlow.first()
        }

        val fetchedList = mutableListOf<Artwork>()
        try {
            val rawQuery = when {
                category.query.isNotBlank() -> category.query
                category.categoryType == CategoryType.DEPARTMENT -> category.title
                else -> "painting"
            }
            val encodedQuery = URLEncoder.encode(rawQuery, "UTF-8")
            val primaryEndpoint = if (category.departmentId != null) {
                "$MET_API_BASE/search?departmentId=${category.departmentId}&hasImages=true&isHighlight=true&q=$encodedQuery"
            } else {
                "$MET_API_BASE/search?hasImages=true&isHighlight=true&q=$encodedQuery"
            }

            var objectIds = fetchSearchObjectIds(primaryEndpoint)
            if (objectIds.size < 6 && category.departmentId != null) {
                val fallbackEndpoint = "$MET_API_BASE/search?departmentId=${category.departmentId}&hasImages=true&q=*"
                objectIds = (objectIds + fetchSearchObjectIds(fallbackEndpoint)).distinct()
            }

            if (objectIds.isNotEmpty()) {
                val selectedIds = objectIds.take(20)
                val details = coroutineScope {
                    selectedIds.map { id ->
                        async { fetchMetMuseumObjectDetails(id, favSet) }
                    }.awaitAll().filterNotNull()
                }
                fetchedList.addAll(details.distinctBy { it.id })
            }
        } catch (_: Exception) {
            // Fall back to previously cached real API records if network is unavailable
        }

        if (fetchedList.isNotEmpty()) {
            val entities = fetchedList.map { CachedArtworkEntity.fromArtwork(it, category.id) }
            favoriteDao.insertCachedArtworks(entities)
            return@withContext fetchedList
        }

        return@withContext getCachedArtworksForCategory(category)
    }

    private fun fetchSearchObjectIds(endpointUrl: String): List<Int> {
        var conn: HttpURLConnection? = null
        return try {
            conn = URL(endpointUrl).openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            if (conn.responseCode == 200) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                val obj = JSONObject(json)
                val arr = obj.optJSONArray("objectIDs")
                if (arr != null && arr.length() > 0) {
                    (0 until minOf(32, arr.length())).map { arr.getInt(it) }
                } else {
                    emptyList()
                }
            } else {
                emptyList()
            }
        } catch (_: Exception) {
            emptyList()
        } finally {
            conn?.disconnect()
        }
    }

    suspend fun fetchMetMuseumObjectDetails(
        objectId: Int,
        favSetOverride: Set<Int>? = null
    ): Artwork? = withContext(Dispatchers.IO) {
        val favSet = favSetOverride ?: favoriteIds.first()
        var conn: HttpURLConnection? = null
        try {
            val url = URL("$MET_API_BASE/objects/$objectId")
            conn = url.openConnection() as HttpURLConnection
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.connectTimeout = 6000
            conn.readTimeout = 6000
            if (conn.responseCode == 200) {
                val json = conn.inputStream.bufferedReader().use { it.readText() }
                val obj = JSONObject(json)
                val primaryImageSmall = obj.optString("primaryImageSmall", "")
                val primaryImage = obj.optString("primaryImage", "")
                val fullResUrl = primaryImage.ifEmpty { primaryImageSmall }
                val thumbUrl = primaryImageSmall.ifEmpty { primaryImage }
                if (fullResUrl.isNotEmpty()) {
                    val title = obj.optString("title", "").ifBlank { context.getString(R.string.artwork_untitled) }
                    val artist = obj.optString("artistDisplayName", "")
                        .ifBlank { obj.optString("culture", "") }
                        .ifBlank { obj.optString("department", "") }
                    val classification = obj.optString("classification", "")
                    val objectName = obj.optString("objectName", "")
                    val dynasty = obj.optString("dynasty", "")
                    val reign = obj.optString("reign", "")
                    val repositoryName = obj.optString("repository", "")
                    val galleryNumber = obj.optString("GalleryNumber", "")

                    val dynamicSummary = buildList {
                        if (objectName.isNotBlank()) add(objectName)
                        if (classification.isNotBlank() && !classification.equals(objectName, ignoreCase = true)) {
                            add(context.getString(R.string.meta_classification, classification))
                        }
                        if (dynasty.isNotBlank()) add(context.getString(R.string.meta_dynasty, dynasty))
                        if (reign.isNotBlank()) add(context.getString(R.string.meta_reign, reign))
                        if (galleryNumber.isNotBlank()) add(context.getString(R.string.meta_on_view_gallery, galleryNumber))
                        if (repositoryName.isNotBlank()) add(repositoryName)
                    }.joinToString(" • ")

                    return@withContext Artwork(
                        id = obj.optInt("objectID", objectId),
                        title = title,
                        artistDisplayName = artist,
                        artistDisplayBio = obj.optString("artistDisplayBio", ""),
                        objectDate = obj.optString("objectDate", ""),
                        medium = obj.optString("medium", ""),
                        dimensions = obj.optString("dimensions", ""),
                        department = obj.optString("department", ""),
                        creditLine = obj.optString("creditLine", ""),
                        accessionNumber = obj.optString("accessionNumber", ""),
                        imageUrl = fullResUrl,
                        thumbnailUrl = thumbUrl,
                        culture = obj.optString("culture", ""),
                        period = obj.optString("period", ""),
                        isHighlight = obj.optBoolean("isHighlight", false),
                        isFavorite = favSet.contains(objectId),
                        description = dynamicSummary
                    )
                }
            }
        } catch (_: Exception) {
            // Ignore individual object fetch errors
        } finally {
            conn?.disconnect()
        }
        return@withContext null
    }
}
