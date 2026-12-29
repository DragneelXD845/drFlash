package eu.depau.etchdroid.extra

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.depau.etchdroid.BuildConfig
import eu.depau.etchdroid.R
import eu.depau.etchdroid.massstorage.UsbMassStorageDeviceDescriptor
import eu.depau.etchdroid.ui.AutoJobRestarter
import eu.depau.etchdroid.ui.JobState
import eu.depau.etchdroid.ui.ProgressActivityState
import eu.depau.etchdroid.ui.ProgressActivityViewModel
import eu.depau.etchdroid.ui.composables.KeepScreenOn
import eu.depau.etchdroid.ui.theme.TermAmber
import eu.depau.etchdroid.ui.theme.TermBackground
import eu.depau.etchdroid.ui.theme.TermGreen
import eu.depau.etchdroid.ui.theme.TermLine
import eu.depau.etchdroid.ui.theme.TermMuted
import eu.depau.etchdroid.ui.theme.TermPanel
import eu.depau.etchdroid.ui.theme.TermRed
import eu.depau.etchdroid.ui.theme.TermText
import eu.depau.etchdroid.utils.exception.VerificationFailedException
import eu.depau.etchdroid.utils.isUf2Bootloader
import eu.depau.etchdroid.utils.ktexts.toHRSize
import kotlinx.coroutines.delay

private const val SERVICE_SILENCE_TIMEOUT = 11 * 1000L
private const val VISIBLE_LOG_LINES = 10

private val Corner = RoundedCornerShape(4.dp)

class DrFlashActions(
    val pickImage: () -> Unit,
    val requestPermission: () -> Unit,
    val startWrite: () -> Unit,
    val skipVerification: () -> Unit,
    val writeAnother: () -> Unit,
    val saveLog: () -> Unit,
    val enableNotifications: () -> Unit,
    val dismissNotifications: () -> Unit,
    val openUrl: (String) -> Unit,
)

private enum class Mode { IDLE, READY, SELECT, CONFIRM, PERM, WARN, WRITE, VERIFY, DONE, LOST, FAILED, MAN, FETCH }

private fun modeOf(vm: DrFlashViewModel, job: ProgressActivityState): Mode {
    if (vm.jobStarted) return when (job.jobState) {
        JobState.IN_PROGRESS -> if (job.isVerifying) Mode.VERIFY else Mode.WRITE
        JobState.SUCCESS -> Mode.DONE
        JobState.RECOVERABLE_ERROR -> Mode.LOST
        JobState.FATAL_ERROR -> Mode.FAILED
    }
    val image = vm.image
    return when {
        vm.overlay == Overlay.MAN -> Mode.MAN
        vm.overlay == Overlay.FETCH -> Mode.FETCH
        vm.overlay == Overlay.SELECT -> Mode.SELECT
        image != null && compressedExtension(image.name) != null -> Mode.WARN
        image != null && isWindowsName(image.name) && !vm.windowsBypass -> Mode.WARN
        image == null || vm.selected == null -> Mode.IDLE
        vm.overlay == Overlay.CONFIRM && vm.permission -> Mode.CONFIRM
        vm.overlay == Overlay.PERMISSION -> Mode.PERM
        else -> Mode.READY
    }
}

@Composable
private fun TerminalTheme(content: @Composable () -> Unit) {
    val mono = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, lineHeight = 19.sp)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = TermGreen, background = TermBackground, surface = TermBackground,
            onBackground = TermText, onSurface = TermText,
        ),
        typography = Typography(bodyLarge = mono, bodyMedium = mono),
        content = content,
    )
}

