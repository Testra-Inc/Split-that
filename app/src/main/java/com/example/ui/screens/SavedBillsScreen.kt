package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.ui.components.BillSummaryCard

@Composable
fun SavedBillsScreen(
    bills: List<Bill>,
    searchQuery: String,
    statusFilter: BillStatus?,
    onSearchChange: (String) -> Unit,
    onStatusFilterChange: (BillStatus?) -> Unit,
    onNewBill: () -> Unit,
    onOpenBill: (Bill) -> Unit,
    onDuplicateBill: (Bill) -> Unit,
    onDeleteBill: (String) -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    var billPendingDelete by remember { mutableStateOf<Bill?>(null) }

    val filteredBills = remember(bills, searchQuery, statusFilter) {
        val q = searchQuery.trim().lowercase()
        bills.filter { bill ->
            val statusMatches = statusFilter == null || bill.status == statusFilter
            val queryMatches = q.isEmpty() ||
                bill.restaurantName.lowercase().contains(q) ||
                bill.notes.lowercase().contains(q) ||
                bill.participants.any { it.name.lowercase().contains(q) }
            statusMatches && queryMatches
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = stringResource(R.string.saved_bills_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = stringResource(R.string.saved_bills_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item(key = "search_and_filter") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        placeholder = { Text(stringResource(R.string.search_bills_placeholder)) },
                        leadingIcon = {
                            Icon(imageVector = Icons.Filled.Search, contentDescription = null)
                        },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { onSearchChange("") }) {
                                    Icon(imageVector = Icons.Filled.Close, contentDescription = "Clear search")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_bills_input")
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatusFilterChip(
                            label = stringResource(R.string.filter_all),
                            selected = statusFilter == null,
                            onClick = { onStatusFilterChange(null) },
                            tag = "filter_all"
                        )
                        StatusFilterChip(
                            label = stringResource(R.string.filter_draft),
                            selected = statusFilter == BillStatus.DRAFT,
                            onClick = { onStatusFilterChange(BillStatus.DRAFT) },
                            tag = "filter_draft"
                        )
                        StatusFilterChip(
                            label = stringResource(R.string.filter_pending),
                            selected = statusFilter == BillStatus.PENDING,
                            onClick = { onStatusFilterChange(BillStatus.PENDING) },
                            tag = "filter_pending"
                        )
                        StatusFilterChip(
                            label = stringResource(R.string.filter_finalized),
                            selected = statusFilter == BillStatus.FINALIZED,
                            onClick = { onStatusFilterChange(BillStatus.FINALIZED) },
                            tag = "filter_finalized"
                        )
                    }
                }
            }

            if (filteredBills.isEmpty()) {
                item(key = "no_matches") {
                    Card(
                        shape = MaterialTheme.shapes.large,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (bills.isEmpty()) {
                                    stringResource(R.string.empty_bills_title)
                                } else {
                                    stringResource(R.string.no_matching_bills)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            if (bills.isEmpty()) {
                                TextButton(onClick = onNewBill) {
                                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Text(stringResource(R.string.create_first_bill))
                                }
                            }
                        }
                    }
                }
            } else {
                items(items = filteredBills, key = { it.id }) { bill ->
                    BillSummaryCard(
                        bill = bill,
                        onClick = { onOpenBill(bill) },
                        modifier = Modifier.testTag("saved_bill_card_${bill.id}"),
                        trailingActions = {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(onClick = { onOpenBill(bill) }) {
                                    Text(
                                        text = "Open & Edit →",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    IconButton(
                                        onClick = { onDuplicateBill(bill) },
                                        modifier = Modifier.testTag("duplicate_bill_${bill.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.ContentCopy,
                                            contentDescription = stringResource(R.string.duplicate_bill),
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    IconButton(
                                        onClick = { billPendingDelete = bill },
                                        modifier = Modifier.testTag("delete_bill_${bill.id}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = stringResource(R.string.delete_bill),
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }

    billPendingDelete?.let { billToDelete ->
        AlertDialog(
            onDismissRequest = { billPendingDelete = null },
            title = { Text(stringResource(R.string.delete_bill_title)) },
            text = { Text(stringResource(R.string.delete_bill_message)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteBill(billToDelete.id)
                        billPendingDelete = null
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.confirm_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { billPendingDelete = null }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun StatusFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = { Text(label) },
        colors = FilterChipDefaults.filterChipColors(
            selectedContainerColor = MaterialTheme.colorScheme.primary,
            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
        ),
        modifier = Modifier.testTag(tag)
    )
}
