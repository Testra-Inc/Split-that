package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.domain.logic.BillShareFormatter
import com.example.domain.model.BillStatus
import com.example.ui.components.IndividualInvoiceSheet
import com.example.ui.components.SplitThatLogoMark
import com.example.ui.screens.BillWorkspaceScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SavedBillsScreen
import com.example.ui.theme.SplitThatTheme
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SplitThatApp(viewModel: SplitThatViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    fun copyToClipboard(label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        coroutineScope.launch {
            snackbarHostState.showSnackbar("Copied to clipboard")
        }
    }

    fun shareText(subject: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, "Share via"))
    }

    SplitThatTheme(darkTheme = state.isDarkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useNavigationRail = maxWidth >= 600.dp
            val showPrimaryNav = state.currentScreen != AppScreen.Workspace

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                            titleContentColor = MaterialTheme.colorScheme.onBackground
                        ),
                        navigationIcon = {
                            if (state.currentScreen == AppScreen.Workspace) {
                                IconButton(
                                    onClick = { viewModel.navigateBackFromWorkspace() },
                                    modifier = Modifier.testTag("top_bar_back_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                        contentDescription = stringResource(R.string.cd_back)
                                    )
                                }
                            } else {
                                Row(
                                    modifier = Modifier.padding(start = 14.dp, end = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    SplitThatLogoMark(size = 34.dp)
                                }
                            }
                        },
                        title = {
                            if (state.currentScreen == AppScreen.Workspace) {
                                Column {
                                    Text(
                                        text = state.activeBill?.restaurantName?.trim()?.ifEmpty {
                                            "New Restaurant Bill"
                                        } ?: "Bill",
                                        style = MaterialTheme.typography.titleMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Auto-saved locally",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            } else {
                                Column {
                                    Text(
                                        text = stringResource(R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                    Text(
                                        text = stringResource(R.string.app_tagline),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        },
                        actions = {
                            if (state.currentScreen == AppScreen.Workspace) {
                                TextButton(
                                    onClick = { viewModel.manualSave() },
                                    modifier = Modifier.testTag("workspace_save_button")
                                ) {
                                    Icon(
                                        imageVector = if (state.saveBannerVisible) {
                                            Icons.Filled.Check
                                        } else {
                                            Icons.Filled.Save
                                        },
                                        contentDescription = null,
                                        tint = if (state.saveBannerVisible) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = if (state.saveBannerVisible) {
                                            stringResource(R.string.saved_confirmation)
                                        } else {
                                            stringResource(R.string.save_bill)
                                        },
                                        color = if (state.saveBannerVisible) {
                                            MaterialTheme.colorScheme.tertiary
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                }
                            }
                            IconButton(
                                onClick = { viewModel.toggleTheme() },
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    imageVector = if (state.isDarkMode) {
                                        Icons.Filled.LightMode
                                    } else {
                                        Icons.Filled.DarkMode
                                    },
                                    contentDescription = stringResource(R.string.cd_toggle_theme)
                                )
                            }
                        }
                    )
                },
                bottomBar = {
                    if (showPrimaryNav && !useNavigationRail) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            NavigationBarItem(
                                selected = state.currentScreen == AppScreen.Home,
                                onClick = { viewModel.navigateToHome() },
                                icon = {
                                    Icon(
                                        imageVector = if (state.currentScreen == AppScreen.Home) {
                                            Icons.Filled.Home
                                        } else {
                                            Icons.Outlined.Home
                                        },
                                        contentDescription = stringResource(R.string.nav_home)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_home)) },
                                modifier = Modifier.testTag("nav_home_tab")
                            )
                            NavigationBarItem(
                                selected = false,
                                onClick = { viewModel.startNewBill() },
                                icon = {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = stringResource(R.string.nav_new_bill),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                },
                                label = {
                                    Text(
                                        stringResource(R.string.nav_new_bill),
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                },
                                modifier = Modifier.testTag("nav_new_bill_tab")
                            )
                            NavigationBarItem(
                                selected = state.currentScreen == AppScreen.SavedBills,
                                onClick = { viewModel.navigateToSavedBills() },
                                icon = {
                                    Icon(
                                        imageVector = if (state.currentScreen == AppScreen.SavedBills) {
                                            Icons.Filled.ReceiptLong
                                        } else {
                                            Icons.Outlined.ReceiptLong
                                        },
                                        contentDescription = stringResource(R.string.nav_bills)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_bills)) },
                                modifier = Modifier.testTag("nav_saved_bills_tab")
                            )
                        }
                    }
                },
                floatingActionButton = {
                    if (state.currentScreen == AppScreen.SavedBills && !useNavigationRail) {
                        FloatingActionButton(
                            onClick = { viewModel.startNewBill() },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("saved_bills_fab")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.nav_new_bill))
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (showPrimaryNav && useNavigationRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            header = {
                                FloatingActionButton(
                                    onClick = { viewModel.startNewBill() },
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = stringResource(R.string.nav_new_bill))
                                }
                            },
                            modifier = Modifier.fillMaxHeight()
                        ) {
                            NavigationRailItem(
                                selected = state.currentScreen == AppScreen.Home,
                                onClick = { viewModel.navigateToHome() },
                                icon = {
                                    Icon(
                                        imageVector = if (state.currentScreen == AppScreen.Home) {
                                            Icons.Filled.Home
                                        } else {
                                            Icons.Outlined.Home
                                        },
                                        contentDescription = stringResource(R.string.nav_home)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_home)) }
                            )
                            NavigationRailItem(
                                selected = state.currentScreen == AppScreen.SavedBills,
                                onClick = { viewModel.navigateToSavedBills() },
                                icon = {
                                    Icon(
                                        imageVector = if (state.currentScreen == AppScreen.SavedBills) {
                                            Icons.Filled.ReceiptLong
                                        } else {
                                            Icons.Outlined.ReceiptLong
                                        },
                                        contentDescription = stringResource(R.string.nav_bills)
                                    )
                                },
                                label = { Text(stringResource(R.string.nav_bills)) }
                            )
                        }
                    }

                    when (state.currentScreen) {
                        AppScreen.Home -> HomeScreen(
                            bills = state.bills,
                            onNewBill = { viewModel.startNewBill() },
                            onEditBills = { viewModel.navigateToSavedBills() },
                            onOpenBill = { viewModel.openBill(it) },
                            modifier = Modifier.weight(1f)
                        )

                        AppScreen.SavedBills -> SavedBillsScreen(
                            bills = state.bills,
                            searchQuery = state.searchQuery,
                            statusFilter = state.statusFilter,
                            onSearchChange = { viewModel.updateSearchQuery(it) },
                            onStatusFilterChange = { viewModel.updateStatusFilter(it) },
                            onNewBill = { viewModel.startNewBill() },
                            onOpenBill = { viewModel.openBill(it) },
                            onDuplicateBill = { viewModel.duplicateAndOpenBill(it) },
                            onDeleteBill = { viewModel.deleteBill(it) },
                            onNavigateBack = { viewModel.navigateToHome() },
                            modifier = Modifier.weight(1f)
                        )

                        AppScreen.Workspace -> {
                            val activeBill = state.activeBill
                            val activeSummary = state.activeSummary
                            if (activeBill != null && activeSummary != null) {
                                BillWorkspaceScreen(
                                    bill = activeBill,
                                    summary = activeSummary,
                                    currentStep = state.workspaceStep,
                                    onStepSelected = { viewModel.setWorkspaceStep(it) },
                                    onRestaurantNameChange = { viewModel.updateRestaurantName(it) },
                                    onNotesChange = { viewModel.updateNotes(it) },
                                    onSetParticipantCount = { viewModel.setParticipantCount(it) },
                                    onAddParticipant = { viewModel.addParticipant() },
                                    onUpdateParticipantName = { id, name ->
                                        viewModel.updateParticipantName(id, name)
                                    },
                                    onRemoveParticipant = { viewModel.removeParticipant(it) },
                                    onAddItem = { pid, name, qty, price ->
                                        viewModel.addOrderItem(pid, name, qty, price)
                                    },
                                    onUpdateQuantity = { itemId, qty ->
                                        viewModel.updateOrderItemQuantity(itemId, qty)
                                    },
                                    onRemoveItem = { viewModel.removeOrderItem(it) },
                                    onSetSharedPrice = { key, price ->
                                        viewModel.setSharedItemPrice(key, price)
                                    },
                                    onSetPriceOverride = { itemId, price ->
                                        viewModel.setOrderItemPriceOverride(itemId, price)
                                    },
                                    onActualFinalAmountChange = {
                                        viewModel.updateActualFinalAmount(it)
                                    },
                                    onManualGstChange = { viewModel.updateManualGst(it) },
                                    onConfirmedChargeTypeChange = {
                                        viewModel.updateConfirmedChargeType(it)
                                    },
                                    onCustomChargeLabelChange = {
                                        viewModel.updateCustomChargeLabel(it)
                                    },
                                    onSplitMethodChange = { viewModel.updateSplitMethod(it) },
                                    onMarkFinalized = {
                                        viewModel.markBillStatus(BillStatus.FINALIZED)
                                    },
                                    onOpenParticipantInvoice = {
                                        viewModel.openIndividualInvoice(it)
                                    },
                                    onCopySummary = {
                                        val text = BillShareFormatter.formatFullBillSummaryText(
                                            activeBill,
                                            activeSummary
                                        )
                                        copyToClipboard("split-that summary", text)
                                    },
                                    onShareSummary = {
                                        val text = BillShareFormatter.formatFullBillSummaryText(
                                            activeBill,
                                            activeSummary
                                        )
                                        shareText("split-that Bill Summary", text)
                                    },
                                    onNavigateBack = { viewModel.navigateBackFromWorkspace() },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Individual Invoice Modal Bottom Sheet
            val activeBill = state.activeBill
            val activeSummary = state.activeSummary
            val selectedId = state.selectedInvoiceParticipantId
            if (activeBill != null && activeSummary != null && selectedId != null) {
                val invoice = activeSummary.participantInvoices.firstOrNull {
                    it.participantId == selectedId
                }
                if (invoice != null) {
                    IndividualInvoiceSheet(
                        invoice = invoice,
                        summary = activeSummary,
                        onDismiss = { viewModel.closeIndividualInvoice() },
                        onCopyInvoice = {
                            val text = BillShareFormatter.formatIndividualInvoiceText(
                                activeBill,
                                invoice,
                                activeSummary
                            )
                            copyToClipboard("${invoice.participantName}'s invoice", text)
                        },
                        onShareInvoice = {
                            val text = BillShareFormatter.formatIndividualInvoiceText(
                                activeBill,
                                invoice,
                                activeSummary
                            )
                            shareText("Invoice for ${invoice.participantName}", text)
                        }
                    )
                }
            }
        }
    }
}
