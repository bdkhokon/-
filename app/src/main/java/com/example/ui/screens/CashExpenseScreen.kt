package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Expense
import com.example.ui.ShopDashboardData
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.ui.components.SummaryBar
import com.example.ui.theme.HeroNavyMid
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.HeroTealEnd
import com.example.util.formatBengaliDate
import com.example.util.formatTaka

@Composable
fun CashBoxScreen(
  data: ShopDashboardData,
  onBack: () -> Unit,
) {
  val cashFromSales = data.sales.sumOf { it.paid }
  val cashFromDueCollected = data.dueCollections.sumOf { it.amount }
  val purchaseCost = data.purchases.sumOf { it.totalCost }
  val expenseCost = data.expenses.sumOf { it.amount }
  val currentCash = cashFromSales + cashFromDueCollected - purchaseCost - expenseCost

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item { SubPageTopBar(title = "ক্যাশ বাক্স", onBack = onBack) }

    item {
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(HeroNavyStart, HeroNavyMid, HeroTealEnd)))
            .padding(24.dp),
        contentAlignment = Alignment.Center,
      ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
          Text(
            text = "বর্তমান ক্যাশ",
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyLarge,
          )
          Spacer(Modifier.height(6.dp))
          Text(
            text = formatTaka(currentCash),
            color = Color.White,
            style = MaterialTheme.typography.displayLarge,
          )
        }
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          label = "বিক্রি থেকে নগদ",
          value = formatTaka(cashFromSales),
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "বাকি আদায়",
          value = formatTaka(cashFromDueCollected),
          modifier = Modifier.weight(1f),
        )
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard(
          label = "ক্রয় খরচ",
          value = formatTaka(purchaseCost),
          modifier = Modifier.weight(1f),
        )
        KpiCard(
          label = "দোকান খরচ",
          value = formatTaka(expenseCost),
          modifier = Modifier.weight(1f),
        )
      }
    }
  }
}

@Composable
fun ExpenseScreen(
  expenses: List<Expense>,
  isSubmitting: Boolean,
  onAddExpense: (title: String, amount: Double, onDone: () -> Unit) -> Unit,
  onBack: () -> Unit,
) {
  var title by remember { mutableStateOf("") }
  var amountText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  val totalExpense = remember(expenses) { expenses.sumOf { it.amount } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { SubPageTopBar(title = "দোকানের খরচ", onBack = onBack) }

    item {
      OutlinedTextField(
        value = title,
        onValueChange = { title = it },
        placeholder = { Text("খরচের বিবরণ (যেমন: ভাড়া)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_title_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = amountText,
        onValueChange = { amountText = it },
        placeholder = { Text("টাকা") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("expense_amount_input"),
      )
      if (errorText != null) {
        Spacer(Modifier.height(6.dp))
        Text(
          text = errorText!!,
          color = MaterialTheme.colorScheme.error,
          style = MaterialTheme.typography.bodySmall,
        )
      }
      Spacer(Modifier.height(10.dp))
      Button(
        onClick = {
          val cleanTitle = title.trim()
          val amt = amountText.trim().toDoubleOrNull()
          if (cleanTitle.isEmpty() || amt == null || amt <= 0.0) {
            errorText = "বিবরণ ও সঠিক টাকা দিন"
          } else {
            errorText = null
            onAddExpense(cleanTitle, amt) {
              title = ""
              amountText = ""
            }
          }
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_expense_button"),
      ) {
        Text("খরচ যোগ করুন", style = MaterialTheme.typography.labelLarge)
      }
    }

    item {
      SummaryBar(label = "মোট খরচ", value = formatTaka(totalExpense))
    }

    if (expenses.isEmpty()) {
      item { EmptyNotice(message = "কোনো খরচ নেই", icon = Icons.AutoMirrored.Rounded.ReceiptLong) }
    } else {
      items(expenses, key = { it.id }) { exp ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(text = exp.title, style = MaterialTheme.typography.titleSmall)
              Text(
                text = formatBengaliDate(exp.createdAt),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = formatTaka(exp.amount),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}

@Composable
fun KpiCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 1.dp,
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}
