package eu.depau.etchdroid.extra

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import eu.depau.etchdroid.R
import eu.depau.etchdroid.ui.JobState
import eu.depau.etchdroid.ui.ProgressActivityState
import eu.depau.etchdroid.ui.composables.appiumTag
import eu.depau.etchdroid.utils.ktexts.toHRSize

private const val BAR_CELLS = 20
private const val LOG_LINES = 12

private enum class Level { INFO, OK, WARN, ERROR }

private class LogLine(val seconds: Float, val text: String, val level: Level)

/** Log of the current job, built from the progress updates the screen receives. */
private object JobLog {
    val lines = mutableStateListOf<LogLine>()
    private var job: String? = null
    private var start = 0L
    private var finished = false

    fun begin(key: String) {
        if (key == job && !finished) return
        job = key
        finished = false
        start = System.currentTimeMillis()
        lines.clear()
    }

    fun add(text: String, level: Level = Level.INFO) {
        if (lines.lastOrNull()?.text == text) return
        lines.add(LogLine((System.currentTimeMillis() - start) / 1000f, text, level))
    }

    fun finish(text: String, level: Level) {
        add(text, level)
        finished = true
    }
}

@Composable
private fun LogPanel(maxLines: Int = LOG_LINES) {
    TerminalBox("log") {
        JobLog.lines.takeLast(maxLines).forEach {
            Text(
                "[%7.3f] %s".format(it.seconds, it.text),
                fontSize = 11.sp,
                lineHeight = 18.sp,
                color = when (it.level) {
                    Level.INFO -> MaterialTheme.colorScheme.onSurface
                    Level.OK -> MaterialTheme.colorScheme.primary
                    Level.WARN -> MaterialTheme.colorScheme.tertiary
                    Level.ERROR -> MaterialTheme.colorScheme.error
                },
            )
        }
    }
}

@Composable
private fun Stages(write: String, verify: String, done: String) {
    Text(
        "[$write] write  [$verify] verify  [$done] done",
        style = MaterialTheme.typography.bodySmall,
    )
}

/** Stages and log for the success screen. */
@Composable
fun TerminalResult() {
    LaunchedEffect(Unit) { JobLog.finish("job: finished", Level.OK) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp), Arrangement.spacedBy(8.dp)) {
        Stages(" OK ", " OK ", " OK ")
        LogPanel(5)
    }
}

/** Log for the fatal error screen. */
@Composable
fun TerminalFailure() {
    LaunchedEffect(Unit) { JobLog.finish("ERR: job failed", Level.ERROR) }
    Column(Modifier.fillMaxWidth().padding(16.dp)) { LogPanel(5) }
}

@Composable
fun TerminalProgress(
    state: ProgressActivityState,
    isFirmware: Boolean,
    requestNotificationsPermission: () -> Unit,
    dismissNotificationsBanner: () -> Unit,
    skipVerification: () -> Unit,
) {
    val waiting = isFirmware && state.percent >= 100
    val percent = state.percent.coerceIn(0, 100)
    val phase = if (state.isVerifying) "verify" else "write"
    val lost = state.jobState == JobState.RECOVERABLE_ERROR

    LaunchedEffect(phase, percent / 5, lost) {
        JobLog.begin("${state.sourceUri}|${state.destDevice?.vidpid}")
        when {
            lost -> JobLog.add("ERR: connection to drive lost", Level.ERROR)
            state.percent < 0 -> JobLog.add("$phase: getting ready")
            else -> JobLog.add(
                "$phase: ${state.processedBytes.toHRSize()} (${state.speed.toHRSize()}/s)"
            )
        }
    }

    val color = if (lost) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
    Column(
        Modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (state.isVerifying) Stages(" OK ", " .. ", "    ") else Stages(" .. ", "    ", "    ")
        Text(
            modifier = Modifier.appiumTag(
                if (state.isVerifying) "verify_progress_title" else "write_progress_title"
            ),
            text = stringResource(
                when {
                    state.isVerifying -> R.string.verifying_image
                    isFirmware -> R.string.flashing_firmware
                    else -> R.string.writing_image
                }
            ),
            style = MaterialTheme.typography.titleLarge,
            color = color,
        )
        Text(
            if (state.percent < 0) "..%" else "$percent%",
            fontSize = 56.sp,
            lineHeight = 64.sp,
            fontWeight = FontWeight.Bold,
            color = color,
        )
        val cells = percent * BAR_CELLS / 100
        Text(
            "█".repeat(cells) + "░".repeat(BAR_CELLS - cells),
            fontSize = 20.sp,
            color = color,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.clearAndSetSemantics { },
        )
        Text(
            when {
                waiting -> stringResource(R.string.waiting_for_the_board_to_restart)
                state.percent < 0 -> stringResource(R.string.getting_ready)
                else -> {
                    val left = if (state.speed > 0f)
                        ((state.totalBytes - state.processedBytes) / state.speed).toLong()
                            .coerceAtLeast(0)
                    else null
                    "${state.processedBytes.toHRSize()} / ${state.totalBytes.toHRSize()}  " +
                        "${state.speed.toHRSize()}/s" +
                        (left?.let { "  ~%02d:%02d".format(it / 60, it % 60) } ?: "")
                }
            }
        )
        LogPanel()
        Text(
            "[WARN] " + stringResource(R.string.please_avoid_using_your_device),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.tertiary,
        )
        if (state.showNotificationsBanner && !state.notificationsPermission) {
            TerminalBox("notifications") {
                Text(stringResource(R.string.would_you_like_to_be_notified))
                Row {
                    TextButton(
                        modifier = Modifier.appiumTag("notifications_dismiss_button"),
                        onClick = dismissNotificationsBanner,
                    ) { Text(stringResource(R.string.no_thanks)) }
                    TextButton(
                        modifier = Modifier.appiumTag("notifications_enable_button"),
                        onClick = requestNotificationsPermission,
                    ) { Text(stringResource(R.string.sure)) }
                }
            }
        }
        if (state.isVerifying) {
            TerminalButton(
                stringResource(R.string.skip_verification),
                skipVerification,
                Modifier.appiumTag("skip_verification_button"),
            )
        }
    }
}
