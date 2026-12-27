package gomeng.dev.stashplayer.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.player.buildResumePlaybackPromptState
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashOutlineAction
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun ResumePlaybackPrompt(
    resumePositionMs: Long,
    remainingSeconds: Int,
    onResume: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val state = buildResumePlaybackPromptState(
        resumePositionMs = resumePositionMs,
        restartLabel = stashString(R.string.auto_kr_0489),
    )
    Row(
        modifier = modifier
            .widthIn(max = 342.dp)
            .fillMaxWidth(.94f)
            .background(Color(0xCE0A0D18), RoundedCornerShape(20.dp))
            .padding(start = 19.dp, end = 14.dp, top = 9.dp, bottom = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(
            Modifier.weight(1f).heightIn(min = 48.dp).clickable(
                onClickLabel = stashString(R.string.auto_kr_0059),
                role = Role.Button,
                onClick = onResume,
            ),
            verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
        ) {
            Text(
                stashString(R.string.playback_resume_position, formatPlayerPosition(state.resumePositionMs)),
                color = Color.White, fontSize = 15.sp, lineHeight = 18.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                stashString(R.string.playback_resume_delay, remainingSeconds),
                color = Color(0xFFCFDAEF), fontSize = 12.sp, lineHeight = 15.sp,
            )
        }
        Box(
            Modifier.widthIn(max = 144.dp).heightIn(min = 48.dp)
                .clip(RoundedCornerShape(32.dp))
                .clickable(role = Role.Button, onClick = onRestart),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                state.restartLabel,
                modifier = Modifier.background(Color.White.copy(alpha = .18f), RoundedCornerShape(32.dp))
                    .padding(horizontal = 15.dp, vertical = 12.dp),
                color = Color.White, fontSize = 13.sp, lineHeight = 16.sp, fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
internal fun PlayerLoadingMessage(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator()
            Text(message, color = Color.White)
        }
    }
}

@Composable
internal fun PlayerActionMessage(
    message: String,
    primaryActionLabel: String,
    onPrimaryAction: () -> Unit,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(message, color = Color.White, style = MiuixTheme.textStyles.main)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StashAction(onClick = onPrimaryAction) {
                    Text(primaryActionLabel)
                }
                if (secondaryActionLabel != null && onSecondaryAction != null) {
                    StashOutlineAction(onClick = onSecondaryAction) {
                        Text(secondaryActionLabel)
                    }
                }
            }
        }
    }
}
