package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.*
import com.example.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateInvoiceScreen(
    viewModel: AppViewModel,
    onInvoiceSaved: (Long) -> Unit,
    onBackClick: () -> Unit
) {
    val lang by viewModel.selectedLanguage.collectAsState()
    val isPremium by viewModel.isPremium.collectAsState()
    val businessProfile by viewModel.businessProfile.collectAsState()
    val allClients by viewModel.allClients.collectAsState()
    val suggestions by viewModel.itemSuggestions.collectAsState()

    // Screen State bindings from ViewModel
    val invoiceNo by viewModel.invoiceNumber.collectAsState()
    val selectedClient by viewModel.selectedClient.collectAsState()
    val draftItems by viewModel.draftItems.collectAsState()
    val gstRate by viewModel.gstRate.collectAsState()

    val subtotal by viewModel.subtotal.collectAsState()
    val cgstAmount by viewModel.cgstAmount.collectAsState()
    val sgstAmount by viewModel.sgstAmount.collectAsState()
    val igstAmount by viewModel.igstAmount.collectAsState()
    val totalAmount by viewModel.totalAmount.collectAsState()

    // Form inputs for Line Items
    val draftItemName by viewModel.itemDraftName.collectAsState()
    val draftItemQty by viewModel.itemDraftQty.collectAsState()
    val draftItemRate by viewModel.itemDraftRate.collectAsState()
    val draftItemHsn by viewModel.itemDraftHsn.collectAsState()

    // UI state toggles
    var showAddClientDialog by remember { mutableStateOf(false) }
    var clientSearchExpanded by remember { mutableStateOf(false) }
    var clientSearchQuery by remember { mutableStateOf("") }
    
    var paymentStatus by remember { mutableStateOf("PAID") } // PAID, UNPAID, PARTIAL
    var amountPaidInput by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    // Handle initial generation on entry
    LaunchedEffect(Unit) {
        viewModel.generateNewInvoiceNumber()
    }

    // Live update paid amount based on payment status selection
    LaunchedEffect(paymentStatus, totalAmount) {
        when (paymentStatus) {
            "PAID" -> amountPaidInput = String.format("%.2f", totalAmount)
            "UNPAID" -> amountPaidInput = "0.00"
            "PARTIAL" -> {
                if (amountPaidInput.toDoubleOrNull() == totalAmount || amountPaidInput.toDoubleOrNull() == 0.0) {
                    amountPaidInput = String.format("%.2f", totalAmount / 2.0)
                }
            }
        }
    }

    val filteredClients = remember(allClients, clientSearchQuery) {
        allClients.filter {
            it.name.contains(clientSearchQuery, ignoreCase = true) || 
            it.phone.contains(clientSearchQuery, ignoreCase = true)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Locales.get("add_invoice", lang), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                )
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            
            // 1. Invoice Number (Editable)
            OutlinedTextField(
                value = invoiceNo,
                onValueChange = { viewModel.updateInvoiceNumber(it) },
                label = { Text(Locales.get("invoice_no", lang)) },
                leadingIcon = { Icon(Icons.Default.Tag, contentDescription = null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invoice_number_input"),
                singleLine = true
            )

            // 2. Client Selection Area
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Locales.get("client_details", lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    if (selectedClient == null) {
                        // Dropdown Search trigger
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = clientSearchQuery,
                                onValueChange = {
                                    clientSearchQuery = it
                                    clientSearchExpanded = true
                                },
                                label = { Text(Locales.get("search_client", lang)) },
                                leadingIcon = { Icon(Icons.Default.PersonSearch, contentDescription = null) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("client_search_input"),
                                singleLine = true
                            )
                            
                            Button(
                                onClick = { showAddClientDialog = true },
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("quick_add_client_button"),
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                            }
                        }

                        // Client search drop down list
                        if (clientSearchExpanded && clientSearchQuery.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 200.dp)) {
                                    if (filteredClients.isEmpty()) {
                                        item {
                                            Text(
                                                text = Locales.get("empty_clients", lang),
                                                modifier = Modifier.padding(16.dp),
                                                style = MaterialTheme.typography.bodyMedium
                                            )
                                        }
                                    } else {
                                        itemsIndexed(filteredClients) { _, client ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable {
                                                        viewModel.selectClient(client)
                                                        clientSearchExpanded = false
                                                        clientSearchQuery = ""
                                                        focusManager.clearFocus()
                                                    }
                                                    .padding(16.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column {
                                                    Text(client.name, fontWeight = FontWeight.Bold)
                                                    Text(client.phone, style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                                }
                                                Text(client.stateName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.secondary)
                                            }
                                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // Selected Client Panel
                        selectedClient?.let { client ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(client.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text("Phone: ${client.phone}", style = MaterialTheme.typography.bodyMedium)
                                    client.gstin?.let { Text("GSTIN: $it", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
                                    Text("Address: ${client.address}, ${client.stateName} (Code: ${client.stateCode})", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                IconButton(
                                    onClick = { viewModel.selectClient(null) },
                                    modifier = Modifier.testTag("remove_selected_client_button")
                                ) {
                                    Icon(Icons.Default.Close, contentDescription = "Remove Client", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }

            // 3. Line Items Draft Entry Form
            Card(
                modifier = Modifier.fillMaxWidth(),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Locales.get("add_item", lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    // Autocomplete Item Name Text Field
                    var suggestionsVisible by remember { mutableStateOf(false) }
                    val filteredSuggestions = remember(suggestions, draftItemName) {
                        suggestions.filter {
                            it.itemName.contains(draftItemName, ignoreCase = true) && 
                            it.itemName.lowercase() != draftItemName.lowercase().trim()
                        }
                    }

                    Box(modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = draftItemName,
                            onValueChange = {
                                viewModel.updateItemDraftFields(it, draftItemQty, draftItemRate, draftItemHsn)
                                suggestionsVisible = true
                            },
                            label = { Text(Locales.get("item_name", lang) + " *") },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("draft_item_name_input"),
                            singleLine = true
                        )

                        // Autocomplete suggestions popup
                        if (suggestionsVisible && draftItemName.isNotEmpty() && filteredSuggestions.isNotEmpty()) {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 60.dp)
                                    .heightIn(max = 150.dp),
                                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                    itemsIndexed(filteredSuggestions) { _, suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    viewModel.updateItemDraftFields(
                                                        name = suggestion.itemName,
                                                        qty = draftItemQty,
                                                        rate = suggestion.lastUsedRate.toString(),
                                                        hsn = draftItemHsn
                                                    )
                                                    suggestionsVisible = false
                                                    focusManager.clearFocus()
                                                }
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(suggestion.itemName, fontWeight = FontWeight.SemiBold)
                                            Text("Last: ₹ ${suggestion.lastUsedRate}", color = MaterialTheme.colorScheme.secondary)
                                        }
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                    }
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Quantity
                        OutlinedTextField(
                            value = draftItemQty,
                            onValueChange = { viewModel.updateItemDraftFields(draftItemName, it, draftItemRate, draftItemHsn) },
                            label = { Text(Locales.get("quantity", lang) + " *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("draft_item_qty_input"),
                            singleLine = true
                        )

                        // Rate
                        OutlinedTextField(
                            value = draftItemRate,
                            onValueChange = { viewModel.updateItemDraftFields(draftItemName, draftItemQty, it, draftItemHsn) },
                            label = { Text(Locales.get("rate", lang) + " *") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("draft_item_rate_input"),
                            singleLine = true
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // HSN
                        OutlinedTextField(
                            value = draftItemHsn,
                            onValueChange = { viewModel.updateItemDraftFields(draftItemName, draftItemQty, draftItemRate, it) },
                            label = { Text(Locales.get("hsn", lang)) },
                            modifier = Modifier
                                .weight(1.2f)
                                .testTag("draft_item_hsn_input"),
                            singleLine = true
                        )

                        // Add Button
                        Button(
                            onClick = {
                                viewModel.addDraftItem()
                                suggestionsVisible = false
                                keyboardController?.hide()
                                focusManager.clearFocus()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag("add_item_to_invoice_button")
                        ) {
                            Text(Locales.get("add_item", lang))
                        }
                    }
                }
            }

            // 4. Draft Items List Display
            if (draftItems.isNotEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Items added (${draftItems.size})",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider()

                        draftItems.forEachIndexed { index, item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, fontWeight = FontWeight.SemiBold)
                                    Text("${item.quantity} x ₹ ${item.rate} ${item.hsnCode?.let { "| HSN: $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("₹ ${item.amount}", fontWeight = FontWeight.Bold)
                                    IconButton(
                                        onClick = { viewModel.removeDraftItem(index) },
                                        modifier = Modifier.testTag("remove_draft_item_button_$index")
                                    ) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }
            }

            // 5. GST Rate Selector Area
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = Locales.get("gst_rate_select", lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        val rates = listOf(0.0, 5.0, 12.0, 18.0, 28.0)
                        rates.forEach { rate ->
                            val isSelected = gstRate == rate
                            ElevatedFilterChip(
                                selected = isSelected,
                                onClick = { viewModel.updateGstRate(rate) },
                                label = { Text("$rate%") },
                                modifier = Modifier.testTag("gst_rate_chip_$rate")
                            )
                        }
                    }
                }
            }

            // 6. GST Audit Comments and Calculations
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f))
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(Locales.get("subtotal", lang))
                        Text("₹ " + String.format("%.2f", subtotal))
                    }

                    // CGST/SGST vs IGST dynamic view based on state mismatch
                    if (businessProfile != null && selectedClient != null) {
                        val isSameState = businessProfile!!.stateCode == selectedClient!!.stateCode
                        if (isSameState) {
                            Text(
                                text = "(* ${Locales.get("gst_calc_same_state", lang)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${Locales.get("cgst", lang)} (${gstRate / 2}%)")
                                Text("₹ " + String.format("%.2f", cgstAmount))
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${Locales.get("sgst", lang)} (${gstRate / 2}%)")
                                Text("₹ " + String.format("%.2f", sgstAmount))
                            }
                        } else {
                            Text(
                                text = "(* ${Locales.get("gst_calc_diff_state", lang)})",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.secondary,
                                fontWeight = FontWeight.Bold
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("${Locales.get("igst", lang)} (${gstRate}%)")
                                Text("₹ " + String.format("%.2f", igstAmount))
                            }
                        }
                    } else {
                        Text(
                            text = "* Select client and setup profile to verify state codes and calculate GST.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.Red
                        )
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(Locales.get("total", lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("₹ " + String.format("%.2f", totalAmount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // 7. Payment Status Setup
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = Locales.get("paid_status", lang),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("PAID", "UNPAID", "PARTIAL").forEach { status ->
                            val isSelected = paymentStatus == status
                            val label = when (status) {
                                "PAID" -> Locales.get("paid", lang)
                                "UNPAID" -> Locales.get("unpaid", lang)
                                "PARTIAL" -> Locales.get("partial", lang)
                                else -> status
                            }
                            FilterChip(
                                selected = isSelected,
                                onClick = { paymentStatus = status },
                                label = { Text(label) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("payment_status_chip_$status")
                            )
                        }
                    }

                    if (paymentStatus == "PARTIAL") {
                        OutlinedTextField(
                            value = amountPaidInput,
                            onValueChange = { amountPaidInput = it },
                            label = { Text(Locales.get("amount_paid", lang)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("amount_paid_input"),
                            singleLine = true
                        )
                    }
                }
            }

            // Save Action Button
            Button(
                onClick = {
                    val finalPaidAmount = when (paymentStatus) {
                        "PAID" -> totalAmount
                        "UNPAID" -> 0.0
                        "PARTIAL" -> amountPaidInput.toDoubleOrNull() ?: 0.0
                        else -> 0.0
                    }
                    viewModel.saveInvoice(
                        status = paymentStatus,
                        amountPaid = finalPaidAmount,
                        onSuccess = onInvoiceSaved
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("generate_invoice_button"),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Icon(Icons.Default.ReceiptLong, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(Locales.get("generate_invoice", lang), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
        }
    }

    // 8. Client registration dialog
    if (showAddClientDialog) {
        AddClientDialog(
            lang = lang,
            onDismiss = { showAddClientDialog = false },
            onSave = { name, phone, gstin, address, code, sName ->
                viewModel.addNewClient(name, phone, gstin, address, code, sName) {
                    showAddClientDialog = false
                }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddClientDialog(
    lang: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("27") } // Maharashtra
    var dropdownExpanded by remember { mutableStateOf(false) }

    val stateName = remember(stateCode) {
        States.getNameByCode(stateCode)
    }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = Locales.get("add_client", lang),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(Locales.get("client_name", lang) + " *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_client_name"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(Locales.get("phone", lang) + " *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_client_phone"),
                    singleLine = true
                )

                OutlinedTextField(
                    value = gstin,
                    onValueChange = { gstin = it },
                    label = { Text(Locales.get("gstin", lang) + " (Optional)") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("dialog_client_gstin"),
                    singleLine = true
                )

                // State
                ExposedDropdownMenuBox(
                    expanded = dropdownExpanded,
                    onExpandedChange = { dropdownExpanded = !dropdownExpanded }
                ) {
                    OutlinedTextField(
                        readOnly = true,
                        value = "$stateName ($stateCode)",
                        onValueChange = {},
                        label = { Text(Locales.get("state", lang) + " *") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
                        colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .menuAnchor()
                            .testTag("dialog_client_state")
                    )
                    ExposedDropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        States.list.forEach { state ->
                            DropdownMenuItem(
                                text = { Text("${state.name} (${state.code})") },
                                onClick = {
                                    stateCode = state.code
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(Locales.get("address", lang) + " *") },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(80.dp)
                        .testTag("dialog_client_address"),
                    maxLines = 3
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(Locales.get("cancel", lang))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = {
                            onSave(name, phone, gstin, address, stateCode, stateName)
                        },
                        modifier = Modifier.testTag("dialog_client_save")
                    ) {
                        Text(Locales.get("save", lang))
                    }
                }
            }
        }
    }
}
