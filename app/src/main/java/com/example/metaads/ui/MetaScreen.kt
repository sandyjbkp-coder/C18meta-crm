package com.example.metaads.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.metaads.ui.model.MetaResult
import com.example.metaads.ui.model.UiAd
import com.example.metaads.ui.model.UiAdAccount
import com.example.metaads.ui.model.UiAdSet
import com.example.metaads.ui.model.UiCampaign
import com.example.metaads.ui.model.UiInsight

private val Accent = Color(0xFF6200EE)
private val Green = Color(0xFF1B5E20)
private val Danger = Color(0xFFB00020)

// ==================================================================
// Theme
// ==================================================================

@Composable
fun MetaTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Accent,
            onPrimary = Color.White,
            primaryContainer = Color(0xFFEADDFF),
            onPrimaryContainer = Color(0xFF21005D),
            secondary = Color(0xFF03DAC6),
            background = Color(0xFFFDFDFF),
            surface = Color.White,
            surfaceVariant = Color(0xFFF3F1F7),
            error = Danger
        ),
        content = content
    )
}

// ==================================================================
// Shared pieces
// ==================================================================

@Composable
private fun StatCard(title: String, value: String, color: Color = Accent) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedShape(10.dp))
            .border(1.dp, color.copy(alpha = 0.15f), RoundedShape(10.dp))
            .padding(10.dp)
    ) {
        Text(title, fontSize = 11.sp, color = Color(0xFF6B6B6B), maxLines = 1)
        Spacer(Modifier.height(3.dp))
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = color, maxLines = 1)
    }
}

private fun Long.asMoney(): String = "$" + String.format("%.2f", this / 100.0)

private fun String.asMoney(): String = "$" + String.format("%.2f", toDoubleOrNull() ?: 0.0)

// ==================================================================
// Root screen: login gate + bottom navigation
// ==================================================================

@Composable
fun MetaScreen(viewModel: MetaViewModel, onLogin: () -> Unit) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    MetaTheme {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            if (!state.loggedIn) {
                LoginScreen(
                    busy = state.authBusy,
                    message = state.message,
                    onLogin = onLogin
                )
                return@Surface
            }

            var tab by rememberSaveable { mutableStateOf(Tab.ACCOUNTS) }

            Scaffold(
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(tab.title, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                                if (state.selectedAccountId.isNotEmpty()) {
                                    Text("act_${state.selectedAccountId}", fontSize = 11.sp)
                                }
                            }
                        },
                        actions = {
                            IconButton(onClick = { viewModel.refreshAll() }) {
                                Icon(Icons.Filled.Refresh, contentDescription = "Refresh")
                            }
                            TextButton(onClick = { viewModel.logout() }) { Text("Logout") }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            titleContentColor = Color.White,
                            actionIconContentColor = Color.White
                        )
                    )
                }
            ) { padding ->
                    Column(Modifier.padding(padding)) {
                        state.message.takeIf { it.isNotEmpty() }?.let { msg ->
                            Text(
                                msg,
                                color = if (state.messageIsError) Danger else Green,
                                fontSize = 12.sp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(
                                        if (state.messageIsError) Danger.copy(alpha = 0.08f)
                                        else Green.copy(alpha = 0.08f)
                                    )
                                    .padding(horizontal = 16.dp, vertical = 8.dp)
                                    .clickable { viewModel.clearMessage() }
                            )
                        }
                        when (tab) {
                            Tab.ACCOUNTS -> AccountsScreen(viewModel, state)
                            Tab.CAMPAIGNS -> CampaignsScreen(viewModel, state)
                            Tab.INSIGHTS -> InsightsScreen(viewModel, state)
                            Tab.CREATE -> CreateScreen(viewModel, state)
                        }
                    }
                    NavigationBar {
                        Tab.entries.forEach { entry ->
                            NavigationBarItem(
                                selected = tab == entry,
                                onClick = { tab = entry },
                                icon = { Icon(entry.icon, contentDescription = null) },
                                label = { Text(entry.title, fontSize = 11.sp) }
                            )
                        }
                    }
                }
        }
    }
}

