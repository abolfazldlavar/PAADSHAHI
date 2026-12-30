package com.example.kingdom.buildings

import com.example.kingdom.core.BuildingCategory
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.TerrainType

data class BuildingSpec(
    val type: BuildingType,
    val goldCost: Int,
    val woodCost: Int,
    val stoneCost: Int,
    val ironCost: Int = 0,
    val maxHp: Int,
    val buildTimeSeconds: Float,
    val popCapacity: Int = 0,
    val storageBonus: Int = 0,
    val workersRequired: Int = 0,
    val visionRadius: Int = 5,
    val attackDamage: Int = 0,
    val attackRange: Float = 0f,
    val attackCooldown: Float = 2.0f,
    val walkable: Boolean = false,
    val fearDelta: Int = 0, // negative = Good/Kind factor, positive = Fear factor
    val honourBonus: Int = 0,
    val needsWaterAdjacent: Boolean = false,
    val requiredTerrain: TerrainType? = null,
    val summaryFa: String,
    val productionNoteFa: String,
    val canUpgrade: Boolean = true,
    val maxLevel: Int = 3,
) {
    fun canAfford(stock: ResourceStock): Boolean =
        stock.gold >= goldCost &&
            stock.wood >= woodCost &&
            stock.stone >= stoneCost &&
            stock.iron >= ironCost

    fun deductFrom(stock: ResourceStock): ResourceStock = stock.copy(
        gold = (stock.gold - goldCost).coerceAtLeast(0),
        wood = (stock.wood - woodCost).coerceAtLeast(0),
        stone = (stock.stone - stoneCost).coerceAtLeast(0),
        iron = (stock.iron - ironCost).coerceAtLeast(0),
    )
}

