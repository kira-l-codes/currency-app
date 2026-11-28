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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lamahuissn.currency.data.ReleaseInfo
import com.lamahuissn.currency.data.UpdateLogic
import com.lamahuissn.currency.data.UpdatePhase
import com.lamahuissn.currency.data.UpdateStrings
import com.lamahuissn.currency.data.UpdateUiState
import java.time.LocalDateTime

@Composable
private fun GreenButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Box(
        modifier.height(46.dp).clip(RoundedCornerShape(14.dp)).background(Ink.Green).clickable(onClick = onClick).padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, color = Color.Black, fontSize = 16.sp, fontWeight = FontWeight.Bold)
    }
}

/** A card above the bottom nav: shown when a newer version is out. */
@Composable
fun UpdateBanner(info: ReleaseInfo, onUpdate: () -> Unit, onLater: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().padding(horizontal = 16.dp).clip(RoundedCornerShape(18.dp)).background(Ink.Surface).padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(UpdateStrings.available(info.version), color = Ink.Text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Text(UpdateStrings.later, color = Ink.Muted, fontSize = 15.sp, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onLater).padding(horizontal = 8.dp, vertical = 12.dp))
        GreenButton(UpdateStrings.update, onUpdate, Modifier.height(40.dp))
    }
}

/** The Updates sheet, opened from the list menu or the banner. */
@Composable
fun UpdateSheet(
    state: UpdateUiState, auto: Boolean, currentVersion: String,
    onAuto: (Boolean) -> Unit, onCheck: () -> Unit, onInstall: () -> Unit, onCancel: () -> Unit, onDismiss: () -> Unit,
) {
    val info = state.info
    val showCard = info != null && (state.phase == UpdatePhase.AVAILABLE || state.phase == UpdatePhase.DOWNLOADING ||
        state.phase == UpdatePhase.NEEDS_PERMISSION || state.phase == UpdatePhase.ERROR)
    Box(
        Modifier.fillMaxSize().background(Color(0xCC000000)).clickable(onClick = onDismiss),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(16.dp).navigationBarsPadding().clip(RoundedCornerShape(20.dp)).background(Ink.Surface)
                .clickable(enabled = false) { }.verticalScroll(rememberScrollState()).padding(20.dp),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(UpdateStrings.title, color = Ink.Text, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                Text(UpdateStrings.currentVersion + " " + currentVersion, color = Ink.Muted, fontSize = 13.sp)
            }
            if (showCard && info != null) {
                Spacer(Modifier.height(14.dp))
                Text(UpdateStrings.versionTitle(info.version), color = Ink.Green, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
                UpdateLogic.notesLines(info.notes).forEach { line ->
                    Text("\u2022  $line", color = Ink.Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 4.dp))
                }
                Spacer(Modifier.height(16.dp))
                if (state.phase == UpdatePhase.DOWNLOADING) {
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Ink.SurfaceHigh)) {
                        Box(Modifier.fillMaxWidth(UpdateLogic.fraction(state.done, state.total)).height(6.dp).background(Ink.Green))
                    }
                    Text(UpdateStrings.downloading(state.done, state.total), color = Ink.Muted, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                    Text(UpdateStrings.cancel, color = Ink.Green, fontSize = 16.sp, fontWeight = FontWeight.Medium, modifier = Modifier.defaultMinSize(minHeight = 44.dp).clickable(onClick = onCancel).padding(top = 12.dp, bottom = 4.dp))
                } else {
                    if (state.phase == UpdatePhase.NEEDS_PERMISSION) {
                        Text(UpdateStrings.allowNote, color = Ink.Text, fontSize = 14.sp, modifier = Modifier.padding(bottom = 12.dp))
                    }
                    GreenButton(UpdateStrings.install, onInstall, Modifier.fillMaxWidth())
                }
                Text(UpdateStrings.confirmNote, color = Ink.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp))
            }
            if (state.phase == UpdatePhase.UP_TO_DATE) {
                Text("\u2713  " + UpdateStrings.upToDate, color = Ink.Green, fontSize = 15.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 14.dp))
            }
            if (state.phase == UpdatePhase.ERROR && state.message.isNotEmpty()) {
                Text(state.message, color = Ink.Red, fontSize = 14.sp, modifier = Modifier.padding(top = 12.dp))
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.Divider))
            Row(Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                Text(UpdateStrings.auto, color = Ink.Text, fontSize = 16.sp, modifier = Modifier.weight(1f))
                Switch(
                    checked = auto, onCheckedChange = onAuto,
                    colors = SwitchDefaults.colors(checkedTrackColor = Ink.Green, checkedThumbColor = Color.Black),
                )
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(Ink.Divider))
            Row(
                Modifier.fillMaxWidth().defaultMinSize(minHeight = 56.dp).clickable(onClick = onCheck),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(UpdateStrings.checkNow, color = Ink.Green, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                Text(
                    if (state.phase == UpdatePhase.CHECKING) UpdateStrings.checking else UpdateLogic.lastCheckedText(state.lastCheckedMs, LocalDateTime.now()),
                    color = Ink.Muted, fontSize = 14.sp,
                )
            }
            Text(UpdateStrings.footer, color = Ink.Muted, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}
