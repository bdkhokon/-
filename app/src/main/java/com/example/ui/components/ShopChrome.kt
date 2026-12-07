package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.Gold
import com.example.ui.theme.GoldBadgeTextLight
import com.example.ui.theme.GoldDark
import com.example.ui.theme.HeroNavyStart
import com.example.util.Code128Encoder
import com.example.util.bengaliGreeting

object ShopRoutes {
  const val HOME = "home"
  const val DUE = "due"
  const val SELL = "sell"
  const val PRODUCTS = "products"
  const val PROFILE = "profile"
  const val BUY = "buy"
  const val CASH = "cash"
  const val EXPENSE = "expense"
  const val REPORT = "report"
  const val SMS = "sms"
  const val BACKUP = "backup"
}

data class NavTab(
  val route: String,
  val label: String,
  val icon: ImageVector,
  val testTag: String,
  val isCenterFab: Boolean = false,
)

val SHOP_NAV_TABS =
  listOf(
    NavTab(ShopRoutes.HOME, "হোম", Icons.Rounded.Home, "nav_home"),
    NavTab(ShopRoutes.DUE, "বাকি খাতা", Icons.Rounded.AutoStories, "nav_due"),
    NavTab(ShopRoutes.SELL, "বিক্রয়", Icons.Rounded.ShoppingCart, "nav_sell", isCenterFab = true),
    NavTab(ShopRoutes.PRODUCTS, "তালিকা", Icons.Rounded.Inventory2, "nav_products"),
    NavTab(ShopRoutes.PROFILE, "প্রোফাইল", Icons.Rounded.Person, "nav_profile"),
  )

@Composable
fun ShopHeader(
  shopName: String,
  planName: String,
  isDarkTheme: Boolean,
  onToggleTheme: () -> Unit,
) {
  var showHelpDialog by remember { mutableStateOf(false) }
  val avatarChar = shopName.trim().firstOrNull()?.toString() ?: "দ"

  Row(
    modifier =
      Modifier
        .fillMaxWidth()
        .statusBarsPadding()
        .padding(horizontal = 16.dp, vertical = 10.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(42.dp)
          .clip(RoundedCornerShape(14.dp))
          .background(Brush.linearGradient(listOf(Gold, GoldDark))),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = avatarChar,
        color = HeroNavyStart,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
      )
    }

    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = bengaliGreeting(),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Text(
        text = shopName,
        style = MaterialTheme.typography.titleLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Surface(
      color = Gold.copy(alpha = 0.14f),
      shape = RoundedCornerShape(20.dp),
      border = BorderStroke(1.dp, Gold.copy(alpha = 0.35f)),
    ) {
      Text(
        text = "$planName 👑",
        style = MaterialTheme.typography.labelMedium,
        color = if (isDarkTheme) Gold else GoldBadgeTextLight,
        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
      )
    }

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier =
        Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable(onClick = onToggleTheme)
          .testTag("theme_toggle_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = if (isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
          contentDescription = "থিম বদলান",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }

    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier =
        Modifier
          .size(40.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { showHelpDialog = true }
          .testTag("help_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
          contentDescription = "সহায়তা",
          tint = MaterialTheme.colorScheme.onSurface,
          modifier = Modifier.size(20.dp),
        )
      }
    }
  }

  if (showHelpDialog) {
    AlertDialog(
      onDismissRequest = { showHelpDialog = false },
      title = { Text("আমার দোকান ব্যবহার নির্দেশিকা") },
      text = {
        Text(
          "১. 'তালিকা' থেকে পণ্য ও বারকোড যোগ করুন।\n" +
            "২. 'বিক্রয়' বা ক্যামেরা বারকোড স্ক্যানার দিয়ে দ্রুত বিল করুন ও রসিদ প্রিন্ট করুন।\n" +
            "৩. কাস্টমার বাকি রাখলে 'বাকি খাতা'-য় স্বয়ংক্রিয়ভাবে যুক্ত হবে ও SMS তাগাদা পাঠাতে পারবেন।\n" +
            "৪. আপনার সব হিসাব Google অ্যাকাউন্টের মাধ্যমে নিরাপদে ক্লাউডে সংরক্ষিত থাকে।",
          style = MaterialTheme.typography.bodyMedium,
        )
      },
      confirmButton = {
        TextButton(onClick = { showHelpDialog = false }) { Text("বুঝেছি") }
      },
    )
  }
}

