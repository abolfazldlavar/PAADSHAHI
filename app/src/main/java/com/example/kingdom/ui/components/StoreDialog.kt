package com.example.kingdom.ui.components

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.kingdom.store.BillingLaunchResult
import com.example.kingdom.store.PaymentGateway
import com.example.kingdom.store.StoreBillingManager
import com.example.kingdom.store.StoreCatalog
import com.example.kingdom.store.StoreCategory
import com.example.kingdom.store.StoreProduct
import com.example.kingdom.store.StoreState
import com.example.ui.theme.AlertRed
import com.example.ui.theme.BrightGold
import com.example.ui.theme.BronzeHighlight
import com.example.ui.theme.CrimsonBanner
import com.example.ui.theme.HealthyGreen
import com.example.ui.theme.ManaBlue
import com.example.ui.theme.ObsidianWood
import com.example.ui.theme.ParchmentCream
import com.example.ui.theme.ParchmentMuted
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.StoneBorder
import com.example.ui.theme.WalnutElevated
import com.example.ui.theme.WalnutSurface

@Composable
fun StoreDialog(
    storeState: StoreState,
    hasActiveMatch: Boolean,
    onSelectGateway: (PaymentGateway) -> Unit,
    onStartNativeBilling: (sku: String, gateway: PaymentGateway) -> Unit,
    onCompletePurchase: (sku: String, isSandbox: Boolean) -> String,
    onClaimVault: () -> String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var activeCategory by remember { mutableStateOf(StoreCategory.COINS) }
    var checkoutProduct by remember { mutableStateOf<StoreProduct?>(null) }
    var sandboxNoticeFa by remember { mutableStateOf<String?>(null) }
    var statusMessageFa by remember { mutableStateOf<String?>(null) }

    val gatewayStatus = remember(context, storeState.selectedGateway) {
        StoreBillingManager.detectStatus(context, storeState.selectedGateway)
    }
    val products = remember(activeCategory) { StoreCatalog.byCategory(activeCategory) }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutSurface,
            border = BorderStroke(1.8.dp, RoyalGold),
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 385.dp)
                .testTag("store_dialog"),
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Filled.Storefront,
                            contentDescription = "فروشگاه پادشاهی",
                            tint = BrightGold,
                            modifier = Modifier.size(24.dp),
                        )
                        Column {
                            Text(
                                "فروشگاه پادشاهی",
                                style = MaterialTheme.typography.titleMedium,
                                color = BrightGold,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                "درگاه امن کافه‌بازار و مایکت",
                                style = MaterialTheme.typography.labelSmall,
                                color = ParchmentMuted,
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.testTag("store_close_button")) {
                        Icon(Icons.Filled.Close, contentDescription = "بستن فروشگاه", tint = ParchmentCream)
                    }
                }

                HorizontalDivider(color = StoneBorder, modifier = Modifier.padding(vertical = 5.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Painted royal treasury vault banner
                    val treasuryPreview = if (LocalInspectionMode.current) {
                        painterResource(R.drawable.img_store_treasury_1798453980325)
                    } else null
                    AsyncImage(
                        model = R.drawable.img_store_treasury_1798453980325,
                        contentDescription = "خزانه سلطنتی",
                        placeholder = treasuryPreview,
                        error = treasuryPreview,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(86.dp)
                            .clip(RoundedCornerShape(10.dp)),
                    )

                    // Gateway switcher + live status badge
                    Surface(
                        color = ObsidianWood.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, StoneBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "درگاه:",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ParchmentMuted,
                                )
                                PaymentGateway.entries.forEach { gw ->
                                    val selected = storeState.selectedGateway == gw
                                    Surface(
                                        onClick = { onSelectGateway(gw) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = if (selected) RoyalGold else WalnutElevated,
                                        border = BorderStroke(1.dp, if (selected) BrightGold else StoneBorder),
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("gateway_${gw.name.lowercase()}"),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                Icons.Filled.Security,
                                                contentDescription = null,
                                                tint = if (selected) ObsidianWood else BrightGold,
                                                modifier = Modifier.size(15.dp),
                                            )
                                            Text(
                                                gw.titleFa,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (selected) ObsidianWood else ParchmentCream,
                                                fontWeight = FontWeight.Bold,
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.weight(1f))
                                IconButton(
                                    onClick = {
                                        val ok = StoreBillingManager.openStorePage(context, storeState.selectedGateway)
                                        if (!ok) {
                                            statusMessageFa = "اپلیکیشن ${storeState.selectedGateway.titleFa} برای باز کردن صفحه یافت نشد."
                                        }
                                    },
                                    modifier = Modifier.testTag("open_market_page_button"),
                                ) {
                                    Icon(
                                        Icons.Filled.OpenInNew,
                                        contentDescription = "صفحه در فروشگاه",
                                        tint = BrightGold,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Surface(
                                color = if (gatewayStatus.isLiveMarket) HealthyGreen.copy(alpha = 0.16f) else RoyalGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(
                                    0.8.dp,
                                    if (gatewayStatus.isLiveMarket) HealthyGreen else BronzeHighlight,
                                ),
                            ) {
                                Text(
                                    gatewayStatus.labelFa,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (gatewayStatus.isLiveMarket) HealthyGreen else BrightGold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                )
                            }
                        }
                    }

                    // Vault claim banner if player bought items from main menu
                    val hasVault = storeState.vaultGold > 0 || storeState.pendingItemSkus.isNotEmpty()
                    if (hasVault) {
                        Surface(
                            color = HealthyGreen.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, HealthyGreen),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "خزانه خریدهای آماده دریافت",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = HealthyGreen,
                                        fontWeight = FontWeight.Bold,
                                    )
                                    Text(
                                        buildString {
                                            if (storeState.vaultGold > 0) append("${storeState.vaultGold} سکه طلا ")
                                            if (storeState.pendingItemSkus.isNotEmpty()) append("+ ${storeState.pendingItemSkus.size} بسته منابع")
                                        }.trim(),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ParchmentCream,
                                    )
                                }
                                Button(
                                    onClick = { statusMessageFa = onClaimVault() },
                                    enabled = hasActiveMatch,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = HealthyGreen,
                                        contentColor = ObsidianWood,
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("claim_vault_button"),
                                ) {
                                    Text(if (hasActiveMatch) "دریافت" else "در بازی", fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    // Feedback banner
                    statusMessageFa?.let { msg ->
                        Surface(
                            color = WalnutElevated,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BrightGold.copy(alpha = 0.8f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                msg,
                                style = MaterialTheme.typography.labelMedium,
                                color = ParchmentCream,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                    }

                    // Category tabs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        StoreCategory.entries.forEach { cat ->
                            val selected = cat == activeCategory
                            Surface(
                                onClick = { activeCategory = cat },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) CrimsonBanner else WalnutElevated,
                                border = BorderStroke(1.dp, if (selected) BrightGold else StoneBorder),
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("store_tab_${cat.name.lowercase()}"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                ) {
                                    Icon(
                                        categoryIcon(cat),
                                        contentDescription = null,
                                        tint = BrightGold,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Text(
                                        cat.titleFa,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ParchmentCream,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    )
                                }
                            }
                        }
                    }

                    // Products list
                    products.forEach { product ->
                        val owned = !product.isConsumable && storeState.isOwned(product.sku)
                        StoreProductCard(
                            product = product,
                            owned = owned,
                            onBuy = {
                                statusMessageFa = null
                                checkoutProduct = product
                                sandboxNoticeFa = null
                            },
                        )
                    }
                }
            }
        }
    }

    // Checkout confirmation modal
    checkoutProduct?.let { product ->
        CheckoutConfirmationDialog(
            product = product,
            gateway = storeState.selectedGateway,
            sandboxNoticeFa = sandboxNoticeFa,
            onConfirmPay = {
                if (sandboxNoticeFa != null) {
                    statusMessageFa = onCompletePurchase(product.sku, true)
                    checkoutProduct = null
                    sandboxNoticeFa = null
                } else {
                    StoreBillingManager.preparePurchase(
                        context = context,
                        gateway = storeState.selectedGateway,
                        product = product,
                        developerPayload = "kingdom_${product.sku}_${System.currentTimeMillis()}",
                    ) { result ->
                        when (result) {
                            is BillingLaunchResult.LaunchedNative -> {
                                if (activity != null) {
                                    onStartNativeBilling(product.sku, result.gateway)
                                    val launched = StoreBillingManager.launchPendingIntent(activity, result.buyIntent)
                                    if (!launched) {
                                        statusMessageFa = "اجرای صفحه پرداخت ${result.gateway.titleFa} با خطا مواجه شد."
                                    }
                                    checkoutProduct = null
                                } else {
                                    statusMessageFa = "برای پرداخت مستقیم، دوباره از صفحه اصلی امتحان کنید."
                                    checkoutProduct = null
                                }
                            }
                            is BillingLaunchResult.SandboxReady -> {
                                sandboxNoticeFa = result.reasonFa
                            }
                            is BillingLaunchResult.Error -> {
                                statusMessageFa = result.messageFa
                                checkoutProduct = null
                            }
                        }
                    }
                }
            },
            onCancel = {
                checkoutProduct = null
                sandboxNoticeFa = null
            },
        )
    }
}

