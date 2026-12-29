package com.example

import androidx.compose.ui.graphics.luminance
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.ToyMagenta
import com.example.ui.theme.ToyOlive
import com.example.ui.theme.ToySlate
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetColorContrastTest {

    @Test
    fun newTileColors_meetWcagAaAgainstWhiteText() {
        listOf(ToyOlive, ToyMagenta, ToySlate).forEach { color ->
            val ratio = (PaperWhite.luminance() + 0.05f) / (color.luminance() + 0.05f)
            assertTrue("$color contrast $ratio", ratio >= 4.5f)
        }
    }
}
