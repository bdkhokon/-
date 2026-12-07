package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import com.example.data.CustomerDue
import com.example.ui.components.EmptyNotice
import com.example.ui.components.SubPageTopBar
import com.example.ui.components.SummaryBar
import com.example.ui.theme.AlertRed
import com.example.util.formatTaka

@Composable
fun DueScreen(
  dues: List<CustomerDue>,
  shopName: String,
  isSubmitting: Boolean,
  onAddDue: (name: String, phone: String, amount: Double, onDone: () -> Unit) -> Unit,
  onCollectDue: (due: CustomerDue, amount: Double, onDone: () -> Unit) -> Unit,
  onUpdatePhone: (dueId: String, phone: String) -> Unit,
  onBack: () -> Unit,
  smsFocusMode: Boolean = false,
) {
  val context = LocalContext.current
  val activeDues = remember(dues) { dues.filter { it.amount > 0.0 } }
  val totalDue = remember(activeDues) { activeDues.sumOf { it.amount } }

  var showAddDialog by remember { mutableStateOf(false) }
  var collectTarget by remember { mutableStateOf<CustomerDue?>(null) }
  var phoneEditTarget by remember { mutableStateOf<CustomerDue?>(null) }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 110.dp),
    verticalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    item {
      SubPageTopBar(
        title = if (smsFocusMode) "বাকি তাগাদা (SMS)" else "বাকি খাতা",
        onBack = onBack,
      )
    }

    item {
      SummaryBar(
        label = "মোট বাকি",
        value = formatTaka(totalDue),
        valueColor = if (totalDue > 0.0) AlertRed else MaterialTheme.colorScheme.primary,
      )
    }

    if (!smsFocusMode) {
      item {
        Button(
          onClick = { showAddDialog = true },
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth().height(50.dp).testTag("add_due_button"),
        ) {
          Text("+ নতুন বাকি লিখুন", style = MaterialTheme.typography.labelLarge)
        }
      }
    } else {
      item {
        Text(
          text = "বাকি থাকা কাস্টমারদের ফোনে সরাসরি SMS বা কলের মাধ্যমে তাগাদা পাঠান:",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (activeDues.isEmpty()) {
      item { EmptyNotice(message = "কোনো বাকি নেই 🎉", icon = Icons.Rounded.AutoStories) }
    } else {
      items(activeDues, key = { it.id }) { due ->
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
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(text = due.customerName, style = MaterialTheme.typography.titleMedium)
                Row(verticalAlignment = Alignment.CenterVertically) {
                  Text(
                    text = if (due.phone.isNotBlank()) due.phone else "ফোন নম্বর নেই",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                  IconButton(
                    onClick = { phoneEditTarget = due },
                    modifier = Modifier.size(28.dp),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Edit,
                      contentDescription = "ফোন নম্বর পরিবর্তন",
                      modifier = Modifier.size(14.dp),
                      tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }

              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Text(
                  text = formatTaka(due.amount),
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = AlertRed,
                )
                FilledTonalButton(
                  onClick = { collectTarget = due },
                  shape = RoundedCornerShape(12.dp),
                  contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                ) {
                  Text("জমা", color = MaterialTheme.colorScheme.primary)
                }
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              FilledTonalButton(
                onClick = {
                  val body =
                    "প্রিয় ${due.customerName}, $shopName-এ আপনার ${formatTaka(due.amount)} বাকি রয়েছে। অনুগ্রহ করে পরিশোধ করুন। ধন্যবাদ।"
                  val uri = Uri.parse("smsto:${due.phone}")
                  val intent = Intent(Intent.ACTION_SENDTO, uri).apply {
                    putExtra("sms_body", body)
                  }
                  context.startActivity(intent)
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f),
              ) {
                Icon(Icons.Rounded.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SMS তাগাদা")
              }

              if (due.phone.isNotBlank()) {
                FilledTonalButton(
                  onClick = {
                    val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${due.phone}"))
                    context.startActivity(intent)
                  },
                  shape = RoundedCornerShape(12.dp),
                  modifier = Modifier.weight(1f),
                ) {
                  Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(Modifier.width(6.dp))
                  Text("কল করুন")
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AddDueDialog(
      isSubmitting = isSubmitting,
      onConfirm = { name, phone, amount ->
        onAddDue(name, phone, amount) { showAddDialog = false }
      },
      onDismiss = { showAddDialog = false },
    )
  }

  collectTarget?.let { target ->
    CollectDueDialog(
      due = target,
      isSubmitting = isSubmitting,
      onConfirm = { amt ->
        onCollectDue(target, amt) { collectTarget = null }
      },
      onDismiss = { collectTarget = null },
    )
  }

  phoneEditTarget?.let { target ->
    EditPhoneDialog(
      due = target,
      onSave = { phone ->
        onUpdatePhone(target.id, phone)
        phoneEditTarget = null
      },
      onDismiss = { phoneEditTarget = null },
    )
  }
}

@Composable
private fun AddDueDialog(
  isSubmitting: Boolean,
  onConfirm: (String, String, Double) -> Unit,
  onDismiss: () -> Unit,
) {
  var name by remember { mutableStateOf("") }
  var phone by remember { mutableStateOf("") }
  var amount by remember { mutableStateOf("") }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("নতুন বাকি লিখুন") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        OutlinedTextField(
          value = name,
          onValueChange = { name = it },
          label = { Text("কাস্টমারের নাম") },
          singleLine = true,
        )
        OutlinedTextField(
          value = phone,
          onValueChange = { phone = it },
          label = { Text("মোবাইল নম্বর (ঐচ্ছিক)") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
          singleLine = true,
        )
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text("কত টাকা বাকি?") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      TextButton(
        enabled = !isSubmitting,
        onClick = {
          val amt = amount.trim().toDoubleOrNull()
          if (name.isNotBlank() && amt != null && amt > 0.0) {
            onConfirm(name.trim(), phone.trim(), amt)
          }
        },
      ) { Text("সেভ করুন") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun CollectDueDialog(
  due: CustomerDue,
  isSubmitting: Boolean,
  onConfirm: (Double) -> Unit,
  onDismiss: () -> Unit,
) {
  var amount by remember { mutableStateOf(due.amount.toString()) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("বাকি আদায়") },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text("${due.customerName}-এর মোট বাকি: ${formatTaka(due.amount)}")
        OutlinedTextField(
          value = amount,
          onValueChange = { amount = it },
          label = { Text("কত টাকা জমা দিল?") },
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
          singleLine = true,
        )
      }
    },
    confirmButton = {
      TextButton(
        enabled = !isSubmitting,
        onClick = {
          val amt = amount.trim().toDoubleOrNull()
          if (amt != null && amt > 0.0) {
            onConfirm(amt)
          }
        },
      ) { Text("জমা নিন") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}

@Composable
private fun EditPhoneDialog(
  due: CustomerDue,
  onSave: (String) -> Unit,
  onDismiss: () -> Unit,
) {
  var phone by remember { mutableStateOf(due.phone) }

  AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text("${due.customerName}-এর মোবাইল নম্বর") },
    text = {
      OutlinedTextField(
        value = phone,
        onValueChange = { phone = it },
        label = { Text("মোবাইল নম্বর") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        singleLine = true,
      )
    },
    confirmButton = {
      TextButton(onClick = { onSave(phone.trim()) }) { Text("সেভ করুন") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) { Text("বাতিল") }
    },
  )
}
