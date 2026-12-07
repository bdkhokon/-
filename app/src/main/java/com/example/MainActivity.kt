package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.Sale
import com.example.data.ShopRepository
import com.example.data.ThemePreferences
import com.example.data.UiState
import com.example.ui.ShopDashboardData
import com.example.ui.ShopEvent
import com.example.ui.ShopViewModel
import com.example.ui.components.FloatingShopBottomBar
import com.example.ui.components.ShopHeader
import com.example.ui.components.ShopNavigationRail
import com.example.ui.components.ShopRoutes
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BackupScreen
import com.example.ui.screens.BuyScreen
import com.example.ui.screens.CashBoxScreen
import com.example.ui.screens.DueScreen
import com.example.ui.screens.ExpenseScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.SellScreen
import com.example.ui.theme.AmarDokanTheme
import com.example.util.PrintHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    val themePreferences = ThemePreferences(applicationContext)
    setContent {
      val isDarkTheme by themePreferences.isDarkThemeFlow.collectAsStateWithLifecycle(initialValue = false)
      val scope = rememberCoroutineScope()
      AmarDokanTheme(darkTheme = isDarkTheme) {
        AppRoot(
          isDarkTheme = isDarkTheme,
          onToggleTheme = { scope.launch { themePreferences.toggleDarkTheme(isDarkTheme) } },
        )
      }
    }
  }
}

@Composable
fun AppRoot(
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
  DisposableEffect(Unit) {
    val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
    Firebase.auth.addAuthStateListener(listener)
    onDispose { Firebase.auth.removeAuthStateListener(listener) }
  }

  LaunchedEffect(Unit) {
    if (Firebase.auth.currentUser == null) {
      attemptAutoSignIn(
        context = context,
        credentialManager = credentialManager,
        onAuthSuccess = { currentUser = Firebase.auth.currentUser },
        onUnauthenticated = {},
        scope = scope,
      )
    }
  }

  val user = currentUser
  if (user == null) {
    AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
  } else {
    val uid = user.uid
    key(uid) {
      ShopAppShell(
        currentUserId = uid,
        userEmail = user.email,
        isDarkTheme = isDarkTheme,
        onToggleTheme = onToggleTheme,
        onSignOut = {
          signOut(
            credentialManager = credentialManager,
            scope = scope,
            onSignOutComplete = { currentUser = null },
          )
        },
      )
    }
  }
}

