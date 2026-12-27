package gomeng.dev.stashplayer.core.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.core.discovery.StashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.discovery.clearStashDiscoveryFilterSection
import gomeng.dev.stashplayer.core.model.StashDurationPreset
import gomeng.dev.stashplayer.core.model.StashOCounterComparator
import gomeng.dev.stashplayer.core.model.StashPlaybackState
import gomeng.dev.stashplayer.core.model.StashVideoFilterState
import gomeng.dev.stashplayer.core.model.buildStashDateRangeFromInputs
import gomeng.dev.stashplayer.core.model.buildStashDurationRangeFromMinuteInputs
import gomeng.dev.stashplayer.core.model.buildStashOCounterFilterFromInput
import gomeng.dev.stashplayer.core.model.deserializeStashVideoFilterState
import gomeng.dev.stashplayer.core.model.stashDurationPresetOptions
import gomeng.dev.stashplayer.core.model.stashOCounterComparatorOptions
import gomeng.dev.stashplayer.core.ui.i18n.stashString
import top.yukonga.miuix.kmp.basic.TextField
import top.yukonga.miuix.kmp.theme.MiuixTheme

/** Keep incomplete values in the sheet. Applying a different group never rounds an existing duration. */
@Stable
internal class VideoFilterDraft(initial: StashVideoFilterState) {
    var filter by mutableStateOf(initial)
    var start by mutableStateOf(initial.dateRange?.start.orEmpty())
    var end by mutableStateOf(initial.dateRange?.end.orEmpty())
    var minimum by mutableStateOf(initial.durationRange?.minSeconds.minutes())
    var maximum by mutableStateOf(initial.durationRange?.maxSeconds.minutes())
    var comparator by mutableStateOf(initial.oCounterFilter?.comparator ?: StashOCounterComparator.Equals)
    var count by mutableStateOf(initial.oCounterFilter?.value?.toString().orEmpty())

    fun value(): StashVideoFilterState {
        val duration = filter.durationRange
        return filter.copy(
            dateRange = buildStashDateRangeFromInputs(start, end),
            durationRange = if (minimum == duration?.minSeconds.minutes() && maximum == duration?.maxSeconds.minutes()) {
                duration
            } else buildStashDurationRangeFromMinuteInputs(minimum, maximum),
            oCounterFilter = buildStashOCounterFilterFromInput(comparator, count),
        )
    }

    fun reset(section: StashDiscoveryFilterSection) {
        filter = clearStashDiscoveryFilterSection(filter, section).videoFilter
        when (section) {
            StashDiscoveryFilterSection.DateRange -> {
                start = ""
                end = ""
            }
            StashDiscoveryFilterSection.DurationRange -> {
                minimum = ""
                maximum = ""
            }
            StashDiscoveryFilterSection.OCounter -> {
                count = ""
                comparator = StashOCounterComparator.Equals
            }
            else -> Unit
        }
    }

    private fun Int?.minutes() = this?.let { (it / 60).toString() }.orEmpty()

    companion object {
        val Saver = listSaver<VideoFilterDraft, String>(
            save = { listOf(it.filter.serializeForStorage(), it.start, it.end, it.minimum, it.maximum, it.count, it.comparator.name) },
            restore = { saved ->
                VideoFilterDraft(deserializeStashVideoFilterState(saved[0])).apply {
                    start = saved[1]
                    end = saved[2]
                    minimum = saved[3]
                    maximum = saved[4]
                    count = saved[5]
                    comparator = StashOCounterComparator.valueOf(saved[6])
                }
            },
        )
    }
}

