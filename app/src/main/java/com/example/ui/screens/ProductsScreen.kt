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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.Product
import com.example.ui.components.BarcodeScannerDialog
import com.example.ui.components.Code128Canvas
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.ui.theme.AlertRed
import com.example.util.PrintHelper
import com.example.util.formatTaka
import com.example.util.toBengaliDigits

@Composable
fun ProductsScreen(
  products: List<Product>,
  shopName: String,
  isSubmitting: Boolean,
  onAddProduct: (name: String, cost: Double, sell: Double, stock: Long, barcode: String, onClear: () -> Unit) -> Unit,
  onUpdateProduct: (productId: String, name: String, cost: Double, sell: Double, stock: Long, barcode: String, onDone: () -> Unit) -> Unit,
  onDeleteProduct: (String) -> Unit,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  var name by remember { mutableStateOf("") }
  var costText by remember { mutableStateOf("") }
  var sellText by remember { mutableStateOf("") }
  var stockText by remember { mutableStateOf("") }
  var barcodeText by remember { mutableStateOf("") }
  var formError by remember { mutableStateOf<String?>(null) }

  var showScannerForForm by remember { mutableStateOf(false) }
  var labelProduct by remember { mutableStateOf<Product?>(null) }
  var labelCopiesText by remember { mutableStateOf("1") }
  var deleteTarget by remember { mutableStateOf<Product?>(null) }
  var editTarget by remember { mutableStateOf<Product?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { SubPageTopBar(title = "পণ্যের তালিকা", onBack = onBack) }

    item {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = { Text("পণ্যের নাম") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("product_name_input"),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = costText,
              onValueChange = { costText = it },
              placeholder = { Text("ক্রয়মূল্য") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).testTag("product_cost_input"),
            )
            OutlinedTextField(
              value = sellText,
              onValueChange = { sellText = it },
              placeholder = { Text("বিক্রয়মূল্য") },
              singleLine = true,
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).testTag("product_sell_input"),
            )
          }
          OutlinedTextField(
            value = stockText,
            onValueChange = { stockText = it },
            placeholder = { Text("প্রাথমিক স্টক") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().testTag("product_stock_input"),
          )
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            OutlinedTextField(
              value = barcodeText,
              onValueChange = { barcodeText = it },
              placeholder = { Text("বারকোড (খালি রাখলে অটো)") },
              singleLine = true,
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.weight(1f).testTag("product_barcode_input"),
            )
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.size(54.dp),
            ) {
              IconButton(
                onClick = { showScannerForForm = true },
                modifier = Modifier.testTag("product_scan_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.QrCodeScanner,
                  contentDescription = "বারকোড স্ক্যান করুন",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }

          if (formError != null) {
            Text(
              text = formError!!,
              color = AlertRed,
              style = MaterialTheme.typography.bodySmall,
            )
          }

          Button(
            onClick = {
              val cleanName = name.trim()
              val sell = sellText.trim().toDoubleOrNull()
              val cost = costText.trim().toDoubleOrNull() ?: 0.0
              val stock = stockText.trim().toLongOrNull() ?: 0L
              if (cleanName.isEmpty() || sell == null || sell <= 0.0) {
                formError = "নাম ও সঠিক বিক্রয়মূল্য দিন"
              } else {
                formError = null
                onAddProduct(cleanName, cost, sell, stock, barcodeText) {
                  name = ""
                  costText = ""
                  sellText = ""
                  stockText = ""
                  barcodeText = ""
                }
              }
            },
            enabled = !isSubmitting,
            shape = RoundedCornerShape(16.dp),
            modifier =
              Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("add_product_button"),
          ) {
            Text("পণ্য যোগ করুন", style = MaterialTheme.typography.labelLarge)
          }

          if (products.isNotEmpty()) {
            OutlinedButton(
              onClick = {
                PrintHelper.printProductLabels(
                  context = context,
                  shopName = shopName,
                  items = products.map { it to 1 },
                )
              },
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
              Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.width(8.dp))
              Text("সব পণ্যের বারকোড লেবেল প্রিন্ট")
            }
          }
        }
      }
    }

    item {
      Text(
        text = "সব পণ্য (${toBengaliDigits(products.size)})",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp),
      )
    }

    if (products.isEmpty()) {
      item { EmptyNotice(message = "কোনো পণ্য নেই", icon = Icons.Rounded.Inventory2) }
    } else {
      items(products, key = { it.id }) { product ->
        val low = product.stock <= 5L
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          shadowElevation = 1.dp,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.Top,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = product.name, style = MaterialTheme.typography.titleMedium)
                Text(
                  text = "ক্রয় ${formatTaka(product.costPrice)} • বিক্রয় ${formatTaka(product.sellPrice)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = "স্টক: ${toBengaliDigits(product.stock)}${if (low) " (কম!)" else ""}",
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = if (low) AlertRed else MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }

              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                  onClick = {
                    labelProduct = product
                    labelCopiesText = "1"
                  },
                ) {
                  Icon(
                    imageVector = Icons.Rounded.QrCode2,
                    contentDescription = "লেবেল প্রিন্ট",
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
                IconButton(onClick = { editTarget = product }) {
                  Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = "সম্পাদনা",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                IconButton(onClick = { deleteTarget = product }) {
                  Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "মুছুন",
                    tint = AlertRed,
                  )
                }
              }
            }

            if (product.barcode.isNotBlank()) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Code128Canvas(
                  barcode = product.barcode,
                  modifier = Modifier.width(120.dp).height(32.dp),
                )
                Text(
                  text = product.barcode,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }
  }

  if (showScannerForForm) {
    BarcodeScannerDialog(
      onBarcodeScanned = { code ->
        barcodeText = code
        showScannerForForm = false
      },
      onDismiss = { showScannerForForm = false },
    )
  }

  labelProduct?.let { prod ->
    AlertDialog(
      onDismissRequest = { labelProduct = null },
      title = { Text("বারকোড লেবেল প্রিন্ট") },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("${prod.name} (${formatTaka(prod.sellPrice)})")
          OutlinedTextField(
            value = labelCopiesText,
            onValueChange = { labelCopiesText = it },
            label = { Text("কতটি লেবেল প্রিন্ট করবেন?") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          )
        }
      },
      confirmButton = {
        TextButton(
          onClick = {
            val copies = labelCopiesText.toIntOrNull()?.coerceIn(1, 200) ?: 1
            labelProduct = null
            PrintHelper.printProductLabels(context, shopName, listOf(prod to copies))
          }
        ) { Text("প্রিন্ট করুন") }
      },
      dismissButton = {
        TextButton(onClick = { labelProduct = null }) { Text("বাতিল") }
      },
    )
  }

  deleteTarget?.let { prod ->
    AlertDialog(
      onDismissRequest = { deleteTarget = null },
      title = { Text("পণ্যটি মুছবেন?") },
      text = { Text("${prod.name} স্থায়ীভাবে মুছে যাবে।") },
      confirmButton = {
        TextButton(
          onClick = {
            onDeleteProduct(prod.id)
            deleteTarget = null
          },
          colors = ButtonDefaults.textButtonColors(contentColor = AlertRed),
        ) { Text("মুছুন") }
      },
      dismissButton = {
        TextButton(onClick = { deleteTarget = null }) { Text("না") }
      },
    )
  }

  editTarget?.let { prod ->
    EditProductDialog(
      product = prod,
      onSave = { n, c, s, q, b ->
        onUpdateProduct(prod.id, n, c, s, q, b) { editTarget = null }
      },
      onDismiss = { editTarget = null },
    )
  }
}

