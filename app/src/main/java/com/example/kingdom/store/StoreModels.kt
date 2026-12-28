package com.example.kingdom.store

import com.example.kingdom.core.UnitType

enum class PaymentGateway(
    val titleFa: String,
    val packageName: String,
    val bindAction: String,
    val permission: String,
    val marketScheme: String,
) {
    BAZAAR(
        titleFa = "کافه‌بازار",
        packageName = "com.farsitel.bazaar",
        bindAction = "ir.cafebazaar.pardakht.InAppBillingService.BIND",
        permission = "com.farsitel.bazaar.permission.PAY_THROUGH_BAZAAR",
        marketScheme = "bazaar://details?id=",
    ),
    MYKET(
        titleFa = "مایکت",
        packageName = "ir.mservices.market",
        bindAction = "ir.mservices.market.InAppBillingService.BIND",
        permission = "ir.mservices.market.BILLING",
        marketScheme = "myket://details?id=",
    ),
}

enum class StoreCategory(val titleFa: String) {
    COINS("سکه طلا"),
    CHESTS("صندوقچه منابع"),
    PACKS("بسته‌های ویژه"),
    UPGRADES("قابلیت‌ها"),
}

data class StoreReward(
    val gold: Int = 0,
    val wood: Int = 0,
    val stone: Int = 0,
    val iron: Int = 0,
    val pitch: Int = 0,
    val bread: Int = 0,
    val apple: Int = 0,
    val cheese: Int = 0,
    val meat: Int = 0,
    val fish: Int = 0,
    val ale: Int = 0,
    val weaponsEach: Int = 0,
    val spawnUnits: List<UnitType> = emptyList(),
    val removeAds: Boolean = false,
    val unlockCheats: Boolean = false,
)

data class StoreProduct(
    val sku: String,
    val titleFa: String,
    val descFa: String,
    val priceToman: Int,
    val category: StoreCategory,
    val isConsumable: Boolean,
    val badgeFa: String? = null,
    val reward: StoreReward,
)

enum class CheatCode(
    val code: String,
    val titleFa: String,
    val descFa: String,
) {
    GOLD500("GOLD500", "طلای سلطنتی", "+۵۰۰ سکه طلا به خزانه"),
    WOODSTONE("WOODSTONE", "گنجینه مصالح", "+۲۵۰ چوب، +۲۰۰ سنگ، +۸۰ آهن، +۵۰ قیر"),
    FULLFOOD("FULLFOOD", "ضیافت شاهانه", "+۱۲۰ از تمام غذاها و نوشیدنی‌ها"),
    ARMYUP("ARMYUP", "فراخوان ارتش", "۴ شمشیرزن، ۴ کماندار، ۲ سواره و ۱ منجنیق"),
    ARMOURYMAX("ARMOURYMAX", "پر کردن سلاح‌خانه", "+۲۰ از هر نوع سلاح و زره"),
    HEALALL("HEALALL", "شفای کامل", "بازگردانی کامل جان همه نیروها و ساختمان‌ها"),
    HAPPY100("HAPPY100", "آرامش قلمرو", "محبوبیت ۱۰۰٪ و +۱۰۰ افتخار"),
    REVEALMAP("REVEALMAP", "دید عقاب", "برداشتن کامل مه جنگ از سراسر نقشه");

    companion object {
        fun find(input: String): CheatCode? {
            val normalized = input.trim().uppercase()
            return entries.firstOrNull { it.code == normalized }
        }
    }
}

data class StoreState(
    val adsRemoved: Boolean = false,
    val cheatsUnlocked: Boolean = false,
    val selectedGateway: PaymentGateway = PaymentGateway.BAZAAR,
    val ownedNonConsumables: Set<String> = emptySet(),
    val vaultGold: Int = 0,
    val pendingItemSkus: List<String> = emptyList(),
    val totalPurchases: Int = 0,
) {
    fun isOwned(sku: String): Boolean = sku in ownedNonConsumables ||
        (sku == StoreCatalog.SKU_REMOVE_ADS && adsRemoved) ||
        (sku == StoreCatalog.SKU_UNLOCK_CHEATS && cheatsUnlocked)
}

object StoreCatalog {
    const val SKU_REMOVE_ADS = "remove_ads"
    const val SKU_UNLOCK_CHEATS = "unlock_cheats"