@Composable
private fun ShopAppShell(
  currentUserId: String,
  userEmail: String?,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
  onSignOut: () -> Unit,
) {
  val context = LocalContext.current
  val viewModel: ShopViewModel =
    viewModel(
      key = currentUserId,
      factory =
        viewModelFactory {
          initializer {
            val app =
              checkNotNull(this[APPLICATION_KEY]) {
                "APPLICATION_KEY missing from CreationExtras"
              }
            val databaseId = app.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            ShopViewModel(ShopRepository(db), currentUserId)
          }
        },
    )

  val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
  val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
  val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

  val snackbarHostState = remember { SnackbarHostState() }
  var pendingBackupJson by remember { mutableStateOf<String?>(null) }
  var receiptPrompt by remember { mutableStateOf<Pair<Sale, String>?>(null) }

  val exportLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
      val json = pendingBackupJson
      pendingBackupJson = null
      if (uri != null && json != null) {
        try {
          context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(json.toByteArray(Charsets.UTF_8))
          }
        } catch (_: Exception) {}
      }
    }

  val importLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
      if (uri != null) {
        try {
          val text =
            context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
              it.readText()
            }
          if (!text.isNullOrBlank()) {
            viewModel.importBackup(text)
          }
        } catch (_: Exception) {}
      }
    }

  LaunchedEffect(viewModel) {
    viewModel.events.collect { event ->
      when (event) {
        is ShopEvent.Message -> snackbarHostState.showSnackbar(event.text)
        is ShopEvent.SaleCompleted -> receiptPrompt = event.sale to event.shopName
        is ShopEvent.BackupReady -> {
          pendingBackupJson = event.json
          val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
          exportLauncher.launch("dokan-backup-$dateStr.json")
        }
      }
    }
  }

  val navController = rememberNavController()
  val navBackStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = navBackStackEntry?.destination?.route ?: ShopRoutes.HOME

  val navigateTop: (String) -> Unit = { route ->
    if (currentRoute != route) {
      navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
      }
    }
  }

  val navigateBackHome: () -> Unit = {
    if (!navController.popBackStack()) {
      navigateTop(ShopRoutes.HOME)
    }
  }

  val dataSnapshot = (dashboardState as? UiState.Success)?.data ?: ShopDashboardData()

  BoxWithConstraints(modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
    val isWideScreen = maxWidth >= 600.dp

    Scaffold(
      containerColor = MaterialTheme.colorScheme.background,
      snackbarHost = { SnackbarHost(snackbarHostState) },
      bottomBar = {
        if (!isWideScreen) {
          FloatingShopBottomBar(
            currentRoute = currentRoute,
            onNavigate = navigateTop,
          )
        }
      },
    ) { innerPadding ->
      Row(
        modifier = Modifier.fillMaxSize().padding(bottom = innerPadding.calculateBottomPadding()),
      ) {
        if (isWideScreen) {
          ShopNavigationRail(
            currentRoute = currentRoute,
            onNavigate = navigateTop,
          )
        }

        Box(
          modifier = Modifier.weight(1f).fillMaxSize(),
          contentAlignment = Alignment.TopCenter,
        ) {
          Column(
            modifier =
              Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp)
                .fillMaxWidth(),
          ) {
            ShopHeader(
              shopName = dataSnapshot.profile.shopName,
              planName = dataSnapshot.profile.planName,
              isDarkTheme = isDarkTheme,
              onToggleTheme = onToggleTheme,
            )

            when (val state = dashboardState) {
              is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                  CircularProgressIndicator()
                }
              }

              is UiState.Error -> {
                Box(
                  modifier = Modifier.fillMaxSize().padding(24.dp),
                  contentAlignment = Alignment.Center,
                ) {
                  Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                      text = state.message,
                      color = MaterialTheme.colorScheme.error,
                      style = MaterialTheme.typography.bodyLarge,
                    )
                    Button(
                      onClick = { navigateTop(ShopRoutes.HOME) },
                      modifier = Modifier.padding(top = 12.dp),
                    ) {
                      Text("পুনরায় চেষ্টা করুন")
                    }
                  }
                }
              }

              is UiState.Success -> {
                val data = state.data
                NavHost(
                  navController = navController,
                  startDestination = ShopRoutes.HOME,
                  modifier = Modifier.weight(1f),
                ) {
                  composable(ShopRoutes.HOME) {
                    HomeScreen(data = data, onNavigate = navigateTop)
                  }
                  composable(ShopRoutes.SELL) {
                    SellScreen(
                      products = data.products,
                      dues = data.dues,
                      shopName = data.profile.shopName,
                      cartQuantities = cartQuantities,
                      isSubmitting = isSubmitting,
                      onAdjustQuantity = viewModel::adjustCartQuantity,
                      onScanBarcode = { code -> viewModel.addScannedBarcodeToCart(code, data.products) },
                      onCompleteSale = { paid, customer ->
                        viewModel.completeSale(
                          products = data.products,
                          dues = data.dues,
                          shopName = data.profile.shopName,
                          paidInput = paid,
                          customerName = customer,
                          onDone = { navigateTop(ShopRoutes.HOME) },
                        )
                      },
                      onBack = navigateBackHome,
                    )
                  }
                  composable(ShopRoutes.PRODUCTS) {
                    ProductsScreen(
                      products = data.products,
                      shopName = data.profile.shopName,
                      isSubmitting = isSubmitting,
                      onAddProduct = { n, c, s, q, b, onClear ->
                        viewModel.addProduct(n, c, s, q, b, data.products, onClear)
                      },
                      onUpdateProduct = { pid, n, c, s, q, b, onDone ->
                        viewModel.updateProduct(pid, n, c, s, q, b, onDone)
                      },
                      onDeleteProduct = viewModel::deleteProduct,
                      onBack = navigateBackHome,
                    )
                  }
                  composable(ShopRoutes.BUY) {
                    BuyScreen(
                      products = data.products,
                      purchases = data.purchases,
                      isSubmitting = isSubmitting,
                      onRecordPurchase = viewModel::recordPurchase,
                      onBack = navigateBackHome,
                    )
                  }
                  composable(ShopRoutes.CASH) {
                    CashBoxScreen(data = data, onBack = navigateBackHome)
                  }
                  composable(ShopRoutes.EXPENSE) {
                    ExpenseScreen(
                      expenses = data.expenses,
                      isSubmitting = isSubmitting,
                      onAddExpense = viewModel::addExpense,
                      onBack = navigateBackHome,
                    )
                  }
                  composable(ShopRoutes.DUE) {
                    DueScreen(
                      dues = data.dues,
                      shopName = data.profile.shopName,
                      isSubmitting = isSubmitting,
                      onAddDue = { n, p, a, onDone ->
                        viewModel.addDue(n, p, a, data.dues, onDone)
                      },
                      onCollectDue = viewModel::collectDue,
                      onUpdatePhone = viewModel::updateDuePhone,
                      onBack = navigateBackHome,
                      smsFocusMode = false,
                    )
                  }
                  composable(ShopRoutes.SMS) {
                    DueScreen(
                      dues = data.dues,
                      shopName = data.profile.shopName,
                      isSubmitting = isSubmitting,
                      onAddDue = { n, p, a, onDone ->
                        viewModel.addDue(n, p, a, data.dues, onDone)
                      },
                      onCollectDue = viewModel::collectDue,
                      onUpdatePhone = viewModel::updateDuePhone,
                      onBack = navigateBackHome,
                      smsFocusMode = true,
                    )
                  }
                  composable(ShopRoutes.REPORT) {
                    ReportScreen(data = data, onBack = navigateBackHome)
                  }
                  composable(ShopRoutes.BACKUP) {
                    BackupScreen(
                      isSubmitting = isSubmitting,
                      onExportBackup = { viewModel.requestBackupExport(data) },
                      onImportBackup = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                      onResetAll = viewModel::resetAllData,
                      onBack = navigateBackHome,
                    )
                  }
                  composable(ShopRoutes.PROFILE) {
                    ProfileScreen(
                      data = data,
                      userEmail = userEmail,
                      isSubmitting = isSubmitting,
                      onSaveShopName = viewModel::updateShopName,
                      onToggleTheme = onToggleTheme,
                      onSignOut = onSignOut,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }

  receiptPrompt?.let { (sale, shopName) ->
    AlertDialog(
      onDismissRequest = { receiptPrompt = null },
      title = { Text("বিক্রি সম্পন্ন ✔") },
      text = { Text("কাস্টমারের জন্য রসিদ প্রিন্ট করবেন?") },
      confirmButton = {
        TextButton(
          onClick = {
            receiptPrompt = null
            PrintHelper.printSaleReceipt(context, shopName, sale)
          }
        ) { Text("হ্যাঁ, প্রিন্ট করুন") }
      },
      dismissButton = {
        TextButton(onClick = { receiptPrompt = null }) { Text("না") }
      },
    )
  }
}
