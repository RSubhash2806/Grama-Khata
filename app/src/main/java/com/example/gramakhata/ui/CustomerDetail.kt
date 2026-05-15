package com.example.gramakhata.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gramakhata.data.Customer
import com.example.gramakhata.data.Transaction
import com.example.gramakhata.viewmodel.KhataViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStreamWriter
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerDetailScreen(
    customerId: Int,
    viewModel: KhataViewModel,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customers by viewModel.customers.collectAsState(initial = emptyList())
    val customer = customers.find { it.id == customerId }
    val transactions by viewModel.getTransactionsForCustomer(customerId).collectAsState(initial = emptyList())

    var showCreditDialog by remember { mutableStateOf(false) }
    var showDebitDialog by remember { mutableStateOf(false) }
    var aiInsight by remember { mutableStateOf("") }
    var isLoadingAI by remember { mutableStateOf(false) }
    var showAiCard by remember { mutableStateOf(false) }

    if (customer == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Customer not found")
        }
        return
    }

    val initials = customer.name.split(" ")
        .take(2).joinToString("") { it.firstOrNull()?.uppercase() ?: "" }
    val avatarColors = listOf(
        Color(0xFFE57373), Color(0xFF81C784), Color(0xFF64B5F6),
        Color(0xFFFFB74D), Color(0xFF9575CD), Color(0xFF4DB6AC)
    )
    val avatarColor = avatarColors[Math.abs(customer.name.hashCode()) % avatarColors.size]

    Scaffold(
        containerColor = CreamBg,
        topBar = {
            TopAppBar(
                title = { Text(customer.name, fontWeight = FontWeight.Bold, color = CardWhite) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CardWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Saffron)
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp)
        ) {
            // ── Profile Hero ───────────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.verticalGradient(listOf(Saffron, SaffronDark)))
                        .padding(bottom = 32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(20.dp))
                        // Photo / Avatar circle
                        Box(
                            modifier = Modifier
                                .size(90.dp)
                                .clip(CircleShape)
                                .background(avatarColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = initials,
                                color = CardWhite,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 32.sp
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Text(customer.name, color = CardWhite, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Phone, contentDescription = null, tint = CardWhite.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(customer.phoneNumber, color = CardWhite.copy(alpha = 0.85f), fontSize = 14.sp)
                        }
                        if (customer.address.isNotBlank()) {
                            Spacer(Modifier.height(2.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = CardWhite.copy(alpha = 0.8f), modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(customer.address, color = CardWhite.copy(alpha = 0.85f), fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // ── Due Amount Card ────────────────────────────────────────────
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .offset(y = (-20).dp),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Total Due", fontSize = 13.sp, color = TextSecondary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "\u20B9${customer.totalDue}",
                            fontSize = 42.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (customer.totalDue > 0) RedDue else GreenPay
                        )
                        Spacer(Modifier.height(16.dp))

                        // ── +/- Big Action Buttons ─────────────────────────
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // CREDIT button (Give / +)
                            Button(
                                onClick = { showCreditDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = RedDue)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Give", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                    Text("(Credit)", fontSize = 10.sp, color = CardWhite.copy(alpha = 0.8f))
                                }
                            }
                            // DEBIT button (Take / -)
                            Button(
                                onClick = { showDebitDialog = true },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = GreenPay)
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = null, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(6.dp))
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text("Take", fontWeight = FontWeight.ExtraBold, fontSize = 15.sp)
                                    Text("(Payment)", fontSize = 10.sp, color = CardWhite.copy(alpha = 0.8f))
                                }
                            }
                        }

                        Spacer(Modifier.height(12.dp))

                        // ── WhatsApp + AI row ──────────────────────────────
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (customer.totalDue > 0) {
                                Button(
                                    onClick = { sendWhatsAppReminder(context, customer) },
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen)
                                ) {
                                    Icon(Icons.Default.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        isLoadingAI = true
                                        showAiCard = true
                                        aiInsight = getAiInsight(customer, transactions)
                                        isLoadingAI = false
                                    }
                                },
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(1.5.dp, Color(0xFF7B1FA2))
                            ) {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color(0xFF7B1FA2))
                                Spacer(Modifier.width(6.dp))
                                Text("AI Insight", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF7B1FA2))
                            }
                        }
                    }
                }
            }

            // ── AI Insight Card ────────────────────────────────────────────
            item {
                AnimatedVisibility(visible = showAiCard, enter = fadeIn(), exit = fadeOut()) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .offset(y = (-12).dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFF3E5F5)),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color(0xFF7B1FA2), modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text("AI Insight", fontWeight = FontWeight.Bold, color = Color(0xFF7B1FA2))
                                }
                                IconButton(onClick = { showAiCard = false }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(16.dp))
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            if (isLoadingAI) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color(0xFF7B1FA2))
                                    Spacer(Modifier.width(10.dp))
                                    Text("Analyzing customer...", fontSize = 13.sp, color = TextSecondary)
                                }
                            } else {
                                Text(aiInsight, fontSize = 13.sp, color = TextPrimary, lineHeight = 20.sp)
                            }
                        }
                    }
                }
            }

            // ── Transaction History Header ─────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Transaction Log", fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, color = TextPrimary)
                    Text("${transactions.size} entries", fontSize = 12.sp, color = TextSecondary)
                }
            }

            // ── Transaction Items ──────────────────────────────────────────
            if (transactions.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(32.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(48.dp), tint = TextSecondary.copy(alpha = 0.3f))
                            Spacer(Modifier.height(8.dp))
                            Text("No transactions yet", color = TextSecondary, fontSize = 14.sp)
                            Text("Use Give / Take buttons above", color = TextSecondary.copy(alpha = 0.6f), fontSize = 12.sp)
                        }
                    }
                }
            } else {
                items(transactions) { transaction ->
                    PremiumTransactionItem(transaction = transaction)
                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        color = EarthBrown.copy(alpha = 0.07f)
                    )
                }
            }
        }
    }

    // ── Credit Dialog ──────────────────────────────────────────────────────
    if (showCreditDialog) {
        QuickAmountDialog(
            title = "Give Credit (+)",
            subtitle = "Amount customer is taking on credit",
            accentColor = RedDue,
            onDismiss = { showCreditDialog = false },
            onConfirm = { amount, note ->
                viewModel.addTransaction(customer, amount, "CREDIT", note)
                showCreditDialog = false
            }
        )
    }

    // ── Debit Dialog ───────────────────────────────────────────────────────
    if (showDebitDialog) {
        QuickAmountDialog(
            title = "Take Payment (-)",
            subtitle = "Amount customer is paying back",
            accentColor = GreenPay,
            onDismiss = { showDebitDialog = false },
            onConfirm = { amount, note ->
                viewModel.addTransaction(customer, amount, "DEBIT", note)
                showDebitDialog = false
            }
        )
    }
}