@Composable
fun DrFlashScreen(
    viewModel: DrFlashViewModel,
    jobViewModel: ProgressActivityViewModel,
    actions: DrFlashActions,
) {
    val job by jobViewModel.state.collectAsState()
    val mode = modeOf(viewModel, job)
    val running = mode == Mode.WRITE || mode == Mode.VERIFY || mode == Mode.LOST

    if (running) {
        KeepScreenOn()
        BackHandler { }
    }
    BackHandler(!viewModel.jobStarted && viewModel.overlay != Overlay.NONE) {
        viewModel.overlay = Overlay.NONE
    }

    if ((mode == Mode.WRITE || mode == Mode.VERIFY) && job.isForeground) {
        LaunchedEffect(job.lastNotificationTime) {
            delay(SERVICE_SILENCE_TIMEOUT)
            if (System.currentTimeMillis() - job.lastNotificationTime >= SERVICE_SILENCE_TIMEOUT) {
                jobViewModel.setTimeoutError()
                viewModel.logJob(jobViewModel.state.value)
            }
        }
    }

    val exception = job.exception
    if (mode == Mode.LOST && exception != null) {
        AutoJobRestarter(
            job.sourceUri!!, job.jobId, job.isVerifying, job.destDevice!!, job.processedBytes
        )
    }

    TerminalTheme {
        Column(
            Modifier
                .fillMaxSize()
                .background(TermBackground)
                .safeDrawingPadding()
        ) {
            Header(enabled = !viewModel.jobStarted) { viewModel.overlay = it }
            when (mode) {
                Mode.MAN -> ManPage { viewModel.overlay = Overlay.NONE }
                Mode.FETCH -> FetchPage(actions.openUrl) { viewModel.overlay = Overlay.NONE }
                else -> {
                    Column(
                        Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Banner()
                        ImageBox(viewModel, actions.pickImage)
                        TargetBox(viewModel, job, mode)
                        ProgressBlock(viewModel, job, mode)
                        Separator()
                        Output(viewModel, job, mode, actions)
                    }
                    Buttons(viewModel, job, mode, actions)
                    StatusBar(mode, viewModel.devices.size)
                }
            }
        }
    }
}

@Composable
private fun Header(enabled: Boolean, open: (Overlay) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            buildAnnotatedString {
                withStyle(SpanStyle(color = TermGreen, fontWeight = FontWeight.Bold)) {
                    append("user@drflash")
                }
                withStyle(SpanStyle(color = TermMuted)) { append(":~$") }
            },
            fontSize = 12.sp,
            modifier = Modifier.weight(1f),
        )
        SmallButton("man", enabled) { open(Overlay.MAN) }
        SmallButton("fetch", enabled) { open(Overlay.FETCH) }
    }
    Box(Modifier.fillMaxWidth().height(1.dp).background(TermLine))
}

@Composable
private fun SmallButton(text: String, enabled: Boolean, onClick: () -> Unit) {
    Box(
        Modifier
            .heightIn(min = 32.dp)
            .border(1.dp, TermLine, Corner)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) { Text(text, fontSize = 12.sp, color = if (enabled) TermText else TermMuted) }
}

/** A drawn USB stick, so it lines up whatever monospace font the phone has. */
@Composable
private fun Banner() {
    val glow = Shadow(TermGreen, Offset.Zero, 12f)
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.height(IntrinsicSize.Min)) {
            Box(Modifier.border(1.dp, TermGreen).padding(horizontal = 28.dp, vertical = 6.dp)) {
                Text(
                    "drFlash",
                    style = TextStyle(
                        fontFamily = FontFamily.Monospace, fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, color = TermGreen, shadow = glow,
                    ),
                )
            }
            Row(
                Modifier.fillMaxHeight().padding(vertical = 7.dp).border(1.dp, TermGreen)
                    .padding(horizontal = 7.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                repeat(2) { Box(Modifier.size(5.dp).background(TermGreen)) }
            }
        }
        Text("// write images to USB · no root · GPLv3", fontSize = 11.sp, color = TermMuted)
    }
}

