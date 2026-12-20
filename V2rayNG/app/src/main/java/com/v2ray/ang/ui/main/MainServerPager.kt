package com.v2ray.ang.ui.main

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.v2ray.ang.R
import com.v2ray.ang.dto.LocateTarget
import com.v2ray.ang.dto.entities.ProfileItem
import com.v2ray.ang.dto.entities.SubscriptionUsageInfo
import com.v2ray.ang.ui.compose.HydraAmberSoft
import com.v2ray.ang.ui.compose.HydraBlueSoft
import com.v2ray.ang.ui.compose.HydraBorderLight
import com.v2ray.ang.ui.compose.HydraIndigo
import com.v2ray.ang.ui.compose.HydraOrange
import com.v2ray.ang.ui.compose.HydraOrangeSoft
import com.v2ray.ang.ui.compose.HydraTeal
import com.v2ray.ang.ui.compose.HydraTealSoft
import com.v2ray.ang.ui.compose.LocalDarkTheme
import com.v2ray.ang.ui.compose.colorPing
import com.v2ray.ang.ui.compose.colorPingRed
import com.v2ray.ang.ui.compose.reorderableDragHandle
import com.v2ray.ang.ui.compose.verticalScrollbar
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyGridState
import sh.calvin.reorderable.rememberReorderableLazyListState
import kotlin.math.abs

