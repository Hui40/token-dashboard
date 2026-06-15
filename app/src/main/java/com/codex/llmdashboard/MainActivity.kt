package com.codex.llmdashboard

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.ExperimentalMaterialApi
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DragIndicator
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.pullrefresh.PullRefreshIndicator
import androidx.compose.material.pullrefresh.pullRefresh
import androidx.compose.material.pullrefresh.rememberPullRefreshState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Divider
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.codex.llmdashboard.data.AccountLoginRequest
import com.codex.llmdashboard.data.AccountProvider
import com.codex.llmdashboard.data.AccountUsageEntity
import com.codex.llmdashboard.data.AutoDetectRequest
import com.codex.llmdashboard.data.BalanceSource
import com.codex.llmdashboard.data.JsonFieldOption
import com.codex.llmdashboard.data.RequestMethod
import com.codex.llmdashboard.data.SiteDraft
import com.codex.llmdashboard.data.SiteEntity
import com.codex.llmdashboard.ui.DashboardViewModel
import com.codex.llmdashboard.ui.LlmDashboardTheme
import com.codex.llmdashboard.ui.SiteCardUi
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.math.BigDecimal
import java.text.DecimalFormat
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LlmDashboardTheme {
                val context = LocalContext.current
                val viewModel: DashboardViewModel = viewModel(
                    factory = DashboardViewModel.factory(context),
                )
                DashboardScreen(viewModel)
            }
        }
    }
}

@OptIn(
    ExperimentalMaterialApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalFoundationApi::class,
)
@Composable
private fun DashboardScreen(viewModel: DashboardViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var editingSite by remember { mutableStateOf<SiteEntity?>(null) }
    var showEditor by rememberSaveable { mutableStateOf(false) }
    var showSettings by rememberSaveable { mutableStateOf(false) }
    var detailSiteId by rememberSaveable { mutableStateOf<String?>(null) }
    var draggingId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableStateOf<Int?>(null) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val haptic = LocalHapticFeedback.current
    val detailCard = detailSiteId?.let { id -> state.cards.firstOrNull { it.site.id == id } }
    val dragThreshold = with(LocalDensity.current) { 72.dp.toPx() }
    val pullState = rememberPullRefreshState(
        refreshing = state.isRefreshing,
        onRefresh = viewModel::refreshAll,
    )

    LaunchedEffect(Unit) {
        viewModel.refreshAll()
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = "模型 API 仪表盘",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
                actions = {
                    IconButton(onClick = { showSettings = true }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "设置")
                    }
                    IconButton(onClick = viewModel::refreshAll) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "刷新")
                    }
                    IconButton(
                        onClick = {
                            editingSite = null
                            showEditor = true
                        },
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "添加站点")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = {
                    editingSite = null
                    showEditor = true
                },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text("添加站点") },
            )
        },
    ) { padding ->
        Box(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .pullRefresh(pullState),
        ) {
            when {
                state.cards.isEmpty() -> EmptyState(
                    modifier = Modifier.align(Alignment.Center),
                    onAdd = {
                        editingSite = null
                        showEditor = true
                    },
                )

                state.isRefreshing && state.cards.none { it.result != null } -> SkeletonList()

                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    state = listState,
                    contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(state.cards, key = { _, card -> card.site.id }) { index, card ->
                        val isDragging = draggingId == card.site.id
                        SiteCard(
                            card = card,
                            balanceWarningThreshold = state.balanceWarningThreshold,
                            modifier = Modifier
                                .graphicsLayer {
                                    translationY = if (isDragging) dragOffset else 0f
                                    scaleX = if (isDragging) 1.02f else 1f
                                    scaleY = if (isDragging) 1.02f else 1f
                                    shadowElevation = if (isDragging) 16f else 0f
                                }
                                .pointerInput(state.cards) {
                                    detectDragGesturesAfterLongPress(
                                        onDragStart = {
                                            draggingId = card.site.id
                                            dragStartIndex = state.cards.indexOfFirst { it.site.id == card.site.id }
                                            dragOffset = 0f
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        },
                                        onDragEnd = {
                                            val startIndex = dragStartIndex
                                            if (startIndex != null && startIndex in state.cards.indices) {
                                                val targetIndex = (startIndex + (dragOffset / dragThreshold).roundToInt())
                                                    .coerceIn(0, state.cards.lastIndex)
                                                if (targetIndex != startIndex) {
                                                    viewModel.moveSite(startIndex, targetIndex)
                                                }
                                            }
                                            draggingId = null
                                            dragStartIndex = null
                                            dragOffset = 0f
                                        },
                                        onDragCancel = {
                                            draggingId = null
                                            dragStartIndex = null
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            dragOffset += dragAmount.y
                                            val startIndex = dragStartIndex ?: index
                                            val targetIndex = (startIndex + (dragOffset / dragThreshold).roundToInt())
                                                .coerceIn(0, state.cards.lastIndex)
                                            scope.launch {
                                                val visible = listState.layoutInfo.visibleItemsInfo
                                                val first = visible.firstOrNull()?.index ?: index
                                                val last = visible.lastOrNull()?.index ?: index
                                                when {
                                                    targetIndex <= first -> listState.animateScrollToItem(targetIndex.coerceAtLeast(0))
                                                    targetIndex >= last -> listState.animateScrollToItem(targetIndex.coerceAtMost(state.cards.lastIndex))
                                                }
                                            }
                                        },
                                    )
                                },
                            onOpenDetail = { detailSiteId = card.site.id },
                            onEdit = {
                                editingSite = card.site
                                showEditor = true
                            },
                            onDelete = { viewModel.deleteSite(card.site.id) },
                            onRateChange = { rate -> viewModel.updateRechargeRate(card.site.id, rate) },
                            onRefresh = { viewModel.refreshSite(card.site.id) },
                        )
                    }
                }
            }

            PullRefreshIndicator(
                refreshing = state.isRefreshing,
                state = pullState,
                modifier = Modifier.align(Alignment.TopCenter),
                backgroundColor = MaterialTheme.colorScheme.surface,
                contentColor = MaterialTheme.colorScheme.primary,
            )
        }
    }

    if (showEditor) {
        SiteEditorDialog(
            site = editingSite,
            initialApiKey = editingSite?.let { viewModel.apiKeyFor(it.id) }.orEmpty(),
            onAutoDetect = viewModel::autoDetectFields,
            onDismiss = { showEditor = false },
            onSave = { draft ->
                showEditor = false
                viewModel.saveSite(draft)
            },
        )
    }

    if (showSettings) {
        SettingsDialog(
            threshold = state.balanceWarningThreshold,
            onThresholdChange = viewModel::updateBalanceWarningThreshold,
            onClearLoginInfo = viewModel::clearAllLoginInfo,
            onDismiss = { showSettings = false },
        )
    }

    detailCard?.let { card ->
        SiteDetailDialog(
            card = card,
            balanceWarningThreshold = state.balanceWarningThreshold,
            onLogin = viewModel::loginAccount,
            onManualToken = viewModel::saveManualAccountToken,
            onWebLogin = viewModel::saveWebLogin,
            onRefreshAccount = viewModel::refreshAccountUsage,
            onDismiss = { detailSiteId = null },
        )
    }
}

