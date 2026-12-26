package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.Person
import com.example.model.UiState
import com.example.ui.PeopleFilter
import com.example.ui.components.LedgerBookEmblem
import com.example.ui.components.PersonListItemCard
import com.example.ui.theme.DebtRed
import com.example.ui.theme.EmeraldBright
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldMintBg
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.EmeraldSoft
import com.example.ui.theme.GoldBright
import com.example.ui.theme.GoldRoyal
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters

@Composable
fun HomeScreen(
    peopleState: UiState<List<Person>>,
    searchQuery: String,
    peopleFilter: PeopleFilter,
    onSearchQueryChange: (String) -> Unit,
    onFilterChange: (PeopleFilter) -> Unit,
    onPersonClick: (Person) -> Unit,
    onAddDebtClick: () -> Unit,
    onRecordPaymentClick: () -> Unit,
    onViewAllPeopleClick: () -> Unit,
) {
    val allPeople = (peopleState as? UiState.Success)?.data ?: emptyList()

    val totalDebts = remember(allPeople) { allPeople.sumOf { it.totalDebt } }
    val totalPaid = remember(allPeople) { allPeople.sumOf { it.totalPaid } }
    val totalRemaining = remember(allPeople) { allPeople.sumOf { it.remaining } }

    val filteredPeople = remember(allPeople, searchQuery, peopleFilter) {
        val normQuery = ArabicFormatters.normalizeArabicName(searchQuery)
        allPeople.filter { p ->
            val matchesSearch = normQuery.isEmpty() || p.normalizedName.contains(normQuery)
            val matchesStatus = when (peopleFilter) {
                PeopleFilter.ALL -> true
                PeopleFilter.WITH_BALANCE -> p.remaining > 0L
                PeopleFilter.SETTLED -> p.remaining <= 0L
            }
            matchesSearch && matchesStatus
        }
    }

    val withBalancePeople = remember(filteredPeople) { filteredPeople.filter { it.remaining > 0L } }
    val settledPeople = remember(filteredPeople) { filteredPeople.filter { it.remaining <= 0L } }

    Column(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // App Banner Card matching mockup
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = SurfacePure),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, SurfaceDivider, RoundedCornerShape(20.dp)),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "برنامج الديون",
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontWeight = FontWeight.ExtraBold
                                ),
                                color = EmeraldDeep,
                            )
                            Text(
                                text = "إدارة الديون بكل سهولة ووضوح",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary,
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(EmeraldMintBg)
                                .border(1.dp, GoldRoyal.copy(alpha = 0.5f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            LedgerBookEmblem(size = 42.dp)
                        }
                    }
                }
            }

            // Three Summary Cards: مجموع الديون، المسدد، الباقي
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    SummaryStatCard(
                        title = "مجموع الديون",
                        amount = totalDebts,
                        icon = Icons.Default.AccountBalanceWallet,
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatCard(
                        title = "المسدد",
                        amount = totalPaid,
                        icon = Icons.Default.CheckCircle,
                        highlighted = false,
                        modifier = Modifier.weight(1f),
                    )
                    SummaryStatCard(
                        title = "الباقي",
                        amount = totalRemaining,
                        icon = Icons.Default.History,
                        highlighted = true,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Search Bar
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = onSearchQueryChange,
                    placeholder = {
                        Text(
                            text = "ابحث باسم الشخص",
                            color = TextSecondary,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "بحث",
                            tint = EmeraldPrimary,
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { onSearchQueryChange("") }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "مسح البحث",
                                    tint = TextSecondary,
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfacePure,
                        unfocusedContainerColor = SurfacePure,
                        focusedBorderColor = EmeraldPrimary,
                        unfocusedBorderColor = SurfaceDivider,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_search_input"),
                )
            }

            // Filter Chips: الكل / عليهم باقي / سددوا بالكامل
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val chips = listOf(
                        PeopleFilter.ALL to "الكل (${allPeople.size})",
                        PeopleFilter.WITH_BALANCE to "عليهم باقي (${allPeople.count { it.remaining > 0L }})",
                        PeopleFilter.SETTLED to "سددوا بالكامل (${allPeople.count { it.remaining <= 0L }})",
                    )
                    chips.forEach { (filter, label) ->
                        FilterChip(
                            selected = peopleFilter == filter,
                            onClick = { onFilterChange(filter) },
                            label = {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = EmeraldPrimary,
                                selectedLabelColor = SurfacePure,
                                containerColor = SurfacePure,
                                labelColor = TextPrimary,
                            ),
                        )
                    }
                }
            }

            // People Section Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "قائمة الأشخاص",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = TextPrimary,
                    )
                    Surface(
                        onClick = onViewAllPeopleClick,
                        shape = RoundedCornerShape(10.dp),
                        color = Color.Transparent,
                    ) {
                        Text(
                            text = "عرض الكل >",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            when (peopleState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator(color = EmeraldPrimary)
                        }
                    }
                }

                is UiState.Error -> {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfacePure,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = peopleState.message,
                                color = DebtRed,
                                style = MaterialTheme.typography.bodyMedium,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(20.dp),
                            )
                        }
                    }
                }

                is UiState.Success -> {
                    if (filteredPeople.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = SurfacePure,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, SurfaceDivider, RoundedCornerShape(18.dp)),
                            ) {
                                Column(
                                    modifier = Modifier.padding(28.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    LedgerBookEmblem(size = 56.dp)
                                    Text(
                                        text = if (searchQuery.isBlank()) "لا توجد ديون مسجلة بعد" else "لا توجد نتائج مطابقة للبحث",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                        color = TextPrimary,
                                    )
                                    Text(
                                        text = "اضغط على \"إضافة دين جديد\" لتسجيل أول دين وحفظه في السحابة",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary,
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    } else {
                        if (withBalancePeople.isNotEmpty() && peopleFilter == PeopleFilter.ALL) {
                            item {
                                Text(
                                    text = "عليهم باقي (${withBalancePeople.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = DebtRed,
                                )
                            }
                        }
                        items(withBalancePeople, key = { it.id }) { person ->
                            PersonListItemCard(person = person, onClick = { onPersonClick(person) })
                        }

                        if (settledPeople.isNotEmpty() && peopleFilter == PeopleFilter.ALL) {
                            item {
                                Text(
                                    text = "سددوا بالكامل (${settledPeople.size})",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = EmeraldPrimary,
                                    modifier = Modifier.padding(top = 6.dp),
                                )
                            }
                        }
                        items(settledPeople, key = { it.id }) { person ->
                            PersonListItemCard(person = person, onClick = { onPersonClick(person) })
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(6.dp)) }
        }

        // Prominent Bottom CTAs matching mockup
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Button(
                onClick = onAddDebtClick,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldPrimary,
                    contentColor = SurfacePure,
                ),
                modifier = Modifier
                    .weight(1.15f)
                    .height(54.dp)
                    .testTag("add_debt_fab_button"),
            ) {
                Icon(
                    imageVector = Icons.Default.AddCircle,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "إضافة دين جديد",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }

            Button(
                onClick = onRecordPaymentClick,
                enabled = allPeople.any { it.remaining > 0L },
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldDeep,
                    contentColor = SurfacePure,
                ),
                modifier = Modifier
                    .weight(0.95f)
                    .height(54.dp)
                    .testTag("home_record_payment_button"),
            ) {
                Text(
                    text = "تسجيل تسديد",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                )
            }
        }
    }
}

@Composable
private fun SummaryStatCard(
    title: String,
    amount: Long,
    icon: ImageVector,
    highlighted: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    val bgModifier = if (highlighted) {
        Modifier.background(
            brush = Brush.verticalGradient(listOf(EmeraldBright, EmeraldDeep)),
            shape = shape,
        )
    } else {
        Modifier
            .background(EmeraldMintBg, shape)
            .border(1.dp, SurfaceDivider, shape)
    }

    Box(
        modifier = modifier
            .clip(shape)
            .then(bgModifier)
            .padding(horizontal = 8.dp, vertical = 12.dp),
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(if (highlighted) SurfacePure.copy(alpha = 0.2f) else EmeraldSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (highlighted) GoldBright else EmeraldPrimary,
                    modifier = Modifier.size(18.dp),
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) SurfacePure.copy(alpha = 0.9f) else TextSecondary,
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = ArabicFormatters.formatPlainNumber(amount),
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp,
                ),
                color = if (highlighted) SurfacePure else EmeraldDeep,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "د.ع",
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) GoldBright else TextSecondary,
            )
        }
    }
}
