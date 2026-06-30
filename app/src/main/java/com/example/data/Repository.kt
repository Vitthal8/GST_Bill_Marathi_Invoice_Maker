package com.example.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext

class Repository(
    private val businessDao: BusinessDao,
    private val clientDao: ClientDao,
    private val invoiceDao: InvoiceDao,
    private val invoiceItemDao: InvoiceItemDao,
    private val itemSuggestionDao: ItemSuggestionDao
) {
    // Business Profile
    val businessProfile: Flow<BusinessProfile?> = businessDao.getProfile()
    
    suspend fun getBusinessProfileSync(): BusinessProfile? = withContext(Dispatchers.IO) {
        businessDao.getProfileSync()
    }

    suspend fun saveBusinessProfile(profile: BusinessProfile) = withContext(Dispatchers.IO) {
        businessDao.insertProfile(profile)
    }

    // Clients
    val allClients: Flow<List<Client>> = clientDao.getAllClients()

    fun getClientById(id: Long): Flow<Client?> = clientDao.getClientById(id)
    
    suspend fun getClientByIdSync(id: Long): Client? = withContext(Dispatchers.IO) {
        clientDao.getClientByIdSync(id)
    }

    suspend fun insertClient(client: Client): Long = withContext(Dispatchers.IO) {
        clientDao.insertClient(client)
    }

    suspend fun deleteClient(client: Client) = withContext(Dispatchers.IO) {
        clientDao.deleteClient(client)
    }

    // Invoices
    val invoicesWithClients: Flow<List<InvoiceWithClient>> = invoiceDao.getInvoicesWithClients()

    fun getInvoiceById(id: Long): Flow<Invoice?> = invoiceDao.getInvoiceById(id)
    
    suspend fun getInvoiceByIdSync(id: Long): Invoice? = withContext(Dispatchers.IO) {
        invoiceDao.getInvoiceByIdSync(id)
    }

    suspend fun updateInvoice(invoice: Invoice) = withContext(Dispatchers.IO) {
        invoiceDao.updateInvoice(invoice)
    }

    // Invoice creation transaction with item suggestions update
    suspend fun createInvoiceWithItems(invoice: Invoice, items: List<InvoiceItem>): Long = withContext(Dispatchers.IO) {
        // 1. Insert Invoice
        val invoiceId = invoiceDao.insertInvoice(invoice)

        // 2. Insert items with updated invoiceId
        val itemsWithId = items.map { it.copy(invoiceId = invoiceId) }
        invoiceItemDao.insertInvoiceItems(itemsWithId)

        // 3. Process item suggestions for autocomplete
        for (item in items) {
            val trimmedName = item.itemName.trim()
            if (trimmedName.isNotEmpty()) {
                val existing = itemSuggestionDao.getSuggestionByName(trimmedName)
                if (existing != null) {
                    itemSuggestionDao.updateSuggestion(
                        existing.copy(
                            lastUsedRate = item.rate,
                            useCount = existing.useCount + 1
                        )
                    )
                } else {
                    itemSuggestionDao.insertSuggestion(
                        ItemSuggestion(
                            itemName = trimmedName,
                            lastUsedRate = item.rate,
                            useCount = 1
                        )
                    )
                }
            }
        }
        invoiceId
    }

    suspend fun deleteInvoice(id: Long) = withContext(Dispatchers.IO) {
        invoiceDao.deleteInvoiceById(id)
        invoiceItemDao.deleteItemsForInvoice(id)
    }

    // Invoice Items
    fun getItemsForInvoice(invoiceId: Long): Flow<List<InvoiceItem>> = 
        invoiceItemDao.getItemsForInvoice(invoiceId)

    suspend fun getItemsForInvoiceSync(invoiceId: Long): List<InvoiceItem> = withContext(Dispatchers.IO) {
        invoiceItemDao.getItemsForInvoiceSync(invoiceId)
    }

    // Suggestions
    val itemSuggestions: Flow<List<ItemSuggestion>> = itemSuggestionDao.getSuggestions()
}
