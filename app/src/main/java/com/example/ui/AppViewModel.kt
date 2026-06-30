package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AppViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    private val repository = Repository(
        db.businessDao(),
        db.clientDao(),
        db.invoiceDao(),
        db.invoiceItemDao(),
        db.itemSuggestionDao()
    )
    private val languageManager = LanguageManager(application)

    // UI Configuration & Freemium state
    val selectedLanguage = languageManager.selectedLanguage.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = "mr"
    )

    val isPremium = languageManager.isPremium.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    // Database Flows
    val businessProfile = repository.businessProfile.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val allClients = repository.allClients.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val invoices = repository.invoicesWithClients.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    val itemSuggestions = repository.itemSuggestions.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList()
    )

    // Invoice Creation State
    private val _invoiceNumber = MutableStateFlow("")
    val invoiceNumber: StateFlow<String> = _invoiceNumber

    private val _selectedClient = MutableStateFlow<Client?>(null)
    val selectedClient: StateFlow<Client?> = _selectedClient

    private val _gstRate = MutableStateFlow(18.0) // Standard 18% GST default
    val gstRate: StateFlow<Double> = _gstRate

    // Current invoice draft line items
    private val _draftItems = MutableStateFlow<List<InvoiceItem>>(emptyList())
    val draftItems: StateFlow<List<InvoiceItem>> = _draftItems

    // State for temporary drafts in creating item
    private val _itemDraftName = MutableStateFlow("")
    val itemDraftName: StateFlow<String> = _itemDraftName

    private val _itemDraftQty = MutableStateFlow("")
    val itemDraftQty: StateFlow<String> = _itemDraftQty

    private val _itemDraftRate = MutableStateFlow("")
    val itemDraftRate: StateFlow<String> = _itemDraftRate

    private val _itemDraftHsn = MutableStateFlow("")
    val itemDraftHsn: StateFlow<String> = _itemDraftHsn

    // Financial calculations computed on changes
    val subtotal = _draftItems.map { list ->
        list.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    /*
     * =========================================================================
     * CORE GST CALCULATION LOGIC (Mandatory spec explanation in code comments)
     * =========================================================================
     * Under the Indian Goods and Services Tax (GST) framework:
     * 1. INTRA-STATE (Same State) TRANSACTION:
     *    - Triggered when the Seller's State Code is EXACTLY EQUAL to the Buyer's (Client's) State Code.
     *    - The tax liability is split equally (50/50) into:
     *      - CGST (Central Goods and Services Tax) -> paid to the Central Government.
     *      - SGST (State Goods and Services Tax) -> paid to the State Government.
     *    - IGST (Integrated GST) is strictly 0.0.
     *
     * 2. INTER-STATE (Different State) TRANSACTION:
     *    - Triggered when the Seller's State Code is DIFFERENT from the Buyer's (Client's) State Code.
     *    - The entire tax is assessed as IGST (Integrated Goods and Services Tax) -> collected by the Central Government and distributed to destination states.
     *    - CGST and SGST are strictly 0.0.
     */
    val cgstAmount = combine(subtotal, businessProfile, _selectedClient, _gstRate) { sub, bus, cli, rate ->
        if (bus == null || cli == null) return@combine 0.0
        if (bus.stateCode == cli.stateCode) {
            // Same State: split GST rate in half for Central GST
            sub * (rate / 100.0) / 2.0
        } else {
            // Different State: CGST is 0
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val sgstAmount = combine(subtotal, businessProfile, _selectedClient, _gstRate) { sub, bus, cli, rate ->
        if (bus == null || cli == null) return@combine 0.0
        if (bus.stateCode == cli.stateCode) {
            // Same State: split GST rate in half for State GST
            sub * (rate / 100.0) / 2.0
        } else {
            // Different State: SGST is 0
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val igstAmount = combine(subtotal, businessProfile, _selectedClient, _gstRate) { sub, bus, cli, rate ->
        if (bus == null || cli == null) return@combine 0.0
        if (bus.stateCode != cli.stateCode) {
            // Different State: IGST is the full GST rate
            sub * (rate / 100.0)
        } else {
            // Same State: IGST is 0
            0.0
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalAmount = combine(subtotal, cgstAmount, sgstAmount, igstAmount) { sub, cgst, sgst, igst ->
        sub + cgst + sgst + igst
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    // User Feedback notifications
    private val _toastEvent = MutableSharedFlow<String>()
    val toastEvent = _toastEvent.asSharedFlow()

    init {
        generateNewInvoiceNumber()
    }

    // Language Preference Settings
    fun changeLanguage(langCode: String) {
        viewModelScope.launch {
            languageManager.setLanguage(langCode)
        }
    }

    // Freemium Premium unlock
    fun upgradeToPremium() {
        viewModelScope.launch {
            languageManager.setPremium(true)
            showToast("Premium Unlocked Successfully!")
        }
    }

    fun downgradeToFree() { // For testing/demonstration purposes
        viewModelScope.launch {
            languageManager.setPremium(false)
        }
    }

    // Business Profile Saving
    fun saveProfile(name: String, gstin: String, address: String, stateCode: String, stateName: String, phone: String, onSuccess: () -> Unit) {
        if (name.isBlank() || gstin.isBlank() || address.isBlank() || stateCode.isBlank() || phone.isBlank()) {
            showToast("Please fill in all required fields.")
            return
        }
        viewModelScope.launch {
            val profile = BusinessProfile(
                id = 1,
                name = name.trim(),
                gstin = gstin.trim().uppercase(),
                address = address.trim(),
                stateCode = stateCode,
                stateName = stateName,
                phone = phone.trim()
            )
            repository.saveBusinessProfile(profile)
            showToast("Business Profile Saved!")
            onSuccess()
        }
    }

    // Clients Saving
    fun addNewClient(name: String, phone: String, gstin: String?, address: String, stateCode: String, stateName: String, onSuccess: () -> Unit) {
        if (name.isBlank() || phone.isBlank() || address.isBlank() || stateCode.isBlank()) {
            showToast("Please fill in all required fields.")
            return
        }
        viewModelScope.launch {
            val client = Client(
                name = name.trim(),
                phone = phone.trim(),
                gstin = gstin?.trim()?.uppercase()?.ifBlank { null },
                address = address.trim(),
                stateCode = stateCode,
                stateName = stateName
            )
            val clientId = repository.insertClient(client)
            val savedClient = client.copy(id = clientId)
            _selectedClient.value = savedClient // Pre-select newly created client
            showToast("Client added!")
            onSuccess()
        }
    }

    // Draft Item Form handlers
    fun updateItemDraftFields(name: String, qty: String, rate: String, hsn: String) {
        _itemDraftName.value = name
        _itemDraftQty.value = qty
        _itemDraftRate.value = rate
        _itemDraftHsn.value = hsn
    }

    fun addDraftItem() {
        val name = _itemDraftName.value.trim()
        val qty = _itemDraftQty.value.toDoubleOrNull() ?: 0.0
        val rate = _itemDraftRate.value.toDoubleOrNull() ?: 0.0
        val hsn = _itemDraftHsn.value.trim().ifBlank { null }

        if (name.isEmpty() || qty <= 0.0 || rate <= 0.0) {
            showToast("Invalid item fields. Quantity and Rate must be greater than zero.")
            return
        }

        val newItem = InvoiceItem(
            invoiceId = 0, // Assigned on save
            itemName = name,
            quantity = qty,
            rate = rate,
            amount = qty * rate,
            hsnCode = hsn
        )

        _draftItems.value = _draftItems.value + newItem
        
        // Reset form
        _itemDraftName.value = ""
        _itemDraftQty.value = ""
        _itemDraftRate.value = ""
        _itemDraftHsn.value = ""
    }

    fun removeDraftItem(index: Int) {
        val current = _draftItems.value.toMutableList()
        if (index in current.indices) {
            current.removeAt(index)
            _draftItems.value = current
        }
    }

    fun selectClient(client: Client?) {
        _selectedClient.value = client
    }

    fun updateGstRate(rate: Double) {
        _gstRate.value = rate
    }

    fun updateInvoiceNumber(number: String) {
        _invoiceNumber.value = number
    }

    // Invoice Saving Transaction
    fun saveInvoice(status: String, amountPaid: Double, onSuccess: (Long) -> Unit) {
        val client = _selectedClient.value
        val items = _draftItems.value
        val number = _invoiceNumber.value.trim()
        val profile = businessProfile.value

        if (profile == null) {
            showToast("Please setup Business Profile first.")
            return
        }

        if (client == null) {
            showToast("Please select a client.")
            return
        }

        if (items.isEmpty()) {
            showToast("Invoice must contain at least one item.")
            return
        }

        if (number.isEmpty()) {
            showToast("Please enter an Invoice Number.")
            return
        }

        // Freemium limit check (5 free invoices per calendar month)
        if (!isPremium.value) {
            val currentMonthYear = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date())
            val monthlyCount = invoices.value.filter {
                val invoiceMonthYear = SimpleDateFormat("MM-yyyy", Locale.getDefault()).format(Date(it.invoiceDate))
                invoiceMonthYear == currentMonthYear
            }.size

            if (monthlyCount >= 5) {
                showToast("Free invoice limit reached (5 per month). Please upgrade to Premium!")
                return
            }
        }

        viewModelScope.launch {
            val invoice = Invoice(
                invoiceNumber = number,
                clientId = client.id,
                invoiceDate = System.currentTimeMillis(),
                subtotal = subtotal.value,
                cgstAmount = cgstAmount.value,
                sgstAmount = sgstAmount.value,
                igstAmount = igstAmount.value,
                totalAmount = totalAmount.value,
                status = status,
                amountPaid = amountPaid
            )

            val invoiceId = repository.createInvoiceWithItems(invoice, items)
            showToast("Invoice #$number Saved Successfully!")
            
            // Clear creation state and update invoice counter
            resetInvoiceCreatorState()
            onSuccess(invoiceId)
        }
    }

    fun deleteInvoice(id: Long) {
        viewModelScope.launch {
            repository.deleteInvoice(id)
            showToast("Invoice deleted.")
        }
    }

    fun getItemsForInvoice(invoiceId: Long): Flow<List<InvoiceItem>> {
        return repository.getItemsForInvoice(invoiceId)
    }

    fun generateNewInvoiceNumber() {
        val count = invoices.value.size
        _invoiceNumber.value = "GST-${1001 + count}"
    }

    fun resetInvoiceCreatorState() {
        generateNewInvoiceNumber()
        _selectedClient.value = null
        _draftItems.value = emptyList()
        _gstRate.value = 18.0
        _itemDraftName.value = ""
        _itemDraftQty.value = ""
        _itemDraftRate.value = ""
        _itemDraftHsn.value = ""
    }

    // Helper functions
    private fun showToast(msg: String) {
        viewModelScope.launch {
            _toastEvent.emit(msg)
        }
    }
}
