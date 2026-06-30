package com.example.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.*
import com.example.ui.AppViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InvoiceDetailScreen(
    invoiceId: Long,
    viewModel: AppViewModel,
    onBackClick: () -> Unit
) {
    val context = LocalContext.current
    val lang by viewModel.selectedLanguage.collectAsState()
    val scope = rememberCoroutineScope()

    val invoices by viewModel.invoices.collectAsState()
    val businessProfile by viewModel.businessProfile.collectAsState()

    // Find the specific invoice record in our reactive list
    val invoiceWithClient = remember(invoices, invoiceId) {
        invoices.find { it.id == invoiceId }
    }

    var invoiceItems by remember { mutableStateOf<List<InvoiceItem>>(emptyList()) }
    var isGeneratingPdf by remember { mutableStateOf(false) }

    // Load line items for this invoice
    LaunchedEffect(invoiceId) {
        viewModel.getItemsForInvoice(invoiceId).collect {
            invoiceItems = it
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(invoiceWithClient?.invoiceNumber ?: "Invoice Details", fontWeight = FontWeight.Bold) },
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
        if (invoiceWithClient == null) {
            Box(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val statusColor = when (invoiceWithClient.status) {
                "PAID" -> Color(0xFF388E3C)
                "UNPAID" -> Color(0xFFD32F2F)
                "PARTIAL" -> Color(0xFFF57C00)
                else -> MaterialTheme.colorScheme.outline
            }

            val statusText = when (invoiceWithClient.status) {
                "PAID" -> Locales.get("paid", lang)
                "UNPAID" -> Locales.get("unpaid", lang)
                "PARTIAL" -> Locales.get("partial", lang)
                else -> invoiceWithClient.status
            }

            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header summary Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = invoiceWithClient.invoiceNumber,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Box(
                                modifier = Modifier
                                    .background(statusColor.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = statusColor
                                )
                            }
                        }

                        Text(
                            text = "${Locales.get("invoice_date", lang)}: ${PdfGenerator.formatDate(invoiceWithClient.invoiceDate)}",
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                // Client Card
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = Locales.get("client_details", lang),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        HorizontalDivider()
                        Text(invoiceWithClient.clientName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        Text("Phone: ${invoiceWithClient.clientPhone}")
                        invoiceWithClient.clientGstin?.let { Text("GSTIN: $it", fontWeight = FontWeight.Bold) }
                        Text("Address: ${invoiceWithClient.clientAddress}, ${invoiceWithClient.clientStateName} (Code: ${invoiceWithClient.clientStateCode})", color = Color.Gray, style = MaterialTheme.typography.bodySmall)
                    }
                }

                // Line Items list Table
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Items List",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        HorizontalDivider()

                        invoiceItems.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.itemName, fontWeight = FontWeight.SemiBold)
                                    Text("${item.quantity} x ₹ ${item.rate} ${item.hsnCode?.let { "| HSN: $it" } ?: ""}", style = MaterialTheme.typography.bodySmall, color = Color.Gray)
                                }
                                Text("₹ " + String.format("%.2f", item.amount), fontWeight = FontWeight.Bold)
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                        }
                    }
                }

                // Tax Breakdown & Totals Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(Locales.get("subtotal", lang))
                            Text("₹ " + String.format("%.2f", invoiceWithClient.subtotal))
                        }

                        if (invoiceWithClient.cgstAmount > 0 || invoiceWithClient.sgstAmount > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(Locales.get("cgst", lang))
                                Text("₹ " + String.format("%.2f", invoiceWithClient.cgstAmount))
                            }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(Locales.get("sgst", lang))
                                Text("₹ " + String.format("%.2f", invoiceWithClient.sgstAmount))
                            }
                        }

                        if (invoiceWithClient.igstAmount > 0) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(Locales.get("igst", lang))
                                Text("₹ " + String.format("%.2f", invoiceWithClient.igstAmount))
                            }
                        }

                        HorizontalDivider()

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(Locales.get("total", lang), fontWeight = FontWeight.Bold)
                            Text(PdfGenerator.formatCurrency(invoiceWithClient.totalAmount), fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(Locales.get("amount_paid", lang))
                            Text("₹ " + String.format("%.2f", invoiceWithClient.amountPaid))
                        }

                        val balance = invoiceWithClient.totalAmount - invoiceWithClient.amountPaid
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Balance Due", fontWeight = FontWeight.Bold)
                            Text("₹ " + String.format("%.2f", balance), fontWeight = FontWeight.Bold, color = if (balance > 0) Color.Red else Color.Black)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Action Buttons (WhatsApp sharing & PDF view)
                if (isGeneratingPdf) {
                    Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 1. Share on WhatsApp Button
                        Button(
                            onClick = {
                                val business = businessProfile
                                if (business == null) {
                                    return@Button
                                }
                                isGeneratingPdf = true
                                scope.launch {
                                    val client = Client(
                                        name = invoiceWithClient.clientName,
                                        phone = invoiceWithClient.clientPhone,
                                        gstin = invoiceWithClient.clientGstin,
                                        address = invoiceWithClient.clientAddress,
                                        stateCode = invoiceWithClient.clientStateCode,
                                        stateName = invoiceWithClient.clientStateName
                                    )
                                    val invoice = Invoice(
                                        id = invoiceWithClient.id,
                                        invoiceNumber = invoiceWithClient.invoiceNumber,
                                        clientId = invoiceWithClient.clientId,
                                        invoiceDate = invoiceWithClient.invoiceDate,
                                        subtotal = invoiceWithClient.subtotal,
                                        cgstAmount = invoiceWithClient.cgstAmount,
                                        sgstAmount = invoiceWithClient.sgstAmount,
                                        igstAmount = invoiceWithClient.igstAmount,
                                        totalAmount = invoiceWithClient.totalAmount,
                                        status = invoiceWithClient.status,
                                        amountPaid = invoiceWithClient.amountPaid
                                    )

                                    val pdfFile = withContext(Dispatchers.IO) {
                                        PdfGenerator.generateInvoicePdf(
                                            context = context,
                                            business = business,
                                            client = client,
                                            invoice = invoice,
                                            items = invoiceItems
                                        )
                                    }
                                    isGeneratingPdf = false
                                    sharePdfToWhatsApp(context, pdfFile, invoice.invoiceNumber)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("share_whatsapp_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)) // WhatsApp Green
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold)
                        }

                        // 2. View PDF Button
                        Button(
                            onClick = {
                                val business = businessProfile
                                if (business == null) {
                                    return@Button
                                }
                                isGeneratingPdf = true
                                scope.launch {
                                    val client = Client(
                                        name = invoiceWithClient.clientName,
                                        phone = invoiceWithClient.clientPhone,
                                        gstin = invoiceWithClient.clientGstin,
                                        address = invoiceWithClient.clientAddress,
                                        stateCode = invoiceWithClient.clientStateCode,
                                        stateName = invoiceWithClient.clientStateName
                                    )
                                    val invoice = Invoice(
                                        id = invoiceWithClient.id,
                                        invoiceNumber = invoiceWithClient.invoiceNumber,
                                        clientId = invoiceWithClient.clientId,
                                        invoiceDate = invoiceWithClient.invoiceDate,
                                        subtotal = invoiceWithClient.subtotal,
                                        cgstAmount = invoiceWithClient.cgstAmount,
                                        sgstAmount = invoiceWithClient.sgstAmount,
                                        igstAmount = invoiceWithClient.igstAmount,
                                        totalAmount = invoiceWithClient.totalAmount,
                                        status = invoiceWithClient.status,
                                        amountPaid = invoiceWithClient.amountPaid
                                    )

                                    val pdfFile = withContext(Dispatchers.IO) {
                                        PdfGenerator.generateInvoicePdf(
                                            context = context,
                                            business = business,
                                            client = client,
                                            invoice = invoice,
                                            items = invoiceItems
                                        )
                                    }
                                    isGeneratingPdf = false
                                    viewPdfFile(context, pdfFile)
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .height(50.dp)
                                .testTag("view_pdf_button"),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(Locales.get("view_pdf", lang), fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// Share PDF using WhatsApp targeted intent (with generic fallback)
private fun sharePdfToWhatsApp(context: Context, file: File, invoiceNumber: String) {
    val uri = FileProvider.getUriForFile(
        context,
        "com.aistudio.gstbill.lhvpwz.fileprovider",
        file
    )

    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "application/pdf"
        putExtra(Intent.EXTRA_STREAM, uri)
        putExtra(Intent.EXTRA_TEXT, "Hello, please find attached the GST Tax Invoice #$invoiceNumber.")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }

    // Attempt to target WhatsApp directly first
    val whatsappIntent = Intent(intent).apply {
        setPackage("com.whatsapp")
    }

    try {
        context.startActivity(whatsappIntent)
    } catch (e: Exception) {
        // Fallback to standard system share sheet if WhatsApp is not installed
        val chooser = Intent.createChooser(intent, "Share Invoice PDF")
        context.startActivity(chooser)
    }
}

// View PDF in external native PDF reader
private fun viewPdfFile(context: Context, file: File) {
    val uri = FileProvider.getUriForFile(
        context,
        "com.aistudio.gstbill.lhvpwz.fileprovider",
        file
    )

    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(uri, "application/pdf")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        addFlags(Intent.FLAG_ACTIVITY_NO_HISTORY)
    }

    try {
        context.startActivity(intent)
    } catch (e: Exception) {
        // Show chooser if default doesn't handle PDF
        val chooser = Intent.createChooser(intent, "Open Invoice PDF")
        context.startActivity(chooser)
    }
}
