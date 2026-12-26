package com.example.ui.screens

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Person
import com.example.model.UiState
import com.example.ui.components.PersonListItemCard
import com.example.ui.theme.DebtRed
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SurfaceDivider
import com.example.ui.theme.SurfacePure
import com.example.ui.theme.TextSecondary
import com.example.util.ArabicFormatters

@Composable
fun PeopleDirectoryScreen(
    peopleState: UiState<List<Person>>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onPersonClick: (Person) -> Unit,
    onAddDebtClick: () -> Unit,
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val allPeople = (peopleState as? UiState.Success)?.data ?: emptyList()

    val normQuery = ArabicFormatters.normalizeArabicName(searchQuery)
    val searched = remember(allPeople, normQuery) {
        if (normQuery.isEmpty()) allPeople
        else allPeople.filter { it.normalizedName.contains(normQuery) }
    }
    val withBalance = remember(searched) { searched.filter { it.remaining > 0L } }
    val settled = remember(searched) { searched.filter { it.remaining <= 0L } }
    val displayed = if (selectedTab == 0) withBalance else settled

    Column(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "دليل الأشخاص",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldDeep,
                )
                Button(
                    onClick = onAddDebtClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldPrimary),
                    modifier = Modifier.height(44.dp),
                ) {
                    Icon(Icons.Default.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("إضافة دين", fontWeight = FontWeight.Bold)
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = { Text("ابحث باسم الشخص") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = EmeraldPrimary) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Default.Close, contentDescription = "مسح")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfacePure,
                    unfocusedContainerColor = SurfacePure,
                    focusedBorderColor = EmeraldPrimary,
                    unfocusedBorderColor = SurfaceDivider,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            TabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfacePure,
                contentColor = EmeraldPrimary,
            ) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = {
                        Text(
                            text = "عليهم باقي (${withBalance.size})",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = {
                        Text(
                            text = "سددوا بالكامل (${settled.size})",
                            fontWeight = FontWeight.Bold,
                        )
                    },
                )
            }
        }

        when (peopleState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = EmeraldPrimary)
                }
            }

            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(peopleState.message, color = DebtRed, textAlign = TextAlign.Center)
                }
            }

            is UiState.Success -> {
                if (displayed.isEmpty()) {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = if (selectedTab == 0) "لا يوجد أشخاص عليهم باقٍ حالياً" else "لا يوجد أشخاص مسددون بالكامل بعد",
                            color = TextSecondary,
                            style = MaterialTheme.typography.bodyLarge,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(displayed, key = { it.id }) { person ->
                            PersonListItemCard(person = person, onClick = { onPersonClick(person) })
                        }
                    }
                }
            }
        }
    }
}
