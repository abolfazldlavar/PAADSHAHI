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
import java.security.KeyFactory
import java.security.Signature
import java.security.spec.X509EncodedKeySpec

enum class BillingGatewayStatus(val labelFa: String, val isLiveMarket: Boolean) {
    LIVE_BAZAAR("متصل به درگاه کافه‌بازار", true),
    LIVE_MYKET("متصل به درگاه مایکت", true),
    SANDBOX_NO_MARKET("حالت آزمایشی توسعه (بازار/مایکت نصب نیست)", false),
    MISSING_RSA_KEY("کلید RSA فروشگاه تنظیم نشده است", false),
}

sealed interface BillingLaunchResult {
    data class LaunchedNative(val gateway: PaymentGateway, val buyIntent: PendingIntent) : BillingLaunchResult
    data class SandboxReady(val gateway: PaymentGateway, val reasonFa: String) : BillingLaunchResult
    data class Error(val messageFa: String) : BillingLaunchResult
}

/**
 * Cafe Bazaar & Myket In-App Billing v3 bridge.
 *
 * Uses official Android IInAppBillingService AIDL binder contract (`TRANSACTION_getBuyIntent = 3`)
 * so no proprietary SDK JAR is required to compile, and keeps merchant RSA public keys strictly
 * in BuildConfig via AI Studio Secrets / `.env` (never hardcoded).
 */
object StoreBillingManager {
    private const val IAB_DESCRIPTOR = "com.android.vending.billing.IInAppBillingService"
    private const val TRANSACTION_IS_BILLING_SUPPORTED = IBinder.FIRST_CALL_TRANSACTION + 0
    private const val TRANSACTION_GET_BUY_INTENT = IBinder.FIRST_CALL_TRANSACTION + 2
    private const val BILLING_API_VERSION = 3
    private const val TYPE_INAPP = "inapp"
    const val REQUEST_CODE_BILLING = 4401

    fun isMarketInstalled(context: Context, gateway: PaymentGateway): Boolean {
        return try {
            context.packageManager.getPackageInfo(gateway.packageName, 0)
            true
        } catch (_: PackageManager.NameNotFoundException) {
            false
        } catch (_: Exception) {
            false
        }
    }

    fun merchantRsaKey(gateway: PaymentGateway): String {
        val raw = when (gateway) {
            PaymentGateway.BAZAAR -> BuildConfig.BAZAAR_RSA_PUBLIC_KEY
            PaymentGateway.MYKET -> BuildConfig.MYKET_RSA_PUBLIC_KEY
        }
        return raw.trim()
    }

    fun detectStatus(context: Context, gateway: PaymentGateway): BillingGatewayStatus {
        if (!isMarketInstalled(context, gateway)) {
            return BillingGatewayStatus.SANDBOX_NO_MARKET
        }
        if (merchantRsaKey(gateway).isBlank()) {
            return BillingGatewayStatus.MISSING_RSA_KEY
        }
        return when (gateway) {
            PaymentGateway.BAZAAR -> BillingGatewayStatus.LIVE_BAZAAR
            PaymentGateway.MYKET -> BillingGatewayStatus.LIVE_MYKET
        }
    }

    fun openStorePage(context: Context, gateway: PaymentGateway): Boolean {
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
     * Attempts to bind to the official Cafe Bazaar or Myket billing service and request a native
     * `buyIntent`. Falls back cleanly with [BillingLaunchResult.SandboxReady] when running on an
     * emulator/dev build without Bazaar/Myket installed or before the merchant RSA key is configured.
     */
    fun preparePurchase(
        context: Context,
        gateway: PaymentGateway,
        product: StoreProduct,
        developerPayload: String,
        onResult: (BillingLaunchResult) -> Unit,
    ) {
        if (!isMarketInstalled(context, gateway)) {
            onResult(
                BillingLaunchResult.SandboxReady(
                    gateway = gateway,
                    reasonFa = "اپلیکیشن ${gateway.titleFa} روی این دستگاه نصب نیست؛ می‌توانید پرداخت آزمایشی را تأیید کنید.",
                )
            )
            return
        }
        if (merchantRsaKey(gateway).isBlank()) {
            onResult(
                BillingLaunchResult.SandboxReady(
                    gateway = gateway,
                    reasonFa = "کلید عمومی RSA ${gateway.titleFa} در تنظیمات کلیدها وارد نشده؛ پرداخت در حالت آزمایشی اجرا می‌شود.",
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
                    onResult(BillingLaunchResult.Error("اتصال به سرویس پرداخت ${gateway.titleFa} برقرار نشد."))
                    connectionRef?.let { runCatching { context.unbindService(it) } }
                    return
                }
                try {
                    val supported = queryBillingSupported(binder, context.packageName)
                    if (!supported) {
                        onResult(BillingLaunchResult.Error("نسخه فعلی ${gateway.titleFa} از پرداخت درون‌برنامه‌ای پشتیبانی نمی‌کند."))
                        return
                    }
                    val buyIntent = queryBuyIntent(binder, context.packageName, product.sku, developerPayload)
                    if (buyIntent != null) {
                        onResult(BillingLaunchResult.LaunchedNative(gateway, buyIntent))
                    } else {
                        onResult(BillingLaunchResult.Error("دریافت شناسه پرداخت از ${gateway.titleFa} ناموفق بود."))
                    }
                } catch (e: Exception) {
                    onResult(BillingLaunchResult.Error("خطا در ارتباط با ${gateway.titleFa}: ${e.localizedMessage ?: "نامشخص"}"))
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
                BillingLaunchResult.SandboxReady(
                    gateway = gateway,
                    reasonFa = "امکان اتصال به سرویس ${gateway.titleFa} نبود؛ پرداخت آزمایشی در دسترس است.",
                )
            )
        }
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

    /** Standard RSA signature verification for Cafe Bazaar / Myket purchase receipts. */
    fun verifyPurchaseSignature(gateway: PaymentGateway, signedData: String, signatureBase64: String): Boolean {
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
