package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ShoppingCart
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.ShopDashboardData
import com.example.ui.components.ShopRoutes
import com.example.ui.theme.AlertRed
import com.example.ui.theme.Gold
import com.example.ui.theme.HeroNavyMid
import com.example.ui.theme.HeroNavyStart
import com.example.ui.theme.HeroTealEnd
import com.example.ui.theme.OnlineGreen
import com.example.ui.theme.TileBlue
import com.example.ui.theme.TileCyan
import com.example.ui.theme.TileEmerald
import com.example.ui.theme.TileMagenta
import com.example.ui.theme.TileOrange
import com.example.ui.theme.TilePink
import com.example.ui.theme.TileRed
import com.example.ui.theme.TileSlate
import com.example.ui.theme.TileViolet
import com.example.util.currentBengaliDate
import com.example.util.formatTaka
import com.example.util.isToday
import com.example.util.toBengaliDigits

private data class QuickTileItem(
  val route: String,
  val title: String,
  val icon: ImageVector,
  val color: Color,
  val testTag: String,
)

private val QUICK_TILES =
  listOf(
    QuickTileItem(ShopRoutes.SELL, "পণ্য বিক্রয়", Icons.Rounded.ShoppingCart, TileBlue, "tile_sell"),
    QuickTileItem(ShopRoutes.PRODUCTS, "পণ্যের তালিকা", Icons.Rounded.Inventory2, TileViolet, "tile_products"),
    QuickTileItem(ShopRoutes.BUY, "পণ্য ক্রয়", Icons.Rounded.Download, TileOrange, "tile_buy"),
    QuickTileItem(ShopRoutes.CASH, "ক্যাশ বাক্স", Icons.Rounded.AccountBalanceWallet, TileEmerald, "tile_cash"),
    QuickTileItem(ShopRoutes.EXPENSE, "দোকানের খরচ", Icons.AutoMirrored.Rounded.ReceiptLong, TileRed, "tile_expense"),
    QuickTileItem(ShopRoutes.DUE, "বাকি খাতা", Icons.Rounded.AutoStories, TileMagenta, "tile_due"),
    QuickTileItem(ShopRoutes.REPORT, "বিক্রির রিপোর্ট", Icons.Rounded.Assessment, TileCyan, "tile_report"),
    QuickTileItem(ShopRoutes.SMS, "বাকি তাগাদা", Icons.Rounded.Sms, TilePink, "tile_sms"),
    QuickTileItem(ShopRoutes.BACKUP, "ডাটা ব্যাকআপ", Icons.Rounded.CloudUpload, TileSlate, "tile_backup"),
  )

@Composable
fun HomeScreen(
  data: ShopDashboardData,
  onNavigate: (String) -> Unit,
) {
  val todaySales = data.sales.filter { isToday(it.createdAt) }
  val todayTotal = todaySales.sumOf { it.total }
  val todayProfit = todaySales.sumOf { it.profit }
  val totalDue = data.dues.filter { it.amount > 0.0 }.sumOf { it.amount }
  val lowStockCount = data.products.count { it.stock <= 5L }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 104.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      // Hero Card
      Box(
        modifier =
          Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(26.dp))
            .background(Brush.linearGradient(listOf(HeroNavyStart, HeroNavyMid, HeroTealEnd)))
            .drawBehind {
              drawCircle(
                brush =
                  Brush.radialGradient(
                    colors = listOf(Gold.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.92f, size.height * 0.08f),
                    radius = 280f,
                  ),
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                radius = 280f,
              )
            }
            .padding(20.dp)
      ) {
        Column(modifier = Modifier.fillMaxWidth()) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = currentBengaliDate(),
              color = Color.White.copy(alpha = 0.92f),
              style = MaterialTheme.typography.bodyMedium,
            )
            Surface(
              color = Color.White.copy(alpha = 0.14f),
              shape = RoundedCornerShape(20.dp),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(9.dp)
                      .clip(CircleShape)
                      .background(OnlineGreen)
                )
                Text(
                  text = "অনলাইন",
                  color = Color.White,
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }

          Spacer(Modifier.height(16.dp))
          Text(
            text = "আজকের মোট বিক্রি",
            color = Color.White.copy(alpha = 0.78f),
            style = MaterialTheme.typography.bodyMedium,
          )
          Text(
            text = formatTaka(todayTotal),
            color = Color.White,
            style = MaterialTheme.typography.displayLarge,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )

          Spacer(Modifier.height(16.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            HeroMiniStat(
              value = "${toBengaliDigits(todaySales.size)} বার",
              label = "বিক্রয়",
              modifier = Modifier.weight(1f),
            )
            HeroMiniStat(
              value = formatTaka(todayProfit),
              label = "আনুমানিক লাভ",
              modifier = Modifier.weight(1f),
            )
            HeroMiniStat(
              value = formatTaka(totalDue),
              label = "মোট বাকি",
              modifier = Modifier.weight(1f),
            )
          }
        }
      }
    }

    if (lowStockCount > 0) {
      item {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = AlertRed.copy(alpha = 0.11f),
          border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.35f)),
          modifier =
            Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onNavigate(ShopRoutes.REPORT) }
              .testTag("low_stock_banner"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.WarningAmber,
              contentDescription = "কম স্টক সতর্কতা",
              tint = AlertRed,
              modifier = Modifier.size(22.dp),
            )
            Text(
              text = "${toBengaliDigits(lowStockCount)}টি পণ্যের স্টক কম আছে",
              color = AlertRed,
              style = MaterialTheme.typography.titleSmall,
            )
          }
        }
      }
    }

    item {
      Text(
        text = "দ্রুত কাজ",
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(top = 6.dp, start = 2.dp),
      )
    }

    // 3x3 grid of Quick Action Tiles
    val rows = QUICK_TILES.chunked(3)
    items(rows.size) { rowIdx ->
      val rowItems = rows[rowIdx]
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        rowItems.forEach { tile ->
          QuickActionTile(
            item = tile,
            onClick = { onNavigate(tile.route) },
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}

@Composable
private fun HeroMiniStat(
  value: String,
  label: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    color = Color.White.copy(alpha = 0.10f),
    shape = RoundedCornerShape(14.dp),
    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
    modifier = modifier,
  ) {
    Column(modifier = Modifier.padding(10.dp)) {
      Text(
        text = value,
        color = Color.White,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Text(
        text = label,
        color = Color.White.copy(alpha = 0.78f),
        style = MaterialTheme.typography.labelSmall,
        maxLines = 1,
      )
    }
  }
}

@Composable
private fun QuickActionTile(
  item: QuickTileItem,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(20.dp),
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    shadowElevation = 2.dp,
    modifier =
      modifier
        .aspectRatio(1f / 0.98f)
        .clip(RoundedCornerShape(20.dp))
        .clickable(onClick = onClick)
        .testTag(item.testTag),
  ) {
    Column(
      modifier = Modifier.fillMaxSize().padding(8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier =
          Modifier
            .size(46.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(item.color.copy(alpha = 0.15f)),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = item.icon,
          contentDescription = item.title,
          tint = item.color,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = item.title,
        style = MaterialTheme.typography.bodySmall.copy(fontSize = 13.sp),
        fontWeight = FontWeight.SemiBold,
        textAlign = TextAlign.Center,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}
