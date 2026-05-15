package com.example.gramakhata.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.gramakhata.data.Customer
import com.example.gramakhata.data.KhataDatabase
import com.example.gramakhata.data.Transaction
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import java.text.SimpleDateFormat
import java.util.*

class KhataViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = KhataDatabase.getDatabase(application).khataDao()

    val customers = dao.getAllCustomers().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())
    val recentTransactions = dao.getRecentTransactions().stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    fun addCustomer(name: String, phone: String, address: String) = viewModelScope.launch {
        dao.insertCustomer(Customer(name = name, phoneNumber = phone, address = address))
    }

    fun updateCustomer(customer: Customer) = viewModelScope.launch { dao.updateCustomer(customer) }
    fun deleteCustomer(customer: Customer) = viewModelScope.launch { dao.deleteCustomer(customer) }

    fun addTransaction(customer: Customer, amount: Int, type: String, note: String) = viewModelScope.launch {
        dao.insertTransaction(Transaction(customerId = customer.id, amount = amount, type = type, note = note))
        val updatedDue = if (type == "CREDIT") customer.totalDue + amount else customer.totalDue - amount
        dao.updateCustomer(customer.copy(totalDue = updatedDue))
    }

    fun getTransactionsForCustomer(customerId: Int) = dao.getTransactionsForCustomer(customerId)
        .stateIn(viewModelScope, SharingStarted.Lazily, emptyList())

    suspend fun generateDailyReport(): String = withContext(Dispatchers.IO) {
        val calendar = Calendar.getInstance()
        calendar.set(Calendar.HOUR_OF_DAY, 0)
        calendar.set(Calendar.MINUTE, 0)
        calendar.set(Calendar.SECOND, 0)
        calendar.set(Calendar.MILLISECOND, 0)
        val startOfDay = calendar.timeInMillis

        calendar.set(Calendar.HOUR_OF_DAY, 23)
        calendar.set(Calendar.MINUTE, 59)
        calendar.set(Calendar.SECOND, 59)
        val endOfDay = calendar.timeInMillis

        val transactions = dao.getTransactionsForDay(startOfDay, endOfDay)
        val customerList = customers.value
        val dateFormat = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val timeFormat = SimpleDateFormat("hh:mm a", Locale.getDefault())

        val totalCredit = transactions.filter { it.type == "CREDIT" }.sumOf { it.amount }
        val totalDebit = transactions.filter { it.type == "DEBIT" }.sumOf { it.amount }

        val sb = StringBuilder()
        sb.appendLine("=== Grama Khata Daily Report ===")
        sb.appendLine("Date: ${dateFormat.format(Date())}")
        sb.appendLine("================================")
        sb.appendLine()

        if (transactions.isEmpty()) {
            sb.appendLine("No transactions recorded today.")
        } else {
            sb.appendLine("TRANSACTIONS (${transactions.size})")
            sb.appendLine("--------------------------------")
            transactions.forEach { t ->
                val customerName = customerList.find { it.id == t.customerId }?.name ?: "Unknown"
                val sign = if (t.type == "CREDIT") "+" else "-"
                val time = timeFormat.format(Date(t.timestamp))
                sb.appendLine("[$time] $customerName")
                sb.appendLine("  $sign \u20B9${t.amount}  ${if (t.note.isNotBlank()) "(${t.note})" else ""}")
            }
            sb.appendLine()
            sb.appendLine("--------------------------------")
            sb.appendLine("Total Received  : +\u20B9$totalDebit")
            sb.appendLine("Total Credit    : +\u20B9$totalCredit")
            sb.appendLine("Net             :  \u20B9${totalDebit - totalCredit}")
        }

        sb.appendLine()
        sb.appendLine("--- End of Report ---")
        sb.toString()
    }
}