@Composable
private fun EmptyState(
    modifier: Modifier = Modifier,
    onAdd: () -> Unit,
) {
    Column(
        modifier = modifier.padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        Surface(
            modifier = Modifier.size(72.dp),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surfaceVariant,
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Rounded.Key,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(34.dp),
                )
            }
        }
        Text(
            text = "添加你的第一个站点吧～",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        FilledTonalButton(onClick = onAdd) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("添加站点")
        }
    }
}

@Composable
private fun SiteCard(
    card: SiteCardUi,
    balanceWarningThreshold: Double,
    modifier: Modifier = Modifier,
    onOpenDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onRateChange: (Double) -> Unit,
    onRefresh: () -> Unit,
) {
    val site = card.site
    val result = card.result
    val balanceYuan = balanceYuanNumber(result?.balance, site.rechargeRate)
    val balanceText = yuanValue(result?.balance, site.rechargeRate)
    val balanceColor = balanceColor(balanceYuan, balanceWarningThreshold)
    val statusColor = when (result?.isSuccess) {
        true -> Color(0xFF46D68C)
        false -> Color(0xFFFF6E65)
        null -> MaterialTheme.colorScheme.onSurfaceVariant
    }
    var expanded by rememberSaveable(site.id) { mutableStateOf(false) }
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(tween(durationMillis = 220))
            .clickable { expanded = !expanded },
        shape = RoundedCornerShape(8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.68f)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    Icons.Rounded.DragIndicator,
                    contentDescription = "拖拽排序",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .size(9.dp)
                        .clip(CircleShape)
                        .background(statusColor),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = site.name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier.width(132.dp),
                ) {
                    Text(
                        text = "上次更新: ${result?.fetchedAt?.let(::formatShortTime) ?: "--"}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                    Text(
                        text = balanceText,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = balanceColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Box {
                    IconButton(onClick = onRefresh) {
                        if (card.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Rounded.Refresh, contentDescription = "刷新当前站点")
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menuOpen = true }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "更多")
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                    ) {
                        DropdownMenuItem(
                            text = { Text("详情") },
                            leadingIcon = { Icon(Icons.Rounded.Info, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onOpenDetail()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("编辑") },
                            leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onEdit()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("删除") },
                            leadingIcon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                            onClick = {
                                menuOpen = false
                                onDelete()
                            },
                        )
                    }
                }
            }

            if (expanded) {
                Divider(color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f))
                RateEditor(
                    rate = site.rechargeRate,
                    onRateChange = onRateChange,
                )
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.AccountBalanceWallet,
                            label = "余额",
                            value = balanceText,
                            valueColor = balanceColor,
                        )
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.ShowChart,
                            label = "已用Token",
                            value = compactNumber(result?.usedTokens),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.AttachMoney,
                            label = "已花费",
                            value = yuanValue(result?.spentAmount, site.rechargeRate),
                        )
                        MetricTile(
                            modifier = Modifier.weight(1f),
                            icon = Icons.Rounded.Bolt,
                            label = "缓存命中率",
                            value = percentValue(result?.cacheHitRate),
                        )
                    }
                }
                ModelStatsSection(rawJson = result?.rawJson)
            }
        }
    }
}

