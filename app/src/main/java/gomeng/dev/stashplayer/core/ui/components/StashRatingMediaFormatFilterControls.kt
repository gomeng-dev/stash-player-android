package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.model.StashVideoFileType
import gomeng.dev.stashplayer.core.model.buildStashRatingRangeFromRatingStepSelection
import gomeng.dev.stashplayer.core.model.stashResolutionFilterOptions
import gomeng.dev.stashplayer.core.model.toStashRatingStepFromRating100
import gomeng.dev.stashplayer.core.model.toStashRatingStepLabel
import gomeng.dev.stashplayer.core.model.toggleStashVideoFileType
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.DropdownEntry
import top.yukonga.miuix.kmp.basic.DropdownItem
import top.yukonga.miuix.kmp.menu.WindowDropdownMenu
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun RatingFields(draft: VideoFilterDraft) {
    val minimum = draft.filter.ratingRange?.min?.toStashRatingStepFromRating100()
    val maximum = draft.filter.ratingRange?.max?.toStashRatingStepFromRating100()
    VideoFilterPair(
        first = {
            RatingChoice(stashString(R.string.renewal_library_min_rating), minimum) { step ->
                draft.filter = draft.filter.copy(ratingRange = buildStashRatingRangeFromRatingStepSelection(step, maximum))
            }
        },
        second = {
            RatingChoice(stashString(R.string.renewal_library_max_rating), maximum) { step ->
                draft.filter = draft.filter.copy(ratingRange = buildStashRatingRangeFromRatingStepSelection(minimum, step))
            }
        },
    )
}

@Composable
private fun RatingChoice(label: String, selected: Int?, onChange: (Int?) -> Unit) {
    val any = stashString(R.string.renewal_library_unlimited)
    fun title(step: Int?) = step?.let { (it * 10).toStashRatingStepLabel() } ?: any
    VideoFilterHint(label)
    WindowDropdownMenu(
        title = title(selected),
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(MiuixTheme.colorScheme.surfaceContainerHigh)
            .semantics { contentDescription = label },
        entry = DropdownEntry(
            items = (0..10).map { value ->
                val step = value.takeIf { it != 0 }
                DropdownItem(text = title(step), selected = step == selected, onClick = { onChange(step) })
            },
        ),
        insideMargin = PaddingValues(12.dp),
        maxHeight = 320.dp,
    )
}

@Composable
internal fun MediaFormatFields(draft: VideoFilterDraft) {
    val format = draft.filter.mediaFormat
    VideoFilterHint(stashString(R.string.renewal_library_min_resolution))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stashResolutionFilterOptions().forEach { option ->
            VideoFilterChip(
                option.resolution?.label ?: stashString(R.string.renewal_library_unlimited),
                onClick = { draft.filter = draft.filter.copy(mediaFormat = format.copy(resolution = option.resolution)) },
                active = option.resolution == format.resolution,
            )
        }
    }
    VideoFilterHint(stashString(R.string.auto_kr_0337))
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        StashVideoFileType.entries.forEach { type ->
            VideoFilterChip(
                type.label,
                onClick = {
                    val types = toggleStashVideoFileType(format.fileTypes, type)
                    draft.filter = draft.filter.copy(mediaFormat = format.copy(fileTypes = types))
                },
                active = type in format.fileTypes,
            )
        }
    }
}
