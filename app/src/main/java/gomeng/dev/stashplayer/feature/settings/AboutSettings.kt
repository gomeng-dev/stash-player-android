package gomeng.dev.stashplayer.feature.settings

import androidx.compose.ui.platform.LocalResources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import gomeng.dev.stashplayer.R
import gomeng.dev.stashplayer.design.R as DesignR
import gomeng.dev.stashplayer.design.StashDialog
import gomeng.dev.stashplayer.design.StashTextAction
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun AboutSettingsContent() {
    val context = LocalContext.current
    val resources = LocalResources.current
    val info = remember(context) { context.packageManager.getPackageInfo(context.packageName, 0) }
    val libraries = remember {
        listOf(
            "MIUIX" to DesignR.raw.license_miuix,
            "Lucide" to DesignR.raw.license_lucide,
            "Pretendard" to DesignR.raw.license_pretendard,
            "Manrope" to DesignR.raw.license_manrope,
        )
    }
    var selected by remember { mutableStateOf<Pair<String, Int>?>(null) }
    Card(Modifier.fillMaxWidth(), cornerRadius = 21.dp) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.app_name), style = MiuixTheme.textStyles.title1)
            Text(
                stringResource(R.string.settings_app_build) + "  " + info.versionName + " (" + info.longVersionCode + ")",
                modifier = Modifier.settingTarget(R.string.settings_app_build),
            )
            Text(
                stringResource(R.string.settings_app_package) + "  " + context.packageName,
                modifier = Modifier.settingTarget(R.string.settings_app_package),
                style = MiuixTheme.textStyles.body2,
                color = MiuixTheme.colorScheme.onSurfaceSecondary,
            )
        }
    }
    Card(Modifier.fillMaxWidth().settingTarget(R.string.settings_licenses), cornerRadius = 21.dp) {
        Text(
            stringResource(R.string.settings_licenses),
            style = MiuixTheme.textStyles.title4,
            modifier = Modifier.padding(16.dp),
        )
        for (library in libraries) {
            StashTextAction(onClick = { selected = library }, modifier = Modifier.fillMaxWidth()) { Text(library.first) }
        }
    }
    selected?.let { (name, resource) ->
        val license by produceState("", resource) {
            value = withContext(Dispatchers.IO) {
                resources.openRawResource(resource).bufferedReader().use { it.readText() }
            }
        }
        StashDialog(
            onDismissRequest = { selected = null },
            title = { Text(name, style = MiuixTheme.textStyles.title3) },
            text = { Text(license, style = MiuixTheme.textStyles.body2) },
            confirmButton = { StashTextAction({ selected = null }) { Text(stringResource(R.string.renewal_close)) } },
        )
    }
}
