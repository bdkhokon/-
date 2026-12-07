package com.example.util

import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.roundToLong

private val BN_LOCALE: Locale = Locale.forLanguageTag("bn-BD")
private val BN_DIGITS = charArrayOf('০', '১', '২', '৩', '৪', '৫', '৬', '৭', '৮', '৯')

fun toBengaliDigits(input: Any): String {
  val s = input.toString()
  val sb = StringBuilder(s.length)
  for (ch in s) {
    if (ch in '0'..'9') sb.append(BN_DIGITS[ch - '0']) else sb.append(ch)
  }
  return sb.toString()
}

fun formatTaka(amount: Double): String {
  val rounded = (amount * 100.0).roundToLong() / 100.0
  val nf =
    NumberFormat.getNumberInstance(BN_LOCALE).apply {
      maximumFractionDigits = 2
      minimumFractionDigits = 0
    }
  return "৳ ${toBengaliDigits(nf.format(rounded))}"
}

fun formatBengaliDate(timestamp: Timestamp?): String {
  val date = timestamp?.toDate() ?: Date()
  val fmt = SimpleDateFormat("d MMMM, yyyy", BN_LOCALE)
  return toBengaliDigits(fmt.format(date))
}

fun formatBengaliDateTime(timestamp: Timestamp?): String {
  val date = timestamp?.toDate() ?: Date()
  val fmt = SimpleDateFormat("d MMM, yyyy • h:mm a", BN_LOCALE)
  return toBengaliDigits(fmt.format(date))
}

fun currentBengaliDate(): String {
  val fmt = SimpleDateFormat("d MMMM, yyyy", BN_LOCALE)
  return toBengaliDigits(fmt.format(Date()))
}

fun bengaliGreeting(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): String =
  when {
    hourOfDay < 5 -> "শুভ রাত্রি"
    hourOfDay < 12 -> "শুভ সকাল"
    hourOfDay < 16 -> "শুভ দুপুর"
    hourOfDay < 18 -> "শুভ বিকেল"
    else -> "শুভ সন্ধ্যা"
  }

fun isToday(timestamp: Timestamp?): Boolean {
  val date = timestamp?.toDate() ?: return false
  val cal1 = Calendar.getInstance()
  val cal2 = Calendar.getInstance().apply { time = date }
  return cal1.get(Calendar.YEAR) == cal2.get(Calendar.YEAR) &&
    cal1.get(Calendar.DAY_OF_YEAR) == cal2.get(Calendar.DAY_OF_YEAR)
}
