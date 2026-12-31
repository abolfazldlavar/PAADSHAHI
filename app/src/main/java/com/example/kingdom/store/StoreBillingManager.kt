package com.example.kingdom.store

import android.app.Activity
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.os.Parcel
import android.util.Base64
import com.example.BuildConfig
import org.json.JSONObject
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

enum class BillingGatewayStatus(val labelFa: String, val isLiveMarket: Boolean) {
    LIVE_BAZAAR("متصل به درگاه رسمی کافه‌بازار", true),
    NO_BAZAAR_INSTALLED("اپلیکیشن کافه‌بازار روی این دستگاه نصب نیست", false),
    MISSING_RSA_KEY("کلید عمومی RSA کافه‌بازار تنظیم نشده است", false),
}

sealed interface BillingLaunchResult {
    data class LaunchedNative(val gateway: PaymentGateway, val buyIntent: PendingIntent) : BillingLaunchResult
    data class Unavailable(val gateway: PaymentGateway, val reasonFa: String) : BillingLaunchResult
    data class Error(val messageFa: String) : BillingLaunchResult
}

data class RecoveredPurchase(
    val sku: String,
    val purchaseToken: String,
    val signedData: String,
    val signature: String,
)

/**
 * Cafe Bazaar In-App Billing v3 AIDL bridge.
 *
 * Uses the official `com.android.vending.billing.IInAppBillingService` binder contract
 * (`isBillingSupported`, `getBuyIntent`, `getPurchases`, `consumePurchase`) so no proprietary SDK
 * JAR is required, and keeps `BAZAAR_RSA_PUBLIC_KEY` strictly in BuildConfig via AI Studio Secrets / `.env`.
 */
object StoreBillingManager {
    private const val IAB_DESCRIPTOR = "com.android.vending.billing.IInAppBillingService"
    private const val TRANSACTION_IS_BILLING_SUPPORTED = IBinder.FIRST_CALL_TRANSACTION + 0
    private const val TRANSACTION_GET_BUY_INTENT = IBinder.FIRST_CALL_TRANSACTION + 2
    private const val TRANSACTION_GET_PURCHASES = IBinder.FIRST_CALL_TRANSACTION + 3
    private const val TRANSACTION_CONSUME_PURCHASE = IBinder.FIRST_CALL_TRANSACTION + 4
    private const val BILLING_API_VERSION = 3
    private const val TYPE_INAPP = "inapp"
    const val REQUEST_CODE_BILLING = 4401

