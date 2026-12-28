package com.example.kingdom.military

import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.UnitType

data class UnitSpec(
    val type: UnitType,
    val goldCost: Int,
    val woodCost: Int = 0,
    val ironCost: Int = 0,
    val honourCost: Int = 0,
    val maxHp: Int,
    val damage: Int,
    val armor: Int,
    val range: Float,
    val moveSpeed: Float,
    val attackCooldown: Float,
    val visionRadius: Int,
    val buildingBonusMultiplier: Float = 1f,
    val trainedAt: BuildingType? = null,
    val summaryFa: String,
) {
    fun canAfford(stock: ResourceStock, honour: Int = Int.MAX_VALUE): Boolean =
        stock.gold >= goldCost && stock.wood >= woodCost && stock.iron >= ironCost && honour >= honourCost

    fun deductFrom(stock: ResourceStock): ResourceStock = stock.copy(
        gold = (stock.gold - goldCost).coerceAtLeast(0),
        wood = (stock.wood - woodCost).coerceAtLeast(0),
        iron = (stock.iron - ironCost).coerceAtLeast(0),
    )
}

object UnitCatalog {
    val specs: Map<UnitType, UnitSpec> = mapOf(
        UnitType.WORKER to UnitSpec(
            UnitType.WORKER, 0, maxHp = 45, damage = 4, armor = 0, range = 1.0f,
            moveSpeed = 1.6f, attackCooldown = 1.4f, visionRadius = 4,
            summaryFa = "شهروند زحمتکش برای جمع‌آوری و جابه‌جایی منابع.",
        ),
        UnitType.OX_CART to UnitSpec(
            UnitType.OX_CART, 0, maxHp = 95, damage = 0, armor = 2, range = 0f,
            moveSpeed = 1.25f, attackCooldown = 2.0f, visionRadius = 4,
            summaryFa = "ارابه گاو سنگین برای حمل سنگ از معدن به انبار منابع.",
        ),
        UnitType.WOMAN to UnitSpec(
            UnitType.WOMAN, 0, maxHp = 35, damage = 0, armor = 0, range = 0f,
            moveSpeed = 1.2f, attackCooldown = 2.0f, visionRadius = 3,
            summaryFa = "بانوی روستا؛ پس از ساخت خانه در قلمرو ساکن می‌شود.",
        ),
        UnitType.CHILD to UnitSpec(
            UnitType.CHILD, 0, maxHp = 25, damage = 0, armor = 0, range = 0f,
            moveSpeed = 1.45f, attackCooldown = 2.0f, visionRadius = 3,
            summaryFa = "کودک روستا؛ در کنار خانه‌ها بازی و رفت‌وآمد می‌کند.",
        ),
        UnitType.CARAVAN to UnitSpec(
            UnitType.CARAVAN, 0, maxHp = 85, damage = 0, armor = 1, range = 0f,
            moveSpeed = 1.4f, attackCooldown = 2.0f, visionRadius = 5,
            summaryFa = "کاروان تجاری در مسیر جاده‌های پادشاهی.",
        ),
        UnitType.SPEARMAN to UnitSpec(
            UnitType.SPEARMAN, 30, woodCost = 6, maxHp = 105, damage = 15, armor = 3, range = 1.45f,
            moveSpeed = 1.95f, attackCooldown = 1.15f, visionRadius = 5, trainedAt = BuildingType.BARRACKS,
            summaryFa = "نیزه‌دار چابک و مقاوم در برابر سواره‌نظام.",
        ),
        UnitType.ARCHER to UnitSpec(
            UnitType.ARCHER, 35, woodCost = 10, maxHp = 78, damage = 14, armor = 1, range = 5.4f,
            moveSpeed = 2.05f, attackCooldown = 1.3f, visionRadius = 7, trainedAt = BuildingType.ARCHERY_RANGE,
            summaryFa = "کماندار دوربرد سریع برای دفاع از برج‌ها.",
        ),
        UnitType.CROSSBOWMAN to UnitSpec(
            UnitType.CROSSBOWMAN, 60, woodCost = 12, ironCost = 5, maxHp = 110, damage = 24, armor = 4,
            range = 5.8f, moveSpeed = 1.75f, attackCooldown = 1.75f, visionRadius = 7, trainedAt = BuildingType.ARCHERY_RANGE,
            summaryFa = "زوبین‌دار زره‌شکن با تیرهای مرگبار.",
        ),
        UnitType.MACEMAN to UnitSpec(
            UnitType.MACEMAN, 50, ironCost = 5, maxHp = 135, damage = 25, armor = 4, range = 1.25f,
            moveSpeed = 2.25f, attackCooldown = 1.0f, visionRadius = 5, trainedAt = BuildingType.BARRACKS,
            summaryFa = "گرزدار تهاجمی و بسیار پرسرعت در حمله.",
        ),
        UnitType.PIKEMAN to UnitSpec(
            UnitType.PIKEMAN, 55, woodCost = 8, ironCost = 6, maxHp = 190, damage = 18, armor = 7, range = 1.55f,
            moveSpeed = 1.5f, attackCooldown = 1.2f, visionRadius = 5, trainedAt = BuildingType.BARRACKS,
            summaryFa = "نیزه‌بلند بسیار مقاوم با زره سنگین.",
        ),
        UnitType.SWORDSMAN to UnitSpec(
            UnitType.SWORDSMAN, 65, ironCost = 10, maxHp = 215, damage = 28, armor = 8, range = 1.25f,
            moveSpeed = 1.55f, attackCooldown = 1.1f, visionRadius = 5, trainedAt = BuildingType.BARRACKS,
            summaryFa = "شمشیرزن فولادی، ستون اصلی خط نبرد.",
        ),
        UnitType.ASSASSIN to UnitSpec(
            UnitType.ASSASSIN, 75, maxHp = 115, damage = 30, armor = 2, range = 1.25f,
            moveSpeed = 2.95f, attackCooldown = 0.8f, visionRadius = 8, trainedAt = BuildingType.MERCENARY_POST,
            summaryFa = "مزدور سایه بسیار سریع برای نفوذ و حمله غافلگیرکننده.",
        ),
        UnitType.FIRE_THROWER to UnitSpec(
            UnitType.FIRE_THROWER, 70, woodCost = 10, maxHp = 95, damage = 22, armor = 2, range = 4.2f,
            moveSpeed = 2.0f, attackCooldown = 1.55f, visionRadius = 6, buildingBonusMultiplier = 1.6f,
            trainedAt = BuildingType.MERCENARY_POST,
            summaryFa = "پرتاب‌کننده آتش؛ آسیب مضاعف به ساختمان‌ها.",
        ),
        UnitType.HORSE_ARCHER to UnitSpec(
            UnitType.HORSE_ARCHER, 85, woodCost = 12, maxHp = 135, damage = 18, armor = 3, range = 5.2f,
            moveSpeed = 3.05f, attackCooldown = 1.2f, visionRadius = 8, trainedAt = BuildingType.MERCENARY_POST,
            summaryFa = "تیرانداز سواره با قدرت مانور فوق‌العاده.",
        ),
        UnitType.CAVALRY to UnitSpec(
            UnitType.CAVALRY, 100, ironCost = 14, honourCost = 5, maxHp = 240, damage = 34, armor = 7, range = 1.35f,
            moveSpeed = 3.15f, attackCooldown = 1.05f, visionRadius = 7, trainedAt = BuildingType.STABLE,
            summaryFa = "شوالیه زره‌پوش سوار بر اسب، مرگبار در یورش.",
        ),
        UnitType.BATTERING_RAM to UnitSpec(
            UnitType.BATTERING_RAM, 115, woodCost = 40, ironCost = 10, maxHp = 350, damage = 38, armor = 9,
            range = 1.55f, moveSpeed = 1.15f, attackCooldown = 2.0f, visionRadius = 4, buildingBonusMultiplier = 2.8f,
            trainedAt = BuildingType.SIEGE_WORKSHOP,
            summaryFa = "دژکوب سنگین برای درهم شکستن دیوار و دروازه.",
        ),
        UnitType.CATAPULT to UnitSpec(
            UnitType.CATAPULT, 145, woodCost = 55, ironCost = 15, maxHp = 210, damage = 48, armor = 4,
            range = 8.4f, moveSpeed = 1.0f, attackCooldown = 2.9f, visionRadius = 8, buildingBonusMultiplier = 3.2f,
            trainedAt = BuildingType.SIEGE_WORKSHOP,
            summaryFa = "منجنیق سنگ‌انداز دوربرد با قدرت تخریب عظیم قلعه‌ها.",
        ),
        UnitType.SIEGE_LADDER to UnitSpec(
            UnitType.SIEGE_LADDER, 55, woodCost = 22, maxHp = 165, damage = 12, armor = 3,
            range = 1.4f, moveSpeed = 1.85f, attackCooldown = 1.5f, visionRadius = 6, buildingBonusMultiplier = 1.9f,
            trainedAt = BuildingType.SIEGE_WORKSHOP,
            summaryFa = "نردبان و پله محاصره چرخ‌دار برای عبور از حصارهای دشمن.",
        ),
        UnitType.COMMANDER to UnitSpec(
            UnitType.COMMANDER, 160, ironCost = 18, honourCost = 10, maxHp = 360, damage = 42, armor = 9,
            range = 1.4f, moveSpeed = 2.35f, attackCooldown = 0.9f, visionRadius = 9, buildingBonusMultiplier = 1.4f,
            trainedAt = BuildingType.BARRACKS,
            summaryFa = "فرمانده سلطنتی؛ الهام‌بخش ارتش و قهرمان میدان.",
        ),
    )

    val recruitableOrder: List<UnitType> = listOf(
        UnitType.SPEARMAN,
        UnitType.ARCHER,
        UnitType.CROSSBOWMAN,
        UnitType.MACEMAN,
        UnitType.PIKEMAN,
        UnitType.SWORDSMAN,
        UnitType.ASSASSIN,
        UnitType.FIRE_THROWER,
        UnitType.HORSE_ARCHER,
        UnitType.CAVALRY,
        UnitType.BATTERING_RAM,
        UnitType.CATAPULT,
        UnitType.SIEGE_LADDER,
        UnitType.COMMANDER,
    )

    fun of(type: UnitType): UnitSpec = specs.getValue(type)
}
