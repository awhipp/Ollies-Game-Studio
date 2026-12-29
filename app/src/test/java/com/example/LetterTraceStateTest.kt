package com.example

import com.example.gamelets.lettertrace.LetterGlyphs
import com.example.gamelets.lettertrace.LetterTraceState
import com.example.gamelets.lettertrace.TraceColor
import com.example.gamelets.lettertrace.TracePoint
import com.example.gamelets.lettertrace.TraceStroke
import com.example.gamelets.lettertrace.addTraceStroke
import com.example.gamelets.lettertrace.clearTrace
import com.example.gamelets.lettertrace.selectTraceLetter
import com.example.gamelets.lettertrace.stepTraceLetter
import com.example.gamelets.lettertrace.toggleTraceCase
import com.example.gamelets.lettertrace.undoTrace
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LetterTraceStateTest {

    private fun stroke(points: List<TracePoint>) = TraceStroke(points, TraceColor.RED)

    private fun traceAll(state: LetterTraceState): Pair<LetterTraceState, Int> {
        var next = state
        var completions = 0
        LetterGlyphs.getValue(state.glyph).forEach {
            val result = addTraceStroke(next, stroke(it))
            next = result.state
            if (result.justCompleted) completions++
        }
        return next to completions
    }

    @Test
    fun everyGlyph_staysOnCanvasAndCompletesOnceWhenItsPathIsTraced() {
        val glyphs = ('A'..'Z') + ('a'..'z')
        assertEquals(glyphs.toSet(), LetterGlyphs.keys)
        glyphs.forEach { glyph ->
            LetterGlyphs.getValue(glyph).flatten().forEach {
                assertTrue("$glyph leaves canvas at $it", it.x in 0.07f..0.93f && it.y in 0.07f..0.93f)
            }
            val start = LetterTraceState(letter = glyph.uppercaseChar(), lowercase = glyph.isLowerCase())
            val (done, completions) = traceAll(start)
            assertTrue("$glyph did not complete", done.celebrated)
            assertEquals("$glyph celebrated more than once", 1, completions)
            assertEquals(0, traceAll(done).second)
        }
    }

    @Test
    fun offPathScribbleAndMissingStroke_doNotComplete() {
        val scribble = stroke(listOf(TracePoint(0.02f, 0.02f), TracePoint(0.05f, 0.98f)))
        assertFalse(addTraceStroke(LetterTraceState(), scribble).state.celebrated)

        var state = LetterTraceState()
        LetterGlyphs.getValue('A').dropLast(1).forEach { state = addTraceStroke(state, stroke(it)).state }
        assertFalse("A must need its crossbar", state.celebrated)
    }

    @Test
    fun undoClearAndLetterChanges_resetTheRightThings() {
        val (done, _) = traceAll(LetterTraceState())
        assertEquals(done.strokes.size - 1, undoTrace(done).strokes.size)
        assertTrue(clearTrace(done).strokes.isEmpty())
        assertFalse(clearTrace(done).celebrated)
        assertEquals('Z', stepTraceLetter(done, -1).letter)
        assertEquals('A', stepTraceLetter(selectTraceLetter(done, 'Z'), 1).letter)
        assertEquals('a', toggleTraceCase(done).glyph)
        assertTrue(toggleTraceCase(done).strokes.isEmpty())
    }
}
