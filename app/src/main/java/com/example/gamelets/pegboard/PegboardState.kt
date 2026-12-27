package com.example.gamelets.pegboard

const val PEGBOARD_ROWS: Int = 5
const val PEGBOARD_COLS: Int = 8
const val MAX_PEGBOARD_UNDO: Int = 24

enum class PegColor(val id: String, val noteIndex: Int) {
    RED("red", 0),
    ORANGE("orange", 1),
    YELLOW("yellow", 2),
    GREEN("green", 3),
    BLUE("blue", 4),
    PURPLE("purple", 5),
    PINK("pink", 6),
    TEAL("teal", 7),
}

enum class PegPattern(val id: String) {
    BLANK("blank"),
    HEART("heart"),
    SUN("sun"),
    BOAT("boat"),
    FLOWER("flower"),
}

data class PegboardState(
    val cells: List<PegColor?> = List(PEGBOARD_ROWS * PEGBOARD_COLS) { null },
    val activeColor: PegColor = PegColor.RED,
    val activePattern: PegPattern = PegPattern.BLANK,
    val undoStack: List<List<PegColor?>> = emptyList(),
) {
    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val filledCount: Int
        get() = cells.count { it != null }

    fun cellAt(row: Int, col: Int): PegColor? =
        if (row in 0 until PEGBOARD_ROWS && col in 0 until PEGBOARD_COLS) {
            cells[row * PEGBOARD_COLS + col]
        } else {
            null
        }
}

fun patternGuideColor(pattern: PegPattern, row: Int, col: Int): PegColor? = when (pattern) {
    PegPattern.BLANK -> null
    PegPattern.HEART -> when (row to col) {
        0 to 2, 0 to 5,
        1 to 1, 1 to 2, 1 to 3, 1 to 4, 1 to 5, 1 to 6,
        2 to 1, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 2 to 6,
        3 to 2, 3 to 3, 3 to 4, 3 to 5,
        4 to 3, 4 to 4,
        -> PegColor.PINK
        else -> null
    }
    PegPattern.SUN -> when (row to col) {
        1 to 3, 1 to 4, 2 to 2, 2 to 3, 2 to 4, 2 to 5, 3 to 3, 3 to 4 -> PegColor.YELLOW
        0 to 3, 0 to 4, 2 to 0, 2 to 7, 4 to 3, 4 to 4 -> PegColor.ORANGE
        0 to 1, 0 to 6, 4 to 1, 4 to 6 -> PegColor.ORANGE
        else -> null
    }
    PegPattern.BOAT -> when (row to col) {
        0 to 4, 1 to 4, 2 to 4 -> PegColor.YELLOW
        1 to 3, 2 to 2, 2 to 3 -> PegColor.PINK
        3 to 1, 3 to 2, 3 to 3, 3 to 4, 3 to 5, 3 to 6 -> PegColor.RED
        4 to 0, 4 to 1, 4 to 2, 4 to 3, 4 to 4, 4 to 5, 4 to 6, 4 to 7 -> PegColor.BLUE
        else -> null
    }
    PegPattern.FLOWER -> when (row to col) {
        1 to 3, 1 to 4 -> PegColor.YELLOW
        0 to 3, 0 to 4, 1 to 2, 1 to 5, 2 to 3, 2 to 4 -> PegColor.PURPLE
        3 to 3, 3 to 4, 4 to 3, 4 to 4 -> PegColor.GREEN
        3 to 2, 3 to 5 -> PegColor.TEAL
        else -> null
    }
}

fun createInitialPegboardState(): PegboardState = PegboardState()

fun selectPegColor(state: PegboardState, color: PegColor): PegboardState =
    state.copy(activeColor = color)

fun selectPegPattern(state: PegboardState, pattern: PegPattern): PegboardState =
    state.copy(activePattern = pattern)

data class PegTapResult(
    val nextState: PegboardState,
    val placed: Boolean,
)

/**
 * Tapping an empty hole pops in a peg of the active color.
 * Tapping a peg with a different color swaps it to the active color.
 * Tapping a peg with the same active color gently pops it back out.
 */
fun tapPegCell(state: PegboardState, row: Int, col: Int): PegTapResult {
    if (row !in 0 until PEGBOARD_ROWS || col !in 0 until PEGBOARD_COLS) {
        return PegTapResult(state, placed = false)
    }
    val idx = row * PEGBOARD_COLS + col
    val current = state.cells[idx]
    val nextVal = if (current == state.activeColor) null else state.activeColor
    val nextCells = state.cells.toMutableList().apply { this[idx] = nextVal }
    val nextUndo = (state.undoStack + listOf(state.cells)).takeLast(MAX_PEGBOARD_UNDO)
    return PegTapResult(
        nextState = state.copy(cells = nextCells, undoStack = nextUndo),
        placed = nextVal != null,
    )
}

fun undoPegboard(state: PegboardState): PegboardState {
    if (state.undoStack.isEmpty()) return state
    val prev = state.undoStack.last()
    return state.copy(cells = prev, undoStack = state.undoStack.dropLast(1))
}

fun clearPegboard(state: PegboardState): PegboardState {
    if (state.filledCount == 0) return state
    val nextUndo = (state.undoStack + listOf(state.cells)).takeLast(MAX_PEGBOARD_UNDO)
    return state.copy(
        cells = List(PEGBOARD_ROWS * PEGBOARD_COLS) { null },
        undoStack = nextUndo,
    )
}
