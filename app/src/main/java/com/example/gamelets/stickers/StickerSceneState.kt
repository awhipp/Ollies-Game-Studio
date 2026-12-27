package com.example.gamelets.stickers

import com.example.gamelets.learn.AllAnimalIds

const val MAX_STICKERS: Int = 30
const val MAX_UNDO_STEPS: Int = 20
const val STICKER_MARGIN_X: Float = 0.06f
const val STICKER_MARGIN_Y: Float = 0.10f

enum class StickerBackdrop(val id: String) {
    FARM("farm"),
    OCEAN("ocean"),
    SPACE("space"),
    SUNNY_PARK("sunny_park"),
}

data class StickerDefinition(
    val id: String,
    val isAnimal: Boolean,
)

/**
 * Curated chunky sticker catalog: reuses all 8 Animal Friends (with offline
 * animal sounds) plus 7 cheerful storybook scene stickers.
 */
val DefaultStickers: List<StickerDefinition> = listOf(
    StickerDefinition("cow", isAnimal = true),
    StickerDefinition("duck", isAnimal = true),
    StickerDefinition("dog", isAnimal = true),
    StickerDefinition("cat", isAnimal = true),
    StickerDefinition("frog", isAnimal = true),
    StickerDefinition("lion", isAnimal = true),
    StickerDefinition("elephant", isAnimal = true),
    StickerDefinition("monkey", isAnimal = true),
    StickerDefinition("dino", isAnimal = false),
    StickerDefinition("star", isAnimal = false),
    StickerDefinition("sun", isAnimal = false),
    StickerDefinition("cloud", isAnimal = false),
    StickerDefinition("rocket", isAnimal = false),
    StickerDefinition("whale", isAnimal = false),
    StickerDefinition("tree", isAnimal = false),
)

private val AnimalIdSet: Set<String> = AllAnimalIds.toSet()

fun isAnimalSticker(stickerId: String): Boolean = stickerId in AnimalIdSet

data class PlacedSticker(
    val instanceId: Long,
    val stickerId: String,
    val xNorm: Float,
    val yNorm: Float,
    val zOrder: Long,
    val bounceTrigger: Int = 0,
)

data class StickerSceneState(
    val backdrop: StickerBackdrop = StickerBackdrop.FARM,
    val selectedStickerId: String = DefaultStickers.first().id,
    val stickers: List<PlacedSticker> = emptyList(),
    val undoStack: List<List<PlacedSticker>> = emptyList(),
    val nextInstanceId: Long = 1L,
    val nextZOrder: Long = 1L,
    val capBounceTrigger: Int = 0,
) {
    val canUndo: Boolean
        get() = undoStack.isNotEmpty()

    val isAtCapacity: Boolean
        get() = stickers.size >= MAX_STICKERS
}

data class StampResult(
    val nextState: StickerSceneState,
    val didStamp: Boolean,
    val placedSticker: PlacedSticker?,
)

fun clampStickerPosition(
    xNorm: Float,
    yNorm: Float,
): Pair<Float, Float> {
    val safeX = xNorm.coerceIn(STICKER_MARGIN_X, 1f - STICKER_MARGIN_X)
    val safeY = yNorm.coerceIn(STICKER_MARGIN_Y, 1f - STICKER_MARGIN_Y)
    return safeX to safeY
}

fun createInitialStickerSceneState(): StickerSceneState = StickerSceneState()

/**
 * Switches the storybook backdrop while keeping all placed stickers intact
 * so toddlers can put a cow in space or a whale on the farm.
 */
fun selectBackdrop(
    state: StickerSceneState,
    backdrop: StickerBackdrop,
): StickerSceneState = state.copy(backdrop = backdrop)

fun selectSticker(
    state: StickerSceneState,
    stickerId: String,
): StickerSceneState =
    if (DefaultStickers.any { it.id == stickerId }) {
        state.copy(selectedStickerId = stickerId)
    } else {
        state
    }

/**
 * Stamps the selected sticker at a clamped normalized position. Enforces a
 * hard cap at [MAX_STICKERS] so already-placed story stickers never vanish
 * unexpectedly, bumping [StickerSceneState.capBounceTrigger] for gentle feedback.
 */