@Composable
internal fun VideoFilterInput(
    label: String,
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = label,
    keyboard: KeyboardType = KeyboardType.Text,
) {
    val date = keyboard == KeyboardType.Ascii
    TextField(
        value = value,
        onValueChange = { text ->
            onChange(
                when (keyboard) {
                    KeyboardType.Number -> text.filter(Char::isDigit).take(10)
                    KeyboardType.Ascii -> text.filter { it == '-' || it.isDigit() }.take(10)
                    else -> text
                },
            )
        },
        modifier = modifier.fillMaxWidth().semantics { contentDescription = label },
        label = placeholder,
        useLabelAsPlaceholder = true,
        textStyle = MiuixTheme.textStyles.main.copy(fontSize = if (date) 13.sp else 14.sp),
        keyboardOptions = KeyboardOptions(keyboardType = keyboard),
        insideMargin = DpSize(if (date) 8.dp else 12.dp, 12.dp),
        cornerRadius = 14.dp,
        singleLine = true,
    )
}

@Composable
internal fun VideoFilterPair(
    first: @Composable () -> Unit,
    second: @Composable () -> Unit,
) {
    if (currentWindowSizeDp().width < 370.dp || LocalDensity.current.fontScale > 1.2f) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            first()
            second()
        }
    } else {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { first() }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) { second() }
        }
    }
}

@Composable
private fun NumericField(labelId: Int, value: String, onChange: (String) -> Unit) {
    val label = stashString(labelId)
    VideoFilterHint(label)
    VideoFilterInput(label, value, onChange, placeholder = stashString(R.string.renewal_library_unlimited), keyboard = KeyboardType.Number)
}

@Composable
internal fun DateFields(draft: VideoFilterDraft) {
    val start = stashString(R.string.auto_kr_0306)
    val end = stashString(R.string.auto_kr_0307)
    val hint = stashString(R.string.renewal_library_date_hint)
    VideoFilterPair(
        first = {
            VideoFilterHint(start)
            VideoFilterInput(start, draft.start, { draft.start = it }, placeholder = hint, keyboard = KeyboardType.Ascii)
        },
        second = {
            VideoFilterHint(end)
            VideoFilterInput(end, draft.end, { draft.end = it }, placeholder = hint, keyboard = KeyboardType.Ascii)
        },
    )
}

@Composable
internal fun DurationFields(draft: VideoFilterDraft) {
    VideoFilterPair(
        first = { NumericField(R.string.renewal_library_min_duration, draft.minimum) { draft.minimum = it } },
        second = { NumericField(R.string.renewal_library_max_duration, draft.maximum) { draft.maximum = it } },
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stashDurationPresetOptions().forEach { preset ->
            val low = preset.minMinutes?.toString().orEmpty()
            val high = preset.maxMinutes?.toString().orEmpty()
            VideoFilterChip(
                stashString(when (preset) {
                    StashDurationPreset.Short -> R.string.renewal_library_duration_under_ten
                    StashDurationPreset.Normal -> R.string.renewal_library_duration_ten_thirty
                    StashDurationPreset.Long -> R.string.renewal_library_duration_thirty_sixty
                    StashDurationPreset.VeryLong -> R.string.renewal_library_duration_over_sixty
                }),
                onClick = {
                    draft.minimum = low
                    draft.maximum = high
                },
                active = draft.minimum == low && draft.maximum == high,
            )
        }
    }
}

@Composable
internal fun CounterFields(draft: VideoFilterDraft) {
    VideoFilterInput(
        stashString(R.string.renewal_library_o_count), draft.count, { draft.count = it },
        keyboard = KeyboardType.Number, placeholder = stashString(R.string.renewal_library_unlimited),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stashOCounterComparatorOptions().forEach { option ->
            VideoFilterChip(option.symbol, { draft.comparator = option }, active = option == draft.comparator)
        }
    }
}

@Composable
internal fun PlaybackFields(draft: VideoFilterDraft) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        (listOf(null) + StashPlaybackState.entries).forEach { option ->
            VideoFilterChip(
                option?.label ?: stashString(R.string.auto_kr_0126),
                onClick = { draft.filter = draft.filter.copy(playbackState = option) },
                active = option == draft.filter.playbackState,
            )
        }
    }
}
