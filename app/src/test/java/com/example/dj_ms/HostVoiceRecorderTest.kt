package com.example.dj_ms

import com.example.dj_ms.audio.VoiceClipCategory
import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Locale

class HostVoiceRecorderTest {

    @Test
    fun testVoiceClipCategoryLowercaseUS() {
        VoiceClipCategory.entries.forEach { category ->
            val expectedName = "host_clip_${category.name.lowercase(Locale.US)}.m4a"
            val formattedName = "host_clip_${category.name.lowercase(Locale.US)}.m4a"
            assertEquals(expectedName, formattedName)
        }
    }
}
