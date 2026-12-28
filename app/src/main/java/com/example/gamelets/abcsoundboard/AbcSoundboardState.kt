package com.example.gamelets.abcsoundboard

import androidx.annotation.StringRes
import com.example.R
import com.example.audio.ItemSound
import com.example.audio.SoundEffect

data class AbcEntry(
    val letter: Char,
    @StringRes val wordRes: Int,
    val sound: ItemSound,
)

private fun animal(id: String) = ItemSound.Animal(id)
private fun effect(value: SoundEffect) = ItemSound.Effect(value)

val AbcCatalog: List<AbcEntry> = listOf(
    AbcEntry('A', R.string.feedfriend_snack_apple, effect(SoundEffect.CHOMP)),
    AbcEntry('B', R.string.minitown_vehicle_bus, effect(SoundEffect.BUS_HONK)),
    AbcEntry('C', R.string.animal_cow, animal("cow")),
    AbcEntry('D', R.string.animal_dog, animal("dog")),
    AbcEntry('E', R.string.animal_elephant, animal("elephant")),
    AbcEntry('F', R.string.animal_frog, animal("frog")),
    AbcEntry('G', R.string.abc_word_gears, effect(SoundEffect.GEAR_CLICK)),
    AbcEntry('H', R.string.shape_heart, animal("heartbeat")),
    AbcEntry('I', R.string.abc_word_igloo, animal("igloo")),
    AbcEntry('J', R.string.abc_word_jar, animal("jar")),
    AbcEntry('K', R.string.abc_word_keys, animal("keys")),
    AbcEntry('L', R.string.animal_lion, animal("lion")),
    AbcEntry('M', R.string.animal_monkey, animal("monkey")),
    AbcEntry('N', R.string.abc_word_nest, animal("nest")),
    AbcEntry('O', R.string.popup_friend_owl, animal("owl")),
    AbcEntry('P', R.string.abc_word_pig, animal("pig")),
    AbcEntry('Q', R.string.abc_word_queen, animal("queen")),
    AbcEntry('R', R.string.stickers_item_rocket, animal("rocket")),
    AbcEntry('S', R.string.stickers_item_sun, effect(SoundEffect.SPARKLE)),
    AbcEntry('T', R.string.minitown_vehicle_train, effect(SoundEffect.TRAIN_CHOO)),
    AbcEntry('U', R.string.abc_word_umbrella, effect(SoundEffect.WATER_SPRINKLE)),
    AbcEntry('V', R.string.abc_word_violin, animal("violin")),
    AbcEntry('W', R.string.stickers_item_whale, animal("whale")),
    AbcEntry('X', R.string.abc_word_xylophone, ItemSound.MarimbaRiff),
    AbcEntry('Y', R.string.abc_word_yoyo, effect(SoundEffect.BOING)),
    AbcEntry('Z', R.string.abc_word_zipper, effect(SoundEffect.ZIPPER_ZIP)),
)

/** Strict alphabetical board: A–I, J–R, S–Z. */
val AbcRows: List<List<AbcEntry>> = AbcCatalog.chunked(9)

data class AbcSoundboardState(
    val selected: Char? = null,
    val tapCount: Int = 0,
)

fun tapAbcLetter(state: AbcSoundboardState, letter: Char): AbcSoundboardState =
    state.copy(selected = letter, tapCount = state.tapCount + 1)