private enum class Tab(val title: String, val icon: ImageVector) {
    ACCOUNTS("Accounts", Icons.Filled.AccountBalance),
    CAMPAIGNS("Campaigns", Icons.Filled.Campaign),
    INSIGHTS("Insights", Icons.Filled.BarChart),
    CREATE("Create", Icons.Filled.Add)
}

// ==================================================================
// Login screen
// ==================================================================

@Composable
private fun LoginScreen(busy: Boolean, message: String, onLogin: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(28.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(Icons.Filled.Campaign, contentDescription = null, tint = Accent, modifier = Modifier.size(56.dp))
        Spacer(Modifier.height(16.dp))
        Text("Meta Ads", fontSize = 26.sp, fontWeight = FontWeight.Bold)
        Spacer(Modifier.height(6.dp))
        Text(
            "Sign in with Facebook to read ad accounts, campaigns and insights.",
            fontSize = 13.sp,
            color = Color(0xFF6B6B6B)
        )
        Spacer(Modifier.height(28.dp))
        Button(
            onClick = onLogin,
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            if (busy) {
                CircularProgressIndicator(
                    Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = Color.White
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(if (busy) "Signing in…" else "Continue with Facebook")
        }
        if (message.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            Text(message, fontSize = 12.sp, color = Danger)
        }
    }
}

// ==================================================================
// Accounts
// ==================================================================

@Composable
private fun AccountsScreen(viewModel: MetaViewModel, state: MetaUiState) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text("Ad accounts", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
        }

        when (val accounts = state.accounts) {
            is MetaResult.Loading -> item { LoadingRow() }
            is MetaResult.Error -> item { ErrorRow(accounts.exception) }
            is MetaResult.Success -> {
                if (accounts.data.isEmpty()) {
                    item { EmptyRow("No ad accounts returned by the token.") }
                } else {
                    items(accounts.data, key = { it.id }) { account ->
                        AccountCard(
                            account = account,
                            selected = account.accountId == state.selectedAccountId,
                            onClick = { viewModel.selectAccount(account.accountId) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoadingRow() {
    Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 2.dp)
    }
}

@Composable
private fun ErrorRow(error: Throwable) {
    Text("Error: ${error.message}", color = Danger, fontSize = 12.sp, modifier = Modifier.padding(8.dp))
}

@Composable
private fun EmptyRow(text: String) {
    Text(text, color = Color(0xFF6B6B6B), fontSize = 12.sp, modifier = Modifier.padding(vertical = 4.dp))
}

@Composable
private fun AccountCard(account: UiAdAccount, selected: Boolean, onClick: () -> Unit) {
    Card(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .clickable(onClick = onClick),
        colors = CardDefaults.cardColors(
            containerColor = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.White
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = if (selected) 3.dp else 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(account.name, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                AssistChip(
                    onClick = {},
                    label = { Text(account.status, fontSize = 10.sp) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = if (account.status == "ACTIVE") Green.copy(alpha = 0.12f)
                        else Color(0xFFEEEEEE)
                    )
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Account", account.accountId)
                StatCard("Currency", account.currency)
                StatCard("Spent", account.amountSpent.asMoney(), Green)
            }
        }
    }
}

// ==================================================================
// Campaigns
// ==================================================================

@Composable
private fun CampaignsScreen(viewModel: MetaViewModel, state: MetaUiState) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text("Campaigns", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
        }

        when (val campaigns = state.campaigns) {
            is MetaResult.Loading -> item { LoadingRow() }
            is MetaResult.Error -> item { ErrorRow(campaigns.exception) }
            is MetaResult.Success -> {
                if (campaigns.data.isEmpty()) {
                    item { EmptyRow("No campaigns for this account.") }
                } else {
                    items(campaigns.data, key = { it.id }) { campaign ->
                        CampaignCard(
                            campaign = campaign,
                            onToggle = {
                                viewModel.updateCampaign(
                                    campaign.id,
                                    if (campaign.status == "ACTIVE") "PAUSED" else "ACTIVE"
                                )
                            },
                            onAdSets = { viewModel.loadAdSets(state.selectedAccountId) }
                        )
                    }
                }
            }
        }

        val adSets = state.adSets
        if (adSets is MetaResult.Success && adSets.data.isNotEmpty()) {
            item {
                Spacer(Modifier.height(16.dp))
                Text("Ad sets", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(6.dp))
            }
            items(adSets.data, key = { "set-${it.id}" }) { set -> AdSetRow(set) }
        } else if (adSets is MetaResult.Loading) {
            item { LoadingRow() }
        }
    }
}

@Composable
private fun CampaignCard(campaign: UiCampaign, onToggle: () -> Unit, onAdSets: () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 5.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(14.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(campaign.name, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "${campaign.effectiveStatus} · ${campaign.objective ?: "—"}",
                        fontSize = 11.sp,
                        color = Color(0xFF6B6B6B)
                    )
                }
                Text(
                    if (campaign.status == "ACTIVE") "ACTIVE" else campaign.status,
                    fontSize = 10.sp,
                    color = if (campaign.status == "ACTIVE") Green else Color(0xFF6B6B6B),
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Daily", campaign.dailyBudget.asMoney())
                StatCard("Lifetime", campaign.lifetimeBudget.asMoney())
                StatCard("Buy type", campaign.buyingType ?: "—")
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onToggle) {
                    Text(if (campaign.status == "ACTIVE") "Pause" else "Activate", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onAdSets) { Text("Ad sets", fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun AdSetRow(set: UiAdSet) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(set.name, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(
                "${set.status} · ${set.optimizationGoal ?: "—"} · ${set.billingEvent ?: "—"}",
                fontSize = 11.sp,
                color = Color(0xFF6B6B6B)
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StatCard("Daily", set.dailyBudget.asMoney())
                StatCard("Bid", set.bidStrategy ?: "—")
                StatCard("Countries", "US")
            }
        }
    }
}

// ==================================================================
// Insights
// ==================================================================

@Composable
private fun InsightsScreen(viewModel: MetaViewModel, state: MetaUiState) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text("Insights", fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))

            var since by rememberSaveable(state.since) { mutableStateOf(state.since) }
            var until by rememberSaveable(state.until) { mutableStateOf(state.until) }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = since,
                    onValueChange = { since = it },
                    label = { Text("Since", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = until,
                    onValueChange = { until = it },
                    label = { Text("Until", fontSize = 11.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Button(
                onClick = { viewModel.loadInsights(state.selectedAccountId, since, until) },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Apply range") }

            Spacer(Modifier.height(14.dp))

            when (val insights = state.insights) {
                is MetaResult.Loading -> item { LoadingRow() }
                is MetaResult.Error -> item { ErrorRow(insights.exception) }
                is MetaResult.Success -> {
                    val rows = insights.data
                    if (rows.isEmpty()) {
                        item { EmptyRow("No insights in this range.") }
                    } else {
                        val totalSpend = rows.sumOf { it.spend.toDoubleOrNull() ?: 0.0 }
                        val impressions = rows.sumOf { it.impressions.toLongOrNull() ?: 0L }
                        val clicks = rows.sumOf { it.clicks.toLongOrNull() ?: 0L }
                        val conversions = rows.sumOf { it.conversions }
                        val revenue = rows.sumOf { it.conversionValue.toDoubleOrNull() ?: 0.0 }

                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatCard("Spend", "$" + String.format("%.2f", totalSpend))
                                StatCard("Impr.", impressions.toString(), Color(0xFF00695C))
                                StatCard("Clicks", clicks.toString(), Color(0xFF1A237E))
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                StatCard("Conv.", conversions.toString(), Green)
                                StatCard("Revenue", "$" + String.format("%.2f", revenue), Green)
                                StatCard(
                                    "ROAS",
                                    if (totalSpend > 0) String.format("%.2fx", revenue / totalSpend) else "—",
                                    Accent
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                        }

                        items(rows, key = { it.adId ?: it.campaignId ?: it.spend }) { insight ->
                            InsightRow(insight)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightRow(insight: UiInsight) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(Modifier.padding(12.dp)) {
            Text(
                insight.campaignName ?: insight.campaignId ?: "Unknown campaign",
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            if (insight.adsetName != null) {
                Text(insight.adsetName, fontSize = 11.sp, color = Color(0xFF6B6B6B))
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatCard("Spend", insight.spend.asMoney())
                StatCard("Impr.", insight.impressions)
                StatCard("Clicks", insight.clicks)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatCard("CTR", insight.ctr + "%")
                StatCard("CPC", insight.cpc.asMoney())
                StatCard("ROAS", insight.roas)
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                StatCard("Conv.", insight.conversions.toString(), Green)
                StatCard("Conv. value", insight.conversionValue.asMoney(), Green)
                StatCard("Dates", "${insight.dateStart ?: "—"} → ${insight.dateStop ?: "—"}")
            }
        }
    }
}

// ==================================================================
// Create
// ==================================================================

@Composable
private fun CreateScreen(viewModel: MetaViewModel, state: MetaUiState) {
    val campaigns = (state.campaigns as? MetaResult.Success<List<UiCampaign>>)?.data.orEmpty()
    val adSets = (state.adSets as? MetaResult.Success<List<UiAdSet>>)?.data.orEmpty()

    var campaignId by rememberSaveable { mutableStateOf("") }
    if (campaignId !in campaigns.map { it.id } && campaigns.isNotEmpty()) {
        campaignId = campaigns.first().id
    }

    var adsetName by rememberSaveable { mutableStateOf("") }
    var adSetBudget by rememberSaveable { mutableStateOf("") }
    var adName by rememberSaveable { mutableStateOf("") }
    var adSetTarget by rememberSaveable { mutableStateOf("") }
    var pageId by rememberSaveable { mutableStateOf("") }
    var link by rememberSaveable { mutableStateOf("") }

    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 12.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Text(
                if (state.selectedAccountId.isEmpty()) "Select an ad account first."
                else "Account act_${state.selectedAccountId}",
                fontSize = 13.sp,
                color = Color(0xFF6B6B6B)
            )
            Spacer(Modifier.height(12.dp))
        }

        item {
            CreateCampaignCard(enabled = state.selectedAccountId.isNotEmpty()) { name, budget ->
                viewModel.createCampaign(name, budget)
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("New ad set", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))

                    if (campaigns.isEmpty()) {
                        Text("Create a campaign first.", fontSize = 12.sp, color = Color(0xFF6B6B6B))
                    } else {
                        SelectableDropdown(
                            label = "Campaign",
                            options = campaigns.map { it.name },
                            selected = campaigns.firstOrNull { it.id == campaignId }?.name.orEmpty(),
                            onSelect = { name ->
                                campaignId = campaigns.firstOrNull { it.name == name }?.id.orEmpty()
                                adSetTarget = ""
                            }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = adsetName,
                            onValueChange = { adsetName = it },
                            label = { Text("Ad set name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = adSetBudget,
                            onValueChange = { adSetBudget = it.filter(Char::isDigit) },
                            label = { Text("Daily budget, minor units (1000 = $10)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.createAdSet(campaignId, adsetName, adSetBudget.toLongOrNull() ?: 0L)
                                adsetName = ""
                                adSetBudget = ""
                            },
                            enabled = campaignId.isNotBlank() && adsetName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Create ad set (PAUSED)") }
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            Card(Modifier.fillMaxWidth(), elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("New ad", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(8.dp))

                    if (adSets.isEmpty()) {
                        Text(
                            "No ad sets loaded yet — create one above, then refresh.",
                            fontSize = 12.sp,
                            color = Color(0xFF6B6B6B)
                        )
                    } else {
                        SelectableDropdown(
                            label = "Ad set",
                            options = adSets.map { it.name },
                            selected = adSets.firstOrNull { it.name == adSetTarget }?.name.orEmpty(),
                            onSelect = { name -> adSetTarget = adSets.firstOrNull { it.name == name }?.id.orEmpty() }
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = adName,
                            onValueChange = { adName = it },
                            label = { Text("Ad name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = pageId,
                            onValueChange = { pageId = it.filter(Char::isDigit) },
                            label = { Text("Facebook page id") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = link,
                            onValueChange = { link = it },
                            label = { Text("Destination URL") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                viewModel.createAd(campaignId, adSetTarget, adName, pageId, link)
                                adName = ""
                            },
                            enabled = adSetTarget.isNotBlank() && adName.isNotBlank() && pageId.isNotBlank(),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Create ad (PAUSED)") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SelectableDropdown(
    label: String,
    options: List<String>,
    selected: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = it },
        modifier = modifier
    ) {
        OutlinedTextField(
            value = options.firstOrNull { it == selected } ?: "",
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier.menuAnchor().fillMaxWidth()
        )
        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(option) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}