@Composable
fun GroupPagerPage(
    groupId: String,
    mainViewModel: MainViewModel,
    selectedGuid: String?,
    locateTarget: LocateTarget?,
    doubleColumnDisplay: Boolean,
    searchQuery: String,
    lazyListStates: MutableMap<String, LazyListState>,
    lazyGridStates: MutableMap<String, LazyGridState>,
    onSelectServer: (String) -> Unit,
    onEditServer: (String, ProfileItem) -> Unit,
    onShareServer: (String, ProfileItem) -> Unit,
    onMoreServer: (String, ProfileItem) -> Unit,
    onRemoveServer: (String, String) -> Unit,
    usageInfo: SubscriptionUsageInfo?,
    groupTitle: String,
    onOpenLink: (String) -> Unit,
    contentPadding: PaddingValues,
    isRunning: Boolean = false,
    onTogglePower: () -> Unit = {},
    onScanQrCode: () -> Unit = {},
    onImportClipboard: () -> Unit = {}
) {
    val groupStateFlow = remember(groupId) {
        mainViewModel.serverGroupState(groupId)
    }
    val groupState by groupStateFlow.collectAsStateWithLifecycle()
    val canReorder = groupId.isNotEmpty() && searchQuery.isEmpty()
    val actions = remember(
        onSelectServer,
        onEditServer,
        onShareServer,
        onMoreServer,
        onRemoveServer,
    ) {
        ServerRowActions(
            select = onSelectServer,
            edit = onEditServer,
            share = onShareServer,
            more = onMoreServer,
            remove = onRemoveServer,
        )
    }

    val density = LocalDensity.current
    val layoutDirection = LocalLayoutDirection.current
    var infoHeightPx by remember { mutableIntStateOf(0) }
    val listPadding = if (usageInfo == null) {
        contentPadding
    } else {
        PaddingValues(
            start = contentPadding.calculateStartPadding(layoutDirection),
            top = contentPadding.calculateTopPadding() + with(density) { infoHeightPx.toDp() },
            end = contentPadding.calculateEndPadding(layoutDirection),
            bottom = contentPadding.calculateBottomPadding()
        )
    }

    Box(Modifier.fillMaxSize()) {
        ServerListPage(
            rows = groupState.rows,
            selectedGuid = selectedGuid,
            isRunning = isRunning,
            locateTarget = locateTarget?.takeIf { it.groupId == groupId },
            canReorder = canReorder,
            doubleColumnDisplay = doubleColumnDisplay,
            groupId = groupId,
            lazyListStates = lazyListStates,
            lazyGridStates = lazyGridStates,
            actions = actions,
            onTogglePower = onTogglePower,
            onScanQrCode = onScanQrCode,
            onImportClipboard = onImportClipboard,
            onLocateHandled = { mainViewModel.onAction(MainAction.LocateHandled) },
            onMoveServer = { fromIndex, toIndex ->
                mainViewModel.moveServer(groupId, fromIndex, toIndex)
            },
            contentPadding = listPadding
        )
        if (usageInfo != null) {
            SubscriptionInfoCard(
                info = usageInfo,
                fallbackTitle = groupTitle,
                onOpenLink = onOpenLink,
                onRefresh = { mainViewModel.onAction(MainAction.UpdateGroupSubscription(groupId)) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .onSizeChanged { infoHeightPx = it.height }
            )
        }
    }
}

private class ServerRowActions(
    val select: (String) -> Unit,
    val edit: (String, ProfileItem) -> Unit,
    val share: (String, ProfileItem) -> Unit,
    val more: (String, ProfileItem) -> Unit,
    val remove: (String, String) -> Unit,
)

@Composable
private fun ConfigsHeaderSection(
    selectedRow: ServerRowUiModel?,
    totalCount: Int,
    isRunning: Boolean,
    onTogglePower: () -> Unit,
    onScanQrCode: () -> Unit,
    onImportClipboard: () -> Unit
) {
    val darkTheme = LocalDarkTheme.current
    val colors = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 8.dp, bottom = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            QuickImportTile(
                iconRes = R.drawable.ic_scan_24dp,
                label = "Scan QR Code",
                containerColor = if (darkTheme) Color(0xFF10253F) else HydraBlueSoft,
                borderColor = if (darkTheme) Color(0xFF1E3A5F) else Color(0xFFCDE2FA),
                contentColor = if (darkTheme) Color(0xFF7CC4FF) else Color(0xFF1D4ED8),
                onClick = onScanQrCode,
                modifier = Modifier.weight(1f)
            )
            QuickImportTile(
                iconRes = R.drawable.ic_copy,
                label = "Import Clipboard",
                containerColor = if (darkTheme) Color(0xFF2B2212) else HydraAmberSoft,
                borderColor = if (darkTheme) Color(0xFF4A3B1C) else Color(0xFFF6DFB0),
                contentColor = if (darkTheme) Color(0xFFFBBF24) else Color(0xFFB45309),
                onClick = onImportClipboard,
                modifier = Modifier.weight(1f)
            )
        }

        if (selectedRow != null) {
            ActiveConfigCard(
                row = selectedRow,
                isRunning = isRunning,
                onTogglePower = onTogglePower
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 4.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Stored Profiles",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = colors.onBackground
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "($totalCount Tunnels)",
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QuickImportTile(
    iconRes: Int,
    label: String,
    containerColor: Color,
    borderColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(containerColor)
            .border(1.dp, borderColor, shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = label,
            tint = contentColor,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = contentColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ActiveConfigCard(
    row: ServerRowUiModel,
    isRunning: Boolean,
    onTogglePower: () -> Unit
) {
    val darkTheme = LocalDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val traffic by TrafficMonitor.state.collectAsState()
    val downBps = traffic.samples.lastOrNull()?.downloadBps ?: 0L
    val shape = RoundedCornerShape(20.dp)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = if (darkTheme) 0.dp else 8.dp,
                shape = shape,
                ambientColor = HydraTeal.copy(alpha = 0.14f),
                spotColor = HydraTeal.copy(alpha = 0.14f)
            )
            .clip(shape)
            .border(
                width = 1.dp,
                color = if (isRunning) HydraTeal.copy(alpha = 0.55f) else (if (darkTheme) colors.outlineVariant else HydraBorderLight),
                shape = shape
            ),
        color = colors.surface,
        shape = shape
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .background(if (isRunning) HydraTeal else colors.outlineVariant)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Text(
                    text = "ACTIVE CONFIG",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = if (isRunning) HydraTeal else colors.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = row.remarks,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(3.dp))
                val pingPart = if (row.testDelayMillis > 0L) " • ${row.testDelayMillis} ms" else ""
                Text(
                    text = "Protocol: ${row.typeDescription}$pingPart",
                    fontSize = 12.sp,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (darkTheme) HydraTeal.copy(alpha = 0.16f) else HydraTealSoft)
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (isRunning) "\u2193 ${formatSpeed(downBps)}" else "Ready",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = HydraTeal
                            )
                        }
                        Text(
                            text = if (isRunning) "Connected" else "Disconnected",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (isRunning) HydraTeal else colors.onSurfaceVariant
                        )
                    }

                    Switch(
                        checked = isRunning,
                        onCheckedChange = { onTogglePower() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = HydraTeal,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = colors.outline.copy(alpha = 0.45f)
                        )
                    )
                }
            }
        }
    }
}

