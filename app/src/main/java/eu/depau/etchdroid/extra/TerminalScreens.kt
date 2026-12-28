package eu.depau.etchdroid.extra

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.depau.etchdroid.BuildConfig
import eu.depau.etchdroid.R
import eu.depau.etchdroid.massstorage.IUsbMassStorageDeviceDescriptor
import eu.depau.etchdroid.ui.composables.appiumTag
import eu.depau.etchdroid.PRIVACY_URL
import eu.depau.etchdroid.plugins.telemetry.Telemetry
import kotlinx.coroutines.delay

private val Corner = RoundedCornerShape(4.dp)

/** `[####....] 35%`, as many cells as the width allows. */
@Composable
fun TerminalBar(percent: Int, color: Color, modifier: Modifier = Modifier) {
    val style = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp, letterSpacing = 0.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier.fillMaxWidth().clearAndSetSemantics { }) {
        val charWidth = remember(style, density) {
            measurer.measure("#".repeat(20), style).size.width / 20f
        }
        // 7 characters go to the brackets and " 100%"
        val cells = ((constraints.maxWidth / charWidth).toInt() - 7).coerceAtLeast(10)
        val filled = percent.coerceIn(0, 100) * cells / 100
        val spin by produceState(0, percent < 0) {
            while (percent < 0) {
                delay(150)
                value = (value + 1) % 4
            }
        }
        Text(
            buildAnnotatedString {
                append("[")
                withStyle(SpanStyle(color = color)) { append("#".repeat(filled)) }
                append(".".repeat(cells - filled))
                append("] ")
                withStyle(SpanStyle(color = color)) {
                    append(if (percent < 0) "|/-\\"[spin].toString() else "$percent%")
                }
            },
            style = style,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/** "(*)" / "( )" radio mark for the menu. */
@Composable
fun TerminalRadio(selected: Boolean) {
    Text(
        if (selected) "(*)" else "( )",
        color = if (selected) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
fun TerminalDrivePicker(
    devices: Collection<IUsbMassStorageDeviceDescriptor>,
    selectDevice: (IUsbMassStorageDeviceDescriptor) -> Unit,
    cancel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        val muted = MaterialTheme.colorScheme.onSurfaceVariant
        Text(if (devices.isEmpty()) "$ lsusb --watch" else "$ lsblk", color = muted)
        Text(
            stringResource(
                if (devices.isEmpty()) R.string.connect_a_usb_drive
                else R.string.select_a_usb_drive
            ),
            style = MaterialTheme.typography.titleLarge,
        )
        if (devices.isEmpty()) {
            Text(
                "  .---------.\n  |         |===.\n  | drFlash |: :|\n" +
                    "  |         |==='\n  '---------'",
                color = muted,
                lineHeight = 18.sp,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .clearAndSetSemantics { },
            )
            Text("[ .... ] waiting for drive", color = MaterialTheme.colorScheme.tertiary)
        } else devices.forEach { device ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .appiumTag("usbDeviceListItem")
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh, Corner)
                    .clickable { selectDevice(device) }
                    .padding(12.dp)
            ) {
                Text(device.name, fontWeight = FontWeight.Bold)
                Text("[ OK ] ${device.vidpid}", color = MaterialTheme.colorScheme.primary)
            }
        }
        OutlinedButton(
            onClick = cancel,
            shape = Corner,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.cancel)) }
    }
}

/** About screen in the style of neofetch. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TerminalAbout(modifier: Modifier, actionButtons: @Composable () -> Unit) {
    val green = MaterialTheme.colorScheme.primary
    val link = TextLinkStyles(SpanStyle(color = green, textDecoration = TextDecoration.Underline))
    fun linked(label: String, url: String) = buildAnnotatedString {
        withLink(LinkAnnotation.Url(url, link)) { append(label) }
    }

    val rows = buildList {
        add("App" to AnnotatedString("${stringResource(R.string.app_name)} v${BuildConfig.VERSION_NAME}"))
        add("Package" to AnnotatedString(BuildConfig.APPLICATION_ID))
        add("Build" to AnnotatedString("${BuildConfig.VERSION_CODE} ${BuildConfig.FLAVOR}+${BuildConfig.BUILD_TYPE}"))
        add("Host" to AnnotatedString("${Build.MANUFACTURER} ${Build.MODEL}"))
        add("OS" to AnnotatedString("Android ${Build.VERSION.RELEASE}"))
        add("Author" to buildAnnotatedString {
            // depau.eu links to donations, which Google Play forbids
            if (BuildConfig.PLAY_STORE) append("Davide Depau")
            else append(linked("Davide Depau", "https://depau.eu"))
            append(" & ")
            append(
                linked(
                    stringResource(R.string.contributors),
                    "https://github.com/EtchDroid/EtchDroid/graphs/contributors",
                )
            )
        })
        add("Source" to linked("GitHub", "https://github.com/DragneelXD845/etchdroid"))
        add("Upstream" to linked("EtchDroid", "https://github.com/etchdroid/etchdroid"))
        add("License" to AnnotatedString("GPLv3"))
        if (!Telemetry.isStub) {
            add("Privacy" to linked(stringResource(R.string.privacy_policy), PRIVACY_URL))
        }
    }

    Column(
        modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("$ drfetch", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            "  \\     /  \n  .-----.  \n /  o o  \\ \n +-------+ \n | [] [] | \n +-------+ ",
            color = green,
            fontWeight = FontWeight.Bold,
            lineHeight = 18.sp,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
        )
        SelectionContainer {
            Column {
                Text("user@drflash", color = green, fontWeight = FontWeight.Bold)
                Text("------------", color = MaterialTheme.colorScheme.onSurfaceVariant)
                rows.forEach { (key, value) ->
                    Row {
                        Text(
                            "$key:".padEnd(10),
                            color = green,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(value)
                    }
                }
            }
        }
        Row(Modifier.clearAndSetSemantics { }) {
            listOf(
                MaterialTheme.colorScheme.outline,
                MaterialTheme.colorScheme.error,
                green,
                MaterialTheme.colorScheme.tertiary,
                MaterialTheme.colorScheme.onSurfaceVariant,
                MaterialTheme.colorScheme.onSurface,
            ).forEach { Box(Modifier.size(28.dp, 16.dp).background(it)) }
        }
        FlowRow(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)) {
            actionButtons()
        }
    }
}
