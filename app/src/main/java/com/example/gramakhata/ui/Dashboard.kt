package com.example.gramakhata.ui

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.gramakhata.data.Customer
import com.example.gramakhata.data.Transaction
import com.example.gramakhata.viewmodel.KhataViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

// ── Brand Colors ──────────────────────────────────────────────────────────────
val Saffron       = Color(0xFFE8650A)
val SaffronLight  = Color(0xFFFFF3EB)
val SaffronDark   = Color(0xFFB84D00)
val EarthBrown    = Color(0xFF5D3A1A)
val CreamBg       = Color(0xFFFDF6EE)
val GreenPay      = Color(0xFF2E7D32)
val GreenPayLight = Color(0xFFE8F5E9)
val RedDue        = Color(0xFFC62828)
val RedDueLight   = Color(0xFFFFEBEE)
val CardWhite     = Color(0xFFFFFFFF)
val TextPrimary   = Color(0xFF1A0A00)
val TextSecondary = Color(0xFF7A5C3E)
val WhatsAppGreen = Color(0xFF25D366)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DashboardScreen(
    viewModel: KhataViewModel,
    onNavigateToCustomerDetail: (Int) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToProfile: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val customers by viewModel.customers.collectAsState(initial = emptyList())
    val recentTransactions by viewModel.recentTransactions.collectAsState(initial = emptyList())

    var showAddCustomerDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var reportText by remember { mutableStateOf("") }

    val totalDue = customers.sumOf { it.totalDue }

    Scaffold(
        containerColor = CreamBg,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            "ಗ್ರಾಮ ಖಾತಾ",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 20.sp,
                            color = CardWhite
                        )
                        Text(
                            "Grama Khata",
                            fontSize = 11.sp,
                            color = CardWhite.copy(alpha = 0.75f)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onNavigateToProfile) {
                        Icon(Icons.Default.AccountCircle, contentDescription = "Profile", tint = CardWhite)
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings", tint = CardWhite)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Saffron)
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showAddCustomerDialog = true },
                containerColor = Saffron,
                contentColor = CardWhite,
                icon = { Icon(Icons.Default.PersonAdd, contentDescription = null) },
                text = { Text("Add Customer", fontWeight = FontWeight.Bold) }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            // ── Hero Summary Card ──────────────────────────────────────────
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(listOf(Saffron, SaffronDark))
                        )
                        .padding(24.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("Total Outstanding", color = CardWhite.copy(alpha = 0.85f), fontSize = 13.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "\u20B9$totalDue",
                            color = CardWhite,
                            fontSize = 48.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${customers.size} customers",
                            color = CardWhite.copy(alpha = 0.75f),
                            fontSize = 13.sp
                        )
                        Spacer(Modifier.height(16.dp))
                        // Daily report button inside hero
                        OutlinedButton(
                            onClick = {
                                scope.launch {
                                    reportText = viewModel.generateDailyReport()
                                    showReportDialog = true
                                }
                            },
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = CardWhite),
                            border = androidx.compose.foundation.BorderStroke(1.dp, CardWhite.copy(alpha = 0.6f))
                        ) {
                            Icon(Icons.Default.Assessment, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Daily Report", fontSize = 13.sp)
                        }
                    }
                }
            }

            // ── Section Header ─────────────────────────────────────────────
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Due Dashboard",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 18.sp,
                        color = TextPrimary
                    )
                    Text(
                        "Highest first",
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                }
            }

            // ── Customer List ──────────────────────────────────────────────
            if (customers.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                Icons.Default.PeopleAlt,
                                contentDescription = null,
                                modifier = Modifier.size(64.dp),
                                tint = TextSecondary.copy(alpha = 0.4f)
                            )
                            Spacer(Modifier.height(12.dp))
                            Text("No customers yet", color = TextSecondary, fontSize = 15.sp)
                            Text("Tap + to add your first customer", color = TextSecondary.copy(alpha = 0.6f), fontSize = 13.sp)
                        }
                    }
                }
            } else {
                items(customers) { customer ->
                    PremiumCustomerCard(
                        customer = customer,
                        onClick = { onNavigateToCustomerDetail(customer.id) }
                    )
                }
            }
        }
    }

    if (showAddCustomerDialog) {
        AddCustomerDialog(
            onDismiss = { showAddCustomerDialog = false },
            onConfirm = { name, phone, address ->
                viewModel.addCustomer(name, phone, address)
                showAddCustomerDialog = false
            }
        )
    }

    if (showReportDialog) {
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = {
                Text("Daily Collection Report", fontWeight = FontWeight.Bold, color = TextPrimary)
            },
            text = {
                Text(
                    text = reportText,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                    color = TextPrimary
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, reportText)
                            putExtra(Intent.EXTRA_SUBJECT, "Grama Khata Daily Report")
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Report via"))
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Saffron)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Close") }
            },
            containerColor = CardWhite
        )
    }
}

