package com.example.data

import android.content.Context
import com.example.R
import com.example.util.Code128Encoder
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class ShopRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(
    context: Context
  ) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id)
    )
  )

  private fun requireUserId(): String =
    auth.currentUser?.uid
      ?: throw IllegalStateException("ব্যবহারকারী লগইন করা নেই")

  private fun assertMatchesUser(userId: String): String {
    val uid = requireUserId()
    check(uid == userId) { "অ্যাকাউন্ট পরিবর্তিত হয়েছে; অনুগ্রহ করে পুনরায় চেষ্টা করুন" }
    return uid
  }

  private fun <T> observeList(
    userId: String,
    collectionName: String,
    orderByCreatedDesc: Boolean = true,
    mapper: (List<DocumentSnapshot>) -> List<T>,
  ): Flow<List<T>> = flow {
    val uid = assertMatchesUser(userId)
    val path = "users/$uid/$collectionName"
    val baseQuery: Query =
      if (orderByCreatedDesc) {
        db.collection("users").document(uid).collection(collectionName)
          .orderBy("createdAt", Query.Direction.DESCENDING)
      } else {
        db.collection("users").document(uid).collection(collectionName)
      }
    emitAll(
      baseQuery
        .snapshots()
        .map { snapshot -> mapper(snapshot.documents) }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        }
    )
  }

  fun observeShopProfile(userId: String): Flow<ShopProfile> = flow {
    val uid = assertMatchesUser(userId)
    val path = "users/$uid"
    emitAll(
      db.collection("users")
        .document(uid)
        .snapshots()
        .map { snap ->
          if (snap.exists()) {
            snap.toObject(ShopProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
              ?: ShopProfile(id = uid, userId = uid)
          } else {
            ShopProfile(id = uid, userId = uid, shopName = "আমার দোকান", planName = "বেসিক")
          }
        }
        .catch { error ->
          val firestoreError =
            generateSequence(error) { it.cause }
              .filterIsInstance<FirebaseFirestoreException>()
              .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, path)
          }
          throw error
        }
    )
  }

  fun observeProducts(userId: String): Flow<List<Product>> =
    observeList(userId, "products") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observeSales(userId: String): Flow<List<Sale>> =
    observeList(userId, "sales") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(Sale::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observePurchases(userId: String): Flow<List<Purchase>> =
    observeList(userId, "purchases") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(Purchase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observeExpenses(userId: String): Flow<List<Expense>> =
    observeList(userId, "expenses") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(Expense::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observeDues(userId: String): Flow<List<CustomerDue>> =
    observeList(userId, "dues") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(CustomerDue::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  fun observeDueCollections(userId: String): Flow<List<DueCollection>> =
    observeList(userId, "dueCollections") { docs ->
      docs.mapNotNull { doc ->
        doc.toObject(DueCollection::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      }
    }

  suspend fun updateShopName(userId: String, shopName: String): Result<Unit> {
    val cleanName = shopName.trim()
    var path = "users/$userId"
    return try {
      val uid = assertMatchesUser(userId)
      require(cleanName.length in 1..80) { "দোকানের নাম ১ থেকে ৮০ অক্ষরের মধ্যে হতে হবে" }
      val docRef = db.collection("users").document(uid)
      path = docRef.path
      val existing = docRef.get().await()
      if (existing.exists()) {
        docRef
          .update(
            mapOf(
              "shopName" to cleanName,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      } else {
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "shopName" to cleanName,
              "planName" to "বেসিক",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun addProduct(
    userId: String,
    name: String,
    costPrice: Double,
    sellPrice: Double,
    stock: Long,
    barcode: String,
  ): Result<Unit> {
    val cleanName = name.trim()
    val cleanBarcode = barcode.trim().ifEmpty { Code128Encoder.generateAutoBarcode() }
    var path = "users/$userId/products"
    return try {
      val uid = assertMatchesUser(userId)
      require(cleanName.length in 1..120) { "পণ্যের নাম দিন (সর্বোচ্চ ১২০ অক্ষর)" }
      require(costPrice in 0.0..100_000_000.0) { "সঠিক ক্রয়মূল্য দিন" }
      require(sellPrice > 0.0 && sellPrice <= 100_000_000.0) { "সঠিক বিক্রয়মূল্য দিন" }
      require(stock in 0L..10_000_000L) { "সঠিক স্টক সংখ্যা দিন" }
      require(cleanBarcode.length in 1..64) { "বারকোড ১ থেকে ৬৪ অক্ষরের মধ্যে হতে হবে" }

      val docRef = db.collection("users").document(uid).collection("products").document()
      path = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "name" to cleanName,
            "costPrice" to costPrice,
            "sellPrice" to sellPrice,
            "stock" to stock,
            "barcode" to cleanBarcode,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun updateProduct(
    userId: String,
    productId: String,
    name: String,
    costPrice: Double,
    sellPrice: Double,
    stock: Long,
    barcode: String,
  ): Result<Unit> {
    val cleanName = name.trim()
    val cleanBarcode = barcode.trim()
    var path = "users/$userId/products/$productId"
    return try {
      val uid = assertMatchesUser(userId)
      require(productId.isNotBlank()) { "পণ্যের আইডি সঠিক নয়" }
      require(cleanName.length in 1..120) { "পণ্যের নাম দিন" }
      require(costPrice in 0.0..100_000_000.0) { "সঠিক ক্রয়মূল্য দিন" }
      require(sellPrice > 0.0 && sellPrice <= 100_000_000.0) { "সঠিক বিক্রয়মূল্য দিন" }
      require(stock in 0L..10_000_000L) { "সঠিক স্টক সংখ্যা দিন" }
      require(cleanBarcode.length in 1..64) { "সঠিক বারকোড দিন" }

      val docRef = db.collection("users").document(uid).collection("products").document(productId)
      path = docRef.path
      docRef
        .update(
          mapOf(
            "name" to cleanName,
            "costPrice" to costPrice,
            "sellPrice" to sellPrice,
            "stock" to stock,
            "barcode" to cleanBarcode,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  suspend fun deleteProduct(userId: String, productId: String): Result<Unit> {
    var path = "users/$userId/products/$productId"
    return try {
      val uid = assertMatchesUser(userId)
      require(productId.isNotBlank()) { "পণ্যের আইডি সঠিক নয়" }
      val docRef = db.collection("users").document(uid).collection("products").document(productId)
      path = docRef.path
      docRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }

  suspend fun completeSale(
    userId: String,
    cartItems: List<Pair<Product, Long>>,
    paidInput: Double?,
    customerName: String,
    existingDues: List<CustomerDue>,
  ): Result<Sale> {
    val cleanCustomer = customerName.trim()
    var path = "users/$userId/sales"
    return try {
      val uid = assertMatchesUser(userId)
      require(cartItems.isNotEmpty()) { "কোনো পণ্য বাছাই করা হয়নি" }
      require(cartItems.size <= 100) { "একবারে সর্বোচ্চ ১০০টি পণ্য বিক্রি করা যাবে" }
      require(cleanCustomer.length <= 100) { "কাস্টমারের নাম সর্বোচ্চ ১০০ অক্ষরের মধ্যে হতে হবে" }

      var total = 0.0
      var totalProfit = 0.0
      var itemCount = 0L
      val lineItemMaps = mutableListOf<Map<String, Any>>()

      for ((product, qty) in cartItems) {
        require(qty in 1L..product.stock) { "${product.name}-এর পর্যাপ্ত স্টক নেই" }
        total += qty * product.sellPrice
        totalProfit += qty * (product.sellPrice - product.costPrice)
        itemCount += qty
        lineItemMaps.add(
          mapOf(
            "name" to product.name,
            "quantity" to qty,
            "price" to product.sellPrice,
          )
        )
      }

      val paid =
        if (paidInput == null) {
          total
        } else {
          paidInput.coerceIn(0.0, total)
        }
      val dueDelta = total - paid
      if (dueDelta > 0.001) {
        require(cleanCustomer.isNotEmpty()) { "বাকি রাখতে কাস্টমারের নাম দিন" }
      }

      val userDoc = db.collection("users").document(uid)
      val saleRef = userDoc.collection("sales").document()
      path = saleRef.path

      db.runBatch { batch ->
        batch.set(
          saleRef,
          mapOf(
            "userId" to uid,
            "total" to total,
            "paid" to paid,
            "itemCount" to itemCount,
            "profit" to totalProfit,
            "customerName" to cleanCustomer,
            "items" to lineItemMaps,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        for ((product, qty) in cartItems) {
          val pRef = userDoc.collection("products").document(product.id)
          batch.update(
            pRef,
            mapOf(
              "stock" to FieldValue.increment(-qty),
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
        }
        if (dueDelta > 0.001) {
          val matchingDue =
            existingDues.firstOrNull {
              it.customerName.equals(cleanCustomer, ignoreCase = true)
            }
          if (matchingDue != null && matchingDue.id.isNotBlank()) {
            val dueRef = userDoc.collection("dues").document(matchingDue.id)
            batch.update(
              dueRef,
              mapOf(
                "amount" to FieldValue.increment(dueDelta),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          } else {
            val dueRef = userDoc.collection("dues").document()
            batch.set(
              dueRef,
              mapOf(
                "userId" to uid,
                "customerName" to cleanCustomer,
                "phone" to "",
                "amount" to dueDelta,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()

      Result.success(
        Sale(
          id = saleRef.id,
          userId = uid,
          total = total,
          paid = paid,
          itemCount = itemCount,
          profit = totalProfit,
          customerName = cleanCustomer,
          items = lineItemMaps,
          createdAt = Timestamp.now(),
        )
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun recordPurchase(
    userId: String,
    product: Product,
    quantity: Long,
    unitCost: Double,
  ): Result<Unit> {
    var path = "users/$userId/purchases"
    return try {
      val uid = assertMatchesUser(userId)
      require(product.id.isNotBlank()) { "পণ্য বাছাই করুন" }
      require(quantity in 1L..10_000_000L) { "সঠিক পরিমাণ দিন" }
      require(unitCost in 0.0..100_000_000.0) { "সঠিক ক্রয়মূল্য দিন" }

      val userDoc = db.collection("users").document(uid)
      val productRef = userDoc.collection("products").document(product.id)
      val purchaseRef = userDoc.collection("purchases").document()
      path = purchaseRef.path

      db.runBatch { batch ->
        batch.update(
          productRef,
          mapOf(
            "stock" to FieldValue.increment(quantity),
            "costPrice" to unitCost,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.set(
          purchaseRef,
          mapOf(
            "userId" to uid,
            "productId" to product.id,
            "productName" to product.name,
            "quantity" to quantity,
            "unitCost" to unitCost,
            "totalCost" to (quantity * unitCost),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun addExpense(userId: String, title: String, amount: Double): Result<Unit> {
    val cleanTitle = title.trim()
    var path = "users/$userId/expenses"
    return try {
      val uid = assertMatchesUser(userId)
      require(cleanTitle.length in 1..120) { "খরচের বিবরণ দিন" }
      require(amount > 0.0 && amount <= 1_000_000_000.0) { "সঠিক টাকার পরিমাণ দিন" }

      val docRef = db.collection("users").document(uid).collection("expenses").document()
      path = docRef.path
      docRef
        .set(
          mapOf(
            "userId" to uid,
            "title" to cleanTitle,
            "amount" to amount,
            "createdAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun addDue(
    userId: String,
    customerName: String,
    phone: String,
    amount: Double,
    existingDues: List<CustomerDue>,
  ): Result<Unit> {
    val cleanName = customerName.trim()
    val cleanPhone = phone.trim().take(30)
    var path = "users/$userId/dues"
    return try {
      val uid = assertMatchesUser(userId)
      require(cleanName.length in 1..100) { "কাস্টমারের নাম দিন" }
      require(amount > 0.0 && amount <= 1_000_000_000.0) { "সঠিক টাকার পরিমাণ দিন" }

      val duesCol = db.collection("users").document(uid).collection("dues")
      val existing =
        existingDues.firstOrNull { it.customerName.equals(cleanName, ignoreCase = true) }
      if (existing != null && existing.id.isNotBlank()) {
        val docRef = duesCol.document(existing.id)
        path = docRef.path
        val updates =
          mutableMapOf<String, Any>(
            "amount" to FieldValue.increment(amount),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        if (cleanPhone.isNotEmpty()) {
          updates["phone"] = cleanPhone
        }
        docRef.update(updates).await()
      } else {
        val docRef = duesCol.document()
        path = docRef.path
        docRef
          .set(
            mapOf(
              "userId" to uid,
              "customerName" to cleanName,
              "phone" to cleanPhone,
              "amount" to amount,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun collectDue(
    userId: String,
    due: CustomerDue,
    collectedAmount: Double,
  ): Result<Unit> {
    var path = "users/$userId/dues/${due.id}"
    return try {
      val uid = assertMatchesUser(userId)
      require(due.id.isNotBlank()) { "বাকি রেকর্ড পাওয়া যায়নি" }
      require(collectedAmount > 0.0) { "সঠিক টাকার পরিমাণ দিন" }

      val actualCollected = minOf(collectedAmount, due.amount).coerceAtLeast(0.0)
      require(actualCollected > 0.0) { "এই কাস্টমারের কোনো বাকি নেই" }

      val userDoc = db.collection("users").document(uid)
      val dueRef = userDoc.collection("dues").document(due.id)
      val colRef = userDoc.collection("dueCollections").document()
      path = dueRef.path

      val remaining = (due.amount - actualCollected).coerceAtLeast(0.0)
      db.runBatch { batch ->
        batch.update(
          dueRef,
          mapOf(
            "amount" to remaining,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        batch.set(
          colRef,
          mapOf(
            "userId" to uid,
            "customerName" to due.customerName,
            "amount" to actualCollected,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun updateDuePhone(userId: String, dueId: String, phone: String): Result<Unit> {
    val cleanPhone = phone.trim().take(30)
    var path = "users/$userId/dues/$dueId"
    return try {
      val uid = assertMatchesUser(userId)
      require(dueId.isNotBlank()) { "বাকি রেকর্ড পাওয়া যায়নি" }
      val docRef = db.collection("users").document(uid).collection("dues").document(dueId)
      path = docRef.path
      docRef
        .update(
          mapOf(
            "phone" to cleanPhone,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
        )
        .await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, path)
      Result.failure(e)
    }
  }

  fun buildBackupJson(
    profile: ShopProfile,
    products: List<Product>,
    sales: List<Sale>,
    purchases: List<Purchase>,
    expenses: List<Expense>,
    dues: List<CustomerDue>,
    dueCollections: List<DueCollection>,
  ): String {
    val root = JSONObject()
    root.put("name", profile.shopName)

    val pArr = JSONArray()
    products.forEach { p ->
      pArr.put(
        JSONObject().apply {
          put("id", p.id)
          put("n", p.name)
          put("c", p.costPrice)
          put("s", p.sellPrice)
          put("q", p.stock)
          put("b", p.barcode)
        }
      )
    }
    root.put("p", pArr)

    val sArr = JSONArray()
    sales.forEach { s ->
      val itArr = JSONArray()
      s.parsedItems().forEach { li ->
        itArr.put(
          JSONObject().apply {
            put("n", li.name)
            put("q", li.quantity)
            put("s", li.price)
          }
        )
      }
      sArr.put(
        JSONObject().apply {
          put("total", s.total)
          put("paid", s.paid)
          put("n", s.itemCount)
          put("profit", s.profit)
          put("cu", s.customerName)
          put("it", itArr)
        }
      )
    }
    root.put("s", sArr)

    val bArr = JSONArray()
    purchases.forEach { b ->
      bArr.put(
        JSONObject().apply {
          put("productId", b.productId)
          put("n", b.productName)
          put("q", b.quantity)
          put("c", b.unitCost)
        }
      )
    }
    root.put("b", bArr)

    val eArr = JSONArray()
    expenses.forEach { e ->
      eArr.put(
        JSONObject().apply {
          put("n", e.title)
          put("a", e.amount)
        }
      )
    }
    root.put("e", eArr)

    val dObj = JSONObject()
    val phonesObj = JSONObject()
    dues.filter { it.amount > 0.0 }.forEach { d ->
      dObj.put(d.customerName, d.amount)
      if (d.phone.isNotBlank()) phonesObj.put(d.customerName, d.phone)
    }
    root.put("d", dObj)
    root.put("dp", phonesObj)

    val cArr = JSONArray()
    dueCollections.forEach { c ->
      cArr.put(
        JSONObject().apply {
          put("cu", c.customerName)
          put("a", c.amount)
        }
      )
    }
    root.put("c", cArr)

    return root.toString(2)
  }

  suspend fun importBackupJson(userId: String, jsonString: String): Result<Unit> {
    var path = "users/$userId"
    return try {
      val uid = assertMatchesUser(userId)
      val root = JSONObject(jsonString)
      val shopName = root.optString("name", "আমার দোকান").trim().take(80).ifEmpty { "আমার দোকান" }
      val userDoc = db.collection("users").document(uid)

      val writes = mutableListOf<Pair<com.google.firebase.firestore.DocumentReference, Map<String, Any>>>()

      // Profile
      val existingProfile = userDoc.get().await()
      if (!existingProfile.exists()) {
        writes.add(
          userDoc to
            mapOf(
              "userId" to uid,
              "shopName" to shopName,
              "planName" to "বেসিক",
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
      } else {
        userDoc
          .update(
            mapOf(
              "shopName" to shopName,
              "updatedAt" to FieldValue.serverTimestamp(),
            )
          )
          .await()
      }

      val productIdByName = mutableMapOf<String, String>()
      val pArr = root.optJSONArray("p") ?: JSONArray()
      for (i in 0 until pArr.length()) {
        val obj = pArr.optJSONObject(i) ?: continue
        val pName = obj.optString("n").trim().take(120)
        val sell = obj.optDouble("s", 0.0)
        if (pName.isEmpty() || sell <= 0.0) continue
        val cost = obj.optDouble("c", 0.0).coerceAtLeast(0.0)
        val qty = obj.optLong("q", 0L).coerceAtLeast(0L)
        val bc = obj.optString("b").trim().ifEmpty { Code128Encoder.generateAutoBarcode() }.take(64)
        val docRef = userDoc.collection("products").document()
        productIdByName[pName] = docRef.id
        writes.add(
          docRef to
            mapOf(
              "userId" to uid,
              "name" to pName,
              "costPrice" to cost,
              "sellPrice" to sell,
              "stock" to qty,
              "barcode" to bc,
              "createdAt" to FieldValue.serverTimestamp(),
              "updatedAt" to FieldValue.serverTimestamp(),
            )
        )
      }

      val sArr = root.optJSONArray("s") ?: JSONArray()
      for (i in 0 until sArr.length()) {
        val obj = sArr.optJSONObject(i) ?: continue
        val total = obj.optDouble("total", 0.0)
        if (total <= 0.0) continue
        val paid = obj.optDouble("paid", total).coerceIn(0.0, total)
        val count = obj.optLong("n", 1L).coerceAtLeast(1L)
        val profit = obj.optDouble("profit", 0.0)
        val cu = obj.optString("cu", "").trim().take(100)
        val itArr = obj.optJSONArray("it") ?: JSONArray()
        val itemsList = mutableListOf<Map<String, Any>>()
        for (j in 0 until minOf(itArr.length(), 100)) {
          val li = itArr.optJSONObject(j) ?: continue
          itemsList.add(
            mapOf(
              "name" to li.optString("n", "পণ্য").take(120),
              "quantity" to li.optLong("q", 1L).coerceAtLeast(1L),
              "price" to li.optDouble("s", 0.0).coerceAtLeast(0.0),
            )
          )
        }
        if (itemsList.isEmpty()) {
          itemsList.add(mapOf("name" to "বিক্রয়", "quantity" to count, "price" to (total / count)))
        }
        val docRef = userDoc.collection("sales").document()
        writes.add(
          docRef to
            mapOf(
              "userId" to uid,
              "total" to total,
              "paid" to paid,
              "itemCount" to count,
              "profit" to profit,
              "customerName" to cu,
              "items" to itemsList,
              "createdAt" to FieldValue.serverTimestamp(),
            )
        )
      }

      val eArr = root.optJSONArray("e") ?: JSONArray()
      for (i in 0 until eArr.length()) {
        val obj = eArr.optJSONObject(i) ?: continue
        val title = obj.optString("n").trim().take(120)
        val amount = obj.optDouble("a", 0.0)
        if (title.isEmpty() || amount <= 0.0) continue
        val docRef = userDoc.collection("expenses").document()
        writes.add(
          docRef to
            mapOf(
              "userId" to uid,
              "title" to title,
              "amount" to amount,
              "createdAt" to FieldValue.serverTimestamp(),
            )
        )
      }

      val dObj = root.optJSONObject("d")
      val dpObj = root.optJSONObject("dp")
      if (dObj != null) {
        val keys = dObj.keys()
        while (keys.hasNext()) {
          val cName = keys.next().trim().take(100)
          val amt = dObj.optDouble(cName, 0.0)
          if (cName.isEmpty() || amt <= 0.0) continue
          val phone = dpObj?.optString(cName, "")?.trim()?.take(30) ?: ""
          val docRef = userDoc.collection("dues").document()
          writes.add(
            docRef to
              mapOf(
                "userId" to uid,
                "customerName" to cName,
                "phone" to phone,
                "amount" to amt,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
              )
          )
        }
      }

      val cArr = root.optJSONArray("c") ?: JSONArray()
      for (i in 0 until cArr.length()) {
        val obj = cArr.optJSONObject(i) ?: continue
        val amt = obj.optDouble("a", 0.0)
        if (amt <= 0.0) continue
        val cu = obj.optString("cu", "কাস্টমার").trim().take(100).ifEmpty { "কাস্টমার" }
        val docRef = userDoc.collection("dueCollections").document()
        writes.add(
          docRef to
            mapOf(
              "userId" to uid,
              "customerName" to cu,
              "amount" to amt,
              "createdAt" to FieldValue.serverTimestamp(),
            )
        )
      }

      // Purchases only when referenced product was created
      val bArr = root.optJSONArray("b") ?: JSONArray()
      for (i in 0 until bArr.length()) {
        val obj = bArr.optJSONObject(i) ?: continue
        val pName = obj.optString("n").trim().take(120)
        val pid = productIdByName[pName] ?: continue
        val qty = obj.optLong("q", 0L)
        val cost = obj.optDouble("c", 0.0).coerceAtLeast(0.0)
        if (qty <= 0L) continue
        val docRef = userDoc.collection("purchases").document()
        writes.add(
          docRef to
            mapOf(
              "userId" to uid,
              "productId" to pid,
              "productName" to pName,
              "quantity" to qty,
              "unitCost" to cost,
              "totalCost" to (qty * cost),
              "createdAt" to FieldValue.serverTimestamp(),
            )
        )
      }

      // Commit in chunks of 400
      for (chunk in writes.chunked(400)) {
        db.runBatch { batch ->
          for ((ref, payload) in chunk) {
            batch.set(ref, payload)
          }
        }.await()
      }

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, path)
      Result.failure(e)
    }
  }

  suspend fun resetAllData(userId: String): Result<Unit> {
    var path = "users/$userId"
    return try {
      val uid = assertMatchesUser(userId)
      val userDoc = db.collection("users").document(uid)
      val subcollections = listOf("purchases", "sales", "expenses", "dues", "dueCollections", "products")
      val refsToDelete = mutableListOf<com.google.firebase.firestore.DocumentReference>()
      for (sub in subcollections) {
        val snap = userDoc.collection(sub).get().await()
        snap.documents.forEach { refsToDelete.add(it.reference) }
      }
      for (chunk in refsToDelete.chunked(400)) {
        db.runBatch { batch ->
          chunk.forEach { batch.delete(it) }
        }.await()
      }
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, path)
      Result.failure(e)
    }
  }
}
