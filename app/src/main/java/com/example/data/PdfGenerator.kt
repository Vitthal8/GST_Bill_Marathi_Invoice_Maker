package com.example.data

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfGenerator {

    fun generateInvoicePdf(
        context: Context,
        business: BusinessProfile,
        client: Client,
        invoice: Invoice,
        items: List<InvoiceItem>
    ): File {
        val pdfDocument = PdfDocument()
        
        // A4 page dimensions in postscript points: 595 x 842
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        // Setup Paints
        val primaryColor = Color.rgb(13, 71, 161) // Deep Royal Blue
        val accentColor = Color.rgb(25, 118, 210) // Light Blue
        val textColor = Color.rgb(33, 33, 33)
        val grayColor = Color.rgb(117, 117, 117)
        val borderLightColor = Color.rgb(224, 224, 224)

        val textPaint = TextPaint().apply {
            color = textColor
            isAntiAlias = true
        }

        val paint = Paint().apply {
            isAntiAlias = true
        }

        var yPos = 40f
        val leftMargin = 40f
        val rightMargin = 555f
        val contentWidth = (rightMargin - leftMargin).toInt()

        // 1. Draw Brand Header Background Accent
        paint.color = primaryColor
        canvas.drawRect(leftMargin, yPos, rightMargin, yPos + 6f, paint)
        yPos += 20f

        // 2. Draw Business Details (Left) and "TAX INVOICE" header (Right)
        // Business Name
        drawWrappedText(
            canvas, business.name.uppercase(), leftMargin, yPos, 
            width = 300, textSize = 16f, isBold = true, color = primaryColor
        )
        // TAX INVOICE label
        drawWrappedText(
            canvas, "TAX INVOICE", rightMargin - 150f, yPos,
            width = 150, textSize = 18f, isBold = true, color = primaryColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        yPos += 22f

        // Business Phone & Address
        val businessContact = "Phone: ${business.phone} | GSTIN: ${business.gstin}"
        drawWrappedText(
            canvas, businessContact, leftMargin, yPos,
            width = 320, textSize = 9f, isBold = true, color = textColor
        )
        // Invoice Number (Right)
        drawWrappedText(
            canvas, "Invoice No: ${invoice.invoiceNumber}", rightMargin - 150f, yPos,
            width = 150, textSize = 10f, isBold = true, color = textColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        yPos += 14f

        val businessAddressStr = "Address: ${business.address}, ${business.stateName} (Code: ${business.stateCode})"
        drawWrappedText(
            canvas, businessAddressStr, leftMargin, yPos,
            width = 320, textSize = 9f, isBold = false, color = grayColor
        )
        // Date (Right)
        val dateStr = "Date: ${formatDate(invoice.invoiceDate)}"
        drawWrappedText(
            canvas, dateStr, rightMargin - 150f, yPos,
            width = 150, textSize = 10f, isBold = false, color = textColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        yPos += 25f

        // Thin Divider
        paint.color = borderLightColor
        canvas.drawLine(leftMargin, yPos, rightMargin, yPos, paint)
        yPos += 15f

        // 3. Client and Shipping Details Column Section
        // Draw Billing Details Header
        drawWrappedText(
            canvas, "BILLED TO (BUYER):", leftMargin, yPos,
            width = 250, textSize = 10f, isBold = true, color = accentColor
        )
        // Draw Payment status details Header
        drawWrappedText(
            canvas, "PAYMENT INFORMATION:", rightMargin - 200f, yPos,
            width = 200, textSize = 10f, isBold = true, color = accentColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        yPos += 14f

        // Client Details (Left)
        val clientInfoYStart = yPos
        drawWrappedText(
            canvas, client.name, leftMargin, yPos,
            width = 250, textSize = 11f, isBold = true, color = textColor
        )
        yPos += 14f
        drawWrappedText(
            canvas, "Phone: ${client.phone}", leftMargin, yPos,
            width = 250, textSize = 9f, isBold = false, color = textColor
        )
        yPos += 12f
        if (!client.gstin.isNullOrBlank()) {
            drawWrappedText(
                canvas, "GSTIN: ${client.gstin}", leftMargin, yPos,
                width = 250, textSize = 9f, isBold = true, color = textColor
            )
            yPos += 12f
        }
        val clientAddressStr = "${client.address}, ${client.stateName} (Code: ${client.stateCode})"
        drawWrappedText(
            canvas, clientAddressStr, leftMargin, yPos,
            width = 250, textSize = 9f, isBold = false, color = grayColor
        )

        // Payment status details (Right)
        var rightYPos = clientInfoYStart
        drawWrappedText(
            canvas, "Status: ${invoice.status}", rightMargin - 200f, rightYPos,
            width = 200, textSize = 11f, isBold = true, color = if (invoice.status == "PAID") Color.rgb(56, 142, 60) else Color.rgb(211, 47, 47), alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        rightYPos += 14f
        drawWrappedText(
            canvas, "Amount Paid: ${formatCurrency(invoice.amountPaid)}", rightMargin - 200f, rightYPos,
            width = 200, textSize = 9f, isBold = false, color = textColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )
        rightYPos += 12f
        val balanceDue = invoice.totalAmount - invoice.amountPaid
        drawWrappedText(
            canvas, "Balance Due: ${formatCurrency(balanceDue)}", rightMargin - 200f, rightYPos,
            width = 200, textSize = 10f, isBold = true, color = textColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )

        yPos = maxOf(yPos, rightYPos) + 20f

        // 4. Line Items Table Header
        paint.color = primaryColor
        canvas.drawRect(leftMargin, yPos, rightMargin, yPos + 22f, paint)

        val colSNo = leftMargin + 5f
        val colDesc = leftMargin + 40f
        val colHsn = leftMargin + 240f
        val colQty = leftMargin + 310f
        val colRate = leftMargin + 370f
        val colAmount = leftMargin + 450f

        drawWrappedText(canvas, "S.N.", colSNo, yPos + 5f, 30, 9f, true, Color.WHITE)
        drawWrappedText(canvas, "ITEM DESCRIPTION", colDesc, yPos + 5f, 190, 9f, true, Color.WHITE)
        drawWrappedText(canvas, "HSN", colHsn, yPos + 5f, 60, 9f, true, Color.WHITE)
        drawWrappedText(canvas, "QTY", colQty, yPos + 5f, 50, 9f, true, Color.WHITE, Layout.Alignment.ALIGN_OPPOSITE)
        drawWrappedText(canvas, "RATE", colRate, yPos + 5f, 70, 9f, true, Color.WHITE, Layout.Alignment.ALIGN_OPPOSITE)
        drawWrappedText(canvas, "AMOUNT (₹)", colAmount, yPos + 5f, 65, 9f, true, Color.WHITE, Layout.Alignment.ALIGN_OPPOSITE)
        
        yPos += 27f

        // Draw Line Items
        paint.color = borderLightColor
        items.forEachIndexed { index, item ->
            val rowY = yPos
            
            // Draw serial number
            drawWrappedText(canvas, "${index + 1}", colSNo, rowY, 30, 9f, false, textColor)
            
            // Draw description (which might be in Devanagari script!)
            val descHeight = drawWrappedText(canvas, item.itemName, colDesc, rowY, 190, 9f, false, textColor)
            
            // Draw HSN
            drawWrappedText(canvas, item.hsnCode ?: "-", colHsn, rowY, 60, 9f, false, grayColor)
            
            // Draw Qty (format as integer if whole number)
            val qtyStr = if (item.quantity % 1.0 == 0.0) item.quantity.toInt().toString() else String.format("%.2f", item.quantity)
            drawWrappedText(canvas, qtyStr, colQty, rowY, 50, 9f, false, textColor, Layout.Alignment.ALIGN_OPPOSITE)
            
            // Draw Rate
            drawWrappedText(canvas, String.format("%.2f", item.rate), colRate, rowY, 70, 9f, false, textColor, Layout.Alignment.ALIGN_OPPOSITE)
            
            // Draw Amount
            drawWrappedText(canvas, String.format("%.2f", item.amount), colAmount, rowY, 65, 9f, true, textColor, Layout.Alignment.ALIGN_OPPOSITE)

            // Dynamic height adjustment based on description wraps
            val rowHeight = maxOf(descHeight, 15) + 6f
            yPos += rowHeight

            // Draw thin divider line under row
            canvas.drawLine(leftMargin, yPos, rightMargin, yPos, paint)
            yPos += 5f
        }

        yPos += 10f

        // 5. Total and GST Tax Summary Block
        val summaryX = leftMargin + 280f
        val valueX = rightMargin - 65f

        // Subtotal (Taxable Value)
        drawWrappedText(canvas, "Subtotal (Taxable Value):", summaryX, yPos, 180, 9f, false, textColor)
        drawWrappedText(canvas, String.format("%.2f", invoice.subtotal), colAmount, yPos, 65, 9f, false, textColor, Layout.Alignment.ALIGN_OPPOSITE)
        yPos += 14f

        // CGST / SGST (Same state: CGST+SGST split) or IGST (Interstate: IGST)
        if (invoice.cgstAmount > 0 || invoice.sgstAmount > 0) {
            // Same State
            drawWrappedText(canvas, "CGST:", summaryX, yPos, 180, 9f, false, grayColor)
            drawWrappedText(canvas, String.format("%.2f", invoice.cgstAmount), colAmount, yPos, 65, 9f, false, grayColor, Layout.Alignment.ALIGN_OPPOSITE)
            yPos += 14f

            drawWrappedText(canvas, "SGST:", summaryX, yPos, 180, 9f, false, grayColor)
            drawWrappedText(canvas, String.format("%.2f", invoice.sgstAmount), colAmount, yPos, 65, 9f, false, grayColor, Layout.Alignment.ALIGN_OPPOSITE)
            yPos += 14f
        }

        if (invoice.igstAmount > 0) {
            // interstate
            drawWrappedText(canvas, "IGST:", summaryX, yPos, 180, 9f, false, grayColor)
            drawWrappedText(canvas, String.format("%.2f", invoice.igstAmount), colAmount, yPos, 65, 9f, false, grayColor, Layout.Alignment.ALIGN_OPPOSITE)
            yPos += 14f
        }

        // Horizontal line
        canvas.drawLine(summaryX, yPos, rightMargin, yPos, paint)
        yPos += 5f

        // Grand Total
        drawWrappedText(canvas, "Grand Total:", summaryX, yPos, 180, 11f, true, primaryColor)
        drawWrappedText(canvas, formatCurrency(invoice.totalAmount), colAmount, yPos - 1f, 65, 11f, true, primaryColor, Layout.Alignment.ALIGN_OPPOSITE)
        yPos += 20f

        // 6. Total in Words (Indian numbering format)
        val wordsText = convertNumberToWords(invoice.totalAmount)
        drawWrappedText(canvas, "Total Amount in Words: $wordsText", leftMargin, yPos, contentWidth, 9f, true, textColor)
        yPos += 30f

        // GST Calculation comment for audit trail
        val gstCommentText = if (business.stateCode == client.stateCode) {
            "GST Calculation Notes: Intracity transaction (Both Parties in ${business.stateName}). Split equally as CGST (Central GST) and SGST (State GST)."
        } else {
            "GST Calculation Notes: Inter-state transaction (Seller in ${business.stateName}, Buyer in ${client.stateName}). Assessed as IGST (Integrated GST) at full rate."
        }
        drawWrappedText(canvas, gstCommentText, leftMargin, yPos, contentWidth, 8f, false, grayColor)
        yPos += 35f

        // 7. Footer: Thank You & Signature
        val signatureY = 720f
        paint.color = borderLightColor
        canvas.drawLine(leftMargin, signatureY - 20f, rightMargin, signatureY - 20f, paint)

        drawWrappedText(
            canvas, "Thank you for doing business with us!", leftMargin, signatureY,
            width = 250, textSize = 10f, isBold = false, color = primaryColor
        )

        drawWrappedText(
            canvas, "For ${business.name.uppercase()}", rightMargin - 200f, signatureY,
            width = 200, textSize = 9f, isBold = true, color = textColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )

        drawWrappedText(
            canvas, "Authorized Signatory", rightMargin - 200f, signatureY + 45f,
            width = 200, textSize = 8f, isBold = false, color = grayColor, alignment = Layout.Alignment.ALIGN_OPPOSITE
        )

        // Draw dotted line for signature
        paint.color = grayColor
        paint.strokeWidth = 1f
        canvas.drawLine(rightMargin - 150f, signatureY + 40f, rightMargin, signatureY + 40f, paint)

        // Complete and Save PDF Document
        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "Invoice_${invoice.invoiceNumber}.pdf")
        val outputStream = FileOutputStream(file)
        pdfDocument.writeTo(outputStream)
        outputStream.close()
        pdfDocument.close()

        return file
    }

    private fun drawWrappedText(
        canvas: Canvas,
        text: String,
        x: Float,
        y: Float,
        width: Int,
        textSize: Float,
        isBold: Boolean,
        color: Int,
        alignment: Layout.Alignment = Layout.Alignment.ALIGN_NORMAL
    ): Int {
        val textPaint = TextPaint().apply {
            this.color = color
            this.textSize = textSize
            this.isAntiAlias = true
            this.typeface = if (isBold) {
                Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            } else {
                Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            }
        }

        val staticLayout = StaticLayout.Builder.obtain(text, 0, text.length, textPaint, width)
            .setAlignment(alignment)
            .setLineSpacing(0f, 1.1f)
            .setIncludePad(false)
            .build()

        canvas.save()
        canvas.translate(x, y)
        staticLayout.draw(canvas)
        canvas.restore()

        return staticLayout.height
    }

    fun formatDate(timestamp: Long): String {
        val sdf = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault())
        return sdf.format(Date(timestamp))
    }

    fun formatCurrency(amount: Double): String {
        return String.format("₹ %.2f", amount)
    }

    // Standard Indian Rupee Number to Words Converter (Rupees, Lakhs, Crores)
    fun convertNumberToWords(number: Double): String {
        val num = number.toLong()
        if (num == 0L) return "Rupees Zero Only"
        
        val units = arrayOf(
            "", "One", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten",
            "Eleven", "Twelve", "Thirteen", "Fourteen", "Fifteen", "Sixteen", "Seventeen", "Eighteen", "Nineteen"
        )
        val tens = arrayOf(
            "", "", "Twenty", "Thirty", "Forty", "Fifty", "Sixty", "Seventy", "Eighty", "Ninety"
        )

        fun helper(n: Long): String {
            return when {
                n < 20 -> units[n.toInt()]
                n < 100 -> tens[(n / 10).toInt()] + (if (n % 10 != 0L) " " + units[(n % 10).toInt()] else "")
                n < 1000 -> units[(n / 100).toInt()] + " Hundred" + (if (n % 100 != 0L) " and " + helper(n % 100) else "")
                n < 100000 -> helper(n / 1000) + " Thousand" + (if (n % 1000 != 0L) " " + helper(n % 1000) else "")
                n < 10000000 -> helper(n / 100000) + " Lakh" + (if (n % 100000 != 0L) " " + helper(n % 100000) else "")
                else -> helper(n / 10000000) + " Crore" + (if (n % 10000000 != 0L) " " + helper(n % 10000000) else "")
            }
        }

        val words = helper(num).trim().replace("\\s+".toRegex(), " ")
        return "Rupees $words Only"
    }
}
