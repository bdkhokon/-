package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.CustomerDue
import com.example.data.DueCollection
import com.example.data.Expense
import com.example.data.Product
import com.example.data.Purchase
import com.example.data.Sale
import com.example.data.ShopProfile
import com.example.data.ShopRepository
import com.example.data.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShopDashboardData(
  val profile: ShopProfile = ShopProfile(),
  val products: List<Product> = emptyList(),
  val sales: List<Sale> = emptyList(),
  val purchases: List<Purchase> = emptyList(),
  val expenses: List<Expense> = emptyList(),
  val dues: List<CustomerDue> = emptyList(),
  val dueCollections: List<DueCollection> = emptyList(),
)

sealed interface ShopEvent {
  data class Message(val text: String) : ShopEvent
  data class SaleCompleted(val sale: Sale, val shopName: String) : ShopEvent
  data class BackupReady(val json: String) : ShopEvent
}

class ShopViewModel(
  private val repository: ShopRepository,
  private val currentUserId: String,
) : ViewModel() {

  private fun <T> Flow<T>.toUiStateFlow(tagName: String): Flow<UiState<T>> =
    this.map<T, UiState<T>> { UiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $tagName", rootError)
        emit(UiState.Error(rootError.localizedMessage ?: "তথ্য লোড করতে সমস্যা হয়েছে"))
      }

  val dashboardState: StateFlow<UiState<ShopDashboardData>> =
    combine(
        repository.observeShopProfile(currentUserId),
        repository.observeProducts(currentUserId),
        repository.observeSales(currentUserId),
        repository.observePurchases(currentUserId),
        repository.observeExpenses(currentUserId),
        repository.observeDues(currentUserId),
        repository.observeDueCollections(currentUserId),
      ) { values ->
        @Suppress("UNCHECKED_CAST")
        ShopDashboardData(
          profile = values[0] as ShopProfile,
          products = values[1] as List<Product>,
          sales = values[2] as List<Sale>,
          purchases = values[3] as List<Purchase>,
          expenses = values[4] as List<Expense>,
          dues = values[5] as List<CustomerDue>,
          dueCollections = values[6] as List<DueCollection>,
        )
      }
      .toUiStateFlow("dashboard")
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = UiState.Loading,
      )

  // Local POS cart state
  private val _cartQuantities = MutableStateFlow<Map<String, Long>>(emptyMap())
  val cartQuantities: StateFlow<Map<String, Long>> = _cartQuantities.asStateFlow()

  private val _isSubmitting = MutableStateFlow(false)
  val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

  private val _events = MutableSharedFlow<ShopEvent>()
  val events: SharedFlow<ShopEvent> = _events.asSharedFlow()

  fun adjustCartQuantity(product: Product, delta: Long) {
    _cartQuantities.update { current ->
      val next = (current[product.id] ?: 0L) + delta
      if (next <= 0L) {
        current - product.id
      } else if (next > product.stock) {
        current
      } else {
        current + (product.id to next)
      }
    }
  }

  fun addScannedBarcodeToCart(barcode: String, products: List<Product>): Boolean {
    val clean = barcode.trim()
    val match = products.firstOrNull { it.barcode.equals(clean, ignoreCase = true) }
    return if (match != null) {
      if ((_cartQuantities.value[match.id] ?: 0L) < match.stock) {
        adjustCartQuantity(match, 1L)
        viewModelScope.launch { _events.emit(ShopEvent.Message("${match.name} কার্টে যোগ হয়েছে")) }
      } else {
        viewModelScope.launch { _events.emit(ShopEvent.Message("${match.name}-এর স্টক শেষ")) }
      }
      true
    } else {
      viewModelScope.launch { _events.emit(ShopEvent.Message("এই বারকোডে কোনো পণ্য নেই")) }
      false
    }
  }

  fun clearCart() {
    _cartQuantities.value = emptyMap()
  }

  fun completeSale(
    products: List<Product>,
    dues: List<CustomerDue>,
    shopName: String,
    paidInput: Double?,
    customerName: String,
    onDone: () -> Unit,
  ) {
    val qtyMap = _cartQuantities.value
    val items = products.mapNotNull { p ->
      val q = qtyMap[p.id] ?: 0L
      if (q > 0L) p to q else null
    }
    if (items.isEmpty()) {
      viewModelScope.launch { _events.emit(ShopEvent.Message("কোনো পণ্য বাছাই করা হয়নি")) }
      return
    }
    val total = items.sumOf { (p, q) -> p.sellPrice * q }
    if (paidInput != null && paidInput < total && customerName.isBlank()) {
      viewModelScope.launch { _events.emit(ShopEvent.Message("বাকি রাখতে কাস্টমারের নাম দিন")) }
      return
    }
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.completeSale(currentUserId, items, paidInput, customerName, dues)
      _isSubmitting.value = false
      result
        .onSuccess { sale ->
          _cartQuantities.value = emptyMap()
          onDone()
          _events.emit(ShopEvent.SaleCompleted(sale, shopName))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "বিক্রি সম্পন্ন করা যায়নি"))
        }
    }
  }

  fun addProduct(
    name: String,
    costPrice: Double,
    sellPrice: Double,
    stock: Long,
    barcode: String,
    existingProducts: List<Product>,
    onSuccess: () -> Unit,
  ) {
    val cleanBarcode = barcode.trim()
    if (cleanBarcode.isNotEmpty() && existingProducts.any { it.barcode == cleanBarcode }) {
      viewModelScope.launch { _events.emit(ShopEvent.Message("এই বারকোড আগে থেকেই আছে")) }
      return
    }
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.addProduct(currentUserId, name, costPrice, sellPrice, stock, cleanBarcode)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("পণ্য যোগ করা হয়েছে ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "পণ্য যোগ করা যায়নি"))
        }
    }
  }

  fun updateProduct(
    productId: String,
    name: String,
    costPrice: Double,
    sellPrice: Double,
    stock: Long,
    barcode: String,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.updateProduct(currentUserId, productId, name, costPrice, sellPrice, stock, barcode)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("পণ্য আপডেট হয়েছে ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "পণ্য আপডেট করা যায়নি"))
        }
    }
  }

  fun deleteProduct(productId: String) {
    viewModelScope.launch {
      repository.deleteProduct(currentUserId, productId)
        .onSuccess { _events.emit(ShopEvent.Message("পণ্য মুছে ফেলা হয়েছে")) }
        .onFailure { e -> _events.emit(ShopEvent.Message(e.localizedMessage ?: "মুছে ফেলা যায়নি")) }
    }
  }

  fun recordPurchase(product: Product, quantity: Long, unitCost: Double, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.recordPurchase(currentUserId, product, quantity, unitCost)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("স্টকে যোগ করা হয়েছে ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "ক্রয় সংরক্ষণ করা যায়নি"))
        }
    }
  }

  fun addExpense(title: String, amount: Double, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.addExpense(currentUserId, title, amount)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("খরচ যোগ করা হয়েছে ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "খরচ যোগ করা যায়নি"))
        }
    }
  }

  fun addDue(
    customerName: String,
    phone: String,
    amount: Double,
    existingDues: List<CustomerDue>,
    onSuccess: () -> Unit,
  ) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.addDue(currentUserId, customerName, phone, amount, existingDues)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("বাকি খাতায় যোগ হয়েছে ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "বাকি যোগ করা যায়নি"))
        }
    }
  }

  fun collectDue(due: CustomerDue, amount: Double, onSuccess: () -> Unit) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.collectDue(currentUserId, due, amount)
      _isSubmitting.value = false
      result
        .onSuccess {
          onSuccess()
          _events.emit(ShopEvent.Message("জমা গ্রহণ সম্পন্ন ✔"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "জমা সংরক্ষণ করা যায়নি"))
        }
    }
  }

  fun updateDuePhone(dueId: String, phone: String) {
    viewModelScope.launch {
      repository.updateDuePhone(currentUserId, dueId, phone)
        .onSuccess { _events.emit(ShopEvent.Message("ফোন নম্বর সেভ হয়েছে ✔")) }
        .onFailure { e -> _events.emit(ShopEvent.Message(e.localizedMessage ?: "সেভ করা যায়নি")) }
    }
  }

  fun updateShopName(shopName: String) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.updateShopName(currentUserId, shopName)
      _isSubmitting.value = false
      result
        .onSuccess { _events.emit(ShopEvent.Message("দোকানের নাম সেভ হয়েছে ✔")) }
        .onFailure { e -> _events.emit(ShopEvent.Message(e.localizedMessage ?: "নাম সেভ করা যায়নি")) }
    }
  }

  fun requestBackupExport(data: ShopDashboardData) {
    viewModelScope.launch {
      val json =
        repository.buildBackupJson(
          data.profile,
          data.products,
          data.sales,
          data.purchases,
          data.expenses,
          data.dues,
          data.dueCollections,
        )
      _events.emit(ShopEvent.BackupReady(json))
    }
  }

  fun importBackup(json: String) {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.importBackupJson(currentUserId, json)
      _isSubmitting.value = false
      result
        .onSuccess { _events.emit(ShopEvent.Message("ব্যাকআপ রিস্টোর সম্পন্ন ✔")) }
        .onFailure { e ->
          _events.emit(ShopEvent.Message("ফাইলটি সঠিক নয়: ${e.localizedMessage ?: ""}"))
        }
    }
  }

  fun resetAllData() {
    viewModelScope.launch {
      _isSubmitting.value = true
      val result = repository.resetAllData(currentUserId)
      _isSubmitting.value = false
      result
        .onSuccess {
          _cartQuantities.value = emptyMap()
          _events.emit(ShopEvent.Message("সব ডাটা মুছে ফেলা হয়েছে"))
        }
        .onFailure { e ->
          _events.emit(ShopEvent.Message(e.localizedMessage ?: "ডাটা মুছা যায়নি"))
        }
    }
  }

  private companion object {
    const val TAG = "ShopViewModel"
    const val STOP_TIMEOUT_MILLIS = 5000L
  }
}