@Composable
fun FloatingShopBottomBar(
  currentRoute: String,
  onNavigate: (String) -> Unit,
) {
  Box(
    modifier =
      Modifier
        .fillMaxWidth()
        .windowInsetsPadding(WindowInsets.navigationBars)
        .padding(start = 12.dp, end = 12.dp, bottom = 10.dp, top = 16.dp),
    contentAlignment = Alignment.BottomCenter,
  ) {
    Surface(
      shape = RoundedCornerShape(28.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      shadowElevation = 6.dp,
      modifier = Modifier.fillMaxWidth(),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceAround,
        verticalAlignment = Alignment.Bottom,
      ) {
        SHOP_NAV_TABS.forEach { tab ->
          val isSelected = currentRoute == tab.route
          if (tab.isCenterFab) {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onNavigate(tab.route) }
                  .testTag(tab.testTag),
            ) {
              Spacer(Modifier.height(34.dp))
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
              )
            }
          } else {
            Column(
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(3.dp),
              modifier =
                Modifier
                  .weight(1f)
                  .minimumInteractiveComponentSize()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { onNavigate(tab.route) }
                  .padding(vertical = 4.dp)
                  .testTag(tab.testTag),
            ) {
              Box(
                modifier =
                  Modifier
                    .width(46.dp)
                    .height(30.dp)
                    .clip(RoundedCornerShape(15.dp))
                    .background(
                      if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                      else Color.Transparent
                    ),
                contentAlignment = Alignment.Center,
              ) {
                Icon(
                  imageVector = tab.icon,
                  contentDescription = tab.label,
                  tint =
                    if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp),
                )
              }
              Text(
                text = tab.label,
                style = MaterialTheme.typography.labelMedium,
                color =
                  if (isSelected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    // Center raised golden Sell FAB overlapping the pill bar
    val sellSelected = currentRoute == ShopRoutes.SELL
    Box(
      modifier =
        Modifier
          .align(Alignment.TopCenter)
          .offset(y = (-14).dp)
          .size(58.dp)
          .shadow(10.dp, CircleShape, ambientColor = Gold, spotColor = Gold)
          .clip(CircleShape)
          .background(Brush.linearGradient(listOf(Gold, GoldDark)))
          .border(4.dp, MaterialTheme.colorScheme.background, CircleShape)
          .clickable { onNavigate(ShopRoutes.SELL) }
          .testTag("nav_sell_fab"),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = Icons.Rounded.ShoppingCart,
        contentDescription = "পণ্য বিক্রয়",
        tint = if (sellSelected) HeroNavyStart else HeroNavyStart.copy(alpha = 0.9f),
        modifier = Modifier.size(26.dp),
      )
    }
  }
}

@Composable
fun ShopNavigationRail(
  currentRoute: String,
  onNavigate: (String) -> Unit,
) {
  NavigationRail(
    containerColor = MaterialTheme.colorScheme.surface,
    modifier = Modifier.statusBarsPadding(),
  ) {
    Spacer(Modifier.height(12.dp))
    SHOP_NAV_TABS.forEach { tab ->
      NavigationRailItem(
        selected = currentRoute == tab.route,
        onClick = { onNavigate(tab.route) },
        icon = { Icon(tab.icon, contentDescription = tab.label) },
        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
      )
    }
  }
}

@Composable
fun SubPageTopBar(title: String, onBack: () -> Unit) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    Surface(
      shape = RoundedCornerShape(12.dp),
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
      modifier = Modifier.size(44.dp),
    ) {
      IconButton(onClick = onBack, modifier = Modifier.testTag("subpage_back_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
          contentDescription = "পেছনে যান",
        )
      }
    }
    Text(
      text = title,
      style = MaterialTheme.typography.headlineMedium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

@Composable
fun SummaryBar(label: String, value: String, valueColor: Color = MaterialTheme.colorScheme.onSurface) {
  Surface(
    shape = RoundedCornerShape(16.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 2.dp,
    modifier = Modifier.fillMaxWidth(),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(text = label, style = MaterialTheme.typography.titleMedium)
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = valueColor,
      )
    }
  }
}

@Composable
fun EmptyNotice(message: String, icon: ImageVector? = null) {
  Column(
    modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    if (icon != null) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
        modifier = Modifier.size(44.dp),
      )
    }
    Text(
      text = message,
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
  }
}

@Composable
fun Code128Canvas(barcode: String, modifier: Modifier = Modifier) {
  val encoded = remember(barcode) { Code128Encoder.encode(barcode) }
  Canvas(
    modifier =
      modifier
        .background(Color.White, RoundedCornerShape(6.dp))
        .padding(vertical = 4.dp, horizontal = 6.dp)
  ) {
    val unitWidth = size.width / encoded.totalWidth.toFloat()
    encoded.bars.forEach { bar ->
      drawRect(
        color = Color.Black,
        topLeft = Offset(x = bar.x * unitWidth, y = 0f),
        size = Size(width = bar.width * unitWidth, height = size.height),
      )
    }
  }
}
