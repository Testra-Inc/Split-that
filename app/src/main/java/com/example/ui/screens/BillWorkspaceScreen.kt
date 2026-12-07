package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.domain.model.BillSummary
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import com.example.ui.WorkspaceStep

@Composable
fun BillWorkspaceScreen(
    bill: Bill,
    summary: BillSummary,
    currentStep: WorkspaceStep,
    onStepSelected: (WorkspaceStep) -> Unit,
    onRestaurantNameChange: (String) -> Unit,
    onNotesChange: (String) -> Unit,
    onSetParticipantCount: (Int) -> Unit,
    onAddParticipant: () -> Unit,
    onUpdateParticipantName: (String, String) -> Unit,
    onRemoveParticipant: (String) -> Unit,
    onAddItem: (String, String, Int, Long?) -> Unit,
    onUpdateQuantity: (String, Int) -> Unit,
    onRemoveItem: (String) -> Unit,
    onSetSharedPrice: (String, Long?) -> Unit,
    onSetPriceOverride: (String, Long?) -> Unit,
    onActualFinalAmountChange: (Long?) -> Unit,
    onManualGstChange: (Long?) -> Unit,
    onConfirmedChargeTypeChange: (ChargeType) -> Unit,
    onCustomChargeLabelChange: (String) -> Unit,
    onSplitMethodChange: (ChargeSplitMethod) -> Unit,
    onMarkFinalized: () -> Unit,
    onOpenParticipantInvoice: (String) -> Unit,
    onCopySummary: () -> Unit,
    onShareSummary: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onNavigateBack)

    val steps = listOf(
        WorkspaceStep.PEOPLE to stringResource(R.string.step_people),
        WorkspaceStep.ORDERS to stringResource(R.string.step_orders),
        WorkspaceStep.CONSOLIDATED_PRICING to stringResource(R.string.step_pricing),
        WorkspaceStep.FINAL_GST to stringResource(R.string.step_summary)
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 4-Step Progress Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                steps.forEach { (step, label) ->
                    val enabled = when (step) {
                        WorkspaceStep.PEOPLE -> true
                        WorkspaceStep.ORDERS -> bill.participants.isNotEmpty()
                        WorkspaceStep.CONSOLIDATED_PRICING,
                        WorkspaceStep.FINAL_GST -> bill.participants.isNotEmpty() && bill.items.isNotEmpty()
                    }
                    val selected = step == currentStep

                    Surface(
                        color = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.surface
                        },
                        shape = RoundedCornerShape(12.dp),
                        border = if (selected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .weight(1f)
                            .alpha(if (enabled) 1f else 0.42f)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(enabled = enabled) { onStepSelected(step) }
                            .testTag("workspace_step_${step.index}")
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = if (selected) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 11.dp, horizontal = 4.dp)
                        )
                    }
                }
            }

            when (currentStep) {
                WorkspaceStep.PEOPLE -> StepPeopleContent(
                    bill = bill,
                    onRestaurantNameChange = onRestaurantNameChange,
                    onNotesChange = onNotesChange,
                    onSetParticipantCount = onSetParticipantCount,
                    onAddParticipant = onAddParticipant,
                    onUpdateParticipantName = onUpdateParticipantName,
                    onRemoveParticipant = onRemoveParticipant,
                    onNext = { onStepSelected(WorkspaceStep.ORDERS) }
                )

                WorkspaceStep.ORDERS -> StepOrdersContent(
                    bill = bill,
                    onAddItem = onAddItem,
                    onUpdateQuantity = onUpdateQuantity,
                    onRemoveItem = onRemoveItem,
                    onBack = { onStepSelected(WorkspaceStep.PEOPLE) },
                    onNext = { onStepSelected(WorkspaceStep.CONSOLIDATED_PRICING) }
                )

                WorkspaceStep.CONSOLIDATED_PRICING -> StepConsolidatedPricingContent(
                    summary = summary,
                    onSetSharedPrice = onSetSharedPrice,
                    onSetPriceOverride = onSetPriceOverride,
                    onBack = { onStepSelected(WorkspaceStep.ORDERS) },
                    onNext = { onStepSelected(WorkspaceStep.FINAL_GST) }
                )

                WorkspaceStep.FINAL_GST -> StepFinalGstContent(
                    bill = bill,
                    summary = summary,
                    onActualFinalAmountChange = onActualFinalAmountChange,
                    onManualGstChange = onManualGstChange,
                    onConfirmedChargeTypeChange = onConfirmedChargeTypeChange,
                    onCustomChargeLabelChange = onCustomChargeLabelChange,
                    onSplitMethodChange = onSplitMethodChange,
                    onMarkFinalized = onMarkFinalized,
                    onOpenParticipantInvoice = onOpenParticipantInvoice,
                    onCopySummary = onCopySummary,
                    onShareSummary = onShareSummary,
                    onBack = { onStepSelected(WorkspaceStep.CONSOLIDATED_PRICING) }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