fun stampSticker(
    state: StickerSceneState,
    xNorm: Float,
    yNorm: Float,
): StampResult {
    if (state.isAtCapacity) {
        return StampResult(
            nextState = state.copy(capBounceTrigger = state.capBounceTrigger + 1),
            didStamp = false,
            placedSticker = null,
        )
    }
    val (clampedX, clampedY) = clampStickerPosition(xNorm, yNorm)
    val placed = PlacedSticker(
        instanceId = state.nextInstanceId,
        stickerId = state.selectedStickerId,
        xNorm = clampedX,
        yNorm = clampedY,
        zOrder = state.nextZOrder,
        bounceTrigger = 1,
    )
    return StampResult(
        nextState = state.copy(
            stickers = state.stickers + placed,
            undoStack = state.withUndoSnapshot(state.stickers),
            nextInstanceId = state.nextInstanceId + 1L,
            nextZOrder = state.nextZOrder + 1L,
        ),
        didStamp = true,
        placedSticker = placed,
    )
}

/**
 * Returns the topmost (highest [PlacedSticker.zOrder]) placed sticker whose
 * forgiving hit box contains `(xNorm, yNorm)`.
 */
fun hitTestSticker(
    state: StickerSceneState,
    xNorm: Float,
    yNorm: Float,
    halfWidthNorm: Float,
    halfHeightNorm: Float,
): PlacedSticker? = state.stickers
    .asSequence()
    .sortedByDescending { it.zOrder }
    .firstOrNull { sticker ->
        xNorm in (sticker.xNorm - halfWidthNorm)..(sticker.xNorm + halfWidthNorm) &&
            yNorm in (sticker.yNorm - halfHeightNorm)..(sticker.yNorm + halfHeightNorm)
    }

fun bringStickerToFront(
    state: StickerSceneState,
    instanceId: Long,
    bumpBounce: Boolean = true,
): StickerSceneState {
    if (state.stickers.none { it.instanceId == instanceId }) return state
    val nextZ = state.nextZOrder
    return state.copy(
        stickers = state.stickers.map { sticker ->
            if (sticker.instanceId == instanceId) {
                sticker.copy(
                    zOrder = nextZ,
                    bounceTrigger = if (bumpBounce) sticker.bounceTrigger + 1 else sticker.bounceTrigger,
                )
            } else {
                sticker
            }
        },
        nextZOrder = nextZ + 1L,
    )
}

fun pushUndoSnapshot(state: StickerSceneState): StickerSceneState =
    state.copy(undoStack = state.withUndoSnapshot(state.stickers))

fun moveSticker(
    state: StickerSceneState,
    instanceId: Long,
    xNorm: Float,
    yNorm: Float,
): StickerSceneState {
    if (state.stickers.none { it.instanceId == instanceId }) return state
    val (clampedX, clampedY) = clampStickerPosition(xNorm, yNorm)
    return state.copy(
        stickers = state.stickers.map { sticker ->
            if (sticker.instanceId == instanceId) {
                sticker.copy(xNorm = clampedX, yNorm = clampedY)
            } else {
                sticker
            }
        },
    )
}

/**
 * Restores the previous sticker snapshot (covering stamps, drags, and clears).
 */
fun undoStickerAction(state: StickerSceneState): Pair<StickerSceneState, Boolean> {
    if (state.undoStack.isEmpty()) return state to false
    val previous = state.undoStack.last()
    val maxExistingZ = previous.maxOfOrNull { it.zOrder } ?: 0L
    val maxExistingId = previous.maxOfOrNull { it.instanceId } ?: 0L
    return state.copy(
        stickers = previous,
        undoStack = state.undoStack.dropLast(1),
        nextZOrder = maxOf(state.nextZOrder, maxExistingZ + 1L),
        nextInstanceId = maxOf(state.nextInstanceId, maxExistingId + 1L),
    ) to true
}

/**
 * One-tap clear saving an undo snapshot so accidental clears are completely forgiving.
 */
fun clearStickers(state: StickerSceneState): Pair<StickerSceneState, Boolean> {
    if (state.stickers.isEmpty()) return state to false
    return state.copy(
        stickers = emptyList(),
        undoStack = state.withUndoSnapshot(state.stickers),
    ) to true
}

private fun StickerSceneState.withUndoSnapshot(
    snapshot: List<PlacedSticker>,
): List<List<PlacedSticker>> {
    val next = undoStack + listOf(snapshot)
    return if (next.size > MAX_UNDO_STEPS) {
        next.subList(next.size - MAX_UNDO_STEPS, next.size)
    } else {
        next
    }
}
