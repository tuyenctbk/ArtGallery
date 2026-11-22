package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.MetMuseumRepository
import com.example.data.model.SlideshowConfig
import com.example.data.model.SoundscapeType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("ArtGallery TV", appName)
    }

    @Test
    fun `slideshow config persists across repository instances`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val repo1 = MetMuseumRepository(context)
        val customConfig = SlideshowConfig(
            intervalSeconds = 60,
            autoHidePlacard = false,
            showClock = false,
            soundscape = SoundscapeType.RAIN_SKYLIGHT,
            kenBurnsEffect = false,
            deskStandMode = true,
            ambientBacklight = true,
            ambientGlowIntensity = 1.0f,
            museumFrameMatte = false,
            shakeToNext = false
        )
        repo1.saveSlideshowConfig(customConfig)

        val repo2 = MetMuseumRepository(context)
        val loaded = repo2.loadSlideshowConfig()
        assertEquals(60, loaded.intervalSeconds)
        assertFalse(loaded.autoHidePlacard)
        assertFalse(loaded.showClock)
        assertEquals(SoundscapeType.RAIN_SKYLIGHT, loaded.soundscape)
        assertFalse(loaded.kenBurnsEffect)
        assertTrue(loaded.deskStandMode)
        assertEquals(1.0f, loaded.ambientGlowIntensity, 0.01f)
        assertFalse(loaded.museumFrameMatte)
        assertFalse(loaded.shakeToNext)
    }
}
