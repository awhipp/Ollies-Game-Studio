package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.VoiceOverOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.R
import com.example.audio.VoiceMode
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.InkNavy
import com.example.ui.theme.InkNavyMuted
import com.example.ui.theme.PaperWhite
import com.example.ui.theme.SoftBorder
import com.example.ui.theme.ToyMeadow
import com.example.ui.theme.ToyMeadowDeep
import com.example.ui.theme.ToySky
import com.example.ui.theme.ToySkyDeep
import com.example.ui.theme.ToySun
import com.example.ui.theme.ToySunDeep
import com.example.ui.theme.WarmSandVariant

const val LATEST_RELEASES_URL =
    "https://github.com/awhipp/Ollies-Game-Studio/releases/latest"

/**
 * Parent Settings pop-up accessible only when unlocked from the Hub or
 * active gamelet static header. Hosts audio toggles, installed app version,
 * and a subtle external browser link to GitHub Releases.
 */
@Composable
fun StudioSettingsDialog(
    soundEffectsEnabled: Boolean,
    voiceMode: VoiceMode,
    versionName: String,
    versionCode: Int,
    onToggleSoundEffects: () -> Unit,
    onCycleVoiceMode: () -> Unit,
    onCheckForUpdates: () -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = CreamBackground,
            border = BorderStroke(3.dp, SoftBorder),
            shadowElevation = 8.dp,
            modifier = Modifier
                .widthIn(min = 380.dp, max = 480.dp)
                .fillMaxWidth()
                .testTag("studio_settings_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold,
                        color = InkNavy,
                    )

                    ToyPillButton(
                        text = stringResource(R.string.settings_close),
                        onClick = onDismiss,
                        backgroundColor = ToySun,
                        shadowColor = ToySunDeep,
                        contentColor = InkNavy,
                        testTag = "settings_close_button",
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                // Audio controls
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ToyPillButton(
                            text = stringResource(R.string.action_sound_effects),
                            onClick = onToggleSoundEffects,
                            backgroundColor = if (soundEffectsEnabled) ToyMeadow else WarmSandVariant,
                            shadowColor = if (soundEffectsEnabled) ToyMeadowDeep else SoftBorder,
                            contentColor = if (soundEffectsEnabled) PaperWhite else InkNavyMuted,
                            icon = if (soundEffectsEnabled) {
                                Icons.AutoMirrored.Rounded.VolumeUp
                            } else {
                                Icons.AutoMirrored.Rounded.VolumeOff
                            },
                            testTag = "settings_toggle_sounds_button",
                            modifier = Modifier.weight(1f),
                        )

                        val (voiceLabelRes, voiceBg, voiceShadow, voiceContent, voiceIcon) = when (voiceMode) {
                            VoiceMode.ON -> VoicePillStyle(
                                labelRes = R.string.action_speech_on,
                                bg = ToySky,
                                shadow = ToySkyDeep,
                                content = PaperWhite,
                                icon = Icons.Rounded.RecordVoiceOver,
                            )
                            VoiceMode.OFF -> VoicePillStyle(
                                labelRes = R.string.action_speech_off,
                                bg = WarmSandVariant,
                                shadow = SoftBorder,
                                content = InkNavyMuted,
                                icon = Icons.Rounded.VoiceOverOff,
                            )
                        }

                        ToyPillButton(
                            text = stringResource(voiceLabelRes),
                            onClick = onCycleVoiceMode,
                            backgroundColor = voiceBg,
                            shadowColor = voiceShadow,
                            contentColor = voiceContent,
                            icon = voiceIcon,
                            testTag = "settings_toggle_voice_mode_button",
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Text(
                        text = stringResource(R.string.settings_voice_helper),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkNavyMuted.copy(alpha = 0.78f),
                    )
                }

                HorizontalDivider(color = SoftBorder, thickness = 1.dp)

                // Version & subtle sideload update link
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(R.string.settings_version_format, versionName, versionCode),
                            style = MaterialTheme.typography.bodyMedium,
                            color = InkNavyMuted,
                            modifier = Modifier.testTag("settings_version_text"),
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("settings_check_updates_button")
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(role = Role.Button, onClick = onCheckForUpdates)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_check_updates),
                                style = MaterialTheme.typography.labelLarge,
                                color = ToySkyDeep,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = ToySkyDeep,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }

                    Text(
                        text = stringResource(R.string.settings_updates_helper),
                        style = MaterialTheme.typography.labelMedium,
                        color = InkNavyMuted.copy(alpha = 0.78f),
                    )
                }
            }
        }
    }
}

private data class VoicePillStyle(
    val labelRes: Int,
    val bg: androidx.compose.ui.graphics.Color,
    val shadow: androidx.compose.ui.graphics.Color,
    val content: androidx.compose.ui.graphics.Color,
    val icon: androidx.compose.ui.graphics.vector.ImageVector,
)
