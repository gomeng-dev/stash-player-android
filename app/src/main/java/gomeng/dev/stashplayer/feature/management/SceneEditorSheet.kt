package gomeng.dev.stashplayer.feature.management

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.network.StashGraphQlClient
import gomeng.dev.stashplayer.core.network.StashSceneEditConflictException
import gomeng.dev.stashplayer.core.network.StashSceneEditor
import gomeng.dev.stashplayer.core.network.StashServerProfile
import gomeng.dev.stashplayer.core.player.formatPlayerPosition
import gomeng.dev.stashplayer.core.ui.designsystem.StashVisibilityFilterChip
import gomeng.dev.stashplayer.design.ModalBottomSheet
import gomeng.dev.stashplayer.design.StashAction
import gomeng.dev.stashplayer.design.StashField
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.basic.CircularProgressIndicator
import top.yukonga.miuix.kmp.basic.Icon
import top.yukonga.miuix.kmp.basic.IconButton
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun SceneEditorSheet(
    id: String,
    profile: StashServerProfile,
    onDismiss: () -> Unit,
    onSaved: (StashSceneEditor) -> Unit,
) = key(id, profile) {
    val client = remember { StashGraphQlClient(profile) }
    var original by remember { mutableStateOf<StashSceneEditor?>(null) }
    var attempts by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    LaunchedEffect(attempts) {
        original = null
        failed = false
        try {
            original = client.findSceneEditor(id)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            failed = true
        }
    }
    ModalBottomSheet(
        allowDismiss = !saving,
        onDismissRequest = { if (!saving) onDismiss() },
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.scene_editor_title),
                    modifier = Modifier.weight(1f).semantics { heading() },
                    style = MiuixTheme.textStyles.title2,
                )
                IconButton(onClick = onDismiss, enabled = !saving, modifier = Modifier.size(48.dp)) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.renewal_close))
                }
            }
            val scene = original
            when {
                failed -> {
                    Text(stringResource(R.string.scene_editor_read_error), color = MiuixTheme.colorScheme.error)
                    StashTextAction(onClick = { attempts++ }) { Text(stringResource(R.string.renewal_retry)) }
                }
                scene == null -> Box(Modifier.fillMaxWidth().heightIn(min = 120.dp), Alignment.Center) {
                    CircularProgressIndicator()
                }
                else -> {
                    val scope = rememberCoroutineScope()
                    var title by remember(scene) { mutableStateOf(scene.title) }
                    var details by remember(scene) { mutableStateOf(scene.details) }
                    var pending by remember(scene) { mutableStateOf("") }
                    var tags by remember(scene) { mutableStateOf(scene.tags.map { it.label }) }
                    var error by remember(scene) { mutableIntStateOf(0) }
                    val conflict = error == R.string.scene_editor_conflict
                    Column(
                        Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        StashField(
                            value = title,
                            onValueChange = { title = it },
                            label = stringResource(R.string.scene_editor_name),
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !saving,
                            isError = title.isBlank(),
                        )
                        StashField(
                            value = details,
                            onValueChange = { details = it },
                            label = stringResource(R.string.scene_editor_description),
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = false,
                            enabled = !saving,
                        )
                        fun addTags() {
                            tags = mergeEditorTags(tags, pending)
                            pending = ""
                        }
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StashField(
                                value = pending,
                                onValueChange = { pending = it },
                                modifier = Modifier.weight(1f),
                                label = stringResource(R.string.scene_editor_tags),
                                placeholder = stringResource(R.string.scene_editor_tag_entry),
                                enabled = !saving,
                                onDone = ::addTags,
                            )
                            IconButton(
                                modifier = Modifier.size(48.dp),
                                enabled = !saving && pending.isNotBlank(),
                                onClick = ::addTags,
                            ) {
                                Icon(Icons.Outlined.Add, stringResource(R.string.scene_editor_add))
                            }
                        }
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            tags.forEach { tag ->
                                val remove = stringResource(R.string.scene_editor_remove, tag)
                                StashVisibilityFilterChip(
                                    selected = true,
                                    enabled = !saving,
                                    onClick = { tags = tags - tag },
                                    label = {
                                        Row(
                                            Modifier.clearAndSetSemantics { contentDescription = remove },
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(tag, style = MiuixTheme.textStyles.body1)
                                            Icon(Icons.Outlined.Close, null, Modifier.size(16.dp))
                                        }
                                    },
                                )
                            }
                        }
                        FileInformation(scene)
                    }
                    if (error != 0) Text(stringResource(error), color = MiuixTheme.colorScheme.error)
                    if (conflict) {
                        StashTextAction({ attempts++ }, Modifier.fillMaxWidth()) { Text(stringResource(R.string.renewal_reload)) }
                    } else {
                        StashAction(
                            modifier = Modifier.fillMaxWidth(),
                            enabled = canSaveEditor(title, saving),
                            onClick = {
                                if (!canSaveEditor(title, saving)) return@StashAction
                                saving = true
                                error = 0
                                scope.launch {
                                    val saved = try {
                                        client.saveSceneEditor(scene, title.trim(), details.trim(), mergeEditorTags(tags, pending))
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        error = if (failure is StashSceneEditConflictException) {
                                            R.string.scene_editor_conflict
                                        } else R.string.scene_editor_save_error
                                        saving = false
                                        return@launch
                                    }
                                    onSaved(saved)
                                }
                            },
                        ) {
                            if (saving) CircularProgressIndicator(Modifier.size(22.dp))
                            else Text(stringResource(R.string.renewal_save))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FileInformation(scene: StashSceneEditor) {
    Text(stringResource(R.string.scene_editor_info), style = MiuixTheme.textStyles.title4)
    @Composable
    fun Detail(@StringRes label: Int, value: String?) {
        if (!value.isNullOrBlank()) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                stringResource(label),
                modifier = Modifier.weight(1f),
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
                style = MiuixTheme.textStyles.body1,
            )
            Text(value, modifier = Modifier.weight(2.2f), style = MiuixTheme.textStyles.body1)
        }
    }
    Detail(R.string.scene_editor_file, scene.fileName)
    Detail(R.string.scene_editor_path, scene.path)
    Detail(R.string.scene_editor_code, scene.code)
    Detail(R.string.scene_editor_date, scene.date)
    Detail(R.string.scene_editor_studio, scene.studioName)
    if (scene.width != null && scene.height != null) {
        Detail(R.string.scene_editor_quality, "${scene.width} × ${scene.height}")
    }
    Detail(R.string.scene_editor_duration, scene.durationSeconds?.let { formatPlayerPosition((it * 1000).toLong()) })
}