@Composable
fun QuickAmountDialog(
    title: String,
    subtitle: String,
    accentColor: Color,
    onDismiss: () -> Unit,
    onConfirm: (Int, String) -> Unit
) {
    var amount by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Column {
                Text(title, fontWeight = FontWeight.ExtraBold, color = accentColor, fontSize = 18.sp)
                Text(subtitle, fontSize = 12.sp, color = TextSecondary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = amount,
                    onValueChange = { amount = it.filter { c -> c.isDigit() } },
                    label = { Text("Amount (\u20B9)") },
                    leadingIcon = {
                        Text("\u20B9", fontWeight = FontWeight.Bold, color = accentColor, modifier = Modifier.padding(start = 12.dp))
                    },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (optional)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (amount.isNotBlank()) onConfirm(amount.toInt(), note) },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Confirm", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.fillMaxWidth()) {
                Text("Cancel", color = TextSecondary)
            }
        }
    )
}

@Composable
fun PremiumTransactionItem(transaction: Transaction) {
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val isCredit = transaction.type == "CREDIT"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isCredit) RedDueLight else GreenPayLight),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = if (isCredit) "+" else "-",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isCredit) RedDue else GreenPay
                )
            }
            Spacer(Modifier.width(14.dp))
            Column {
                Text(
                    text = if (isCredit) "Credit Given" else "Payment Received",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Text(
                    text = dateFormat.format(Date(transaction.timestamp)),
                    fontSize = 12.sp,
                    color = TextSecondary
                )
                if (transaction.note.isNotBlank()) {
                    Text(
                        text = transaction.note,
                        fontSize = 12.sp,
                        color = TextSecondary.copy(alpha = 0.7f),
                        fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                    )
                }
            }
        }
        Text(
            text = "${if (isCredit) "+" else "-"}\u20B9${transaction.amount}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 16.sp,
            color = if (isCredit) RedDue else GreenPay
        )
    }
}

