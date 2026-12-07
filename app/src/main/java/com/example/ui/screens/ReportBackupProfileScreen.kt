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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.BrightnessMedium
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Print
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Upload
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.ShopDashboardData
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.ui.theme.AlertRed
import com.example.ui.theme.HeroNavyMid
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.HeroTealEnd
import com.example.util.PrintHelper
import com.example.util.formatBengaliDateTime
import com.example.util.formatTaka
import com.example.util.isToday
import com.example.util.toBengaliDigits

@Composable
fun ReportScreen(
  data: ShopDashboardData,
  onBack: () -> Unit,
) {
  val context = LocalContext.current
  val todaySales = remember(data.sales) { data.sales.filter { isToday(it.createdAt) } }
  val todayTotal = remember(todaySales) { todaySales.sumOf { it.total } }
  val allSalesTotal = remember(data.sales) { data.sales.sumOf { it.total } }
  val stockValue = remember(data.products) { data.products.sumOf { it.stock * it.costPrice } }
  val totalProfit = remember(data.sales) { data.sales.sumOf { it.profit } }
  val totalDue = remember(data.dues) { data.dues.filter { it.amount > 0.0 }.sumOf { it.amount } }
  val lowStockProducts = remember(data.products) { data.products.filter { it.stock <= 5L } }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item { SubPageTopBar(title = "বিক্রির রিপোর্ট", onBack = onBack) }

    item {
      Button(
        onClick = {
          PrintHelper.printSalesReport(
            context = context,
            shopName = data.profile.shopName,
            todaySalesCount = todaySales.size,
            todaySalesTotal = todayTotal,
            totalSales = allSalesTotal,
            totalProfit = totalProfit,
            totalDue = totalDue,
            products = data.products,
          )
        },
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("print_report_button"),
      ) {
        Icon(Icons.Rounded.Print, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("রিপোর্ট প্রিন্ট করুন", style = MaterialTheme.typography.labelLarge)
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard("আজকের বিক্রি", formatTaka(todayTotal), Modifier.weight(1f))
        KpiCard("সর্বমোট বিক্রি", formatTaka(allSalesTotal), Modifier.weight(1f))
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard("স্টকের মূল্য", formatTaka(stockValue), Modifier.weight(1f))
        KpiCard("আনুমানিক লাভ", formatTaka(totalProfit), Modifier.weight(1f))
      }
    }

    item {
      Text(
        text = "স্টক কম আছে",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp),
      )
    }

    if (lowStockProducts.isEmpty()) {
      item { EmptyNotice(message = "সব পণ্যের স্টক ঠিক আছে") }
    } else {
      items(lowStockProducts, key = { "low_${it.id}" }) { prod ->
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
            Text(text = prod.name, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${toBengaliDigits(prod.stock)} পিস",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = AlertRed,
            )
          }
        }
      }
    }

    item {
      Text(
        text = "সাম্প্রতিক বিক্রি",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp),
      )
    }

    if (data.sales.isEmpty()) {
      item { EmptyNotice(message = "এখনো বিক্রি হয়নি") }
    } else {
      items(data.sales.take(20), key = { it.id }) { sale ->
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "${toBengaliDigits(sale.itemCount)} পিস বিক্রি",
                style = MaterialTheme.typography.titleSmall,
              )
              val customerSuffix =
                if (sale.customerName.isNotBlank()) " • ${sale.customerName}" else ""
              Text(
                text = "${formatBengaliDateTime(sale.createdAt)}$customerSuffix",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
              Text(
                text = formatTaka(sale.total),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              IconButton(
                onClick = {
                  PrintHelper.printSaleReceipt(context, data.profile.shopName, sale)
                }
              ) {
                Icon(
                  imageVector = Icons.Rounded.Print,
                  contentDescription = "রসিদ প্রিন্ট করুন",
                  tint = MaterialTheme.colorScheme.primary,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
fun BackupScreen(
  isSubmitting: Boolean,
  onExportBackup: () -> Unit,
  onImportBackup: () -> Unit,
  onResetAll: () -> Unit,
  onBack: () -> Unit,
) {
  var showResetConfirm by remember { mutableStateOf(false) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item { SubPageTopBar(title = "ডাটা ব্যাকআপ", onBack = onBack) }

    item {
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.10f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.CloudDone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "আপনার সব হিসাব Google অ্যাকাউন্টের মাধ্যমে ক্লাউডে স্বয়ংক্রিয়ভাবে সংরক্ষিত থাকে। চাইলে JSON ফাইল হিসেবেও ব্যাকআপ নিতে বা রিস্টোর করতে পারেন।",
            style = MaterialTheme.typography.bodyMedium,
          )
        }
      }
    }

    item {
      Button(
        onClick = onExportBackup,
        enabled = !isSubmitting,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("export_backup_button"),
      ) {
        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("ব্যাকআপ ডাউনলোড করুন (JSON)", style = MaterialTheme.typography.labelLarge)
      }
    }

    item {
      OutlinedButton(
        onClick = onImportBackup,
        enabled = !isSubmitting,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("import_backup_button"),
      ) {
        Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("ব্যাকআপ রিস্টোর করুন", style = MaterialTheme.typography.labelLarge)
      }
    }

    item {
      Spacer(Modifier.height(12.dp))
      Button(
        onClick = { showResetConfirm = true },
        enabled = !isSubmitting,
        colors = ButtonDefaults.buttonColors(containerColor = AlertRed, contentColor = Color.White),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("reset_all_data_button"),
      ) {
        Icon(Icons.Rounded.DeleteForever, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("সব ডাটা মুছুন", style = MaterialTheme.typography.labelLarge)
      }
    }
  }

  if (showResetConfirm) {
    AlertDialog(
      onDismissRequest = { showResetConfirm = false },
      title = { Text("সব ডাটা মুছে যাবে") },
      text = { Text("আপনার দোকানের সব পণ্য, বিক্রি, খরচ ও বাকি খাতার তথ্য মুছে ফেলা হবে। নিশ্চিত?") },
      confirmButton = {
        TextButton(
          onClick = {
            showResetConfirm = false
            onResetAll()
          },
          colors = ButtonDefaults.textButtonColors(contentColor = AlertRed),
        ) { Text("হ্যাঁ, মুছুন") }
      },
      dismissButton = {
        TextButton(onClick = { showResetConfirm = false }) { Text("না") }
      },
    )
  }
}

@Composable
fun ProfileScreen(
  data: ShopDashboardData,
  userEmail: String?,
  isSubmitting: Boolean,
  onSaveShopName: (String) -> Unit,
  onToggleTheme: () -> Unit,
  onSignOut: () -> Unit,
) {
  var shopNameInput by remember(data.profile.shopName) { mutableStateOf(data.profile.shopName) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = "প্রোফাইল",
        style = MaterialTheme.typography.headlineMedium,
        modifier = Modifier.padding(bottom = 4.dp),
      )
    }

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
          Icon(
            imageVector = Icons.Rounded.Storefront,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(52.dp),
          )
          Spacer(Modifier.height(10.dp))
          Text(
            text = data.profile.shopName,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
          )
          Text(
            text = "${data.profile.planName} প্ল্যান",
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyMedium,
          )
          if (!userEmail.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
              text = userEmail,
              color = Color.White.copy(alpha = 0.72f),
              style = MaterialTheme.typography.bodySmall,
            )
          }
        }
      }
    }

    item {
      Text(
        text = "দোকানের নাম বদলান",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(6.dp))
      OutlinedTextField(
        value = shopNameInput,
        onValueChange = { shopNameInput = it },
        singleLine = true,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth().testTag("shop_name_input"),
      )
      Spacer(Modifier.height(8.dp))
      Button(
        onClick = {
          val clean = shopNameInput.trim().ifEmpty { data.profile.shopName }
          onSaveShopName(clean)
        },
        enabled = !isSubmitting,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("save_shop_name_button"),
      ) {
        Text("সেভ করুন", style = MaterialTheme.typography.labelLarge)
      }
    }

    item {
      OutlinedButton(
        onClick = onToggleTheme,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("profile_theme_button"),
      ) {
        Icon(Icons.Rounded.BrightnessMedium, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("লাইট / ডার্ক থিম বদলান")
      }
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        KpiCard("মোট পণ্য", toBengaliDigits(data.products.size), Modifier.weight(1f))
        KpiCard("মোট বিক্রয়", "${toBengaliDigits(data.sales.size)} বার", Modifier.weight(1f))
      }
    }

    item {
      OutlinedButton(
        onClick = onSignOut,
        colors = ButtonDefaults.outlinedButtonColors(contentColor = AlertRed),
        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.5f)),
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("sign_out_button"),
      ) {
        Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text("লগ আউট করুন", style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}
