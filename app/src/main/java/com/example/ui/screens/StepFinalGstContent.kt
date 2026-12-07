package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.logic.MoneyUtils
import com.example.domain.model.Bill
import com.example.domain.model.BillStatus
import com.example.domain.model.BillSummary
import com.example.domain.model.ChargeSplitMethod
import com.example.domain.model.ChargeType
import com.example.ui.theme.AmberContainerDark
import com.example.ui.theme.AmberWarning
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.OnAmberContainerDark
import kotlin.math.abs

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StepFinalGstContent(
    bill: Bill,
    summary: BillSummary,
    onActualFinalAmountChange: (Long?) -> Unit,
    onManualGstChange: (Long?) -> Unit,
    onConfirmedChargeTypeChange: (ChargeType) -> Unit,
    onCustomChargeLabelChange: (String) -> Unit,
    onSplitMethodChange: (ChargeSplitMethod) -> Unit,
    onMarkFinalized: () -> Unit,
    onOpenParticipantInvoice: (String) -> Unit,
    onCopySummary: () -> Unit,
    onShareSummary: () -> Unit,
    onBack: () -> Unit
) {
    var actualAmountText by remember(bill.id) {
        mutableStateOf(MoneyUtils.paiseToInputString(bill.charges.actualFinalAmountPaise))
    }
    var manualGstText by remember(bill.id) {
        mutableStateOf(MoneyUtils.paiseToInputString(bill.charges.manualGstPaise))
    }
    var copiedFeedback by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Invoice Entry & GST Reconciliation Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ReceiptLong,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary
                        )
                        Text(
                            text = stringResource(R.string.final_invoice_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (bill.status == BillStatus.FINALIZED) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = stringResource(R.string.finalized_badge),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = onMarkFinalized,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("mark_finalized_button")
                        ) {
                            Icon(Icons.Filled.TaskAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.mark_finalized),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.final_invoice_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = actualAmountText,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            actualAmountText = raw
                            onActualFinalAmountChange(MoneyUtils.rupeesToPaise(raw))
                        }
                    },
                    label = { Text(stringResource(R.string.actual_final_amount_label)) },
                    placeholder = {
                        Text("Food subtotal: ${MoneyUtils.formatInr(summary.foodSubtotalPaise)}")
                    },
                    prefix = { Text("₹") },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("actual_final_amount_input")
                )

                OutlinedTextField(
                    value = manualGstText,
                    onValueChange = { raw ->
                        if (raw.isEmpty() || raw.matches(Regex("^\\d*\\.?\\d{0,2}$"))) {
                            manualGstText = raw
                            onManualGstChange(MoneyUtils.rupeesToPaise(raw))
                        }
                    },
                    label = { Text(stringResource(R.string.manual_gst_label)) },
                    placeholder = { Text("Leave blank to auto-detect difference") },
                    prefix = { Text("₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_gst_input")
                )

                // Explicit Charge Confirmation & Distribution Strategy Panel
                if (summary.totalAdditionalChargesPaise != 0L) {
                    val containerBg = if (summary.isChargeConfirmed) {
                        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.45f)
                    } else {
                        AmberContainerDark.copy(alpha = 0.8f)
                    }
                    val borderTint = if (summary.isChargeConfirmed) {
                        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                    } else {
                        AmberWarning.copy(alpha = 0.55f)
                    }

                    Surface(
                        color = containerBg,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, borderTint),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = if (summary.isChargeConfirmed) {
                                        Icons.Filled.CheckCircle
                                    } else {
                                        Icons.Outlined.WarningAmber
                                    },
                                    contentDescription = null,
                                    tint = if (summary.isChargeConfirmed) {
                                        MaterialTheme.colorScheme.tertiary
                                    } else {
                                        AmberWarning
                                    },
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Difference: ${MoneyUtils.formatInr(summary.totalAdditionalChargesPaise, alwaysShowDecimals = true)}",
                                    style = MaterialTheme.typography.titleSmall.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (summary.isChargeConfirmed) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        OnAmberContainerDark
                                    }
                                )
                            }

                            Text(
                                text = if (summary.isChargeConfirmed) {
                                    "Confirmed as: ${summary.chargeLabel}"
                                } else {
                                    stringResource(R.string.confirm_charge_prompt)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = if (summary.isChargeConfirmed) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    OnAmberContainerDark
                                }
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                listOf(
                                    ChargeType.GST to "GST",
                                    ChargeType.SERVICE_CHARGE to "Service Charge",
                                    ChargeType.PACKAGING_DELIVERY to "Delivery / Packaging",
                                    ChargeType.OTHER to "Other"
                                ).forEach { (type, label) ->
                                    FilterChip(
                                        selected = bill.charges.confirmedChargeType == type,
                                        onClick = { onConfirmedChargeTypeChange(type) },
                                        label = { Text(label) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                                        ),
                                        modifier = Modifier.testTag("charge_type_${type.name}")
                                    )
                                }
                            }

                            if (bill.charges.confirmedChargeType == ChargeType.OTHER) {
                                OutlinedTextField(
                                    value = bill.charges.customChargeLabel,
                                    onValueChange = onCustomChargeLabelChange,
                                    label = { Text("Custom Charge Label") },
                                    placeholder = { Text("e.g. Tip, Cover Charge") },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.small,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                            Text(
                                text = stringResource(R.string.split_method_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = bill.charges.splitMethod == ChargeSplitMethod.EQUAL,
                                    onClick = { onSplitMethodChange(ChargeSplitMethod.EQUAL) },
                                    label = { Text(stringResource(R.string.split_equal)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("split_method_equal")
                                )
                                FilterChip(
                                    selected = bill.charges.splitMethod == ChargeSplitMethod.PROPORTIONAL,
                                    onClick = { onSplitMethodChange(ChargeSplitMethod.PROPORTIONAL) },
                                    label = { Text(stringResource(R.string.split_proportional)) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                                    ),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("split_method_proportional")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Restaurant Bill Summary 2x2 Metrics
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    label = "Food Subtotal",
                    value = MoneyUtils.formatInr(summary.foodSubtotalPaise, alwaysShowDecimals = true),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "GST",
                    value = MoneyUtils.formatInr(summary.gstPaise, alwaysShowDecimals = true),
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SummaryStatTile(
                    label = if (summary.isChargeConfirmed) summary.chargeLabel else "Unconfirmed",
                    value = MoneyUtils.formatInr(summary.otherChargesPaise, alwaysShowDecimals = true),
                    modifier = Modifier.weight(1f)
                )
                SummaryStatTile(
                    label = "Final Total",
                    value = MoneyUtils.formatInr(summary.effectiveFinalAmountPaise, alwaysShowDecimals = true),
                    highlighted = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Individual Payment Summary Card
        Card(
            shape = MaterialTheme.shapes.large,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.individual_payments_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(R.string.individual_payments_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                summary.participantInvoices.forEach { inv ->
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = MaterialTheme.shapes.medium,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable { onOpenParticipantInvoice(inv.participantId) }
                            .testTag("participant_payment_card_${inv.participantName}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = inv.participantName,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                val extraStr = if (inv.totalAdditionalSharePaise != 0L) {
                                    " + Charges ${MoneyUtils.formatInr(inv.totalAdditionalSharePaise, alwaysShowDecimals = true)}"
                                } else {
                                    ""
                                }
                                Text(
                                    text = "Food ${MoneyUtils.formatInr(inv.foodSubtotalPaise)}$extraStr",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                if (abs(inv.roundingAdjustmentPaise) >= 0.01) {
                                    Text(
                                        text = "Includes ₹0.01 rounding reconciliation",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = MoneyUtils.formatInr(inv.finalPayablePaise, alwaysShowDecimals = true),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = "Open ${inv.participantName}'s invoice",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Exact Sum Verification Bar
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sum: ${MoneyUtils.formatInr(summary.sumOfIndividualPayablesPaise, alwaysShowDecimals = true)}",
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onTertiaryContainer
                        )
                        Text(
                            text = if (summary.reconciledExactly) {
                                "✓ ${stringResource(R.string.reconciliation_exact)}"
                            } else {
                                "Add participants"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }

                // Copy & Share Actions
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            onCopySummary()
                            copiedFeedback = true
                        },
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("copy_full_summary_button")
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            if (copiedFeedback) stringResource(R.string.copied)
                            else stringResource(R.string.copy_summary)
                        )
                    }

                    Button(
                        onClick = onShareSummary,
                        shape = MaterialTheme.shapes.small,
                        contentPadding = PaddingValues(vertical = 12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_full_summary_button")
                    ) {
                        Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.share_summary))
                    }
                }
            }
        }

        OutlinedButton(
            onClick = onBack,
            shape = MaterialTheme.shapes.medium,
            contentPadding = PaddingValues(vertical = 14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Back to Consolidated Order & Prices")
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun SummaryStatTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlighted: Boolean = false
) {
    Surface(
        color = if (highlighted) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(
            width = 1.dp,
            color = if (highlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (highlighted) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
    }
}
