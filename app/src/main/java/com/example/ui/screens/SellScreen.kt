package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingCartCheckout
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.CustomerDue
import com.example.data.Product
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.ui.components.SummaryBar
import com.example.ui.theme.AlertRed
import com.example.util.formatTaka
import com.example.util.toBengaliDigits

@Composable
fun SellScreen(
  products: List<Product>,
  dues: List<CustomerDue>,
  shopName: String,
  cartQuantities: Map<String, Long>,
  isSubmitting: Boolean,
  onAdjustQuantity: (Product, Long) -> Unit,
  onScanBarcode: (String) -> Boolean,
  onCompleteSale: (paidAmount: Double?, customerName: String) -> Unit,
  onBack: () -> Unit,
) {
  var searchOrBarcode by remember { mutableStateOf("") }
  var paidText by remember { mutableStateOf("") }
  var customerName by remember { mutableStateOf("") }
  var showScanner by remember { mutableStateOf(false) }

  val filteredProducts =
    remember(products, searchOrBarcode) {
      val q = searchOrBarcode.trim()
      if (q.isEmpty()) products
      else products.filter {
        it.name.contains(q, ignoreCase = true) || it.barcode.contains(q, ignoreCase = true)
      }
    }

  val totalAmount =
    remember(products, cartQuantities) {
      products.sumOf { p -> (cartQuantities[p.id] ?: 0L) * p.sellPrice }
    }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { SubPageTopBar(title = "পণ্য বিক্রয়", onBack = onBack) }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = searchOrBarcode,
          onValueChange = { searchOrBarcode = it },
          placeholder = { Text("বারকোড / পণ্যের নাম লিখুন") },
          leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
          singleLine = true,
          keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
          keyboardActions =
            KeyboardActions(
              onSearch = {
                if (searchOrBarcode.isNotBlank() && onScanBarcode(searchOrBarcode)) {
                  searchOrBarcode = ""
                }
              }
            ),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.weight(1f).testTag("sell_search_input"),
        )
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.size(54.dp),
        ) {
          IconButton(
            onClick = { showScanner = true },
            modifier = Modifier.testTag("sell_scan_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.QrCodeScanner,
              contentDescription = "ক্যামেরা দিয়ে বারকোড স্ক্যান করুন",
              tint = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }

    if (products.isEmpty()) {
      item {
        EmptyNotice(
          message = "আগে \"পণ্যের তালিকা\" থেকে পণ্য যোগ করুন",
          icon = Icons.Rounded.ShoppingCartCheckout,
        )
      }
    } else if (filteredProducts.isEmpty()) {
      item { EmptyNotice(message = "কোনো পণ্য পাওয়া যায়নি") }
    } else {
      items(filteredProducts, key = { it.id }) { product ->
        val qty = cartQuantities[product.id] ?: 0L
        val isLowStock = product.stock <= 5L
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shadowElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
              Text(text = product.name, style = MaterialTheme.typography.titleSmall)
              Text(
                text = "${formatTaka(product.sellPrice)} • স্টক ${toBengaliDigits(product.stock)}",
                style = MaterialTheme.typography.bodySmall,
                color = if (isLowStock) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp),
              ) {
                IconButton(
                  onClick = { onAdjustQuantity(product, -1L) },
                  enabled = qty > 0L,
                ) {
                  Icon(Icons.Rounded.Remove, contentDescription = "কমান", modifier = Modifier.size(18.dp))
                }
              }
              Text(
                text = toBengaliDigits(qty),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(28.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
              )
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.size(40.dp),
              ) {
                IconButton(
                  onClick = { onAdjustQuantity(product, 1L) },
                  enabled = qty < product.stock,
                ) {
                  Icon(Icons.Rounded.Add, contentDescription = "বাড়ান", modifier = Modifier.size(18.dp))
                }
              }
            }
          }
        }
      }
    }

    item {
      Spacer(Modifier.height(4.dp))
      SummaryBar(label = "মোট", value = formatTaka(totalAmount))
    }

    item {
      OutlinedTextField(
        value = paidText,
        onValueChange = { paidText = it },
        placeholder = { Text("নগদ পেয়েছেন (খালি = পুরো টাকা)") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("sell_paid_input"),
      )
      Spacer(Modifier.height(8.dp))
      OutlinedTextField(
        value = customerName,
        onValueChange = { customerName = it },
        placeholder = { Text("কাস্টমারের নাম (বাকি হলে আবশ্যক)") },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("sell_customer_input"),
      )
      Spacer(Modifier.height(10.dp))
      Button(
        onClick = {
          val parsedPaid = paidText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
          onCompleteSale(parsedPaid, customerName)
          paidText = ""
          customerName = ""
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(16.dp),
        colors =
          ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
          ),
        modifier =
          Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("complete_sale_button"),
      ) {
        if (isSubmitting) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = MaterialTheme.colorScheme.onPrimary,
            strokeWidth = 2.dp,
          )
        } else {
          Text("বিক্রি সম্পন্ন করুন", style = MaterialTheme.typography.labelLarge)
        }
      }
    }
  }

  if (showScanner) {
    BarcodeScannerDialog(
      onBarcodeScanned = { code ->
        showScanner = false
        onScanBarcode(code)
      },
      onDismiss = { showScanner = false },
    )
  }
}