@Composable
private fun TitledBox(title: String, onClick: (() -> Unit)?, content: @Composable ColumnScope.() -> Unit) {
    Box(Modifier.fillMaxWidth()) {
        Column(
            Modifier
                .padding(top = 9.dp)
                .fillMaxWidth()
                .border(BorderStroke(1.dp, TermLine), Corner)
                .background(TermPanel, Corner)
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(12.dp),
            content = content,
        )
        Text(
            "┤ $title ├",
            fontSize = 12.sp,
            color = TermMuted,
            modifier = Modifier.offset(x = 10.dp).background(TermBackground).padding(horizontal = 2.dp),
        )
    }
}

@Composable
private fun ImageBox(vm: DrFlashViewModel, pick: () -> Unit) {
    TitledBox("1 · image", onClick = if (vm.jobStarted) null else pick) {
        val image = vm.image
        if (image == null) {
            Text("if= <tap to pick an image>", color = TermMuted)
            return@TitledBox
        }
        Text("if= ${image.name}", fontWeight = FontWeight.Bold)
        Text(
            listOfNotNull(image.size?.toHRSize() ?: "unknown size", image.description).joinToString(" · "),
            fontSize = 12.sp, color = TermMuted,
        )
        Separator()
        Text(
            "sha256 " + (vm.sha256 ?: "computing... ${vm.sha256Percent}%"),
            fontSize = 11.sp, lineHeight = 16.sp, color = TermMuted,
        )
    }
}

@Composable
private fun TargetBox(vm: DrFlashViewModel, job: ProgressActivityState, mode: Mode) {
    val canChoose = !vm.jobStarted && vm.devices.isNotEmpty()
    TitledBox("2 · target", onClick = if (canChoose) ({ vm.overlay = Overlay.SELECT }) else null) {
        val device: UsbMassStorageDeviceDescriptor? = if (vm.jobStarted) job.destDevice else vm.selected
        if (mode == Mode.SELECT) {
            Text("$ lsblk", color = TermMuted)
            vm.devices.forEach {
                TermButton("${it.name}  ${it.vidpid}", TermText, Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    vm.select(it)
                }
            }
            TermButton("cancel", TermMuted, Modifier.fillMaxWidth().padding(top = 6.dp)) {
                vm.overlay = Overlay.NONE
            }
        } else if (device == null) {
            Text(
                if (vm.devices.isEmpty()) "of= <plug in a USB drive>" else "of= <tap to pick a drive>",
                color = TermMuted,
            )
        } else {
            Text("of= ${device.name}", fontWeight = FontWeight.Bold)
            Text(
                listOfNotNull(
                    if (vm.probing) "reading size..." else vm.driveSize?.toHRSize(),
                    device.vidpid,
                ).joinToString(" · "),
                fontSize = 12.sp, color = TermMuted,
            )
        }
    }
}

@Composable
private fun ProgressBlock(vm: DrFlashViewModel, job: ProgressActivityState, mode: Mode) {
    val failedVerify = mode == Mode.FAILED && job.isVerifying
    val (write, verify, done) = when (mode) {
        Mode.WRITE -> Triple("..", "  ", "  ")
        Mode.VERIFY -> Triple("OK", "..", "  ")
        Mode.DONE -> Triple("OK", if (vm.verifySkipped) "--" else "OK", "OK")
        Mode.LOST -> if (job.isVerifying) Triple("OK", "!!", "  ") else Triple("!!", "  ", "  ")
        Mode.FAILED -> if (failedVerify) Triple("OK", "XX", "  ") else Triple("XX", "  ", "  ")
        else -> Triple("  ", "  ", "  ")
    }
    Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
        Text("[$write] write  [$verify] verify  [$done] done", fontSize = 12.sp)
        val color = when (mode) {
            Mode.LOST -> TermAmber
            Mode.FAILED -> TermRed
            else -> TermGreen
        }
        val percent = when {
            !vm.jobStarted -> 0
            mode == Mode.DONE -> 100
            else -> job.percent.coerceIn(0, 100)
        }
        ProgressBar(percent, color)
        Text(
            when {
                !vm.jobStarted -> vm.image?.size?.let { "0 B / ${it.toHRSize()} · waiting to start" }
                    ?: "-- / -- · no job"
                mode == Mode.DONE -> job.totalBytes.toHRSize() +
                    if (vm.verifySkipped || vm.image?.uf2 == true) " written" else " written and verified"
                job.percent < 0 -> "getting ready..."
                else -> {
                    val left = if (job.speed > 0f)
                        ((job.totalBytes - job.processedBytes) / job.speed).toLong().coerceAtLeast(0)
                    else null
                    "${job.processedBytes.toHRSize()} / ${job.totalBytes.toHRSize()}" +
                        " · ${job.speed.toHRSize()}/s" +
                        (left?.let { " · ~%02d:%02d".format(it / 60, it % 60) } ?: "")
                }
            },
            fontSize = 12.sp,
            color = TermMuted,
        )
    }
}

