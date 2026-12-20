package com.v2ray.ang.ui.main

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DrawerState
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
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
import com.v2ray.ang.BuildConfig
import com.v2ray.ang.R
import com.v2ray.ang.ui.compose.AppDivider
import com.v2ray.ang.ui.compose.HydraAmber
import com.v2ray.ang.ui.compose.HydraIndigo
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraOrangeSoft
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.LocalDarkTheme
import com.v2ray.ang.ui.compose.verticalScrollbar

enum class MainDestination(
    @DrawableRes val iconRes: Int,
    @StringRes val labelRes: Int,
    val iconTint: Color
) {
    Subscriptions(R.drawable.ic_subscriptions_24dp, R.string.title_sub_setting, HydraOrange),
    PerAppProxy(R.drawable.ic_per_apps_24dp, R.string.per_app_proxy_settings, HydraTeal),
    Routing(R.drawable.ic_routing_24dp, R.string.routing_settings_title, HydraIndigo),
    UserAssets(R.drawable.ic_file_24dp, R.string.title_user_asset_setting, HydraAmber),
    Settings(R.drawable.ic_settings_24dp, R.string.title_settings, HydraIndigo),
    Promotion(R.drawable.ic_promotion_24dp, R.string.title_pref_promotion, HydraOrange),
    Logcat(R.drawable.ic_logcat_24dp, R.string.title_logcat, Color(0xFF64748B)),
    CheckUpdate(R.drawable.ic_check_update_24dp, R.string.update_check_for_update, HydraTeal),
    BackupRestore(R.drawable.ic_restore_24dp, R.string.title_configuration_backup_restore, Color(0xFF8B5CF6)),
    About(R.drawable.ic_about_24dp, R.string.title_about, Color(0xFF94A3B8))
}

private val primaryDrawerItems = listOf(
    MainDestination.Subscriptions,
    MainDestination.PerAppProxy,
    MainDestination.Routing,
    MainDestination.UserAssets,
    MainDestination.Settings
)

private val drawerItems = primaryDrawerItems + listOf(
    MainDestination.Promotion,
    MainDestination.Logcat,
    MainDestination.CheckUpdate,
    MainDestination.BackupRestore,
    MainDestination.About
)

@Composable
fun MainDrawerContent(drawerState: DrawerState, onNavigate: (MainDestination) -> Unit) {
    val drawerScrollState = rememberScrollState()
    val colors = MaterialTheme.colorScheme
    val darkTheme = LocalDarkTheme.current

    ModalDrawerSheet(
        drawerState = drawerState,
        modifier = Modifier.fillMaxWidth(0.78f),
        drawerContainerColor = colors.surface
    ) {
        Column(modifier = Modifier.fillMaxHeight()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Image(
                    painter = painterResource(R.drawable.logo_hydra),
                    contentDescription = null,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = stringResource(R.string.app_name).uppercase(),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 2.sp
                    ),
                    color = colors.onSurface
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(drawerScrollState)
                    .verticalScrollbar(drawerScrollState)
            ) {
                drawerItems.forEachIndexed { index, item ->
                    if (index == primaryDrawerItems.size) {
                        Spacer(modifier = Modifier.height(6.dp))
                        AppDivider()
                        Spacer(modifier = Modifier.height(6.dp))
                    }
                    NavigationDrawerItem(
                        label = {
                            Text(
                                text = stringResource(item.labelRes),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        },
                        selected = false,
                        onClick = { onNavigate(item) },
                        icon = {
                            Icon(
                                painter = painterResource(item.iconRes),
                                contentDescription = null,
                                tint = item.iconTint,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        badge = if (item == MainDestination.Subscriptions) {
                            {
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            if (darkTheme) HydraOrange.copy(alpha = 0.22f)
                                            else HydraOrangeSoft
                                        )
                                        .padding(horizontal = 10.dp, vertical = 3.dp)
                                ) {
                                    Text(
                                        text = "Active",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = HydraOrange
                                    )
                                }
                            }
                        } else null,
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }

            AppDivider()
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "${stringResource(R.string.app_name).uppercase()} v${BuildConfig.VERSION_NAME}",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "Powered by Hydra Secure Protocol",
                    fontSize = 10.sp,
                    color = colors.onSurfaceVariant.copy(alpha = 0.75f)
                )
            }
        }
    }
}