@Composable
private fun EditProductDialog(
  product: Product,
  onSave: (String, Double, Double, Long, String) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf(product.name) }
  var cost by remember { mutableStateOf(product.costPrice.toString()) }
  var sell by remember { mutableStateOf(product.sellPrice.toString()) }
  var stock by remember { mutableStateOf(product.stock.toString()) }
  var barcode by remember { mutableStateOf(product.barcode) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("পণ্য সম্পাদনা") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("নাম") }, singleLine = true)
        OutlinedTextField(
          value = cost,
          onValueChange = { cost = it },
          label = { Text("ক্রয়মূল্য") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
        )
        OutlinedTextField(
          value = sell,
          onValueChange = { sell = it },
          label = { Text("বিক্রয়মূল্য") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
        )
        OutlinedTextField(
          value = stock,
          onValueChange = { stock = it },
          label = { Text("স্টক") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          singleLine = true,
        )
        OutlinedTextField(value = barcode, onValueChange = { barcode = it }, label = { Text("বারকোড") }, singleLine = true)
      }
    },
    confirmButton = {
      TextButton(
        onClick = {
          val s = sell.toDoubleOrNull() ?: product.sellPrice
          val c = cost.toDoubleOrNull() ?: product.costPrice
          val q = stock.toLongOrNull() ?: product.stock
          if (name.isNotBlank() && s > 0.0 && barcode.isNotBlank()) {
            onSave(name.trim(), c, s, q, barcode.trim())
          }
        }
      ) { Text("সেভ করুন") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
