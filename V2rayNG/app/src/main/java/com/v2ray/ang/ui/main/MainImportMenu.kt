package com.v2ray.ang.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.v2ray.ang.R
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.enums.EConfigType
import com.v2ray.ang.extension.isComplexType
import com.v2ray.ang.ui.compose.HydraAmber
import com.v2ray.ang.ui.compose.HydraIndigo
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.SelectListDialog

private enum class ImportMenuAction(
    @StringRes val labelRes: Int,
    val action: MainAction,
    @DrawableRes val iconRes: Int,
    val tint: Color,
    val isQuick: Boolean = false
) {
    QRCode(R.string.menu_item_import_config_qrcode, MainAction.ImportQRcode, R.drawable.ic_scan_24dp, Color(0xFF2563EB), true),
    Clipboard(R.string.menu_item_import_config_clipboard, MainAction.ImportClipboard, R.drawable.ic_copy, HydraAmber, true),
    LocalFile(R.string.menu_item_import_config_local, MainAction.ImportConfigLocal, R.drawable.ic_file_24dp, HydraTeal, true),
    PolicyGroup(R.string.menu_item_import_config_policy_group, MainAction.ImportManually(EConfigType.POLICYGROUP.value), R.drawable.ic_add_24dp, HydraIndigo),
    ProxyChain(R.string.menu_item_import_config_proxy_chain, MainAction.ImportManually(EConfigType.PROXYCHAIN.value), R.drawable.ic_add_24dp, HydraIndigo),
    Vmess(R.string.menu_item_import_config_manually_vmess, MainAction.ImportManually(EConfigType.VMESS.value), R.drawable.ic_add_24dp, HydraIndigo),
    Vless(R.string.menu_item_import_config_manually_vless, MainAction.ImportManually(EConfigType.VLESS.value), R.drawable.ic_add_24dp, Color(0xFF2563EB)),
    Shadowsocks(R.string.menu_item_import_config_manually_ss, MainAction.ImportManually(EConfigType.SHADOWSOCKS.value), R.drawable.ic_add_24dp, HydraTeal),
    Socks(R.string.menu_item_import_config_manually_socks, MainAction.ImportManually(EConfigType.SOCKS.value), R.drawable.ic_add_24dp, Color(0xFF64748B)),
    Http(R.string.menu_item_import_config_manually_http, MainAction.ImportManually(EConfigType.HTTP.value), R.drawable.ic_add_24dp, Color(0xFF64748B)),
    Trojan(R.string.menu_item_import_config_manually_trojan, MainAction.ImportManually(EConfigType.TROJAN.value), R.drawable.ic_add_24dp, Color(0xFF7C3AED)),
    WireGuard(R.string.menu_item_import_config_manually_wireguard, MainAction.ImportManually(EConfigType.WIREGUARD.value), R.drawable.ic_add_24dp, HydraAmber),
    Hysteria2(R.string.menu_item_import_config_manually_hysteria2, MainAction.ImportManually(EConfigType.HYSTERIA2.value), R.drawable.ic_add_24dp, HydraOrange),
    Masque(R.string.menu_item_import_config_manually_masque, MainAction.ImportManually(EConfigType.MASQUE.value), R.drawable.ic_add_24dp, HydraTeal)
}

enum class MainMoreMenuAction(
    @StringRes val labelRes: Int,
    @DrawableRes val iconRes: Int,
    val tint: Color,
    val isDestructive: Boolean = false
) {
    UpdateSubscriptions(R.string.title_sub_update, R.drawable.ic_cloud_download_24dp, HydraTeal),
    TestAll(R.string.title_ping_all_server, R.drawable.ic_play_24dp, Color(0xFF2563EB)),
    TestAllRealPing(R.string.title_real_ping_all_server, R.drawable.ic_play_24dp, HydraTeal),
    SortByTestResults(R.string.title_sort_by_test_results, R.drawable.ic_outline_filter_alt_24, HydraIndigo),
    LocateSelected(R.string.title_locate_selected_config, R.drawable.ic_search_24dp, HydraIndigo),
    ExportAll(R.string.title_export_all, R.drawable.ic_share_24dp, HydraAmber),
    RestartService(R.string.title_service_restart, R.drawable.ic_refresh_24dp, HydraTeal),
    DeleteInvalid(R.string.title_del_invalid_config, R.drawable.ic_delete_24dp, Color(0xFFEF4444), true),
    DeleteDuplicate(R.string.title_del_duplicate_config, R.drawable.ic_delete_24dp, Color(0xFFEF4444), true),
    DeleteAll(R.string.title_del_all_config, R.drawable.ic_delete_24dp, Color(0xFFDC2626), true)
}