@Composable
private fun RateEditor(
    rate: Double,
    onRateChange: (Double) -> Unit,
) {
    var rateText by remember(rate) { mutableStateOf(formatRate(rate)) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "充值倍率",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        OutlinedTextField(
            value = rateText,
            onValueChange = { next ->
                rateText = next
                next.toDoubleOrNull()?.takeIf { it > 0.0 }?.let(onRateChange)
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyMedium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.width(112.dp),
        )
    }
}

@Composable
private fun MetricTile(
    modifier: Modifier,
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.58f),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun ModelStatsSection(rawJson: String?) {
    val modelStats = remember(rawJson) { extractModelStats(rawJson) }
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "详细模型用量",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            SelectionContainer {
                Text(
                    text = modelStats ?: "暂无 model_stats 数据",
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    maxLines = 8,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SkeletonList() {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.38f,
        targetValue = 0.86f,
        animationSpec = infiniteRepeatable(
            animation = tween(850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alpha",
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, top = 8.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        items(7) {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(68.dp),
                shape = RoundedCornerShape(8.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    SkeletonBar(widthFraction = 0.46f, alpha = alpha, modifier = Modifier.weight(1f))
                    SkeletonBlock(alpha = alpha, modifier = Modifier.width(120.dp).height(42.dp))
                }
            }
        }
    }
}

@Composable
private fun SkeletonBar(
    widthFraction: Float,
    alpha: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(18.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
    )
}

@Composable
private fun SkeletonBlock(alpha: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = alpha)),
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun SiteEditorDialog(
    site: SiteEntity?,
    initialApiKey: String,
    onAutoDetect: suspend (AutoDetectRequest) -> List<JsonFieldOption>,
    onDismiss: () -> Unit,
    onSave: (SiteDraft) -> Unit,
) {
    val scope = rememberCoroutineScope()
    var name by remember(site?.id) { mutableStateOf(site?.name.orEmpty()) }
    var apiUrl by remember(site?.id) { mutableStateOf(site?.apiUrl.orEmpty()) }
    var apiKey by remember(site?.id) { mutableStateOf(initialApiKey) }
    var method by remember(site?.id) { mutableStateOf(site?.method ?: RequestMethod.GET) }
    var balancePath by remember(site?.id) { mutableStateOf(site?.balancePath ?: "data.balance") }
    var tokensPath by remember(site?.id) { mutableStateOf(site?.tokensPath ?: "data.total_tokens") }
    var spentPath by remember(site?.id) { mutableStateOf(site?.spentPath ?: "data.total_amount") }
    var cacheReadPath by remember(site?.id) { mutableStateOf(site?.cacheReadPath ?: "usage.total.cache_read_tokens") }
    var rateText by remember(site?.id) { mutableStateOf(formatRate(site?.rechargeRate ?: 1.0)) }
    var balanceSource by remember(site?.id) { mutableStateOf(site?.balanceSource ?: BalanceSource.API_KEY) }
    var detectedFields by remember { mutableStateOf<List<JsonFieldOption>>(emptyList()) }
    var detectError by remember { mutableStateOf<String?>(null) }
    var isDetecting by remember { mutableStateOf(false) }
    val rechargeRate = rateText.toDoubleOrNull()?.takeIf { it > 0.0 } ?: 1.0
    val canSave = name.isNotBlank() && apiUrl.startsWith("http")

    fun applyTemplate(template: SiteTemplate) {
        name = template.name
        apiUrl = template.apiUrl
        method = template.method
        balancePath = template.balancePath
        tokensPath = template.tokensPath
        spentPath = template.spentPath
        cacheReadPath = template.cacheReadPath
        rateText = formatRate(template.rechargeRate)
        balanceSource = template.balanceSource
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp),
            shape = RoundedCornerShape(8.dp),
            tonalElevation = 6.dp,
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = if (site == null) "添加站点" else "编辑站点",
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.weight(1f),
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }

                if (site == null) {
                    Text(
                        text = "预设模板",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SITE_TEMPLATES.forEach { template ->
                            FilledTonalButton(onClick = { applyTemplate(template) }) {
                                Text(template.name)
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("名称") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiUrl,
                    onValueChange = { apiUrl = it },
                    label = { Text("API 查询地址") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "请求方式",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        RequestMethod.entries.forEachIndexed { index, requestMethod ->
                            SegmentedButton(
                                selected = method == requestMethod,
                                onClick = { method = requestMethod },
                                shape = SegmentedButtonDefaults.itemShape(index, RequestMethod.entries.size),
                                label = { Text(requestMethod.name) },
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = rateText,
                    onValueChange = { rateText = it },
                    label = { Text("充值倍率") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth(),
                )

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "余额数据来源",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        listOf(BalanceSource.API_KEY, BalanceSource.ACCOUNT_LOGIN).forEachIndexed { index, source ->
                            SegmentedButton(
                                selected = balanceSource == source,
                                onClick = { balanceSource = source },
                                shape = SegmentedButtonDefaults.itemShape(index, 2),
                                label = { Text(if (source == BalanceSource.API_KEY) "API Key" else "登录查询") },
                            )
                        }
                    }
                }

                FilledTonalButton(
                    enabled = apiUrl.startsWith("http") && !isDetecting,
                    onClick = {
                        scope.launch {
                            isDetecting = true
                            detectError = null
                            runCatching {
                                onAutoDetect(
                                    AutoDetectRequest(
                                        apiUrl = apiUrl,
                                        apiKey = apiKey,
                                        method = method,
                                    ),
                                )
                            }.onSuccess { fields ->
                                detectedFields = fields
                                suggestBalancePath(fields)?.let { balancePath = it }
                                suggestTokensPath(fields)?.let { tokensPath = it }
                                suggestCostPath(fields)?.let { spentPath = it }
                                suggestCacheReadPath(fields)?.let { cacheReadPath = it }
                                if (fields.isEmpty()) {
                                    detectError = "没有识别到可用字段"
                                }
                            }.onFailure { throwable ->
                                detectError = throwable.message ?: throwable::class.java.simpleName
                            }
                            isDetecting = false
                        }
                    },
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isDetecting) "识别中..." else "自动识别")
                }

                detectError?.let {
                    Text(
                        text = it,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }

                if (detectedFields.isNotEmpty()) {
                    AutoDetectedSummary(
                        balancePath = balancePath,
                        tokensPath = tokensPath,
                        spentPath = spentPath,
                        cacheReadPath = cacheReadPath,
                    )
                    DetectedFieldsPanel(
                        fields = detectedFields.filterNot { isDailyPath(it.path) },
                        onUseBalance = { balancePath = it },
                        onUseTokens = { tokensPath = it },
                        onUseSpent = { spentPath = it },
                        onUseCacheRead = { cacheReadPath = it },
                    )
                }

                Divider(color = MaterialTheme.colorScheme.surfaceVariant)

                Text(
                    text = "JSON 字段路径",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                OutlinedTextField(
                    value = balancePath,
                    onValueChange = { balancePath = it },
                    label = { Text("余额路径，例如 data.balance") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = tokensPath,
                    onValueChange = { tokensPath = it },
                    label = { Text("Token 总量路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = spentPath,
                    onValueChange = { spentPath = it },
                    label = { Text("花费金额路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = cacheReadPath,
                    onValueChange = { cacheReadPath = it },
                    label = { Text("缓存读取路径") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("取消")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = canSave,
                        onClick = {
                            onSave(
                                SiteDraft(
                                    id = site?.id,
                                    name = name,
                                    apiUrl = apiUrl,
                                    apiKey = apiKey,
                                    method = method,
                                    balancePath = balancePath,
                                    tokensPath = tokensPath,
                                    spentPath = spentPath,
                                    cacheReadPath = cacheReadPath,
                                    rechargeRate = rechargeRate,
                                    balanceSource = balanceSource,
                                ),
                            )
                        },
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("保存")
                    }
                }
            }
        }
    }
}

@Composable
private fun AutoDetectedSummary(
    balancePath: String,
    tokensPath: String,
    spentPath: String,
    cacheReadPath: String,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text("自动识别结果", style = MaterialTheme.typography.titleSmall)
            DetectionLine("余额", balancePath)
            DetectionLine("Token", tokensPath)
            DetectionLine("花费", spentPath)
            DetectionLine("缓存读取", cacheReadPath)
        }
    }
}

@Composable
private fun DetectionLine(label: String, path: String) {
    Text(
        text = "$label: ${path.ifBlank { "--" }}",
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DetectedFieldsPanel(
    fields: List<JsonFieldOption>,
    onUseBalance: (String) -> Unit,
    onUseTokens: (String) -> Unit,
    onUseSpent: (String) -> Unit,
    onUseCacheRead: (String) -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.46f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("可用字段 ${fields.size} 个", style = MaterialTheme.typography.titleSmall)
            Column(
                modifier = Modifier
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                fields.take(80).forEach { field ->
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.62f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = field.path,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = field.value,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                TextButton(onClick = { onUseBalance(field.path) }) { Text("余额") }
                                TextButton(onClick = { onUseTokens(field.path) }) { Text("Token") }
                                TextButton(onClick = { onUseSpent(field.path) }) { Text("花费") }
                                TextButton(onClick = { onUseCacheRead(field.path) }) { Text("缓存读取") }
                            }
                        }
                    }
                }
            }
            if (fields.size > 80) {
                Text(
                    text = "仅显示前 80 个字段",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SettingsDialog(
    threshold: Double,
    onThresholdChange: (Double) -> Unit,
    onClearLoginInfo: () -> Unit,
    onDismiss: () -> Unit,
) {
    var thresholdText by remember(threshold) { mutableStateOf(formatRate(threshold)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("余额预警设置") },
        text = {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(8.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedTextField(
                        value = thresholdText,
                        onValueChange = { next ->
                            thresholdText = next
                            next.toDoubleOrNull()?.takeIf { it >= 0.0 }?.let(onThresholdChange)
                        },
                        label = { Text("预警阈值（元）") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "低于此值显示红色，高于或等于此值显示绿色。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    FilledTonalButton(
                        onClick = onClearLoginInfo,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("清除所有登录信息")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("完成")
            }
        },
    )
}

@Composable
private fun SiteDetailDialog(
    card: SiteCardUi,
    balanceWarningThreshold: Double,
    onLogin: suspend (AccountLoginRequest) -> Unit,
    onManualToken: suspend (String, AccountProvider, String, String?) -> Unit,
    onWebLogin: suspend (String, AccountProvider, String?, String?, String?) -> Unit,
    onRefreshAccount: suspend (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val site = card.site
    val result = card.result
    val usage = card.accountUsage
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showLogin by rememberSaveable(site.id) { mutableStateOf(false) }
    var pendingWebLoginProvider by rememberSaveable(site.id) { mutableStateOf<AccountProvider?>(null) }
    var loginError by remember { mutableStateOf<String?>(null) }
    var isRefreshingAccount by remember { mutableStateOf(false) }
    val webLoginLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { resultData ->
        val provider = pendingWebLoginProvider
        pendingWebLoginProvider = null
        if (resultData.resultCode != Activity.RESULT_OK || provider == null) {
            return@rememberLauncherForActivityResult
        }
        val data = resultData.data
        val token = data?.getStringExtra(WebLoginActivity.EXTRA_TOKEN)
        val cookie = data?.getStringExtra(WebLoginActivity.EXTRA_COOKIE)
        val userId = data?.getStringExtra(WebLoginActivity.EXTRA_USER_ID)
        scope.launch {
            loginError = null
            runCatching {
                onWebLogin(site.id, provider, token, cookie, userId)
            }.onSuccess {
                showLogin = false
            }.onFailure {
                loginError = it.message ?: it::class.java.simpleName
            }
        }
    }
    val balanceYuan = balanceYuanNumber(result?.balance, site.rechargeRate)
    val balanceText = yuanValue(result?.balance, site.rechargeRate)
    val balanceColor = balanceColor(balanceYuan, balanceWarningThreshold)

    LaunchedEffect(site.id, site.accountProvider, site.loginTokenFetchedAt, site.loginInvalid) {
        if (site.accountProvider != AccountProvider.NONE && loginStatus(site).startsWith("已登录")) {
            runCatching { onRefreshAccount(site.id) }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(site.name) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                DetailLine("余额", balanceText, balanceColor)
                AccountLoginPanel(
                    site = site,
                    usage = usage,
                    isRefreshing = isRefreshingAccount,
                    onLoginClick = { showLogin = true },
                    onRefreshClick = {
                        scope.launch {
                            isRefreshingAccount = true
                            loginError = null
                            runCatching { onRefreshAccount(site.id) }
                                .onFailure { loginError = it.message ?: it::class.java.simpleName }
                            isRefreshingAccount = false
                        }
                    },
                )
                loginError?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
                AccountUsageSection(site = site, usage = usage)
                DetailLine("API", site.apiUrl)
                DetailLine("请求方式", site.method.name)
                DetailLine("充值倍率", formatRate(site.rechargeRate))
                DetailLine("余额路径", site.balancePath.ifBlank { "--" })
                DetailLine("Token 总量路径", site.tokensPath.ifBlank { "--" })
                DetailLine("花费路径", site.spentPath.ifBlank { "--" })
                DetailLine("缓存读取路径", site.cacheReadPath.ifBlank { "--" })
                DetailLine("刷新时间", result?.fetchedAt?.let(::formatTime) ?: "暂无")
                DetailLine("状态", if (result?.isSuccess == true) "成功" else "失败")
                result?.errorMessage?.takeIf { it.isNotBlank() }?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                result?.rawJson?.takeIf { it.isNotBlank() }?.let {
                    SelectionContainer {
                        Text(
                            text = it,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .verticalScroll(rememberScrollState())
                                .background(
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                                    shape = RoundedCornerShape(8.dp),
                                )
                                .padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        },
    )

    if (showLogin) {
        AccountLoginDialog(
            site = site,
            onDismiss = { showLogin = false },
            onLogin = { provider, account, password ->
                scope.launch {
                    loginError = null
                    runCatching {
                        onLogin(AccountLoginRequest(site.id, provider, account, password))
                    }.onSuccess {
                        showLogin = false
                    }.onFailure {
                        loginError = it.message ?: it::class.java.simpleName
                    }
                }
            },
            onManualToken = { provider, token, userId ->
                scope.launch {
                    loginError = null
                    runCatching {
                        onManualToken(site.id, provider, token, userId)
                    }.onSuccess {
                        showLogin = false
                    }.onFailure {
                        loginError = it.message ?: it::class.java.simpleName
                    }
                }
            },
            onWebLoginClick = { provider ->
                pendingWebLoginProvider = provider
                showLogin = false
                webLoginLauncher.launch(
                    WebLoginActivity.createIntent(
                        context = context,
                        site = site,
                        provider = provider,
                    ),
                )
            },
        )
    }
}

@Composable
private fun AccountLoginPanel(
    site: SiteEntity,
    usage: AccountUsageEntity?,
    isRefreshing: Boolean,
    onLoginClick: () -> Unit,
    onRefreshClick: () -> Unit,
) {
    val status = loginStatus(site)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DetailLine("登录状态", status)
            usage?.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(onClick = onLoginClick) {
                    Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(loginButtonText(site))
                }
                FilledTonalButton(
                    enabled = site.accountProvider != AccountProvider.NONE && status.startsWith("已登录") && !isRefreshing,
                    onClick = onRefreshClick,
                ) {
                    Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (isRefreshing) "刷新中" else "刷新用量")
                }
            }
        }
    }
}

@Composable
private fun AccountLoginDialog(
    site: SiteEntity,
    onDismiss: () -> Unit,
    onLogin: (AccountProvider, String, String) -> Unit,
    onManualToken: (AccountProvider, String, String?) -> Unit,
    onWebLoginClick: (AccountProvider) -> Unit,
) {
    var provider by remember(site.id) {
        mutableStateOf(
            when {
                site.accountProvider != AccountProvider.NONE -> site.accountProvider
                site.apiUrl.contains("deepseek", ignoreCase = true) -> AccountProvider.DEEPSEEK
                else -> AccountProvider.NEW_API
            },
        )
    }
    var account by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var manualToken by remember { mutableStateOf("") }
    val isDeepSeek = provider == AccountProvider.DEEPSEEK
    val canLogin = !isDeepSeek && account.isNotBlank() && password.isNotBlank()
    val canSaveManualToken = provider == AccountProvider.DEEPSEEK && manualToken.isNotBlank()

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(8.dp),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("登录获取账户信息", style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "关闭")
                    }
                }
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf(AccountProvider.DEEPSEEK, AccountProvider.NEW_API).forEachIndexed { index, item ->
                        SegmentedButton(
                            selected = provider == item,
                            onClick = { provider = item },
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            label = { Text(if (item == AccountProvider.DEEPSEEK) "DeepSeek" else "New API") },
                        )
                    }
                }
                if (isDeepSeek) {
                    FilledTonalButton(
                        onClick = { onWebLoginClick(provider) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("登录获取 Token")
                    }
                    Text(
                        text = "先在内置网页登录，App 会自动读取 userToken；如果读取失败，再手动粘贴。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = manualToken,
                        onValueChange = { manualToken = it },
                        label = { Text("粘贴 userToken") },
                        minLines = 2,
                        maxLines = 4,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    FilledTonalButton(
                        onClick = { onWebLoginClick(provider) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.Login, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("登录获取 Token")
                    }
                    OutlinedTextField(
                        value = account,
                        onValueChange = { account = it },
                        label = { Text("邮箱 / 用户名") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("密码") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        text = "New API 登录会调用当前站点的 /api/user/login，并保存 session cookie 与 user_id。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onDismiss) { Text("取消") }
                    Spacer(Modifier.width(8.dp))
                    if (isDeepSeek) {
                        FilledTonalButton(
                            enabled = canSaveManualToken,
                            onClick = { onManualToken(provider, manualToken, null) },
                        ) {
                            Text("保存 Token")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    Button(enabled = canLogin, onClick = { onLogin(provider, account, password) }) {
                        Text("登录")
                    }
                }
            }
        }
    }
}

@Composable
private fun AccountUsageSection(site: SiteEntity, usage: AccountUsageEntity?) {
    if (site.accountProvider == AccountProvider.NONE && usage == null) return
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(8.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text("用量统计", style = MaterialTheme.typography.titleSmall)
            when (site.accountProvider) {
                AccountProvider.DEEPSEEK -> DeepSeekUsageSummary(usage)
                AccountProvider.NEW_API -> NewApiUsageSummary(usage)
                AccountProvider.NONE -> Text("未配置登录能力", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
private fun DeepSeekUsageSummary(usage: AccountUsageEntity?) {
    val amount = usage?.amountJson
    val cost = usage?.costJson
    val promptTokens = remember(amount) { sumDeepSeekUsageByType(amount, "PROMPT_TOKEN") }
    val cacheHitTokens = remember(amount) { sumDeepSeekUsageByType(amount, "PROMPT_CACHE_HIT_TOKEN") }
    val cacheMissTokens = remember(amount) { sumDeepSeekUsageByType(amount, "PROMPT_CACHE_MISS_TOKEN") }
    val responseTokens = remember(amount) { sumDeepSeekUsageByType(amount, "RESPONSE_TOKEN") }
    val totalTokens = (promptTokens + cacheHitTokens + cacheMissTokens + responseTokens)
        .takeIf { it > 0.0 }
        ?: remember(amount) { sumFields(amount, listOf("total_tokens", "input_tokens", "output_tokens")) }
    val totalCost = remember(cost) { sumFields(cost, listOf("cost", "actual_cost", "total_cost")) }
    val cacheBase = cacheHitTokens + cacheMissTokens
    val cacheRate = if (cacheBase > 0.0) cacheHitTokens / cacheBase * 100.0 else null
    DetailLine("本月 Token 总消耗", compactNumber(totalTokens.toString()))
    DetailLine("本月总费用", yuanValue(totalCost.toString(), 1.0))
    DetailLine("缓存命中率", cacheRate?.let { "${DecimalFormat("#0.0").format(it)}%" } ?: "暂无数据")
    Text(
        text = extractModelStats(amount) ?: "暂无按模型用量数据",
        style = MaterialTheme.typography.bodySmall,
        fontFamily = FontFamily.Monospace,
        maxLines = 8,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun NewApiUsageSummary(usage: AccountUsageEntity?) {
    val self = usage?.selfJson
    DetailLine("剩余额度", displayValue(readPath(self, "data.quota") ?: readPath(self, "quota")))
    DetailLine("已用额度", displayValue(readPath(self, "data.used_quota") ?: readPath(self, "used_quota")))
    usage?.fetchedAt?.let { DetailLine("账户刷新时间", formatTime(it)) }
}

@Composable
private fun DetailLine(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            color = valueColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class SiteTemplate(
    val name: String,
    val apiUrl: String,
    val method: RequestMethod,
    val balancePath: String,
    val tokensPath: String,
    val spentPath: String,
    val cacheReadPath: String,
    val rechargeRate: Double,
    val balanceSource: BalanceSource,
)

private val SITE_TEMPLATES = listOf(
    SiteTemplate(
        name = "DeepSeek 官方",
        apiUrl = "https://api.deepseek.com/user/balance",
        method = RequestMethod.GET,
        balancePath = "balance_infos[0].total_balance",
        tokensPath = "",
        spentPath = "",
        cacheReadPath = "",
        rechargeRate = 1.0,
        balanceSource = BalanceSource.ACCOUNT_LOGIN,
    ),
    SiteTemplate(
        name = "中转站",
        apiUrl = "",
        method = RequestMethod.GET,
        balancePath = "balance",
        tokensPath = "usage.total.total_tokens",
        spentPath = "usage.total.actual_cost",
        cacheReadPath = "usage.total.cache_read_tokens",
        rechargeRate = 1.0,
        balanceSource = BalanceSource.API_KEY,
    ),
)

private fun suggestBalancePath(fields: List<JsonFieldOption>): String? =
    suggestPath(fields, listOf("balance", "remaining", "data.balance", "data.remaining", "quota.remaining"), listOf("balance", "remaining"))

private fun suggestTokensPath(fields: List<JsonFieldOption>): String? =
    suggestPath(fields, listOf("usage.total.total_tokens", "usage.today.total_tokens", "data.total_tokens", "total_tokens"), listOf("total_tokens"))

private fun suggestCostPath(fields: List<JsonFieldOption>): String? =
    suggestPath(fields, listOf("usage.total.actual_cost", "usage.total.cost", "usage.today.actual_cost", "data.actual_cost", "data.cost", "actual_cost", "cost"), listOf("actual_cost", "cost", "spent"))

private fun suggestCacheReadPath(fields: List<JsonFieldOption>): String? =
    suggestPath(fields, listOf("usage.total.cache_read_tokens", "usage.today.cache_read_tokens", "data.cache_read_tokens", "cache_read_tokens"), listOf("cache_read"))

private fun suggestPath(fields: List<JsonFieldOption>, exactPriority: List<String>, fallbackContains: List<String>): String? {
    val available = fields.filterNot { isDailyPath(it.path) }.map { it to it.path.lowercase() }
    exactPriority.map { it.lowercase() }.forEach { expected ->
        available.firstOrNull { (_, path) -> path == expected }?.let { return it.first.path }
    }
    fallbackContains.map { it.lowercase() }.forEach { keyword ->
        available.firstOrNull { (_, path) -> path.substringAfterLast('.') == keyword }?.let { return it.first.path }
        available.firstOrNull { (_, path) -> path.contains(keyword) }?.let { return it.first.path }
    }
    return null
}

private fun isDailyPath(path: String): Boolean {
    val lower = path.lowercase()
    return lower.contains("daily") || lower.contains("daily_usage")
}

private fun loginStatus(site: SiteEntity): String {
    if (site.accountProvider == AccountProvider.NONE || site.loginTokenFetchedAt <= 0L) return "未登录"
    if (site.loginInvalid) return "已过期"
    val ageMillis = System.currentTimeMillis() - site.loginTokenFetchedAt
    return if (ageMillis >= TimeUnit.DAYS.toMillis(25)) "已登录，需要续期" else "已登录"
}

private fun loginButtonText(site: SiteEntity): String =
    if (site.accountProvider == AccountProvider.DEEPSEEK || site.apiUrl.contains("deepseek", ignoreCase = true)) {
        "获取 Token"
    } else {
        "登录获取账户信息"
    }

private fun yuanValue(value: String?, rate: Double): String {
    val number = balanceYuanNumber(value, rate) ?: return "--"
    return "¥${DecimalFormat("#,##0.##").format(number)}"
}

private fun balanceYuanNumber(value: String?, rate: Double): Double? {
    val raw = parseNumber(value) ?: return null
    val safeRate = rate.takeIf { it > 0.0 } ?: 1.0
    return raw / safeRate
}

private fun balanceColor(balanceYuan: Double?, threshold: Double): Color =
    when {
        balanceYuan == null -> Color(0xFFC1CAD5)
        balanceYuan < threshold -> Color(0xFFFF6E65)
        else -> Color(0xFF46D68C)
    }

private fun compactNumber(value: String?): String {
    val number = parseNumber(value) ?: return displayValue(value)
    val abs = kotlin.math.abs(number)
    return when {
        abs >= 1_000_000_000 -> DecimalFormat("#.##B").format(number / 1_000_000_000)
        abs >= 1_000_000 -> DecimalFormat("#.##M").format(number / 1_000_000)
        abs >= 1_000 -> DecimalFormat("#.##K").format(number / 1_000)
        else -> BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
    }
}

private fun displayValue(value: String?): String {
    val trimmed = value?.trim().orEmpty()
    if (trimmed.isEmpty()) return "--"
    val number = parseNumber(trimmed) ?: return trimmed
    return BigDecimal.valueOf(number).stripTrailingZeros().toPlainString()
}

private fun percentValue(value: String?): String {
    val trimmed = value?.trim().orEmpty()
    if (trimmed.isEmpty()) return "--"
    val number = parseNumber(trimmed.removeSuffix("%")) ?: return trimmed
    val percent = if (trimmed.endsWith("%") || number > 1.0) number else number * 100
    return "${DecimalFormat("#.##").format(percent)}%"
}

private fun parseNumber(value: String?): Double? =
    value?.trim()?.removePrefix("¥")?.removePrefix("$")?.replace(",", "")?.toDoubleOrNull()

private fun readPath(json: String?, path: String): String? =
    json?.let { runCatching { com.codex.llmdashboard.data.JsonPath.read(it, path) }.getOrNull() }

private fun sumFields(json: String?, names: List<String>): Double {
    if (json.isNullOrBlank()) return 0.0
    return runCatching {
        com.codex.llmdashboard.data.JsonPath.listPrimitiveFields(json)
            .filter { option -> names.any { option.path.substringAfterLast('.') == it } }
            .sumOf { it.value.toDoubleOrNull() ?: 0.0 }
    }.getOrDefault(0.0)
}

private fun sumDeepSeekUsageByType(json: String?, type: String): Double {
    if (json.isNullOrBlank()) return 0.0
    return runCatching {
        val root: Any = when (json.trim().firstOrNull()) {
            '[' -> JSONArray(json)
            else -> JSONObject(json)
        }
        sumDeepSeekUsageByType(root, type)
    }.getOrDefault(0.0)
}

private fun sumDeepSeekUsageByType(value: Any?, type: String): Double {
    return when (value) {
        null, JSONObject.NULL -> 0.0
        is JSONArray -> {
            var total = 0.0
            for (index in 0 until value.length()) {
                total += sumDeepSeekUsageByType(value.opt(index), type)
            }
            total
        }
        is JSONObject -> {
            if (value.optString("type").equals(type, ignoreCase = true)) {
                deepSeekUsageAmount(value)
            } else {
                var total = 0.0
                val keys = value.keys()
                while (keys.hasNext()) {
                    total += sumDeepSeekUsageByType(value.opt(keys.next()), type)
                }
                total
            }
        }
        else -> 0.0
    }
}

private fun deepSeekUsageAmount(value: JSONObject): Double {
    listOf("tokens", "token", "amount", "usage", "value", "count", "total", "total_tokens").forEach { key ->
        value.optNumber(key)?.let { return it.toDouble() }
    }
    return 0.0
}

private fun JSONObject.optNumber(key: String): Number? {
    val raw = opt(key) ?: return null
    return when (raw) {
        is Number -> raw
        is String -> raw.replace(",", "").toDoubleOrNull()
        else -> null
    }
}

private fun extractModelStats(rawJson: String?): String? {
    if (rawJson.isNullOrBlank()) return null
    return runCatching {
        val root: Any = when (rawJson.trim().firstOrNull()) {
            '[' -> JSONArray(rawJson)
            else -> JSONObject(rawJson)
        }
        when (val stats = findModelStats(root)) {
            is JSONObject -> stats.toString(2)
            is JSONArray -> stats.toString(2)
            else -> stats?.toString()
        }
    }.getOrNull()
}

private fun findModelStats(value: Any?): Any? {
    return when (value) {
        null, JSONObject.NULL -> null
        is JSONObject -> {
            if (value.has("model_stats")) {
                value.opt("model_stats")
            } else {
                val keys = value.keys()
                while (keys.hasNext()) {
                    val found = findModelStats(value.opt(keys.next()))
                    if (found != null) return found
                }
                null
            }
        }
        is JSONArray -> {
            for (index in 0 until value.length()) {
                val found = findModelStats(value.opt(index))
                if (found != null) return found
            }
            null
        }
        else -> null
    }
}

private fun formatRate(rate: Double): String {
    val safeRate = rate.takeIf { it > 0.0 } ?: 1.0
    return BigDecimal.valueOf(safeRate).stripTrailingZeros().toPlainString()
}

private fun formatShortTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("HH:mm"))

private fun formatTime(epochMillis: Long): String =
    Instant.ofEpochMilli(epochMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("MM-dd HH:mm"))