fun sendWhatsAppReminder(context: Context, customer: Customer) {
    val shopName = "Grama Khata"
    val message = "Namaskara ${customer.name}, your due at $shopName is \u20B9${customer.totalDue}. Please pay at your earliest convenience. \uD83D\uDE4F"
    val phone = "91${customer.phoneNumber}"
    try {
        val uri = Uri.parse("https://wa.me/$phone?text=${Uri.encode(message)}")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply { setPackage("com.whatsapp") }
        context.startActivity(intent)
    } catch (e: Exception) {
        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(fallback, "Send reminder via"))
    }
}

suspend fun getAiInsight(customer: Customer, transactions: List<Transaction>): String =
    withContext(Dispatchers.IO) {
        try {
            val totalCredit = transactions.filter { it.type == "CREDIT" }.sumOf { it.amount }
            val totalDebit  = transactions.filter { it.type == "DEBIT"  }.sumOf { it.amount }
            val prompt = """
                You are a micro-finance assistant for a village shopkeeper in India.
                Analyze this customer and give a SHORT insight (3-4 lines max).
                Customer: ${customer.name}
                Total Due: Rs.${customer.totalDue}
                Total Credit Given: Rs.$totalCredit
                Total Payments Received: Rs.$totalDebit
                Number of Transactions: ${transactions.size}
                Provide: 1. Payment behavior 2. Suggested credit limit 3. One actionable tip. Be concise. Simple English.
            """.trimIndent()

            val url = URL("http://10.0.2.2:11434/api/chat")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                setRequestProperty("Content-Type", "application/json")
                doOutput = true
                connectTimeout = 10000
                readTimeout = 30000
            }
            val body = JSONObject().apply {
                put("model", "llama3.2")
                put("stream", false)
                put("messages", JSONArray().apply {
                    put(JSONObject().apply { put("role","user"); put("content", prompt) })
                })
            }
            OutputStreamWriter(conn.outputStream).use { it.write(body.toString()) }
            if (conn.responseCode == 200) {
                JSONObject(conn.inputStream.bufferedReader().readText())
                    .getJSONObject("message").getString("content").trim()
            } else getFallbackInsight(customer, totalCredit, totalDebit, transactions.size)
        } catch (e: Exception) {
            getFallbackInsight(
                customer,
                transactions.filter { it.type == "CREDIT" }.sumOf { it.amount },
                transactions.filter { it.type == "DEBIT"  }.sumOf { it.amount },
                transactions.size
            )
        }
    }

fun getFallbackInsight(customer: Customer, totalCredit: Int, totalDebit: Int, txCount: Int): String {
    val rate = if (totalCredit > 0) (totalDebit * 100 / totalCredit) else 0
    val behavior = when { rate >= 80 -> "Good payer ✓"; rate >= 50 -> "Average payer"; else -> "Risky — low repayment ⚠" }
    val limit = when { rate >= 80 -> totalCredit + 500; rate >= 50 -> totalCredit; else -> totalCredit / 2 }
    return "Payment Behavior: $behavior ($rate% repayment)\nSuggested Credit Limit: \u20B9$limit\nTransactions: $txCount | Given: \u20B9$totalCredit | Received: \u20B9$totalDebit\nTip: ${if (rate < 50) "Ask for partial payment before extending more credit." else "Reliable customer. Can extend credit carefully."}"
}