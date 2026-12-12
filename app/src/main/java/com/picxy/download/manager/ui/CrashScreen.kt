package com.picxy.download.manager.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.picxy.download.manager.ui.theme.Pdm

/**
 * Shown on the launch after a crash, with the full stack trace ready to copy or share.
 * This is the only practical way to debug a "keeps stopping" report without adb.
 */
@Composable
fun CrashScreen(
    report: String,
    onDismiss: () -> Unit,
    onShare: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Pdm.Ink)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(PdmIcons.Bug, null, Modifier.size(22.dp), tint = Pdm.Danger)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text("PDM stopped last time", style = MaterialTheme.typography.headlineSmall, color = Pdm.Text)
                Text(
                    "The crash log is below — share it and the bug can be fixed.",
                    style = MaterialTheme.typography.bodySmall,
                    color = Pdm.Muted
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        SelectionContainer(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(Pdm.Surface, RoundedCornerShape(16.dp))
                .border(1.dp, Pdm.Hair, RoundedCornerShape(16.dp))
        ) {
            Text(
                text = report,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = FontFamily.Monospace,
                    fontSize = 10.sp,
                    lineHeight = 15.sp
                ),
                color = Pdm.Muted,
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(14.dp)
            )
        }

        Spacer(Modifier.height(14.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActionPill("Copy", Modifier.weight(1f)) {
                clipboard.setText(AnnotatedString(report))
            }
            ActionPill("Share", Modifier.weight(1f), primary = true, onClick = onShare)
        }
        Spacer(Modifier.height(8.dp))
        ActionPill("Dismiss", Modifier.fillMaxWidth(), ghost = true, onClick = onDismiss)
    }
}

@Composable
private fun ActionPill(
    label: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    ghost: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = modifier
            .height(48.dp)
            .background(
                color = if (primary) Pdm.White else Pdm.Surface,
                shape = RoundedCornerShape(14.dp)
            )
            .then(if (ghost || !primary) Modifier.border(1.dp, Pdm.Hair, RoundedCornerShape(14.dp)) else Modifier)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (primary) Pdm.OnWhite else Pdm.Text
        )
    }
}