@Composable
private fun ServerListPage(
    rows: List<ServerRowUiModel>,
    selectedGuid: String?,
    isRunning: Boolean,
    locateTarget: LocateTarget?,
    canReorder: Boolean,
    doubleColumnDisplay: Boolean,
    groupId: String,
    lazyListStates: MutableMap<String, LazyListState>,
    lazyGridStates: MutableMap<String, LazyGridState>,
    actions: ServerRowActions,
    onTogglePower: () -> Unit,
    onScanQrCode: () -> Unit,
    onImportClipboard: () -> Unit,
    onLocateHandled: () -> Unit,
    onMoveServer: (Int, Int) -> Unit,
    contentPadding: PaddingValues
) {
    val selectedRow = remember(rows, selectedGuid) {
        rows.firstOrNull { it.guid == selectedGuid }
    }

    if (doubleColumnDisplay) {
        val gridState = remember(groupId) {
            lazyGridStates.getOrPut(groupId) { LazyGridState() }
        }
        val reorderableGridState = if (canReorder) {
            rememberReorderableLazyGridState(gridState) { from, to ->
                val fromIdx = from.index - 1
                val toIdx = to.index - 1
                if (fromIdx in rows.indices && toIdx in rows.indices) {
                    onMoveServer(fromIdx, toIdx)
                }
            }
        } else null

        LocateTargetEffect(locateTarget, rows, gridState, onLocateHandled)

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            state = gridState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(gridState),
            contentPadding = contentPadding
        ) {
            item(key = "header-configs-grid", span = { GridItemSpan(2) }) {
                ConfigsHeaderSection(
                    selectedRow = selectedRow,
                    totalCount = rows.size,
                    isRunning = isRunning,
                    onTogglePower = onTogglePower,
                    onScanQrCode = onScanQrCode,
                    onImportClipboard = onImportClipboard
                )
            }
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                if (canReorder && reorderableGridState != null) {
                    ReorderableItem(
                        reorderableGridState,
                        key = row.guid
                    ) { isDragging ->
                        val itemScope = this
                        ServerItemColumn(
                            row = row,
                            isSelected = row.guid == selectedGuid,
                            isRunning = isRunning,
                            doubleColumnDisplay = true,
                            actions = actions,
                            modifier = with(itemScope) { reorderableDragHandle() },
                            isDragging = isDragging
                        )
                    }
                } else {
                    ServerItemColumn(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        isRunning = isRunning,
                        doubleColumnDisplay = true,
                        actions = actions
                    )
                }
            }
        }
    } else {
        val listState = remember(groupId) {
            lazyListStates.getOrPut(groupId) { LazyListState() }
        }
        val reorderableState = if (canReorder) {
            rememberReorderableLazyListState(listState) { from, to ->
                val fromIdx = from.index - 1
                val toIdx = to.index - 1
                if (fromIdx in rows.indices && toIdx in rows.indices) {
                    onMoveServer(fromIdx, toIdx)
                }
            }
        } else null

        LocateTargetEffect(locateTarget, rows, listState, onLocateHandled)

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .verticalScrollbar(listState),
            contentPadding = contentPadding
        ) {
            item(key = "header-configs-list") {
                ConfigsHeaderSection(
                    selectedRow = selectedRow,
                    totalCount = rows.size,
                    isRunning = isRunning,
                    onTogglePower = onTogglePower,
                    onScanQrCode = onScanQrCode,
                    onImportClipboard = onImportClipboard
                )
            }
            itemsIndexed(items = rows, key = { _, item -> item.guid }) { _, row ->
                if (canReorder && reorderableState != null) {
                    ReorderableItem(
                        reorderableState,
                        key = row.guid
                    ) { isDragging ->
                        val itemScope = this
                        ServerItemRow(
                            row = row,
                            isSelected = row.guid == selectedGuid,
                            isRunning = isRunning,
                            actions = actions,
                            modifier = with(itemScope) { reorderableDragHandle() },
                            isDragging = isDragging
                        )
                    }
                } else {
                    ServerItemRow(
                        row = row,
                        isSelected = row.guid == selectedGuid,
                        isRunning = isRunning,
                        actions = actions
                    )
                }
            }
        }
    }
}

