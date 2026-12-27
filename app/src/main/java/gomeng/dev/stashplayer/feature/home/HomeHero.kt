package gomeng.dev.stashplayer.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.SceneCardModel
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.ui.components.LibraryIconButton
import gomeng.dev.stashplayer.core.ui.components.LibraryPill
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneActions
import gomeng.dev.stashplayer.core.ui.components.LibrarySceneMenu
import gomeng.dev.stashplayer.core.ui.components.currentWindowSizeDp
import gomeng.dev.stashplayer.core.ui.components.rememberStashThumbnailModel
import gomeng.dev.stashplayer.core.ui.components.watchLaterSceneCardActionCopy
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import gomeng.dev.stashplayer.feature.library.progressTime
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun HomeHero(
    scene: SceneCardModel,
    profile: StashServerProfile?,
    resume: Boolean,
    actions: LibrarySceneActions,
    wide: Boolean,
    modifier: Modifier = Modifier,
    onRestart: (() -> Unit)?,
    onPlay: () -> Unit,
) {
    val screen = currentWindowSizeDp()
    val inset = if (screen.width < 370.dp) 16.dp else 21.dp
    val size = if (wide) 34.sp else (screen.width.value * .0725f).coerceIn(23f, 32f).sp
    val height = when {
        wide -> (screen.width * .52f).coerceIn(300.dp, 410.dp)
        screen.height >= 800.dp -> (screen.width * .70f).coerceIn(270.dp, 314.dp)
        else -> (screen.width * .73f).coerceIn(277.dp, 340.dp)
    }
    val inLater = scene.id in actions.laterIds
    val resolution = scene.metadataBadges.firstOrNull { it.id == "resolution" }?.label
    val subtitle = listOfNotNull(scene.tagChips.firstOrNull()?.label, scene.studio)
        .filter(String::isNotBlank).distinct().joinToString(" · ")
    val elapsed = scene.progressTime()
    val playLabel = stashString(if (resume || scene.progress > 0f) R.string.auto_kr_0059 else R.string.auto_kr_0039)
    val thumbnailModel = rememberStashThumbnailModel(scene.thumbnailUrl, profile)
    Box(
        modifier.fillMaxWidth().heightIn(min = height).clip(RoundedCornerShape(24.dp))
            .background(Color(0xFF0D1628)).clickable(role = Role.Button, onClickLabel = playLabel, onClick = onPlay),
    ) {
        AsyncImage(
            thumbnailModel, null, Modifier.matchParentSize(),
            contentScale = ContentScale.Crop,
        )
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = .22f), Color(0xDC080A18)),
        )).background(Brush.horizontalGradient(listOf(Color.Black.copy(alpha = .25f), Color.Transparent))))
        Column(Modifier.align(Alignment.BottomStart).padding(inset)) {
            if (resolution != null || subtitle.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (resolution != null) Text(
                        resolution,
                        Modifier.border(1.dp, Color.White.copy(alpha = .7f), RoundedCornerShape(4.dp))
                            .padding(horizontal = 4.dp, vertical = 2.dp),
                        color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, lineHeight = 11.sp,
                    )
                    Text(
                        subtitle, color = Color.White.copy(alpha = .9f), fontSize = 13.sp,
                        maxLines = 1, fontWeight = FontWeight.Medium, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(
                scene.title, Modifier.padding(top = 9.dp, bottom = 11.dp),
                color = Color.White, fontSize = size, lineHeight = size * 1.2f, fontWeight = FontWeight.Bold,
                letterSpacing = (-.8).sp, maxLines = 2, overflow = TextOverflow.Ellipsis,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (elapsed != null) {
                    Box(Modifier.size(112.dp, 4.dp).clip(CircleShape).background(Color.White.copy(alpha = .34f))) {
                        Box(Modifier.fillMaxWidth(scene.progress.coerceIn(0f, 1f)).fillMaxHeight()
                            .background(MiuixTheme.colorScheme.primary, CircleShape))
                    }
                }
                Text(
                    buildAnnotatedString {
                        if (elapsed != null) append(elapsed)
                        withStyle(SpanStyle(color = Color.White.copy(alpha = if (elapsed != null) .7f else 1f))) {
                            if (elapsed != null) append(" / ")
                            append(scene.durationText)
                        }
                    },
                    color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium,
                )
            }
            Row(
                Modifier.padding(top = 17.dp), horizontalArrangement = Arrangement.spacedBy(7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LibraryPill(
                    playLabel, onPlay, icon = ImageVector.vectorResource(R.drawable.renewal_library_play),
                    primary = true, fontSize = 15.sp,
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                )
                LibraryIconButton(
                    if (inLater) Icons.Filled.Bookmark else ImageVector.vectorResource(R.drawable.renewal_library_bookmark),
                    watchLaterSceneCardActionCopy(inLater).contentDescription, { actions.onToggleWatchLater(scene) },
                    tint = Color.White, background = Color.White.copy(alpha = .2f), size = 21.dp,
                )
                LibrarySceneMenu(
                    scene, actions, overlay = true, hero = true,
                    thumbnailModel = thumbnailModel, onOpen = onPlay, onRestart = onRestart,
                )
            }
        }
    }
}