@Composable
private fun StoreProductCard(
    product: StoreProduct,
    owned: Boolean,
    onBuy: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (product.badgeFa != null) 1.4.dp else 1.dp,
            color = if (owned) HealthyGreen else if (product.badgeFa != null) BrightGold else StoneBorder,
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(WalnutElevated, ObsidianWood.copy(alpha = 0.92f)),
                    ),
                )
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = ObsidianWood,
                border = BorderStroke(1.dp, RoyalGold.copy(alpha = 0.7f)),
                modifier = Modifier.size(46.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        productIcon(product),
                        contentDescription = product.titleFa,
                        tint = productAccent(product),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        product.titleFa,
                        style = MaterialTheme.typography.titleSmall,
                        color = ParchmentCream,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    product.badgeFa?.let { badge ->
                        Surface(
                            color = CrimsonBanner,
                            shape = RoundedCornerShape(4.dp),
                            border = BorderStroke(0.6.dp, BrightGold),
                        ) {
                            Text(
                                badge,
                                style = MaterialTheme.typography.labelSmall,
                                color = BrightGold,
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                            )
                        }
                    }
                }
                Text(
                    product.descFa,
                    style = MaterialTheme.typography.labelSmall,
                    color = ParchmentMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            if (owned) {
                Surface(
                    color = HealthyGreen.copy(alpha = 0.2f),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, HealthyGreen),
                    modifier = Modifier.heightIn(min = 48.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircle, contentDescription = "خریداری شده", tint = HealthyGreen, modifier = Modifier.size(16.dp))
                        Text("فعال", style = MaterialTheme.typography.labelMedium, color = HealthyGreen, fontWeight = FontWeight.Bold)
                    }
                }
            } else {
                Button(
                    onClick = onBuy,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoyalGold,
                        contentColor = ObsidianWood,
                    ),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("buy_${product.sku}"),
                ) {
                    Text(
                        StoreCatalog.formatToman(product.priceToman),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun CheckoutConfirmationDialog(
    product: StoreProduct,
    gateway: PaymentGateway,
    sandboxNoticeFa: String?,
    onConfirmPay: () -> Unit,
    onCancel: () -> Unit,
) {
    Dialog(onDismissRequest = onCancel) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = WalnutSurface,
            border = BorderStroke(1.6.dp, BrightGold),
            modifier = Modifier.fillMaxWidth().testTag("checkout_dialog"),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(Icons.Filled.Verified, contentDescription = null, tint = BrightGold)
                    Text(
                        "تأیید خرید از ${gateway.titleFa}",
                        style = MaterialTheme.typography.titleMedium,
                        color = BrightGold,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Text(
                    product.titleFa,
                    style = MaterialTheme.typography.titleSmall,
                    color = ParchmentCream,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    product.descFa,
                    style = MaterialTheme.typography.bodySmall,
                    color = ParchmentMuted,
                )
                Surface(
                    color = ObsidianWood,
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, StoneBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("مبلغ قابل پرداخت:", color = ParchmentMuted, style = MaterialTheme.typography.bodySmall)
                        Text(
                            StoreCatalog.formatToman(product.priceToman),
                            color = BrightGold,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                sandboxNoticeFa?.let { notice ->
                    Surface(
                        color = AlertRed.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, AlertRed.copy(alpha = 0.8f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            "$notice\nدر این حالت آزمایشی توسعه، پرداخت واقعی بانکی انجام نمی‌شود.",
                            style = MaterialTheme.typography.labelSmall,
                            color = ParchmentCream,
                            modifier = Modifier.padding(8.dp),
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = onCancel,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("checkout_cancel_button"),
                    ) {
                        Text("انصراف", color = ParchmentCream)
                    }
                    Button(
                        onClick = onConfirmPay,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (sandboxNoticeFa != null) HealthyGreen else RoyalGold,
                            contentColor = ObsidianWood,
                        ),
                        modifier = Modifier.weight(1.4f).heightIn(min = 48.dp).testTag("checkout_confirm_button"),
                    ) {
                        Text(
                            if (sandboxNoticeFa != null) "تأیید خرید آزمایشی" else "پرداخت با ${gateway.titleFa}",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }
    }
}

private fun categoryIcon(category: StoreCategory): ImageVector = when (category) {
    StoreCategory.COINS -> Icons.Filled.MonetizationOn
    StoreCategory.CHESTS -> Icons.Filled.Inventory2
    StoreCategory.PACKS -> Icons.Filled.AutoAwesome
    StoreCategory.UPGRADES -> Icons.Filled.Shield
}

private fun productIcon(product: StoreProduct): ImageVector = when {
    product.sku == StoreCatalog.SKU_REMOVE_ADS -> Icons.Filled.Block
    product.sku == StoreCatalog.SKU_UNLOCK_CHEATS -> Icons.Filled.LockOpen
    product.category == StoreCategory.COINS -> Icons.Filled.MonetizationOn
    product.category == StoreCategory.CHESTS -> Icons.Filled.Inventory2
    else -> Icons.Filled.AutoAwesome
}

private fun productAccent(product: StoreProduct): Color = when {
    product.sku == StoreCatalog.SKU_REMOVE_ADS -> AlertRed
    product.sku == StoreCatalog.SKU_UNLOCK_CHEATS -> HealthyGreen
    product.category == StoreCategory.COINS -> BrightGold
    product.category == StoreCategory.CHESTS -> ManaBlue
    else -> RoyalGold
}