@Composable
private fun LocateTargetEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyListState,
    onHandled: () -> Unit,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val index = rows.indexOfFirst { it.guid == target.serverGuid }
        if (index < 0) return@LaunchedEffect
        state.scrollToItem(index + 1, -state.layoutInfo.viewportSize.height / 3)
        onHandled()
    }
}

@Composable
private fun LocateTargetEffect(
    target: LocateTarget?,
    rows: List<ServerRowUiModel>,
    state: LazyGridState,
    onHandled: () -> Unit,
) {
    if (target == null) return
    LaunchedEffect(target, rows) {
        val index = rows.indexOfFirst { it.guid == target.serverGuid }
        if (index < 0) return@LaunchedEffect
        state.scrollToItem(index + 1, -state.layoutInfo.viewportSize.height / 3)
        onHandled()
    }
}

@Composable
private fun ServerItemRow(
    row: ServerRowUiModel,
    isSelected: Boolean,
    isRunning: Boolean,
    actions: ServerRowActions,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    ServerListItem(
        row = row,
        isSelected = isSelected,
        isRunning = isRunning,
        doubleColumnDisplay = false,
        actions = actions,
        modifier = modifier,
        isDragging = isDragging
    )
}

@Composable
private fun ServerItemColumn(
    row: ServerRowUiModel,
    isSelected: Boolean,
    isRunning: Boolean,
    doubleColumnDisplay: Boolean,
    actions: ServerRowActions,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    ServerListItem(
        row = row,
        isSelected = isSelected,
        isRunning = isRunning,
        doubleColumnDisplay = doubleColumnDisplay,
        actions = actions,
        modifier = modifier,
        isDragging = isDragging
    )
}

private fun protocolTagColors(typeDescription: String): Pair<Color, Color> {
    val upper = typeDescription.uppercase()
    return when {
        upper.contains("VLESS") -> Color(0xFF2563EB) to Color(0xFFDBEAFE)
        upper.contains("VMESS") -> HydraIndigo to Color(0xFFE0E7FF)
        upper.contains("WIREGUARD") -> Color(0xFFB45309) to Color(0xFFFEF3C7)
        upper.contains("TROJAN") -> Color(0xFF7C3AED) to Color(0xFFEDE9FE)
        upper.contains("HYSTERIA") -> HydraOrange to HydraOrangeSoft
        else -> HydraTeal to HydraTealSoft
    }
}

