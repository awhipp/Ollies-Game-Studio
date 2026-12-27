package com.example.gamelets.paintbycolor

const val MAX_PAINT_UNDO_STEPS: Int = 30

data class PaintByColorState(
    val activeTemplate: PaintTemplate = PaintTemplate.DINO,
    val selectedColorId: String = "red",
    val fillsByTemplate: Map<PaintTemplate, Map<String, String>> = emptyMap(),
    val undoByTemplate: Map<PaintTemplate, List<Map<String, String>>> = emptyMap(),
    val celebratedTemplates: Set<PaintTemplate> = emptySet(),
    val celebrationTrigger: Int = 0,
) {
    val activeFills: Map<String, String>
        get() = fillsByTemplate[activeTemplate].orEmpty()

    val canUndo: Boolean
        get() = undoByTemplate[activeTemplate]?.isNotEmpty() == true

    val canClear: Boolean
        get() = activeFills.isNotEmpty()

    val filledCount: Int
        get() {
            val validIds = templateSegments(activeTemplate).mapTo(mutableSetOf()) { it.id }
            return activeFills.keys.count { it in validIds }
        }

    val totalSegmentCount: Int
        get() = templateSegments(activeTemplate).size

    val isTemplateComplete: Boolean
        get() = totalSegmentCount > 0 && filledCount >= totalSegmentCount
}

data class FillSegmentResult(
    val nextState: PaintByColorState,
    val didFill: Boolean,
    val didCompleteTemplate: Boolean,
)

data class PaintUndoResult(
    val nextState: PaintByColorState,
    val didUndo: Boolean,
)

data class PaintClearResult(
    val nextState: PaintByColorState,
    val didClear: Boolean,
)

fun createInitialPaintByColorState(): PaintByColorState = PaintByColorState()

fun selectPaintColor(
    state: PaintByColorState,
    colorId: String,
): PaintByColorState = state.copy(selectedColorId = colorId)

fun selectPaintTemplate(
    state: PaintByColorState,
    template: PaintTemplate,
): PaintByColorState = state.copy(activeTemplate = template)

/**
 * Fills [segmentId] in the active template with the currently selected color.
 * Calm, zero-pressure design: every color is allowed in every region.
 */
fun fillSegment(
    state: PaintByColorState,
    segmentId: String,
): FillSegmentResult {
    val template = state.activeTemplate
    val validIds = templateSegments(template).mapTo(mutableSetOf()) { it.id }
    if (segmentId !in validIds) {
        return FillSegmentResult(state, didFill = false, didCompleteTemplate = false)
    }

    val currentFills = state.activeFills
    val chosenColor = state.selectedColorId
    if (currentFills[segmentId] == chosenColor) {
        return FillSegmentResult(state, didFill = false, didCompleteTemplate = false)
    }

    val updatedFills = currentFills + (segmentId to chosenColor)
    val updatedUndoStack = (state.undoByTemplate[template].orEmpty() + listOf(currentFills))
        .takeLast(MAX_PAINT_UNDO_STEPS)

    val allFilled = updatedFills.keys.containsAll(validIds)
    val didComplete = allFilled && template !in state.celebratedTemplates
    val updatedCelebrated = if (didComplete) {
        state.celebratedTemplates + template
    } else {
        state.celebratedTemplates
    }

    val nextState = state.copy(
        fillsByTemplate = state.fillsByTemplate + (template to updatedFills),
        undoByTemplate = state.undoByTemplate + (template to updatedUndoStack),
        celebratedTemplates = updatedCelebrated,
        celebrationTrigger = if (didComplete) state.celebrationTrigger + 1 else state.celebrationTrigger,
    )
    return FillSegmentResult(
        nextState = nextState,
        didFill = true,
        didCompleteTemplate = didComplete,
    )
}

/**
 * Restores the previous fill snapshot for the active template (including
 * bringing everything back right after a one-tap Clear).
 */
fun undoActiveTemplate(state: PaintByColorState): PaintUndoResult {
    val template = state.activeTemplate
    val stack = state.undoByTemplate[template].orEmpty()
    if (stack.isEmpty()) {
        return PaintUndoResult(state, didUndo = false)
    }

    val restoredFills = stack.last()
    val remainingStack = stack.dropLast(1)
    val validIds = templateSegments(template).mapTo(mutableSetOf()) { it.id }
    val stillComplete = restoredFills.keys.containsAll(validIds)
    val updatedCelebrated = if (stillComplete) {
        state.celebratedTemplates
    } else {
        state.celebratedTemplates - template
    }

    val nextState = state.copy(
        fillsByTemplate = state.fillsByTemplate + (template to restoredFills),
        undoByTemplate = state.undoByTemplate + (template to remainingStack),
        celebratedTemplates = updatedCelebrated,
    )
    return PaintUndoResult(nextState = nextState, didUndo = true)
}

/**
 * One-tap clear for the active template. Snapshots the previous state onto
 * the undo stack so accidental clears are always forgivingly reversible.
 */
fun clearActiveTemplate(state: PaintByColorState): PaintClearResult {
    val template = state.activeTemplate
    val currentFills = state.activeFills
    if (currentFills.isEmpty()) {
        return PaintClearResult(state, didClear = false)
    }

    val updatedUndoStack = (state.undoByTemplate[template].orEmpty() + listOf(currentFills))
        .takeLast(MAX_PAINT_UNDO_STEPS)

    val nextState = state.copy(
        fillsByTemplate = state.fillsByTemplate + (template to emptyMap()),
        undoByTemplate = state.undoByTemplate + (template to updatedUndoStack),
        celebratedTemplates = state.celebratedTemplates - template,
    )
    return PaintClearResult(nextState = nextState, didClear = true)
}

/**
 * Maps a raw canvas pixel coordinate onto the centered square [0..1] x [0..1]
 * viewport used to render templates so landscape aspect ratios never distort art.
 */
fun mapCanvasPointToTemplateNorm(
    x: Float,
    y: Float,
    canvasWidth: Float,
    canvasHeight: Float,
    paddingFraction: Float = 0.04f,
): NormPoint {
    val minDim = minOf(canvasWidth, canvasHeight)
    if (minDim <= 0f) return NormPoint(-1f, -1f)
    val side = minDim * (1f - paddingFraction * 2f)
    val left = (canvasWidth - side) / 2f
    val top = (canvasHeight - side) / 2f
    return NormPoint(
        x = (x - left) / side,
        y = (y - top) / side,
    )
}