object BuildingCatalog {
    val specs: Map<BuildingType, BuildingSpec> = mapOf(
        BuildingType.KEEP to BuildingSpec(
            BuildingType.KEEP, 0, 0, 0, 0, 1600, 0f, popCapacity = 4, storageBonus = 300,
            visionRadius = 10, attackDamage = 20, attackRange = 5.8f, attackCooldown = 1.5f,
            summaryFa = "قلب پادشاهی و خزانه سلطنتی.", productionNoteFa = "دفاع خودکار • جمعیت اولیه ۶",
        ),
        // --- DEFENSE: WOODEN FORTIFICATIONS ---
        BuildingType.WOOD_WALL to BuildingSpec(
            BuildingType.WOOD_WALL, 4, 6, 0, 0, 260, 1.5f, visionRadius = 4,
            summaryFa = "دیوار چوبی سبک و ارزان برای حصارکشی سریع اولیه.", productionNoteFa = "انسداد سریع دشمن",
        ),
        BuildingType.WOOD_STAIRS to BuildingSpec(
            BuildingType.WOOD_STAIRS, 6, 8, 0, 0, 190, 1.5f, visionRadius = 4, walkable = true,
            summaryFa = "پله چوبی کنار دیوار برای بالا رفتن سربازان پیاده.", productionNoteFa = "صعود به دیوار",
        ),
        BuildingType.WOOD_GATE to BuildingSpec(
            BuildingType.WOOD_GATE, 12, 12, 0, 0, 320, 2.2f, visionRadius = 5, walkable = true,
            summaryFa = "دروازه چوبی برای عبور امن نیروهای خودی.", productionNoteFa = "دروازه ارزان",
        ),
        BuildingType.WOOD_TOWER to BuildingSpec(
            BuildingType.WOOD_TOWER, 28, 22, 0, 0, 290, 3.2f, visionRadius = 8,
            attackDamage = 11, attackRange = 5.4f, attackCooldown = 1.6f,
            summaryFa = "برجک دیده‌بانی چوبی برای استقرار تیراندازان.", productionNoteFa = "دید ۸ • برجک چوبی",
        ),
        // --- DEFENSE: 5 BUILDABLE KEEPS / CASTLES ---
        BuildingType.TIMBER_KEEP to BuildingSpec(
            BuildingType.TIMBER_KEEP, 120, 65, 10, 0, 950, 6f, popCapacity = 8, storageBonus = 180,
            visionRadius = 8, attackDamage = 14, attackRange = 5.2f, attackCooldown = 1.6f,
            summaryFa = "دژ چوبی مستقر در مرزها برای کنترل سریع قلمرو.", productionNoteFa = "+۸ جمعیت • +۱۸۰ انبار",
        ),
        BuildingType.STONE_KEEP to BuildingSpec(
            BuildingType.STONE_KEEP, 220, 40, 85, 0, 1550, 8f, popCapacity = 12, storageBonus = 260,
            visionRadius = 10, attackDamage = 20, attackRange = 6.0f, attackCooldown = 1.45f,
            summaryFa = "دژ سنگی کلاسیک مقاوم با تیراندازان دفاعی.", productionNoteFa = "+۱۲ جمعیت • +۲۶۰ انبار",
        ),
        BuildingType.CITADEL_KEEP to BuildingSpec(
            BuildingType.CITADEL_KEEP, 320, 50, 125, 12, 2100, 10f, popCapacity = 16, storageBonus = 340,
            visionRadius = 11, attackDamage = 26, attackRange = 6.8f, attackCooldown = 1.3f,
            summaryFa = "ارگ بلند و استوار با برج‌های بلند تیراندازی.", productionNoteFa = "+۱۶ جمعیت • دید ۱۱",
        ),
        BuildingType.DESERT_PALACE_KEEP to BuildingSpec(
            BuildingType.DESERT_PALACE_KEEP, 300, 45, 110, 10, 1850, 9.5f, popCapacity = 18, storageBonus = 360, honourBonus = 4,
            visionRadius = 10, attackDamage = 24, attackRange = 6.4f, attackCooldown = 1.35f,
            summaryFa = "قصر صحرایی باشکوه با افتخار و ظرفیت بالای خزانه.", productionNoteFa = "+۱۸ جمعیت • +۴ افتخار",
        ),
        BuildingType.ROYAL_FORTRESS to BuildingSpec(
            BuildingType.ROYAL_FORTRESS, 460, 75, 175, 25, 2800, 12f, popCapacity = 24, storageBonus = 480, honourBonus = 8,
            visionRadius = 12, attackDamage = 34, attackRange = 7.4f, attackCooldown = 1.2f,
            summaryFa = "قلعه سلطنتی عظیم چندبرجه؛ اوج قدرت دفاعی پادشاهی.", productionNoteFa = "+۲۴ جمعیت • +۸ افتخار",
        ),
        // --- DEFENSE: STONE FORTIFICATIONS ---
        BuildingType.WALL to BuildingSpec(
            BuildingType.WALL, 10, 0, 10, 0, 520, 2f, visionRadius = 4,
            summaryFa = "دیوار سنگی مقاوم برای حصارکشی قلعه.", productionNoteFa = "انسداد مسیر دشمن",
        ),
        BuildingType.STAIRS to BuildingSpec(
            BuildingType.STAIRS, 12, 6, 10, 0, 320, 2f, visionRadius = 5, walkable = true,
            summaryFa = "پله سنگی کنار دیوار و برجک برای تردد و استقرار سریع نیروها.",
            productionNoteFa = "راه پله دیوار • قابل عبور",
        ),
        BuildingType.GATE to BuildingSpec(
            BuildingType.GATE, 25, 10, 22, 0, 580, 3f, visionRadius = 5, walkable = true,
            summaryFa = "دروازه عبوری نیروهای خودی و سد دشمن.", productionNoteFa = "عبور ایمن خودی‌ها",
        ),
        BuildingType.DRAWBRIDGE to BuildingSpec(
            BuildingType.DRAWBRIDGE, 40, 25, 15, 0, 460, 4f, visionRadius = 5, walkable = true,
            summaryFa = "پل متحرک برای گذرگاه امن ورودی قلعه.", productionNoteFa = "ورودی مستحکم",
        ),
        BuildingType.WATCHTOWER to BuildingSpec(
            BuildingType.WATCHTOWER, 65, 12, 30, 0, 440, 4.5f, visionRadius = 9,
            attackDamage = 15, attackRange = 6.2f, attackCooldown = 1.4f,
            summaryFa = "برج دیده‌بانی با تیراندازی خودکار.", productionNoteFa = "دید ۹ • تیر خودکار",
        ),
        BuildingType.SQUARE_TOWER to BuildingSpec(
            BuildingType.SQUARE_TOWER, 110, 15, 55, 0, 740, 6f, visionRadius = 10,
            attackDamage = 22, attackRange = 6.8f, attackCooldown = 1.3f,
            summaryFa = "برج مربع مقاوم مناسب تیراندازان و منجنیق.", productionNoteFa = "برد ۶.۸ • مقاومت بالا",
        ),
        BuildingType.ROUND_TOWER to BuildingSpec(
            BuildingType.ROUND_TOWER, 155, 20, 75, 5, 960, 7f, visionRadius = 12,
            attackDamage = 28, attackRange = 7.4f, attackCooldown = 1.2f,
            summaryFa = "برج مدور عظیم، مستحکم‌ترین دفاع قلعه.", productionNoteFa = "دید ۱۲ • آسیب ۲۸",
        ),
        BuildingType.KILLING_PIT to BuildingSpec(
            BuildingType.KILLING_PIT, 25, 18, 0, 0, 120, 2.5f, visionRadius = 3, walkable = true,
            attackDamage = 24, attackRange = 1.5f, attackCooldown = 1.6f, fearDelta = 1,
            summaryFa = "تله مخفی نیزه‌ای برای آسیب به مهاجمان.", productionNoteFa = "تله نزدیک • +۱ ترس", canUpgrade = false,
        ),
        BuildingType.BRAZIER to BuildingSpec(
            BuildingType.BRAZIER, 22, 10, 5, 0, 160, 2.5f, visionRadius = 7,
            attackDamage = 10, attackRange = 3.8f, attackCooldown = 1.9f,
            summaryFa = "آتشدان روشن برای روشنایی شب و تیرهای آتشین.", productionNoteFa = "نور شب • تیر آتشین", canUpgrade = false,
        ),
        // --- INDUSTRY ---
        BuildingType.STOCKPILE to BuildingSpec(
            BuildingType.STOCKPILE, 0, 20, 0, 0, 320, 3f, storageBonus = 320, visionRadius = 5,
            summaryFa = "انبار مرکزی نگهداری چوب، سنگ، آهن، قیر و چرم. برای دیدن موجودی ضربه بزنید.",
            productionNoteFa = "+۳۲۰ ظرفیت انبار منابع",
        ),
        BuildingType.WOODCUTTER to BuildingSpec(
            BuildingType.WOODCUTTER, 25, 10, 0, 0, 140, 3.5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "کارگر به جنگل می‌رود، درخت را قطع می‌کند و ۵ چوب به انبار می‌برد.", productionNoteFa = "+۵ چوب برای هر درخت",
        ),
        BuildingType.QUARRY to BuildingSpec(
            BuildingType.QUARRY, 45, 22, 0, 0, 220, 5f, workersRequired = 2, visionRadius = 4,
            requiredTerrain = TerrainType.STONE_DEPOSIT,
            summaryFa = "فقط روی رگه سنگ ساخته می‌شود؛ ارابه گاو سنگ را حمل می‌کند.", productionNoteFa = "فقط روی رگه سنگ • ارابه گاو",
        ),
        BuildingType.IRON_MINE to BuildingSpec(
            BuildingType.IRON_MINE, 75, 26, 12, 0, 250, 6f, workersRequired = 2, visionRadius = 4,
            requiredTerrain = TerrainType.IRON_DEPOSIT,
            summaryFa = "فقط روی رگه آهن ساخته می‌شود و آهن استخراج می‌کند.", productionNoteFa = "فقط روی رگه آهن",
        ),
        BuildingType.PITCH_RIG to BuildingSpec(
            BuildingType.PITCH_RIG, 65, 25, 10, 0, 190, 5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "برداشت قیر سیاه برای دیگ قیر داغ و تیر آتشین.", productionNoteFa = "+۶ قیر (نزدیک باتلاق +۸۰٪)",
        ),
        BuildingType.CHARCOAL to BuildingSpec(
            BuildingType.CHARCOAL, 45, 18, 8, 0, 170, 4f, workersRequired = 1, visionRadius = 4,
            summaryFa = "تولید زغال برای افزایش راندمان آهنگری و نانوایی.", productionNoteFa = "+۶ طلا و تسریع صنعت",
        ),
        BuildingType.TANNERY to BuildingSpec(
            BuildingType.TANNERY, 55, 22, 8, 0, 180, 4.5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "تولید چرم برای زره سبک و کمانداران.", productionNoteFa = "+۵ چرم در هر چرخه",
        ),
        BuildingType.OX_TETHER to BuildingSpec(
            BuildingType.OX_TETHER, 35, 15, 0, 0, 150, 3f, workersRequired = 1, storageBonus = 90,
            summaryFa = "حمل سریع‌تر سنگ و آهن به انبار قلعه.", productionNoteFa = "+۹۰ ظرفیت انبار",
        ),
        BuildingType.MARKET to BuildingSpec(
            BuildingType.MARKET, 80, 25, 15, 0, 260, 5f, workersRequired = 2, storageBonus = 150, visionRadius = 6,
            summaryFa = "بازار بزرگ برای تجارت منابع و کاروان‌ها.", productionNoteFa = "+۱۲ طلا • +۱۵۰ انبار",
        ),
        // --- FOOD & FISHING ---
        BuildingType.GRANARY to BuildingSpec(
            BuildingType.GRANARY, 55, 22, 12, 0, 300, 4.5f, storageBonus = 240, visionRadius = 4,
            summaryFa = "انبار غذای پادشاهی (نان، سیب، پنیر، گوشت، ماهی).", productionNoteFa = "+۲۴۰ ظرفیت انبار",
        ),
        BuildingType.FARM to BuildingSpec(
            BuildingType.FARM, 35, 16, 0, 0, 150, 4f, workersRequired = 2, visionRadius = 4,
            summaryFa = "کاشت گندم طلایی برای زنجیره نان.", productionNoteFa = "+۱۲ گندم در هر چرخه",
        ),
        BuildingType.WINDMILL to BuildingSpec(
            BuildingType.WINDMILL, 60, 28, 12, 0, 210, 5f, workersRequired = 1, visionRadius = 6,
            summaryFa = "آسیاب بادی چرخان برای تبدیل گندم به آرد.", productionNoteFa = "۴ گندم ← ۶ آرد",
        ),
        BuildingType.BAKERY to BuildingSpec(
            BuildingType.BAKERY, 65, 22, 12, 0, 190, 4.5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "پخت نان تازه از آرد برای تغذیه سریع مردم.", productionNoteFa = "۳ آرد ← ۸ نان",
        ),
        BuildingType.APPLE_ORCHARD to BuildingSpec(
            BuildingType.APPLE_ORCHARD, 32, 14, 0, 0, 150, 4f, workersRequired = 1, visionRadius = 4,
            summaryFa = "باغ میوه سیب تازه با محصول سریع.", productionNoteFa = "+۷ سیب در هر چرخه",
        ),
        BuildingType.DAIRY_FARM to BuildingSpec(
            BuildingType.DAIRY_FARM, 48, 20, 5, 0, 170, 4.5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "دامداری برای تولید پنیر مقوی و چرم.", productionNoteFa = "+۶ پنیر و +۲ چرم",
        ),
        BuildingType.HUNTER to BuildingSpec(
            BuildingType.HUNTER, 40, 18, 0, 0, 140, 3.5f, workersRequired = 1, visionRadius = 5,
            summaryFa = "شکار گوزن و حیوانات جنگلی برای تأمین گوشت.", productionNoteFa = "+۶ گوشت در هر چرخه",
        ),
        BuildingType.FISHING_DOCK to BuildingSpec(
            BuildingType.FISHING_DOCK, 45, 24, 5, 0, 180, 4f, workersRequired = 1, visionRadius = 6,
            needsWaterAdjacent = true,
            summaryFa = "اسکله ماهیگیری کنار دریاچه و رودخانه برای صید ماهی تازه!", productionNoteFa = "+۹ ماهی تازه (کنار آب)",
        ),
        BuildingType.HOPS_FARM to BuildingSpec(
            BuildingType.HOPS_FARM, 38, 16, 0, 0, 145, 4f, workersRequired = 1, visionRadius = 4,
            summaryFa = "کاشت رازک برای تولید نوشیدنی در کارگاه.", productionNoteFa = "+۷ رازک در هر چرخه",
        ),
        BuildingType.BREWERY to BuildingSpec(
            BuildingType.BREWERY, 60, 22, 10, 0, 190, 4.5f, workersRequired = 1, visionRadius = 4,
            summaryFa = "تولید نوشیدنی از رازک برای میخانه‌ها.", productionNoteFa = "۳ رازک ← ۵ نوشیدنی",
        ),
        // --- TOWN, FAITH & FEAR/GOOD ---
        BuildingType.HOUSE to BuildingSpec(
            BuildingType.HOUSE, 30, 18, 0, 0, 160, 3.5f, popCapacity = 8, visionRadius = 4,
            summaryFa = "خانه روستایی برای اسکان شهروندان و افزودن کارگر.", productionNoteFa = "+۸ ظرفیت جمعیت • +۲ کارگر آماده به کار",
        ),
        BuildingType.INN to BuildingSpec(
            BuildingType.INN, 65, 25, 10, 0, 220, 5f, workersRequired = 1, fearDelta = -1,
            summaryFa = "توزیع نوشیدنی و شادی بیشتر در شهر.", productionNoteFa = "+۱۰ رضایت با نوشیدنی",
        ),
        BuildingType.WELL to BuildingSpec(
            BuildingType.WELL, 20, 5, 12, 0, 200, 3f, fearDelta = -1,
            summaryFa = "تأمین آب آشامیدنی و کاهش بیماری/آتش.", productionNoteFa = "+۳ رضایت • -۱ ترس", canUpgrade = false,
        ),
        BuildingType.APOTHECARY to BuildingSpec(
            BuildingType.APOTHECARY, 75, 20, 15, 0, 210, 5f, workersRequired = 1, fearDelta = -1,
            summaryFa = "درمان بیماری‌ها و افزایش سلامت و رضایت.", productionNoteFa = "+۶ رضایت • شفای مردم",
        ),
        BuildingType.CHAPEL to BuildingSpec(
            BuildingType.CHAPEL, 60, 18, 22, 0, 260, 5f, honourBonus = 2, fearDelta = -1,
            summaryFa = "نیایشگاه کوچک برای آرامش و افزایش افتخار.", productionNoteFa = "+۲ افتخار • +۴ رضایت",
        ),
        BuildingType.CHURCH to BuildingSpec(
            BuildingType.CHURCH, 130, 25, 45, 0, 420, 7f, honourBonus = 5, fearDelta = -2,
            summaryFa = "کلیسای باشکوه با افزایش چشمگیر رضایت و افتخار.", productionNoteFa = "+۵ افتخار • +۸ رضایت",
        ),
        BuildingType.CATHEDRAL to BuildingSpec(
            BuildingType.CATHEDRAL, 280, 40, 110, 10, 820, 10f, honourBonus = 12, fearDelta = -3,
            summaryFa = "کلیسای جامع، نماد عظمت و اوج افتخار پادشاهی.", productionNoteFa = "+۱۲ افتخار • +۱۴ رضایت",
        ),
        BuildingType.GARDEN to BuildingSpec(
            BuildingType.GARDEN, 24, 6, 4, 0, 90, 2f, fearDelta = -1,
            summaryFa = "باغچه گل و فواره برای زیبایی شهر (مهر).", productionNoteFa = "مهر: +۱ خوبی • +۳ رضایت", canUpgrade = false,
        ),
        BuildingType.STATUE to BuildingSpec(
            BuildingType.STATUE, 45, 0, 20, 0, 240, 3f, honourBonus = 1, fearDelta = -1,
            summaryFa = "تندیس طلایی پادشاه برای بالا بردن روحیه.", productionNoteFa = "مهر: +۱ افتخار", canUpgrade = false,
        ),
        BuildingType.MAYPOLE to BuildingSpec(
            BuildingType.MAYPOLE, 28, 12, 0, 0, 100, 2.5f, fearDelta = -1,
            summaryFa = "دکل جشن و سرور مردمی در میدان شهر.", productionNoteFa = "مهر: +۴ رضایت", canUpgrade = false,
        ),
        BuildingType.STOCKS to BuildingSpec(
            BuildingType.STOCKS, 26, 12, 0, 0, 120, 2.5f, fearDelta = 1,
            summaryFa = "ابزار انضباط و ترس؛ سرعت تولید کارگران را بالا می‌برد.", productionNoteFa = "ترس +۱ • تولید +۱۰٪", canUpgrade = false,
        ),
        BuildingType.GALLOWS to BuildingSpec(
            BuildingType.GALLOWS, 42, 18, 4, 0, 140, 3f, fearDelta = 2,
            summaryFa = "ایجاد ترس شدید برای افزایش سخت‌کوشی کارگران.", productionNoteFa = "ترس +۲ • تولید +۲۰٪", canUpgrade = false,
        ),
        // --- MILITARY & WEAPONRY ---
        BuildingType.BARRACKS to BuildingSpec(
            BuildingType.BARRACKS, 100, 35, 30, 0, 420, 6f, visionRadius = 5,
            summaryFa = "سربازخانه اصلی برای آموزش پیاده‌نظام سلطنتی.", productionNoteFa = "نیزه‌دار، شمشیرزن، گرزدار، فرمانده",
        ),
        BuildingType.ARMOURY to BuildingSpec(
            BuildingType.ARMOURY, 45, 25, 10, 0, 290, 4f, storageBonus = 180, visionRadius = 5,
            summaryFa = "انبار نگهداری سلاح و زره (شمشیر، نیزه، کمان، زوبین، زره). برای مشاهده ضربه بزنید.",
            productionNoteFa = "انبار سلاح • +۱۸۰ ظرفیت",
        ),
        BuildingType.MERCENARY_POST to BuildingSpec(
            BuildingType.MERCENARY_POST, 95, 30, 15, 0, 320, 5f, visionRadius = 6,
            summaryFa = "جذب مزدوران صحرایی سریع و آتش‌انداز.", productionNoteFa = "مزدور سایه، آتش‌انداز، کماندار سواره",
        ),
        BuildingType.ARCHERY_RANGE to BuildingSpec(
            BuildingType.ARCHERY_RANGE, 85, 40, 12, 0, 300, 5.5f, visionRadius = 6,
            summaryFa = "تربیت کمانداران و زوبین‌داران دقیق.", productionNoteFa = "کماندار و زوبین‌دار",
        ),
        BuildingType.STABLE to BuildingSpec(
            BuildingType.STABLE, 130, 45, 25, 0, 360, 7f, visionRadius = 5,
            summaryFa = "پرورش اسب‌های جنگی برای شوالیه‌های زره‌پوش.", productionNoteFa = "شوالیه سواره",
        ),
        BuildingType.SIEGE_WORKSHOP to BuildingSpec(
            BuildingType.SIEGE_WORKSHOP, 155, 65, 35, 18, 380, 8f, visionRadius = 5,
            summaryFa = "ساخت ماشین‌های سنگین محاصره دژ.", productionNoteFa = "دژکوب و منجنیق",
        ),
        BuildingType.BLACKSMITH to BuildingSpec(
            BuildingType.BLACKSMITH, 85, 25, 20, 0, 280, 5.5f, workersRequired = 2,
            summaryFa = "تولید شمشیر و گرز فولادی (+۱۵٪ آسیب ارتش).", productionNoteFa = "+۱۵٪ قدرت حمله",
        ),
        BuildingType.ARMOURER to BuildingSpec(
            BuildingType.ARMOURER, 90, 25, 20, 0, 290, 5.5f, workersRequired = 2,
            summaryFa = "ساخت زره فلزی سنگین (+۲ دفاع ارتش).", productionNoteFa = "+۲ زره نیروهای خودی",
        ),
        BuildingType.FLETCHER to BuildingSpec(
            BuildingType.FLETCHER, 60, 25, 8, 0, 210, 4.5f, workersRequired = 1,
            summaryFa = "ساخت کمان و زوبین چوبی (+۱۵٪ سرعت تیراندازی).", productionNoteFa = "تقویت تیراندازان",
        ),
        BuildingType.POLETURNER to BuildingSpec(
            BuildingType.POLETURNER, 55, 22, 6, 0, 200, 4.5f, workersRequired = 1,
            summaryFa = "ساخت نیزه بلند برای مهار سواره‌نظام دشمن.", productionNoteFa = "تقویت نیزه‌داران",
        ),
        BuildingType.OIL_SMELTER to BuildingSpec(
            BuildingType.OIL_SMELTER, 110, 20, 35, 12, 340, 6f, workersRequired = 1,
            attackDamage = 32, attackRange = 3.5f, attackCooldown = 2.6f, fearDelta = 1,
            summaryFa = "جوشاندن قیر داغ برای دفاع آتشین از دیوار.", productionNoteFa = "دفاع آتشین • +۱ ترس",
        ),
    )

