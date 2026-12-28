package eu.depau.etchdroid.extra

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardColors
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import eu.depau.etchdroid.massstorage.IUsbMassStorageDeviceDescriptor

val LocalTerminal = staticCompositionLocalOf { false }

private val TerminalCorner = RoundedCornerShape(4.dp)

@Composable
fun forkButtonShape(): Shape = if (LocalTerminal.current) TerminalCorner else ButtonDefaults.shape

@Composable
fun TerminalPrompt(path: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 10.dp)) {
        Text("user@drflash", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        Text(":$path$", color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
fun TerminalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        shape = TerminalCorner,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp),
    ) { Text(text, fontWeight = FontWeight.Bold) }
}

@Composable
fun TerminalBox(title: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxWidth()
            .border(BorderStroke(1.dp, MaterialTheme.colorScheme.outline), TerminalCorner)
            .background(MaterialTheme.colorScheme.surfaceContainer, TerminalCorner)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        Text(
            "# $title",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        content()
    }
}

@Composable
fun TerminalDrives(devices: Collection<IUsbMassStorageDeviceDescriptor>) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("$ lsblk", color = MaterialTheme.colorScheme.onSurfaceVariant)
        TerminalBox("usb") {
            if (devices.isEmpty()) {
                Text("[ .... ] waiting for drive", color = MaterialTheme.colorScheme.tertiary)
            } else devices.forEach {
                Text(it.name, fontWeight = FontWeight.Bold)
                Text("[ OK ] ${it.vidpid}", color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
fun TerminalStartLayout(
    modifier: Modifier,
    title: @Composable () -> Unit,
    logo: @Composable () -> Unit,
    mainButton: @Composable () -> Unit,
    bottomButton: @Composable () -> Unit,
    menuButton: @Composable () -> Unit,
    dropdownMenu: @Composable () -> Unit,
) {
    Column(
        modifier.fillMaxSize().safeDrawingPadding().padding(horizontal = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) { title() }
            Box {
                menuButton()
                dropdownMenu()
            }
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) { logo() }
        mainButton()
        Box(Modifier.fillMaxWidth().padding(bottom = 8.dp), contentAlignment = Alignment.Center) {
            bottomButton()
        }
    }
}

/** A card that becomes a bordered terminal box in the Terminal theme. */
@Composable
fun ForkCard(
    modifier: Modifier = Modifier,
    colors: CardColors = CardDefaults.cardColors(),
    accent: Color = MaterialTheme.colorScheme.outline,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (LocalTerminal.current) Card(
        modifier = modifier,
        shape = TerminalCorner,
        colors = colors,
        border = BorderStroke(1.dp, accent),
        content = content,
    ) else Card(modifier = modifier, colors = colors, content = content)
}