@Composable
private fun ProgressBar(percent: Int, color: Color) {
    val style = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 15.sp)
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val charWidth = remember(density) { measurer.measure("#".repeat(20), style).size.width / 20f }
        // 7 characters go to the brackets and " 100%"
        val cells = ((constraints.maxWidth / charWidth).toInt() - 7).coerceAtLeast(10)
        val filled = percent * cells / 100
        Text(
            buildAnnotatedString {
                append("[")
                withStyle(SpanStyle(color = color)) { append("#".repeat(filled)) }
                append(".".repeat(cells - filled))
                append("] ")
                withStyle(SpanStyle(color = color)) { append("$percent%") }
            },
            style = style,
            color = TermMuted,
            maxLines = 1,
            softWrap = false,
        )
    }
}

@Composable
private fun Separator() {
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp).height(1.dp).background(TermLine))
}

@Composable
private fun Line(text: String, color: Color = TermText) {
    Text(text, fontSize = 12.sp, lineHeight = 18.sp, color = color)
}

/** Messages about the current state, then the job's log. */
@Composable
private fun Output(vm: DrFlashViewModel, job: ProgressActivityState, mode: Mode, actions: DrFlashActions) {
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth()) {
        if (mode != Mode.CONFIRM && mode != Mode.WARN) {
            vm.log.takeLast(VISIBLE_LOG_LINES).forEach {
                Line(
                    "[%7.3f] %s".format(it.seconds, it.text),
                    when (it.level) {
                        Level.INFO -> TermMuted
                        Level.OK -> TermGreen
                        Level.WARN -> TermAmber
                        Level.ERROR -> TermRed
                    },
                )
            }
        }
        val image = vm.image
        val bootloader = vm.selected?.isUf2Bootloader == true
        when (mode) {
            Mode.IDLE -> Line("> pick an image and plug in a USB drive", TermGreen)
            Mode.READY -> Line("> ready", TermGreen)
            Mode.PERM -> Line("[WARN] Android needs your permission to use this drive", TermAmber)
            Mode.CONFIRM -> {
                if (image?.uf2 == true && bootloader) {
                    Line("UF2 firmware for this board. It will be flashed and restart.", TermGreen)
                } else {
                    if (image?.uf2 == true) {
                        Line("[WARN] this drive is not a known UF2 bootloader", TermAmber)
                    }
                    Line("[WARN] all data on ${vm.selected?.name} will be permanently erased", TermRed)
                    Line("Continue? [y/N] _")
                }
            }

            Mode.WARN -> if (image != null) {
                val extension = compressedExtension(image.name)
                if (extension != null) {
                    Line("[WARN] compressed image (.$extension)", TermAmber)
                    Line("Unzip it first, then pick the unzipped file.")
                } else {
                    Line("[WARN] this looks like a Windows ISO", TermAmber)
                    Line("A regular Windows ISO won't work unless it was prepared for use with dd.")
                }
            }

            Mode.WRITE, Mode.VERIFY -> Line("[WARN] " + stringResource(R.string.please_avoid_using_your_device), TermAmber)
            Mode.LOST -> {
                job.exception?.let { Line(it.getUiMessage(context), TermAmber) }
                Line("Replug the same drive to resume.", TermAmber)
            }

            Mode.FAILED -> job.exception?.let {
                Line(it.getUiMessage(context), TermRed)
            }

            else -> {}
        }
        if ((mode == Mode.WRITE || mode == Mode.VERIFY) &&
            job.showNotificationsBanner && !job.notificationsPermission
        ) {
            Separator()
            Line(stringResource(R.string.would_you_like_to_be_notified))
            ButtonRow {
                TermButton("sure", TermGreen, Modifier.weight(1f), onClick = actions.enableNotifications)
                TermButton("no thanks", TermMuted, Modifier.weight(1f), onClick = actions.dismissNotifications)
            }
        }
    }
}

