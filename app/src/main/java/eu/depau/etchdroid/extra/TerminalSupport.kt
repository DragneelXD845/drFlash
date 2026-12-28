package eu.depau.etchdroid.extra

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import eu.depau.etchdroid.R

// Keep this list in step with WhatCanIWriteBottomSheet in MainActivity.kt
private enum class Mark(val label: String) { OK("[ OK ]"), MAYBE("[ ?? ]"), NO("[ NO ]") }

@Composable
private fun SupportLine(mark: Mark, text: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            mark.label,
            fontWeight = FontWeight.Bold,
            softWrap = false,
            color = when (mark) {
                Mark.OK -> MaterialTheme.colorScheme.primary
                Mark.MAYBE -> MaterialTheme.colorScheme.tertiary
                Mark.NO -> MaterialTheme.colorScheme.error
            },
        )
        Text(text)
    }
}

@Composable
fun TerminalSupportList(close: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("$ man drflash", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            stringResource(R.string.supported_devices_and_images),
            style = MaterialTheme.typography.titleLarge,
        )
        TerminalBox(stringResource(R.string.devices)) {
            SupportLine(Mark.OK, stringResource(R.string.usb_flash_drives))
            SupportLine(Mark.OK, stringResource(R.string.memory_cards_using_a_usb_adapter))
            SupportLine(Mark.OK, stringResource(R.string.rp2_boards_in_bootsel_mode))
            SupportLine(Mark.MAYBE, stringResource(R.string.usb_hard_drives_ssds_some_might_work))
            SupportLine(Mark.MAYBE, stringResource(R.string.usb_docks_and_hubs_might_have_power_issues))
            SupportLine(Mark.NO, stringResource(R.string.memory_cards_using_the_internal_slot))
            SupportLine(Mark.NO, stringResource(R.string.optical_disk_drives))
            SupportLine(Mark.NO, stringResource(R.string.floppy_disk_drives))
            SupportLine(Mark.NO, stringResource(R.string.any_thunderbolt_only_device))
            SupportLine(Mark.NO, stringResource(R.string.very_large_drives_2tb))
        }
        TerminalBox(stringResource(R.string.disk_images)) {
            SupportLine(Mark.OK, stringResource(R.string.arch_linux_ubuntu_debian_fedora_pop_os_linux_mint_freebsd_etc))
            SupportLine(Mark.OK, stringResource(R.string.other_modern_gnu_linux_and_bsd_distributions_live_isos))
            SupportLine(Mark.OK, stringResource(R.string.raspberry_pi_sd_card_images_unzip_first))
            SupportLine(Mark.OK, stringResource(R.string.uf2_firmware_for_rp2_boards))
            SupportLine(Mark.OK, stringResource(R.string.any_other_image_that_works_with_balena_etcher_or_dd))
            SupportLine(Mark.MAYBE, stringResource(R.string.community_windows_images))
            SupportLine(Mark.MAYBE, stringResource(R.string.older_gnu_linux_distributions_isos_2010))
            SupportLine(Mark.NO, stringResource(R.string.microsoft_windows_isos_any_version))
            SupportLine(Mark.NO, stringResource(R.string.apple_dmg_disk_images))
            SupportLine(Mark.NO, "Damn Small Linux")
        }
        val str = stringResource(R.string.support_for_dmg_images_was_removed, "GitHub")
        val link = TextLinkStyles(
            SpanStyle(
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
            )
        )
        Text(
            buildAnnotatedString {
                append(str)
                val start = str.indexOf("GitHub")
                if (start >= 0) addLink(
                    LinkAnnotation.Url(
                        "https://github.com/EtchDroid/EtchDroid/releases/tag/dmg-support", link
                    ),
                    start,
                    start + "GitHub".length,
                )
            },
            style = MaterialTheme.typography.bodySmall,
        )
        OutlinedButton(
            onClick = close,
            shape = RoundedCornerShape(4.dp),
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
        ) { Text(stringResource(R.string.close)) }
    }
}