    fun isMarketInstalled(context: Context, gateway: PaymentGateway = PaymentGateway.BAZAAR): Boolean {
        return try {
            context.packageManager.getPackageInfo(gateway.packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun merchantRsaKey(gateway: PaymentGateway = PaymentGateway.BAZAAR): String {
        return BuildConfig.BAZAAR_RSA_PUBLIC_KEY.trim()
    }

    fun detectStatus(context: Context, gateway: PaymentGateway = PaymentGateway.BAZAAR): BillingGatewayStatus {
        if (!isMarketInstalled(context, gateway)) {
            return BillingGatewayStatus.NO_BAZAAR_INSTALLED
        }
        if (merchantRsaKey(gateway).isBlank()) {
            return BillingGatewayStatus.MISSING_RSA_KEY
        }
        return BillingGatewayStatus.LIVE_BAZAAR
    }

    fun openStorePage(context: Context, gateway: PaymentGateway = PaymentGateway.BAZAAR): Boolean {
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse("${gateway.marketScheme}${context.packageName}")).apply {
                setPackage(gateway.packageName)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    /**
     * Binds to Cafe Bazaar's billing service and requests a real native `buyIntent`.
     * Never simulates a fake purchase when Bazaar or the RSA key is missing.
     */
    fun preparePurchase(
        context: Context,
        gateway: PaymentGateway = PaymentGateway.BAZAAR,
        product: StoreProduct,
        developerPayload: String,
        onResult: (BillingLaunchResult) -> Unit,
    ) {
        if (!isMarketInstalled(context, gateway)) {
            onResult(
                BillingLaunchResult.Unavailable(
                    gateway = gateway,
                    reasonFa = "برای خرید واقعی، اپلیکیشن کافه‌بازار باید روی دستگاه نصب باشد. پرداخت شبیه‌سازی‌شده غیرفعال است.",
                )
            )
            return
        }
        if (merchantRsaKey(gateway).isBlank()) {
            onResult(
                BillingLaunchResult.Unavailable(
                    gateway = gateway,
                    reasonFa = "کلید عمومی RSA کافه‌بازار (BAZAAR_RSA_PUBLIC_KEY) هنوز در تنظیمات Secrets وارد نشده است.",
                )
            )
            return
        }

        val bindIntent = Intent(gateway.bindAction).apply {
            setPackage(gateway.packageName)
        }
        var connectionRef: ServiceConnection? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service ?: run {
                    onResult(BillingLaunchResult.Error("اتصال به سرویس پرداخت کافه‌بازار برقرار نشد."))
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                    return
                }
                try {
                    val supported = queryBillingSupported(binder, context.packageName)
                    if (!supported) {
                        onResult(BillingLaunchResult.Error("نسخه فعلی کافه‌بازار از پرداخت درون‌برنامه‌ای پشتیبانی نمی‌کند."))
                        return
                    }
                    val buyIntent = queryBuyIntent(binder, context.packageName, product.sku, developerPayload)
                    if (buyIntent != null) {
                        onResult(BillingLaunchResult.LaunchedNative(gateway, buyIntent))
                    } else {
                        onResult(BillingLaunchResult.Error("دریافت شناسه پرداخت از کافه‌بازار ناموفق بود."))
                    }
                } catch (e: Exception) {
                    onResult(BillingLaunchResult.Error("خطا در ارتباط با کافه‌بازار: ${e.localizedMessage ?: "نامشخص"}"))
                } finally {
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        connectionRef = connection

        val bound = runCatching {
            context.bindService(bindIntent, connection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)

        if (!bound) {
            onResult(
                BillingLaunchResult.Unavailable(
                    gateway = gateway,
                    reasonFa = "امکان اتصال به سرویس پرداخت کافه‌بازار وجود نداشت.",
                )
            )
        }
    }

    /** Queries owned/unconsumed Cafe Bazaar purchases for recovery after restart. */
    fun queryOwnedPurchases(
        context: Context,
        onResult: (List<RecoveredPurchase>, String?) -> Unit,
    ) {
        val gateway = PaymentGateway.BAZAAR
        if (!isMarketInstalled(context, gateway)) {
            onResult(emptyList(), "اپلیکیشن کافه‌بازار نصب نیست.")
            return
        }
        if (merchantRsaKey(gateway).isBlank()) {
            onResult(emptyList(), "کلید عمومی RSA کافه‌بازار تنظیم نشده است.")
            return
        }
        val bindIntent = Intent(gateway.bindAction).apply { setPackage(gateway.packageName) }
        var connectionRef: ServiceConnection? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service ?: run {
                    onResult(emptyList(), "اتصال به کافه‌بازار برقرار نشد.")
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                    return
                }
                try {
                    val data = Parcel.obtain()
                    val reply = Parcel.obtain()
                    try {
                        data.writeInterfaceToken(IAB_DESCRIPTOR)
                        data.writeInt(BILLING_API_VERSION)
                        data.writeString(context.packageName)
                        data.writeString(TYPE_INAPP)
                        data.writeString(null)
                        binder.transact(TRANSACTION_GET_PURCHASES, data, reply, 0)
                        reply.readException()
                        val bundle: Bundle? = if (reply.readInt() != 0) Bundle.CREATOR.createFromParcel(reply) else null
                        val responseCode = bundle?.getInt("RESPONSE_CODE", -1) ?: -1
                        if (responseCode != 0) {
                            onResult(emptyList(), "بازیابی خریدها ناموفق بود (کد $responseCode).")
                            return
                        }
                        val dataList = bundle?.getStringArrayList("INAPP_PURCHASE_DATA_LIST").orEmpty()
                        val sigList = bundle?.getStringArrayList("INAPP_DATA_SIGNATURE_LIST").orEmpty()
                        val recovered = dataList.mapIndexedNotNull { idx, rawJson ->
                            val sig = sigList.getOrNull(idx).orEmpty()
                            val json = runCatching { JSONObject(rawJson) }.getOrNull() ?: return@mapIndexedNotNull null
                            val sku = json.optString("productId")
                            val token = json.optString("purchaseToken")
                            if (sku.isBlank() || token.isBlank()) null
                            else RecoveredPurchase(sku, token, rawJson, sig)
                        }
                        onResult(recovered, null)
                    } finally {
                        data.recycle()
                        reply.recycle()
                    }
                } catch (e: Exception) {
                    onResult(emptyList(), "خطا در بازیابی خریدها: ${e.localizedMessage ?: "نامشخص"}")
                } finally {
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        connectionRef = connection
        val bound = runCatching {
            context.bindService(bindIntent, connection, Context.BIND_AUTO_CREATE)
        }.getOrDefault(false)
        if (!bound) onResult(emptyList(), "اتصال به کافه‌بازار ممکن نشد.")
    }

    /** Consumes a consumable Cafe Bazaar purchase token after granting the reward. */
    fun consumePurchaseToken(context: Context, purchaseToken: String) {
        if (purchaseToken.isBlank() || !isMarketInstalled(context)) return
        val bindIntent = Intent(PaymentGateway.BAZAAR.bindAction).apply {
            setPackage(PaymentGateway.BAZAAR.packageName)
        }
        var connectionRef: ServiceConnection? = null
        val connection = object : ServiceConnection {
            override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
                val binder = service ?: run {
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                    return
                }
                val data = Parcel.obtain()
                val reply = Parcel.obtain()
                try {
                    data.writeInterfaceToken(IAB_DESCRIPTOR)
                    data.writeInt(BILLING_API_VERSION)
                    data.writeString(context.packageName)
                    data.writeString(purchaseToken)
                    binder.transact(TRANSACTION_CONSUME_PURCHASE, data, reply, 0)
                    reply.readException()
                } catch (_: Exception) {
                } finally {
                    data.recycle()
                    reply.recycle()
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) = Unit
        }
        connectionRef = connection
        runCatching { context.bindService(bindIntent, connection, Context.BIND_AUTO_CREATE) }
    }

    fun extractPurchaseToken(signedData: String): String {
        return runCatching { JSONObject(signedData).optString("purchaseToken", "") }.getOrDefault("")
    }

    fun launchPendingIntent(activity: Activity, pendingIntent: PendingIntent): Boolean {
        return runCatching {
            activity.startIntentSenderForResult(
                pendingIntent.intentSender,
                REQUEST_CODE_BILLING,
                Intent(),
                0,
                0,
                0,
            )
            true
        }.getOrDefault(false)
    }

    /** Standard SHA1withRSA signature verification for Cafe Bazaar purchase receipts. */
    fun verifyPurchaseSignature(
        gateway: PaymentGateway = PaymentGateway.BAZAAR,
        signedData: String,
        signatureBase64: String,
    ): Boolean {
        val base64Key = merchantRsaKey(gateway)
        if (base64Key.isBlank() || signatureBase64.isBlank()) return false
        return runCatching {
            val decodedKey = Base64.decode(base64Key, Base64.DEFAULT)
            val keySpec = X509EncodedKeySpec(decodedKey)
            val publicKey = KeyFactory.getInstance("RSA").generatePublic(keySpec)
            val sig = Signature.getInstance("SHA1withRSA")
            sig.initVerify(publicKey)
            sig.update(signedData.toByteArray(Charsets.UTF_8))
            sig.verify(Base64.decode(signatureBase64, Base64.DEFAULT))
        }.getOrDefault(false)
    }

    private fun queryBillingSupported(binder: IBinder, packageName: String): Boolean {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(IAB_DESCRIPTOR)
            data.writeInt(BILLING_API_VERSION)
            data.writeString(packageName)
            data.writeString(TYPE_INAPP)
            binder.transact(TRANSACTION_IS_BILLING_SUPPORTED, data, reply, 0)
            reply.readException()
            reply.readInt() == 0
        } finally {
            data.recycle()
            reply.recycle()
        }
    }

    private fun queryBuyIntent(
        binder: IBinder,
        packageName: String,
        sku: String,
        developerPayload: String,
    ): PendingIntent? {
        val data = Parcel.obtain()
        val reply = Parcel.obtain()
        return try {
            data.writeInterfaceToken(IAB_DESCRIPTOR)
            data.writeInt(BILLING_API_VERSION)
            data.writeString(packageName)
            data.writeString(sku)
            data.writeString(TYPE_INAPP)
            data.writeString(developerPayload)
            binder.transact(TRANSACTION_GET_BUY_INTENT, data, reply, 0)
            reply.readException()
            val bundle: Bundle? = if (reply.readInt() != 0) Bundle.CREATOR.createFromParcel(reply) else null
            val responseCode = bundle?.getInt("RESPONSE_CODE", -1) ?: -1
            if (responseCode == 0) {
                @Suppress("DEPRECATION")
                bundle?.getParcelable("BUY_INTENT")
            } else {
                null
            }
        } finally {
            data.recycle()
            reply.recycle()
        }
    }
}
