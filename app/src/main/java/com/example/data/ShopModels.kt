package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class ShopProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val shopName: String = "আমার দোকান",
  val planName: String = "বেসিক",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
  @DocumentId val id: String = "",
  val userId: String = "",
  val name: String = "",
  val costPrice: Double = 0.0,
  val sellPrice: Double = 0.0,
  val stock: Long = 0L,
  val barcode: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SaleLineItem(
  val name: String = "",
  val quantity: Long = 0L,
  val price: Double = 0.0,
)

@Keep
@IgnoreExtraProperties
data class Sale(
  @DocumentId val id: String = "",
  val userId: String = "",
  val total: Double = 0.0,
  val paid: Double = 0.0,
  val itemCount: Long = 0L,
  val profit: Double = 0.0,
  val customerName: String = "",
  val items: List<Map<String, Any>> = emptyList(),
  @ServerTimestamp val createdAt: Timestamp? = null,
) {
  fun parsedItems(): List<SaleLineItem> =
    items.mapNotNull { row ->
      val name = row["name"] as? String ?: return@mapNotNull null
      val quantity = (row["quantity"] as? Number)?.toLong() ?: 0L
      val price = (row["price"] as? Number)?.toDouble() ?: 0.0
      SaleLineItem(name = name, quantity = quantity, price = price)
    }
}

@Keep
@IgnoreExtraProperties
data class Purchase(
  @DocumentId val id: String = "",
  val userId: String = "",
  val productId: String = "",
  val productName: String = "",
  val quantity: Long = 0L,
  val unitCost: Double = 0.0,
  val totalCost: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Expense(
  @DocumentId val id: String = "",
  val userId: String = "",
  val title: String = "",
  val amount: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomerDue(
  @DocumentId val id: String = "",
  val userId: String = "",
  val customerName: String = "",
  val phone: String = "",
  val amount: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DueCollection(
  @DocumentId val id: String = "",
  val userId: String = "",
  val customerName: String = "",
  val amount: Double = 0.0,
  @ServerTimestamp val createdAt: Timestamp? = null,
)
