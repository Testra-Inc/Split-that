package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.repository.BillRepository
import com.example.data.repository.ThemePreferencesRepository
import com.example.domain.logic.BillCalculator
import com.example.domain.logic.BillMutations
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.domain.model.BillSummary
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Home : AppScreen
    data object SavedBills : AppScreen
    data object Workspace : AppScreen
}

enum class WorkspaceStep(val index: Int) {
    PEOPLE(0),
    ORDERS(1),
    CONSOLIDATED_PRICING(2),
    FINAL_GST(3)
}

data class SplitThatUiState(
    val currentScreen: AppScreen = AppScreen.Home,
    val previousScreen: AppScreen = AppScreen.Home,
    val bills: List<Bill> = emptyList(),
    val activeBill: Bill? = null,
    val activeSummary: BillSummary? = null,
    val workspaceStep: WorkspaceStep = WorkspaceStep.PEOPLE,
    val selectedInvoiceParticipantId: String? = null,
    val isDarkMode: Boolean = true,
    val searchQuery: String = "",
    val statusFilter: BillStatus? = null,
    val saveBannerVisible: Boolean = false
)

class SplitThatViewModel(
    private val billRepository: BillRepository,
    private val themePreferences: ThemePreferencesRepository
) : ViewModel() {

    private val _currentScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    private val _previousScreen = MutableStateFlow<AppScreen>(AppScreen.Home)
    private val _activeBill = MutableStateFlow<Bill?>(null)
    private val _workspaceStep = MutableStateFlow(WorkspaceStep.PEOPLE)
    private val _selectedInvoiceParticipantId = MutableStateFlow<String?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _statusFilter = MutableStateFlow<BillStatus?>(null)
    private val _saveBannerVisible = MutableStateFlow(false)

    private val billsFlow = billRepository.observeBills()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val darkModeFlow = themePreferences.isDarkMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), true)

    val uiState: StateFlow<SplitThatUiState> = combine(
        combine(_currentScreen, _previousScreen, billsFlow, _activeBill, _workspaceStep) {
                screen, prev, bills, active, step ->
            BaseState(screen, prev, bills, active, step)
        },
        combine(_selectedInvoiceParticipantId, darkModeFlow, _searchQuery, _statusFilter, _saveBannerVisible) {
                selectedId, isDark, query, filter, saved ->
            MetaState(selectedId, isDark, query, filter, saved)
        }
    ) { base, meta ->
        SplitThatUiState(
            currentScreen = base.screen,
            previousScreen = base.previousScreen,
            bills = base.bills,
            activeBill = base.activeBill,
            activeSummary = base.activeBill?.let { BillCalculator.calculateBillSummary(it) },
            workspaceStep = base.workspaceStep,
            selectedInvoiceParticipantId = meta.selectedInvoiceParticipantId,
            isDarkMode = meta.isDarkMode,
            searchQuery = meta.searchQuery,
            statusFilter = meta.statusFilter,
            saveBannerVisible = meta.saveBannerVisible
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SplitThatUiState()
    )

    private data class BaseState(
        val screen: AppScreen,
        val previousScreen: AppScreen,
        val bills: List<Bill>,
        val activeBill: Bill?,
        val workspaceStep: WorkspaceStep
    )

    private data class MetaState(
        val selectedInvoiceParticipantId: String?,
        val isDarkMode: Boolean,
        val searchQuery: String,
        val statusFilter: BillStatus?,
        val saveBannerVisible: Boolean
    )

    fun toggleTheme() {
        viewModelScope.launch {
            themePreferences.toggleTheme(darkModeFlow.value)
        }
    }

    fun navigateToHome() {
        _selectedInvoiceParticipantId.value = null
        _currentScreen.value = AppScreen.Home
    }

    fun navigateToSavedBills() {
        _selectedInvoiceParticipantId.value = null
        _currentScreen.value = AppScreen.SavedBills
    }

    fun navigateBackFromWorkspace() {
        _selectedInvoiceParticipantId.value = null
        val target = if (_previousScreen.value == AppScreen.SavedBills) {
            AppScreen.SavedBills
        } else {
            AppScreen.Home
        }
        _currentScreen.value = target
    }

    fun startNewBill() {
        val fresh = BillMutations.createEmptyBill()
        _previousScreen.value = _currentScreen.value
        _activeBill.value = fresh
        _workspaceStep.value = WorkspaceStep.PEOPLE
        _selectedInvoiceParticipantId.value = null
        _currentScreen.value = AppScreen.Workspace
        persistBill(fresh)
    }

    fun openBill(bill: Bill) {
        _previousScreen.value = _currentScreen.value
        _activeBill.value = bill
        _workspaceStep.value = when {
            bill.participants.isEmpty() -> WorkspaceStep.PEOPLE
            bill.items.isEmpty() -> WorkspaceStep.ORDERS
            bill.status == BillStatus.FINALIZED || bill.charges.actualFinalAmountPaise != null ->
                WorkspaceStep.FINAL_GST
            else -> WorkspaceStep.CONSOLIDATED_PRICING
        }
        _selectedInvoiceParticipantId.value = null
        _currentScreen.value = AppScreen.Workspace
    }

    fun duplicateAndOpenBill(source: Bill) {
        val copy = BillMutations.duplicateBill(source)
        _previousScreen.value = AppScreen.SavedBills
        _activeBill.value = copy
        _workspaceStep.value = if (copy.items.isNotEmpty()) {
            WorkspaceStep.CONSOLIDATED_PRICING
        } else {
            WorkspaceStep.PEOPLE
        }
        _currentScreen.value = AppScreen.Workspace
        persistBill(copy)
    }

    fun deleteBill(billId: String) {
        viewModelScope.launch {
            billRepository.deleteBill(billId)
            if (_activeBill.value?.id == billId) {
                _activeBill.value = null
                _currentScreen.value = AppScreen.SavedBills
            }
        }
    }

    fun setWorkspaceStep(step: WorkspaceStep) {
        _workspaceStep.value = step
    }

    fun openIndividualInvoice(participantId: String) {
        _selectedInvoiceParticipantId.value = participantId
    }

    fun closeIndividualInvoice() {
        _selectedInvoiceParticipantId.value = null
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun updateStatusFilter(status: BillStatus?) {
        _statusFilter.value = status
    }

    fun manualSave() {
        val current = _activeBill.value ?: return
        persistBill(current)
        _saveBannerVisible.value = true
        viewModelScope.launch {
            kotlinx.coroutines.delay(1800)
            _saveBannerVisible.value = false
        }
    }

    // --- Bill Mutation Actions ---

    fun updateRestaurantName(name: String) {
        mutateActiveBill { BillMutations.updateBillMeta(it, restaurantName = name) }
    }

    fun updateNotes(notes: String) {
        mutateActiveBill { BillMutations.updateBillMeta(it, notes = notes) }
    }

    fun markBillStatus(status: BillStatus) {
        mutateActiveBill { BillMutations.updateBillMeta(it, status = status) }
    }

    fun setParticipantCount(count: Int) {
        mutateActiveBill { BillMutations.setParticipantCount(it, count) }
    }

    fun addParticipant(name: String? = null) {
        mutateActiveBill { BillMutations.addParticipant(it, name) }
    }

    fun updateParticipantName(participantId: String, name: String) {
        mutateActiveBill { BillMutations.updateParticipantName(it, participantId, name) }
    }

    fun removeParticipant(participantId: String) {
        mutateActiveBill { BillMutations.removeParticipant(it, participantId) }
    }

    fun addOrderItem(participantId: String, name: String, quantity: Int, unitPricePaise: Long?) {
        mutateActiveBill {
            BillMutations.addOrderItem(it, participantId, name, quantity, unitPricePaise)
        }
    }

    fun updateOrderItemQuantity(orderItemId: String, quantity: Int) {
        mutateActiveBill { BillMutations.updateOrderItemQuantity(it, orderItemId, quantity) }
    }

    fun removeOrderItem(orderItemId: String) {
        mutateActiveBill { BillMutations.removeOrderItem(it, orderItemId) }
    }

    fun setSharedItemPrice(normalizedKey: String, unitPricePaise: Long?) {
        mutateActiveBill { BillMutations.setSharedItemPrice(it, normalizedKey, unitPricePaise) }
    }

    fun setOrderItemPriceOverride(orderItemId: String, overrideUnitPricePaise: Long?) {
        mutateActiveBill {
            BillMutations.setOrderItemPriceOverride(it, orderItemId, overrideUnitPricePaise)
        }
    }

    fun updateActualFinalAmount(paise: Long?) {
        mutateActiveBill { BillMutations.updateBillCharges(it, actualFinalAmountPaise = paise) }
    }

    fun updateManualGst(paise: Long?) {
        mutateActiveBill { BillMutations.updateBillCharges(it, manualGstPaise = paise) }
    }

    fun updateConfirmedChargeType(chargeType: ChargeType) {
        mutateActiveBill { BillMutations.updateBillCharges(it, confirmedChargeType = chargeType) }
    }

    fun updateCustomChargeLabel(label: String) {
        mutateActiveBill { BillMutations.updateBillCharges(it, customChargeLabel = label) }
    }

    fun updateSplitMethod(method: ChargeSplitMethod) {
        mutateActiveBill { BillMutations.updateBillCharges(it, splitMethod = method) }
    }

    private fun mutateActiveBill(transform: (Bill) -> Bill) {
        val current = _activeBill.value ?: return
        val updated = transform(current)
        if (updated != current) {
            _activeBill.value = updated
            persistBill(updated)
        }
    }

    private fun persistBill(bill: Bill) {
        viewModelScope.launch {
            billRepository.saveBill(bill)
        }
    }

    class Factory(
        private val billRepository: BillRepository,
        private val themePreferences: ThemePreferencesRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SplitThatViewModel(billRepository, themePreferences) as T
        }
    }
}
