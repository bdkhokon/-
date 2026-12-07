package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.MenuAnchorType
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Product
import com.example.data.Purchase
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.util.formatBengaliDate
import com.example.util.formatTaka
import com.example.util.toBengaliDigits

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BuyScreen(
  products: List<Product>,
  purchases: List<Purchase>,
  isSubmitting: Boolean,
  onRecordPurchase: (product: Product, quantity: Long, unitCost: Double, onDone: () -> Unit) -> Unit,
  onBack: () -> Unit,
) {
  var selectedProduct by remember(products) { mutableStateOf(products.firstOrNull()) }
  var dropdownExpanded by remember { mutableStateOf(false) }
  var qtyText by remember { mutableStateOf("") }
  var costText by remember { mutableStateOf("") }
  var errorText by remember { mutableStateOf<String?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { SubPageTopBar(title = "পণ্য ক্রয়", onBack = onBack) }

    if (products.isEmpty()) {
      item {
        EmptyNotice(
          message = "আগে \"পণ্যের তালিকা\" থেকে পণ্য যোগ করুন",
          icon = Icons.Rounded.Download,
        )
      }
    } else {
      item {
        ExposedDropdownMenuBox(
          expanded = dropdownExpanded,
          onExpandedChange = { dropdownExpanded = !dropdownExpanded },
        ) {
          OutlinedTextField(
            value =
              selectedProduct?.let { "${it.name} (স্টক ${toBengaliDigits(it.stock)})" }
                ?: "পণ্য বাছাই করুন",
            onValueChange = {},
            readOnly = true,
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dropdownExpanded) },
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier
                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth()
                .testTag("buy_product_dropdown"),
          )
          ExposedDropdownMenu(
            expanded = dropdownExpanded,
            onDismissRequest = { dropdownExpanded = false },
          ) {
            products.forEach { prod ->
              DropdownMenuItem(
                text = { Text("${prod.name} (স্টক ${toBengaliDigits(prod.stock)})") },
                onClick = {
                  selectedProduct = prod
                  dropdownExpanded = false
                },
              )
            }
          }
        }
      }

      item {
        OutlinedTextField(
          value = qtyText,
          onValueChange = { qtyText = it },
          placeholder = { Text("কত পিস কিনলেন") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("buy_quantity_input"),
        )
      }

      item {
        OutlinedTextField(
          value = costText,
          onValueChange = { costText = it },
          placeholder = { Text("প্রতি পিসের ক্রয়মূল্য") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth().testTag("buy_cost_input"),
        )
      }

      if (errorText != null) {
        item {
          Text(
            text = errorText!!,
            color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall,
          )
        }
      }

      item {
        Button(
          onClick = {
            val prod = selectedProduct
            val q = qtyText.trim().toLongOrNull()
            if (prod == null) {
              errorText = "পণ্য বাছাই করুন"
              return@Button
            }
            if (q == null || q <= 0L) {
              errorText = "সঠিক পরিমাণ দিন"
              return@Button
            }
            val c = costText.trim().toDoubleOrNull() ?: prod.costPrice
            errorText = null
            onRecordPurchase(prod, q, c) {
              qtyText = ""
              costText = ""
            }
          },
          enabled = !isSubmitting,
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("record_purchase_button"),
        ) {
          Text("স্টকে যোগ করুন", style = MaterialTheme.typography.labelLarge)
        }
      }
    }

    item {
      Text(
        text = "সাম্প্রতিক ক্রয়",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 8.dp, start = 2.dp),
      )
    }

    if (purchases.isEmpty()) {
      item { EmptyNotice(message = "এখনো কোনো ক্রয় নেই") }
    } else {
      items(purchases.take(20), key = { it.id }) { item ->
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
              Text(text = item.productName, style = MaterialTheme.typography.titleSmall)
              Text(
                text =
                  "${toBengaliDigits(item.quantity)} পিস × ${formatTaka(item.unitCost)} • ${formatBengaliDate(item.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Text(
              text = formatTaka(item.totalCost),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }
}
