package com.example.gamelets.sillyface

import kotlin.random.Random

/**
 * Mix-and-match dress-up categories for Silly Face Builder.
 */
enum class SillyFaceCategory(val id: String) {
    HAT("hat"),
    EYES("eyes"),
    NOSE("nose"),
    MOUTH("mouth"),
    ACCESSORY("accessory"),
}

enum class FaceHat(val id: String) {
    PARTY_HAT("party_hat"),
    CROWN("crown"),
    SUN_HAT("sun_hat"),
    BEANIE("beanie"),
    NONE("none"),
}

enum class FaceEyes(val id: String) {
    HAPPY("happy"),
    STAR_SHADES("star_shades"),
    ROUND_GLASSES("round_glasses"),
    SLEEPY("sleepy"),
}

enum class FaceNose(val id: String) {
    BUTTON("button"),
    CLOWN_RED("clown_red"),
    HEART("heart"),
    TRIANGLE("triangle"),
}

enum class FaceMouth(val id: String) {
    BIG_GRIN("big_grin"),
    SURPRISED_O("surprised_o"),
    GOOFY_TONGUE("goofy_tongue"),
    GIGGLE("giggle"),
    SLEEPY_YAWN("sleepy_yawn"),
}

enum class FaceAccessory(val id: String) {
    NONE("none"),
    BOWTIE("bowtie"),
    FLOWER("flower"),
    CURLY_TUFT("curly_tuft"),
}

/**
 * Immutable state for the Silly Face Builder character.
 */
data class SillyFaceState(
    val hat: FaceHat = FaceHat.PARTY_HAT,
    val eyes: FaceEyes = FaceEyes.HAPPY,
    val nose: FaceNose = FaceNose.BUTTON,
    val mouth: FaceMouth = FaceMouth.BIG_GRIN,
    val accessory: FaceAccessory = FaceAccessory.NONE,
    val giggleTrigger: Int = 0,
    val sparkleTrigger: Int = 0,
) {
    fun hasSameAppearance(other: SillyFaceState): Boolean =
        hat == other.hat &&
            eyes == other.eyes &&
            nose == other.nose &&
            mouth == other.mouth &&
            accessory == other.accessory
}

fun createInitialSillyFaceState(): SillyFaceState = SillyFaceState()

private fun <T : Enum<T>> nextEnum(current: T, entries: List<T>): T {
    val nextIndex = (entries.indexOf(current) + 1) % entries.size
    return entries[nextIndex]
}

/**
 * Advances one dress-up category forward with wrap-around and triggers a giggle bounce.
 */
fun cycleCategory(
    state: SillyFaceState,
    category: SillyFaceCategory,
): SillyFaceState {
    val bumped = state.giggleTrigger + 1
    return when (category) {
        SillyFaceCategory.HAT -> state.copy(
            hat = nextEnum(state.hat, FaceHat.entries),
            giggleTrigger = bumped,
        )
        SillyFaceCategory.EYES -> state.copy(
            eyes = nextEnum(state.eyes, FaceEyes.entries),
            giggleTrigger = bumped,
        )
        SillyFaceCategory.NOSE -> state.copy(
            nose = nextEnum(state.nose, FaceNose.entries),
            giggleTrigger = bumped,
        )
        SillyFaceCategory.MOUTH -> state.copy(
            mouth = nextEnum(state.mouth, FaceMouth.entries),
            giggleTrigger = bumped,
        )
        SillyFaceCategory.ACCESSORY -> state.copy(
            accessory = nextEnum(state.accessory, FaceAccessory.entries),
            giggleTrigger = bumped,
        )
    }
}

/**
 * Picks a valid random dress-up combo guaranteed to differ visually from [state],
 * advancing both giggle and sparkle triggers for a joyful Surprise! payoff.
 */
fun shuffleSillyFace(
    state: SillyFaceState,
    random: Random = Random.Default,
): SillyFaceState {
    val nextHat = FaceHat.entries[random.nextInt(FaceHat.entries.size)]
    val nextEyes = FaceEyes.entries[random.nextInt(FaceEyes.entries.size)]
    val nextNose = FaceNose.entries[random.nextInt(FaceNose.entries.size)]
    val nextMouth = FaceMouth.entries[random.nextInt(FaceMouth.entries.size)]
    val nextAccessory = FaceAccessory.entries[random.nextInt(FaceAccessory.entries.size)]

    val candidate = state.copy(
        hat = nextHat,
        eyes = nextEyes,
        nose = nextNose,
        mouth = nextMouth,
        accessory = nextAccessory,
        giggleTrigger = state.giggleTrigger + 1,
        sparkleTrigger = state.sparkleTrigger + 1,
    )
    return if (candidate.hasSameAppearance(state)) {
        candidate.copy(hat = nextEnum(state.hat, FaceHat.entries))
    } else {
        candidate
    }
}

/**
 * Resets character parts back to the friendly starter outfit while preserving
 * animation trigger progression so the reset visibly bounces.
 */
fun resetSillyFace(state: SillyFaceState): SillyFaceState {
    val defaults = createInitialSillyFaceState()
    return defaults.copy(
        giggleTrigger = state.giggleTrigger + 1,
        sparkleTrigger = state.sparkleTrigger,
    )
}

/**
 * Gives the character a playful bounce without changing any outfit parts.
 */
fun tickleFace(state: SillyFaceState): SillyFaceState =
    state.copy(giggleTrigger = state.giggleTrigger + 1)