    val buildableOrder: List<BuildingType> = BuildingType.entries.filter { it != BuildingType.KEEP }

    fun of(type: BuildingType): BuildingSpec = specs.getValue(type)

    fun byCategory(category: BuildingCategory): List<BuildingType> =
        buildableOrder.filter { it.category == category }

    fun isKeep(type: BuildingType): Boolean = type in setOf(
        BuildingType.KEEP,
        BuildingType.TIMBER_KEEP,
        BuildingType.STONE_KEEP,
        BuildingType.CITADEL_KEEP,
        BuildingType.DESERT_PALACE_KEEP,
        BuildingType.ROYAL_FORTRESS,
    )

    fun isWall(type: BuildingType): Boolean =
        type == BuildingType.WALL || type == BuildingType.WOOD_WALL

    fun isTower(type: BuildingType): Boolean = type in setOf(
        BuildingType.WATCHTOWER,
        BuildingType.SQUARE_TOWER,
        BuildingType.ROUND_TOWER,
        BuildingType.WOOD_TOWER,
    )

    fun isGate(type: BuildingType): Boolean =
        type == BuildingType.GATE || type == BuildingType.WOOD_GATE

    fun isWallOrTower(type: BuildingType): Boolean = isWall(type) || isTower(type)

    fun isFortification(type: BuildingType): Boolean = isWallOrTower(type) || isGate(type)

    fun isStairs(type: BuildingType): Boolean = type == BuildingType.STAIRS || type == BuildingType.WOOD_STAIRS

    fun upgradeCostGold(type: BuildingType, currentLevel: Int): Int =
        (of(type).goldCost.coerceAtLeast(70) * (currentLevel + 0.6f)).toInt()

    fun upgradeCostStone(type: BuildingType, currentLevel: Int): Int =
        of(type).stoneCost.coerceAtLeast(22) * currentLevel
}
