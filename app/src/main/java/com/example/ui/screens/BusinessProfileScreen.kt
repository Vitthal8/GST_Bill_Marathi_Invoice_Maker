package com.example.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.BusinessProfile
import com.example.data.Locales
import com.example.data.States
import com.example.ui.AppViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessProfileScreen(
    viewModel: AppViewModel,
    onSaveSuccess: () -> Unit,
    onBackClick: (() -> Unit)? = null
) {
    val lang by viewModel.selectedLanguage.collectAsState()
    val existingProfile by viewModel.businessProfile.collectAsState()

    var name by remember { mutableStateOf("") }
    var gstin by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var stateCode by remember { mutableStateOf("27") } // Default Maharashtra
    var phone by remember { mutableStateOf("") }
    
    var stateDropdownExpanded by remember { mutableStateOf(false) }

    // Pre-populate fields if profile already exists
    LaunchedEffect(existingProfile) {
        existingProfile?.let {
            name = it.name
            gstin = it.gstin
            address = it.address
            stateCode = it.stateCode
            phone = it.phone
        }
    }

    val selectedStateName = remember(stateCode) {
        States.getNameByCode(stateCode)
    }

    val scrollState = rememberScrollState()
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(Locales.get("edit_profile", lang), fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    if (existingProfile != null && onBackClick != null) {
                        IconButton(onClick = onBackClick) {
                            Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = MaterialTheme.colorScheme.primary)
                        }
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
                .verticalScroll(scrollState)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(
                imageVector = Icons.Default.Business,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(72.dp)
            )

            Text(
                text = Locales.get("profile_setup", lang),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.secondary
            )

            // Business Name
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(Locales.get("business_name", lang) + " *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_name_input"),
                singleLine = true
            )

            // GSTIN
            OutlinedTextField(
                value = gstin,
                onValueChange = { gstin = it },
                label = { Text(Locales.get("gstin", lang) + " *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_gstin_input"),
                singleLine = true,
                placeholder = { Text("E.g., 27AAAAA1111A1Z1") }
            )

            // Phone
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it },
                label = { Text(Locales.get("phone", lang) + " *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("business_phone_input"),
                singleLine = true
            )

            // State Selector Dropdown
            ExposedDropdownMenuBox(
                expanded = stateDropdownExpanded,
                onExpandedChange = { stateDropdownExpanded = !stateDropdownExpanded }
            ) {
                OutlinedTextField(
                    readOnly = true,
                    value = "$selectedStateName ($stateCode)",
                    onValueChange = {},
                    label = { Text(Locales.get("state", lang) + " *") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = stateDropdownExpanded) },
                    colors = ExposedDropdownMenuDefaults.outlinedTextFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor()
                        .testTag("business_state_select")
                )
                ExposedDropdownMenu(
                    expanded = stateDropdownExpanded,
                    onDismissRequest = { stateDropdownExpanded = false }
                ) {
                    States.list.forEach { state ->
                        DropdownMenuItem(
                            text = { Text("${state.name} (${state.code})") },
                            onClick = {
                                stateCode = state.code
                                stateDropdownExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            // Address
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(Locales.get("address", lang) + " *") },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(100.dp)
                    .testTag("business_address_input"),
                maxLines = 4
            )

            Spacer(modifier = Modifier.weight(1f))

            Button(
                onClick = {
                    keyboardController?.hide()
                    viewModel.saveProfile(
                        name = name,
                        gstin = gstin,
                        address = address,
                        stateCode = stateCode,
                        stateName = selectedStateName,
                        phone = phone,
                        onSuccess = onSaveSuccess
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_profile_button"),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Icon(Icons.Default.Save, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(Locales.get("save", lang), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}