@Composable
private fun ServerListItem(
    row: ServerRowUiModel,
    isSelected: Boolean,
    isRunning: Boolean,
    doubleColumnDisplay: Boolean,
    actions: ServerRowActions,
    modifier: Modifier = Modifier,
    isDragging: Boolean = false
) {
    val testResult = if (row.testDelayMillis == 0L) {
        ""
    } else {
        stringResource(R.string.server_test_delay_value, row.testDelayMillis)
    }
    val selectedStateDescription = if (isSelected) {
        stringResource(R.string.acc_selected_server)
    } else {
        null
    }
    val darkTheme = LocalDarkTheme.current
    val colors = MaterialTheme.colorScheme
    val shape = RoundedCornerShape(16.dp)
    val protocolLabel = remember(row.typeDescription) {
        row.typeDescription.substringBefore(" ").substringBefore("/").ifBlank { "PROXY" }
    }
    val (tagTextColor, tagBgColor) = remember(protocolLabel) {
        protocolTagColors(protocolLabel)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = if (doubleColumnDisplay) 6.dp else 16.dp, vertical = 5.dp)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    val scale = if (isDragging) 1.03f else 1f
                    scaleX = scale
                    scaleY = scale
                }
                .shadow(
                    elevation = if (darkTheme) 0.dp else 4.dp,
                    shape = shape,
                    ambientColor = Color.Black.copy(alpha = 0.05f),
                    spotColor = Color.Black.copy(alpha = 0.05f)
                )
                .clip(shape)
                .border(
                    width = if (isSelected) 1.5.dp else 1.dp,
                    color = if (isSelected) HydraTeal else (if (darkTheme) colors.outlineVariant else HydraBorderLight),
                    shape = shape
                )
                .semantics {
                    if (selectedStateDescription != null) {
                        stateDescription = selectedStateDescription
                    }
                }
                .clickable { actions.select(row.guid) },
            color = colors.surface,
            shape = shape
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(
                        horizontal = if (doubleColumnDisplay) 10.dp else 14.dp,
                        vertical = if (doubleColumnDisplay) 10.dp else 12.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(if (doubleColumnDisplay) 28.dp else 34.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (isSelected) (if (darkTheme) HydraTeal.copy(alpha = 0.2f) else HydraTealSoft)
                            else colors.surfaceContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (row.subscriptionBadge.isNotBlank()) {
                        Text(
                            text = row.subscriptionBadge.take(2).uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) HydraTeal else colors.primary,
                            maxLines = 1,
                            softWrap = false
                        )
                    } else {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) HydraTeal else tagTextColor.copy(alpha = 0.7f))
                        )
                    }
                }

                Spacer(modifier = Modifier.width(if (doubleColumnDisplay) 8.dp else 12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = row.remarks,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineBreak = LineBreak.Paragraph
                        ),
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(5.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(if (darkTheme) tagTextColor.copy(alpha = 0.22f) else tagBgColor)
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = protocolLabel,
                                fontSize = if (doubleColumnDisplay) 9.sp else 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (darkTheme) Color.White else tagTextColor,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        if (isSelected && isRunning) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(if (darkTheme) HydraTeal.copy(alpha = 0.22f) else HydraTealSoft)
                                    .padding(horizontal = 5.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = if (doubleColumnDisplay) "ON" else "Active",
                                    fontSize = if (doubleColumnDisplay) 9.sp else 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = HydraTeal,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        if (testResult.isNotBlank() && !(doubleColumnDisplay && isSelected && isRunning)) {
                            Text(
                                text = testResult,
                                fontSize = if (doubleColumnDisplay) 10.sp else 11.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (row.testDelayMillis < 0L) colorPingRed else colorPing,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Clip
                            )
                        }
                    }
                }

                if (isSelected && !doubleColumnDisplay) {
                    Box(
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(HydraTeal)
                    )
                }

                if (doubleColumnDisplay) {
                    IconButton(
                        onClick = { actions.more(row.guid, row.profile) },
                        modifier = Modifier.size(28.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_more_vert_24dp),
                            stringResource(R.string.acc_more),
                            modifier = Modifier.size(18.dp),
                            tint = colors.onSurfaceVariant
                        )
                    }
                } else {
                    IconButton(
                        onClick = { actions.edit(row.guid, row.profile) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_edit_24dp),
                            stringResource(R.string.acc_edit),
                            modifier = Modifier.size(18.dp),
                            tint = colors.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { actions.more(row.guid, row.profile) },
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            painterResource(R.drawable.ic_more_vert_24dp),
                            stringResource(R.string.acc_more),
                            modifier = Modifier.size(18.dp),
                            tint = colors.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

internal suspend fun PagerState.navigateToPageOptimized(
    targetPage: Int,
    animateAdjacentPage: Boolean = true
) {
    if (pageCount <= 0) return
    val target = targetPage.coerceIn(0, pageCount - 1)
    val current = settledPage.coerceIn(0, pageCount - 1)
    if (target == current) return

    if (abs(target - current) == 1 && animateAdjacentPage) {
        animateScrollToPage(target)
    } else {
        scrollToPage(target)
    }
}
