package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "business_profiles")
data class BusinessProfile(
    @PrimaryKey val id: Long = 1, // Single profile instance
    val name: String,
    val gstin: String,
    val address: String,
    val stateCode: String, // E.g., "27" for Maharashtra
    val stateName: String, // E.g., "Maharashtra"
    val logoPath: String? = null,
    val phone: String
)

@Entity(tableName = "clients")
data class Client(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phone: String,
    val gstin: String? = null,
    val address: String,
    val stateCode: String,
    val stateName: String
)

@Entity(tableName = "invoices")
data class Invoice(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceNumber: String,
    val clientId: Long,
    val invoiceDate: Long, // Timestamp
    val subtotal: Double,
    val cgstAmount: Double,
    val sgstAmount: Double,
    val igstAmount: Double,
    val totalAmount: Double,
    val status: String, // "PAID", "UNPAID", "PARTIAL"
    val amountPaid: Double,
    val pdfPath: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "invoice_items")
data class InvoiceItem(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val invoiceId: Long,
    val itemName: String,
    val quantity: Double,
    val rate: Double,
    val amount: Double,
    val hsnCode: String? = null
)

@Entity(tableName = "item_suggestions")
data class ItemSuggestion(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemName: String,
    val lastUsedRate: Double,
    val useCount: Int
)