@Composable
private fun ButtonRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
private fun TermButton(
    text: String,
    color: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val tint = if (enabled) color else TermMuted
    Box(
        modifier
            .heightIn(min = 46.dp)
            .background(if (filled) tint else TermBackground, Corner)
            .border(1.dp, tint, Corner)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (filled) TermBackground else tint,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun Buttons(vm: DrFlashViewModel, job: ProgressActivityState, mode: Mode, actions: DrFlashActions) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        val full = Modifier.fillMaxWidth()
        when (mode) {
            Mode.IDLE -> ButtonRow { TermButton("[ write ]", TermGreen, full, enabled = false) {} }
            Mode.READY -> ButtonRow {
                TermButton("[ write ]", TermGreen, full, filled = true) {
                    vm.overlay = if (vm.permission) Overlay.CONFIRM else Overlay.PERMISSION
                }
            }

            Mode.PERM -> ButtonRow {
                TermButton("[ grant access ]", TermAmber, full, onClick = actions.requestPermission)
            }

            Mode.CONFIRM -> {
                val flash = vm.image?.uf2 == true && vm.selected?.isUf2Bootloader == true
                ButtonRow {
                    TermButton(
                        if (flash) "[ flash firmware ]" else if (vm.image?.uf2 == true) "y  write anyway" else "y  write",
                        if (flash) TermGreen else TermRed,
                        Modifier.weight(1f),
                        enabled = !vm.probing,
                        onClick = actions.startWrite,
                    )
                    TermButton("N  cancel", TermText, Modifier.weight(1f)) { vm.overlay = Overlay.NONE }
                }
            }

            Mode.WARN -> {
                ButtonRow { TermButton("[ pick another image ]", TermGreen, full, onClick = actions.pickImage) }
                if (vm.image?.let { compressedExtension(it.name) } == null) {
                    ButtonRow { TermButton("write anyway", TermRed, full) { vm.windowsBypass = true } }
                }
            }

            Mode.VERIFY -> ButtonRow {
                TermButton("skip verification", TermAmber, full, onClick = actions.skipVerification)
            }

            Mode.DONE -> ButtonRow {
                TermButton("[ write another ]", TermGreen, Modifier.weight(1f), onClick = actions.writeAnother)
                TermButton("save log", TermText, Modifier.weight(1f), onClick = actions.saveLog)
            }

            Mode.FAILED -> {
                ButtonRow {
                    if (job.exception is VerificationFailedException) {
                        TermButton("[ retry ]", TermGreen, Modifier.weight(1f), onClick = actions.startWrite)
                    }
                    TermButton("save log", TermText, Modifier.weight(1f), onClick = actions.saveLog)
                }
                ButtonRow { TermButton("start over", TermMuted, full, onClick = actions.writeAnother) }
            }

            else -> {}
        }
    }
}