@Composable
fun PremiumCustomerCard(customer: Customer, onClick: () -> Unit) {
    val initials = customer.name.split(" ")
        .take(2).joinToString("") { it.firstOrNull()?.uppercase() ?: "" }

    // Pick a deterministic color per customer based on name hash
    val avatarColors = listOf(
        Color(0xFFE57373), Color(0xFF81C784), Color(0xFF64B5F6),
        Color(0xFFFFB74D), Color(0xFF9575CD), Color(0xFF4DB6AC)
    )
    val avatarColor = avatarColors[Math.abs(customer.name.hashCode()) % avatarColors.size]

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp)
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Avatar with initials (photo placeholder)
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(avatarColor),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = initials,
                    color = CardWhite,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = customer.name,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Phone,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = TextSecondary
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(customer.phoneNumber, fontSize = 13.sp, color = TextSecondary)
                }
            }

            Spacer(Modifier.width(8.dp))

            // Due amount badge
            Column(horizontalAlignment = Alignment.End) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (customer.totalDue > 0) RedDueLight else GreenPayLight)
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text(
                        text = "\u20B9${customer.totalDue}",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = if (customer.totalDue > 0) RedDue else GreenPay
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = if (customer.totalDue > 0) "due" else "clear",
                    fontSize = 11.sp,
                    color = if (customer.totalDue > 0) RedDue else GreenPay
                )
            }

            Spacer(Modifier.width(4.dp))
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = TextSecondary.copy(alpha = 0.4f),
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun AddCustomerDialog(
    onDismiss: () -> Unit,
    onConfirm: (String, String, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        title = {
            Text("New Customer", fontWeight = FontWeight.ExtraBold, color = TextPrimary)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Full Name") },
                    leadingIcon = { Icon(Icons.Default.Person, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("Phone Number") },
                    leadingIcon = { Icon(Icons.Default.Phone, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Address (optional)") },
                    leadingIcon = { Icon(Icons.Default.Home, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { if (name.isNotBlank()) onConfirm(name, phone, address) },
                colors = ButtonDefaults.buttonColors(containerColor = Saffron)
            ) {
                Text("Add Customer", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel", color = TextSecondary) }
        }
    )
}

// Keep TransactionDashboardItem for reuse
@Composable
fun TransactionDashboardItem(transaction: Transaction) {
    val dateFormat = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault())
    val dateString = dateFormat.format(Date(transaction.timestamp))
    val isCredit = transaction.type == "CREDIT"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isCredit) RedDueLight else GreenPayLight),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isCredit) Icons.Default.TrendingUp else Icons.Default.TrendingDown,
                    contentDescription = null,
                    tint = if (isCredit) RedDue else GreenPay,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = if (isCredit) "Credit (Give)" else "Payment (Take)",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = TextPrimary
                )
                Text(text = dateString, fontSize = 12.sp, color = TextSecondary)
            }
        }
        Text(
            text = "${if (isCredit) "+" else "-"}\u20B9${transaction.amount}",
            fontWeight = FontWeight.ExtraBold,
            fontSize = 15.sp,
            color = if (isCredit) RedDue else GreenPay
        )
    }
}