internal enum class ServerMenuAction(
    @StringRes val labelRes: Int,
    val isShareAction: Boolean,
    val supportsComplexProfiles: Boolean,
) {
    ShareQRCode(R.string.share_method_qrcode, isShareAction = true, supportsComplexProfiles = false),
    ShareClipboard(R.string.share_method_clipboard, isShareAction = true, supportsComplexProfiles = false),
    ShareFullContent(R.string.share_method_full_content, isShareAction = true, supportsComplexProfiles = true),
    Edit(R.string.action_edit, isShareAction = false, supportsComplexProfiles = true),
    Delete(R.string.action_delete, isShareAction = false, supportsComplexProfiles = true),
}

internal fun serverMenuActions(
    isComplexProfile: Boolean,
    includeManagementActions: Boolean,
): List<ServerMenuAction> = ServerMenuAction.entries.filter { action ->
    (includeManagementActions || action.isShareAction) && (!isComplexProfile || action.supportsComplexProfiles)
}

@Composable
private fun MenuSectionLabel(title: String) {
    Text(
        text = title,
        fontSize = 10.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = 1.sp,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
    )
}

@Composable
private fun HydraMenuLeadingIcon(@DrawableRes iconRes: Int, tint: Color) {
    Box(
        modifier = Modifier
            .size(30.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(tint.copy(alpha = 0.13f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(17.dp)
        )
    }
}

@Composable
fun ImportMenuContent(onAction: (MainAction) -> Unit) {
    MenuSectionLabel("QUICK IMPORT")
    ImportMenuAction.entries.filter { it.isQuick }.forEach { item ->
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            leadingIcon = { HydraMenuLeadingIcon(item.iconRes, item.tint) },
            onClick = { onAction(item.action) }
        )
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )

    MenuSectionLabel("ADD MANUALLY")
    ImportMenuAction.entries.filter { !it.isQuick }.forEach { item ->
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            leadingIcon = { HydraMenuLeadingIcon(item.iconRes, item.tint) },
            onClick = { onAction(item.action) }
        )
    }
}

@Composable
fun MoreMenuContent(onSelected: (MainMoreMenuAction) -> Unit) {
    MenuSectionLabel("SERVER TOOLS")
    MainMoreMenuAction.entries.filter { !it.isDestructive }.forEach { item ->
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface
                )
            },
            leadingIcon = { HydraMenuLeadingIcon(item.iconRes, item.tint) },
            onClick = { onSelected(item) }
        )
    }

    HorizontalDivider(
        modifier = Modifier.padding(vertical = 4.dp, horizontal = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )

    MenuSectionLabel("CLEANUP")
    MainMoreMenuAction.entries.filter { it.isDestructive }.forEach { item ->
        DropdownMenuItem(
            text = {
                Text(
                    text = stringResource(item.labelRes),
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    color = item.tint
                )
            },
            leadingIcon = { HydraMenuLeadingIcon(item.iconRes, item.tint) },
            onClick = { onSelected(item) }
        )
    }
}

@Composable
fun ShareMethodDialog(
    guid: String,
    profile: ProfileItem,
    more: Boolean,
    onDismiss: () -> Unit,
    onAction: (MainAction) -> Unit,
    onRemove: (String, String) -> Unit,
) {
    val menuActions = serverMenuActions(
        isComplexProfile = profile.configType.isComplexType(),
        includeManagementActions = more,
    )
    SelectListDialog(
        options = menuActions,
        optionText = { stringResource(it.labelRes) },
        onSelected = { action ->
            onDismiss()
            when (action) {
                ServerMenuAction.ShareQRCode -> onAction(MainAction.ShareQRCode(guid))
                ServerMenuAction.ShareClipboard -> onAction(MainAction.ShareClipboard(guid))
                ServerMenuAction.ShareFullContent -> onAction(MainAction.ShareFullContent(guid))
                ServerMenuAction.Edit -> onAction(MainAction.EditServer(guid, profile))
                ServerMenuAction.Delete -> onRemove(guid, profile.remarks)
            }
        },
        onDismiss = onDismiss
    )
}