    val products: List<StoreProduct> = listOf(
        // Coins
        StoreProduct(
            sku = "coins_bronze",
            titleFa = "کیسه سکه برنزی",
            descFa = "۵۰۰ سکه طلا برای ساخت سریع‌تر و خرید از بازار",
            priceToman = 19_000,
            category = StoreCategory.COINS,
            isConsumable = true,
            reward = StoreReward(gold = 500),
        ),
        StoreProduct(
            sku = "coins_royal",
            titleFa = "صندوقچه طلای سلطنتی",
            descFa = "۱٬۵۰۰ سکه طلا برای تجهیز ارتش و گسترش دژ",
            priceToman = 49_000,
            category = StoreCategory.COINS,
            isConsumable = true,
            badgeFa = "پرفروش",
            reward = StoreReward(gold = 1500),
        ),
        StoreProduct(
            sku = "coins_imperial",
            titleFa = "گنجینه خزانه‌دار",
            descFa = "۵٬۰۰۰ سکه طلای خالص ویژه فرماندهان بزرگ",
            priceToman = 129_000,
            category = StoreCategory.COINS,
            isConsumable = true,
            badgeFa = "به‌صرفه",
            reward = StoreReward(gold = 5000),
        ),

        // Resource Chests
        StoreProduct(
            sku = "chest_builder",
            titleFa = "صندوقچه سازنده",
            descFa = "۲۰۰ چوب، ۱۵۰ سنگ، ۶۰ آهن و ۳۰ قیر",
            priceToman = 29_000,
            category = StoreCategory.CHESTS,
            isConsumable = true,
            reward = StoreReward(wood = 200, stone = 150, iron = 60, pitch = 30),
        ),
        StoreProduct(
            sku = "chest_feast",
            titleFa = "صندوقچه آذوقه",
            descFa = "۱۵۰ نان، ۸۰ سیب، ۶۰ پنیر، ۶۰ گوشت، ۶۰ ماهی و ۴۰ نوشیدنی",
            priceToman = 25_000,
            category = StoreCategory.CHESTS,
            isConsumable = true,
            reward = StoreReward(bread = 150, apple = 80, cheese = 60, meat = 60, fish = 60, ale = 40),
        ),
        StoreProduct(
            sku = "chest_armoury",
            titleFa = "صندوقچه سلاح‌خانه",
            descFa = "۲۵ عدد از تمام سلاح‌ها و زره‌های انبار اسلحه",
            priceToman = 59_000,
            category = StoreCategory.CHESTS,
            isConsumable = true,
            badgeFa = "نظامی",
            reward = StoreReward(weaponsEach = 25, iron = 50),
        ),

        // Special Packs
        StoreProduct(
            sku = "pack_starter",
            titleFa = "بسته آغاز سلطنت",
            descFa = "۱٬۰۰۰ طلا، ۱۵۰ چوب، ۱۰۰ سنگ، غذای کامل و حذف تبلیغات",
            priceToman = 69_000,
            category = StoreCategory.PACKS,
            isConsumable = false,
            badgeFa = "ویژه",
            reward = StoreReward(
                gold = 1000,
                wood = 150,
                stone = 100,
                bread = 80,
                apple = 40,
                cheese = 40,
                removeAds = true,
            ),
        ),
        StoreProduct(
            sku = "pack_commander",
            titleFa = "بسته فرمانده بزرگ",
            descFa = "۲٬۵۰۰ طلا، ۱۲۰ آهن، ۶۰ قیر، سلاح‌خانه، ۳ شوالیه سواره و ۲ منجنیق",
            priceToman = 99_000,
            category = StoreCategory.PACKS,
            isConsumable = true,
            badgeFa = "جنگی",
            reward = StoreReward(
                gold = 2500,
                iron = 120,
                pitch = 60,
                weaponsEach = 15,
                spawnUnits = listOf(
                    UnitType.CAVALRY, UnitType.CAVALRY, UnitType.CAVALRY,
                    UnitType.CATAPULT, UnitType.CATAPULT,
                ),
            ),
        ),
        StoreProduct(
            sku = "pack_emperor",
            titleFa = "بسته امپراتوری",
            descFa = "۶٬۰۰۰ طلا، منابع انبوه، حذف تبلیغات و فعال‌سازی همیشگی کد تقلب",
            priceToman = 199_000,
            category = StoreCategory.PACKS,
            isConsumable = false,
            badgeFa = "کامل‌ترین",
            reward = StoreReward(
                gold = 6000,
                wood = 350,
                stone = 300,
                iron = 150,
                pitch = 100,
                bread = 200,
                apple = 100,
                cheese = 100,
                meat = 100,
                fish = 100,
                ale = 80,
                weaponsEach = 30,
                removeAds = true,
                unlockCheats = true,
            ),
        ),

        // Permanent Upgrades
        StoreProduct(
            sku = SKU_REMOVE_ADS,
            titleFa = "حذف همیشگی تبلیغات",
            descFa = "حذف کامل بنرها و تبلیغات در سراسر منو و بازی",
            priceToman = 39_000,
            category = StoreCategory.UPGRADES,
            isConsumable = false,
            reward = StoreReward(removeAds = true),
        ),
        StoreProduct(
            sku = SKU_UNLOCK_CHEATS,
            titleFa = "فعال‌سازی کدهای تقلب",
            descFa = "قفل ۸ کد تقلب قدرتمند را در منوی تنظیمات بازی برای همیشه باز می‌کند",
            priceToman = 59_000,
            category = StoreCategory.UPGRADES,
            isConsumable = false,
            badgeFa = "محبوب",
            reward = StoreReward(unlockCheats = true),
        ),
    )

    fun bySku(sku: String): StoreProduct? = products.firstOrNull { it.sku == sku }

    fun byCategory(category: StoreCategory): List<StoreProduct> =
        products.filter { it.category == category }

    fun formatToman(amount: Int): String {
        val digits = amount.toString()
        val sb = StringBuilder()
        for (i in digits.indices) {
            if (i > 0 && (digits.length - i) % 3 == 0) sb.append('٬')
            sb.append(digits[i])
        }
        return "$sb تومان"
    }
}
