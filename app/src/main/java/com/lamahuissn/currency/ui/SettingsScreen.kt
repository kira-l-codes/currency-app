package com.lamahuissn.currency.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lamahuissn.currency.data.UpdateLogic
import com.lamahuissn.currency.data.UpdatePhase
import com.lamahuissn.currency.data.UpdateStrings
import com.lamahuissn.currency.data.UpdateUiState
import java.text.NumberFormat
import java.time.LocalDateTime
import java.util.Locale

@Composable
private fun SectionHeader(text: String) {
    Text(
        text.uppercase(), color = Ink.Muted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 20.dp, top = 22.dp, bottom = 8.dp),
    )
}

@Composable
private fun Card(content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(Ink.Surface)) { content() }
}

@Composable
private fun Rule() {
    Box(Modifier.fillMaxWidth().padding(start = 16.dp).height(1.dp).background(Ink.Divider))
}

@Composable
private fun SwitchRow(title: String, note: String?, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 60.dp).clickable { onChange(!checked) }.padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, color = Ink.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
            if (note != null) Text(note, color = Ink.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        }
        Switch(
            checked = checked, onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Ink.Green, checkedThumbColor = Color.Black),
        )
    }
}

@Composable
private fun ValueRow(title: String, value: String, valueColor: Color = Ink.Muted, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title, color = Ink.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
        Text(value, color = valueColor, fontSize = 14.sp)
    }
}

/** One screen for what the "..." menu used to mix with commands: sound, the LBP rate, restore, updates. */
@Composable
fun SettingsScreen(
    soundOn: Boolean, onSound: () -> Unit,
    lbpManual: Double?, onLbpSwitch: (Boolean) -> Unit, onEditLbp: () -> Unit,
    onRestore: () -> Unit,
    updates: UpdateUiState, auto: Boolean, onAuto: (Boolean) -> Unit,
    onCheck: () -> Unit, onOpenUpdates: () -> Unit, currentVersion: String,
    onBack: () -> Unit,
) {
    var confirmRestore by remember { mutableStateOf(false) }
    val offer = updates.info
    val offerOpen = offer != null && updates.phase != UpdatePhase.UP_TO_DATE && updates.phase != UpdatePhase.CHECKING
    Column(Modifier.fillMaxSize().background(Ink.Page).clickable(enabled = false) { }.statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().height(60.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                "\u2190", color = Ink.Text, fontSize = 26.sp,
                modifier = Modifier.defaultMinSize(minWidth = 56.dp, minHeight = 56.dp).clickable(onClick = onBack).padding(top = 10.dp, start = 18.dp),
            )
            Text("Settings", color = Ink.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 24.dp)) {
            SectionHeader("Sound")
            Card { SwitchRow("Sound effects", "Taps, keypad and refresh", soundOn) { onSound() } }

            SectionHeader("Lebanese pound rate")
            Card {
                SwitchRow("Manual LBP rate", "Use your own rate instead of the automatic one", lbpManual != null, onLbpSwitch)
                if (lbpManual != null) {
                    Rule()
                    ValueRow("LBP per USD", NumberFormat.getIntegerInstance(Locale.US).format(lbpManual), Ink.Green, onEditLbp)
                    Text("Only the Lebanese pound changes. Every other currency keeps its automatic rate.", color = Ink.Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp))
                }
            }

            SectionHeader("List")
            Card {
                if (!confirmRestore) {
                    ValueRow("Restore default list", "\u203A") { confirmRestore = true }
                } else {
                    Column(Modifier.padding(16.dp)) {
                        Text("Restore the default list?", color = Ink.Text, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                        Text("Your own list of currencies goes back to the default one.", color = Ink.Muted, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
                        Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                            Text("Cancel", color = Ink.Muted, fontSize = 16.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { confirmRestore = false }.padding(vertical = 10.dp))
                            Text("Restore", color = Ink.Green, fontSize = 16.sp, fontWeight = FontWeight.Bold, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable { confirmRestore = false; onRestore() }.padding(vertical = 10.dp))
                        }
                    }
                }
            }

            SectionHeader("Updates")
            Card {
                if (offerOpen && offer != null) {
                    ValueRow(UpdateStrings.available(offer.version), "\u203A", Ink.Green, onOpenUpdates)
                    Rule()
                }
                SwitchRow(UpdateStrings.auto, null, auto, onAuto)
                Rule()
                ValueRow(
                    UpdateStrings.checkNow,
                    if (updates.phase == UpdatePhase.CHECKING) UpdateStrings.checking else UpdateLogic.lastCheckedText(updates.lastCheckedMs, LocalDateTime.now()),
                    onClick = onCheck,
                )
                Rule()
                ValueRow("Current version", currentVersion) { }
            }
            Text(UpdateStrings.footer, color = Ink.Muted, fontSize = 12.sp, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp))
            Spacer(Modifier.height(8.dp))
        }
    }
}