@Composable
private fun StatusBar(mode: Mode, drives: Int) {
    Row(
        Modifier.fillMaxWidth().background(TermGreen).padding(horizontal = 10.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        listOf("[drflash] 0:flash*", mode.name, "usb:$drives").forEach {
            Text(it, fontSize = 11.sp, color = TermBackground, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ColumnScope.Page(command: String, close: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Line("$ $command", TermMuted)
        content()
    }
    TermButton("close", TermText, Modifier.fillMaxWidth().padding(14.dp), onClick = close)
}

@Composable
private fun ColumnScope.ManPage(close: () -> Unit) {
    Page("man drflash", close) {
        @Composable
        fun entry(mark: String, color: Color, text: String) = Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(mark, color = color, fontWeight = FontWeight.Bold, fontSize = 12.sp, softWrap = false)
            Line(text)
        }

        @Composable
        fun ok(id: Int) = entry("[ OK ]", TermGreen, stringResource(id))

        @Composable
        fun maybe(id: Int) = entry("[ ?? ]", TermAmber, stringResource(id))

        @Composable
        fun no(id: Int) = entry("[ NO ]", TermRed, stringResource(id))

        Line("# " + stringResource(R.string.devices), TermMuted)
        ok(R.string.usb_flash_drives)
        ok(R.string.memory_cards_using_a_usb_adapter)
        ok(R.string.rp2_boards_in_bootsel_mode)
        maybe(R.string.usb_hard_drives_ssds_some_might_work)
        maybe(R.string.usb_docks_and_hubs_might_have_power_issues)
        no(R.string.memory_cards_using_the_internal_slot)
        no(R.string.optical_disk_drives)
        no(R.string.floppy_disk_drives)
        no(R.string.any_thunderbolt_only_device)
        no(R.string.very_large_drives_2tb)

        Line("# " + stringResource(R.string.disk_images), TermMuted)
        ok(R.string.arch_linux_ubuntu_debian_fedora_pop_os_linux_mint_freebsd_etc)
        ok(R.string.other_modern_gnu_linux_and_bsd_distributions_live_isos)
        ok(R.string.raspberry_pi_sd_card_images_unzip_first)
        ok(R.string.uf2_firmware_for_rp2_boards)
        ok(R.string.any_other_image_that_works_with_balena_etcher_or_dd)
        maybe(R.string.community_windows_images)
        maybe(R.string.older_gnu_linux_distributions_isos_2010)
        no(R.string.microsoft_windows_isos_any_version)
        no(R.string.apple_dmg_disk_images)
        entry("[ NO ]", TermRed, "Damn Small Linux")
    }
}

@Composable
private fun ColumnScope.FetchPage(openUrl: (String) -> Unit, close: () -> Unit) {
    Page("drfetch", close) {
        Text("user@drflash", color = TermGreen, fontWeight = FontWeight.Bold)
        Line("App:     drFlash v${BuildConfig.VERSION_NAME}")
        Line("Package: ${BuildConfig.APPLICATION_ID}")
        Line("Host:    ${Build.MANUFACTURER} ${Build.MODEL}")
        Line("OS:      Android ${Build.VERSION.RELEASE}")
        Separator()
        Line("# credits", TermMuted)
        Line("Fork of EtchDroid.")
        Line("(C) Davide Depau and contributors")
        Line("Modified by DragneelXD845, 2026")
        Line("# license", TermMuted)
        Line("GNU GPL v3. Free software: you may share and change it under its terms.")
        Line("ABSOLUTELY NO WARRANTY.")
        val links = listOfNotNull(
            "view license" to "https://www.gnu.org/licenses/gpl-3.0.html",
            "source code" to "https://github.com/DragneelXD845/etchdroid",
            "original project" to "https://github.com/etchdroid/etchdroid",
            if (BuildConfig.PLAY_STORE) null
            else "support original developer" to "https://etchdroid.app/donate/",
        )
        links.forEach { (label, url) ->
            TermButton(label, TermGreen, Modifier.fillMaxWidth().padding(top = 6.dp)) { openUrl(url) }
        }
    }
}
