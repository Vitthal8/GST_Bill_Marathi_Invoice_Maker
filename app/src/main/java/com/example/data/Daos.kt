package com.example.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

data class InvoiceWithClient(
    val id: Long,
    val invoiceNumber: String,
    val clientId: Long,
    val clientName: String,
    val clientPhone: String,
    val clientGstin: String?,
    val clientAddress: String,
    val clientStateCode: String,
    val clientStateName: String,
    val invoiceDate: Long,
    val subtotal: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double,
    val status: String,
    val amountPaid: Double,
    val pdfPath: String?,
    val createdAt: Long
)

@Dao
interface BusinessDao {
    @Query("SELECT * FROM business_profiles WHERE id = 1 LIMIT 1")
    fun getProfile(): Flow<BusinessProfile?>

    @Query("SELECT * FROM business_profiles WHERE id = 1 LIMIT 1")
    suspend fun getProfileSync(): BusinessProfile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProfile(profile: BusinessProfile)
}

@Dao
interface ClientDao {
    @Query("SELECT * FROM clients ORDER BY name ASC")
    fun getAllClients(): Flow<List<Client>>

    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    fun getClientById(id: Long): Flow<Client?>

    @Query("SELECT * FROM clients WHERE id = :id LIMIT 1")
    suspend fun getClientByIdSync(id: Long): Client?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClient(client: Client): Long

    @Delete
    suspend fun deleteClient(client: Client)
}

@Dao
interface InvoiceDao {
    @Query("""
        SELECT 
            i.id as id,
            i.invoiceNumber as invoiceNumber,
            i.clientId as clientId,
            c.name as clientName,
            c.phone as clientPhone,
            c.gstin as clientGstin,
            c.address as clientAddress,
            c.stateCode as clientStateCode,
            c.stateName as clientStateName,
            i.invoiceDate as invoiceDate,
            i.subtotal as subtotal,
            i.cgstAmount as cgstAmount,
            i.sgstAmount as sgstAmount,
            i.igstAmount as igstAmount,
            i.totalAmount as totalAmount,
            i.status as status,
            i.amountPaid as amountPaid,
            i.pdfPath as pdfPath,
            i.createdAt as createdAt
        FROM invoices i
        INNER JOIN clients c ON i.clientId = c.id
        ORDER BY i.invoiceDate DESC, i.id DESC
    """)
    fun getInvoicesWithClients(): Flow<List<InvoiceWithClient>>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    fun getInvoiceById(id: Long): Flow<Invoice?>

    @Query("SELECT * FROM invoices WHERE id = :id LIMIT 1")
    suspend fun getInvoiceByIdSync(id: Long): Invoice?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoice(invoice: Invoice): Long

    @Query("DELETE FROM invoices WHERE id = :id")
    suspend fun deleteInvoiceById(id: Long)

    @Update
    suspend fun updateInvoice(invoice: Invoice)
}

@Dao
interface InvoiceItemDao {
    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    fun getItemsForInvoice(invoiceId: Long): Flow<List<InvoiceItem>>

    @Query("SELECT * FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun getItemsForInvoiceSync(invoiceId: Long): List<InvoiceItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertInvoiceItems(items: List<InvoiceItem>)

    @Query("DELETE FROM invoice_items WHERE invoiceId = :invoiceId")
    suspend fun deleteItemsForInvoice(invoiceId: Long)
}

@Dao
interface ItemSuggestionDao {
    @Query("SELECT * FROM item_suggestions ORDER BY useCount DESC, itemName ASC")
    fun getSuggestions(): Flow<List<ItemSuggestion>>

    @Query("SELECT * FROM item_suggestions WHERE LOWER(itemName) = LOWER(:name) LIMIT 1")
    suspend fun getSuggestionByName(name: String): ItemSuggestion?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSuggestion(suggestion: ItemSuggestion)

    @Update
    suspend fun updateSuggestion(suggestion: ItemSuggestion)
}
