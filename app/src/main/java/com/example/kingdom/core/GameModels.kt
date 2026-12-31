package com.example.kingdom.core

enum class Faction { PLAYER, ENEMY, NEUTRAL }

enum class GamePath(val titleFa: String, val descFa: String) {
    PEACE("راه صلح", "سبک‌های آرام‌محور، مدیریت اقتصاد و ساخت‌وساز قلمرو."),
    WAR("راه جنگ", "سبک‌های نبردمحور، محاصره قلعه‌ها و فرماندهی ارتش."),
}

enum class GameMode(val titleFa: String, val descFa: String, val path: GamePath) {
    // Path of Peace
    PEACE_STORY("کارزار صلح", "مراحل داستانی برای آبادانی دره و تأمین رفاه مردم.", GamePath.PEACE),
    SANDBOX("ساخت‌وساز آزاد", "فرصتی آرام برای طراحی قلعه و شهر دلخواه بدون فشار.", GamePath.PEACE),
    ECONOMIC("اقتصاد و تجارت", "تمرکز بر رونق بازار، کشاورزی و مدیریت خزانه.", GamePath.PEACE),
    PEACE_DEFENSE("دفاع آرام", "آزمون مدیریت قلمرو در برابر چالش‌های سبک.", GamePath.PEACE),

    // Path of War
    STORY("کارزار داستانی", "مراحل مصور و پی‌درپی در سرزمین‌های جنگ‌زده.", GamePath.WAR),
    WAR("تاج‌سازی", "نبرد برای تاج‌وتخت در نقشه‌های متنوع.", GamePath.WAR),
    SIEGE("محاصره قلعه", "یورش یا دفاع از حصارها با ادوات محاصره.", GamePath.WAR),
    SURVIVAL("بقا و نبرد سفارشی", "پایداری در برابر امواج پیاپی دشمن.", GamePath.WAR);

    companion object {
        fun forPath(path: GamePath): List<GameMode> = entries.filter { it.path == path }
    }
}

enum class MapTemplate(val titleFa: String, val descFa: String, val isDesert: Boolean = false, val isHighland: Boolean = false) {
    RIVER_VALLEY("دره رودخانه", "دشت سرسبز با رودخانه مرکزی و آبشار", false, false),
    DESERT_OASIS("واحه صحرا", "تپه‌های شنی و واحه آبی در میان بیابان", true, false),
    HIGHLAND_CASCADES("کوهستان آبشار", "ارتفاعات سنگی با آبشارهای دوگانه", false, true),
    TWO_RIVERS("دو رودخانه", "دشت بارور میان دو شاخه رود و گذرگاه‌ها", false, false),
    LION_HEART_PASS("گذرگاه شیر", "دره باریک کوهستانی میان دو دژ", false, true),
    SAND_CITADEL("ارگ شن‌ها", "صحرای وسیع با دریاچه و باتلاق‌های قیر", true, false),
    TWIN_BRIDGES("دو پل سنگی", "نبرد سرنوشت‌ساز بر سر پل‌های استراتژیک", false, false),
    VOLCANIC_CRATER("دهانه خاکستر", "ارتفاعات تیره، معادن غنی و قیر فراوان", true, true),
    EMERALD_DELTA("دلتای زمردین", "سرزمین پرآب با جزایر کوچک و جنگل انبوه", false, false),
    GOLDEN_STEPPE("استپ طلایی", "دشت باز برای نبردهای سواره‌نظام و یورش", true, false),
    IRON_FJORD("تنگه آهنین", "صخره‌های بلند و رگه‌های فراوان سنگ و آهن", false, true),
    ROYAL_ISLAND("جزیره سلطنتی", "قلعه‌سازی در میان دریاچه‌ای وسیع", false, false),
}

enum class GraphicsQuality(val titleFa: String, val particleScale: Float, val maxWildlife: Int) {
    LOW("کم (سریع)", 0.3f, 24),
    MEDIUM("متوسط", 0.65f, 38),
    HIGH("بالا", 1.0f, 54),
    ULTRA("فوق‌العاده", 1.4f, 68),
}

enum class TerrainType(val titleFa: String, val walkable: Boolean, val buildable: Boolean) {
    GRASS("چمنزار", true, true),
    FERTILE("خاک حاصلخیز", true, true),
    SAND("صحرا", true, true),
    ROAD("جاده", true, false),
    FOREST("جنگل", true, false),
    STONE_DEPOSIT("رگه سنگ", false, false),
    IRON_DEPOSIT("رگه آهن", false, false),
    PITCH_MARSH("باتلاق قیر", false, false),
    WATER("رودخانه", false, false),
    LAKE("دریاچه", false, false),
    WATERFALL("آبشار", false, false),
    CLIFF("صخره", false, false),
    BRIDGE("پل سنگی", true, false),
    MOUNTAIN("کوهستان", false, false),
}

enum class FogState { UNEXPLORED, SHROUDED, VISIBLE }

enum class ResourceType(val titleFa: String, val baseBuyPrice: Int, val baseSellPrice: Int) {
    GOLD("طلا", 1, 1),
    WOOD("چوب", 8, 5),
    STONE("سنگ", 12, 8),
    IRON("آهن", 20, 14),
    PITCH("قیر", 18, 12),
    WHEAT("گندم", 6, 4),
    FLOUR("آرد", 10, 7),
    BREAD("نان", 16, 11),
    APPLE("سیب", 9, 6),
    CHEESE("پنیر", 12, 8),
    MEAT("گوشت", 14, 9),
    FISH("ماهی", 11, 7),
    HOPS("رازک", 10, 6),
    ALE("نوشیدنی", 18, 12),
    LEATHER("چرم", 15, 10),
}

enum class BuildingCategory(val titleFa: String) {
    CORE("قلعه"),
    DEFENSE("قلعه و دفاع"),
    INDUSTRY("صنعت و منابع"),
    FOOD("غذا و ماهیگیری"),
    TOWN("شهر و رفاه"),
    MILITARY("نظامی و سلاح"),
}

enum class BuildingType(val titleFa: String, val category: BuildingCategory) {
    KEEP("دژ اصلی", BuildingCategory.CORE),

    // Defense — Wooden Fortifications & Buildable Keeps
    WOOD_WALL("دیوار چوبی", BuildingCategory.DEFENSE),
    WOOD_STAIRS("پله چوبی", BuildingCategory.DEFENSE),
    WOOD_GATE("دروازه چوبی", BuildingCategory.DEFENSE),
    WOOD_TOWER("برجک چوبی", BuildingCategory.DEFENSE),
    TIMBER_KEEP("دژ چوبی", BuildingCategory.DEFENSE),
    STONE_KEEP("دژ سنگی", BuildingCategory.DEFENSE),
    CITADEL_KEEP("ارگ بلند", BuildingCategory.DEFENSE),
    DESERT_PALACE_KEEP("قصر صحرایی", BuildingCategory.DEFENSE),
    ROYAL_FORTRESS("قلعه سلطنتی", BuildingCategory.DEFENSE),

    // Defense — Stone Fortifications
    WALL("دیوار سنگی", BuildingCategory.DEFENSE),
    STAIRS("پله دیوار", BuildingCategory.DEFENSE),
    GATE("دروازه قلعه", BuildingCategory.DEFENSE),
    WATCHTOWER("برج نگهبانی", BuildingCategory.DEFENSE),
    ROUND_TOWER("برج مدور بزرگ", BuildingCategory.DEFENSE),
    SQUARE_TOWER("برج مربع دفاعی", BuildingCategory.DEFENSE),
    KILLING_PIT("چاله تله", BuildingCategory.DEFENSE),
    BRAZIER("آتشدان دفاعی", BuildingCategory.DEFENSE),
    DRAWBRIDGE("پل متحرک", BuildingCategory.DEFENSE),

    // Industry & Resources
    STOCKPILE("انبار منابع", BuildingCategory.INDUSTRY),
    WOODCUTTER("کلبه چوب‌بر", BuildingCategory.INDUSTRY),
    QUARRY("معدن سنگ", BuildingCategory.INDUSTRY),
    IRON_MINE("معدن آهن", BuildingCategory.INDUSTRY),
    PITCH_RIG("استخراج قیر", BuildingCategory.INDUSTRY),
    CHARCOAL("کوره زغال", BuildingCategory.INDUSTRY),
    TANNERY("دباغ‌خانه", BuildingCategory.INDUSTRY),
    OX_TETHER("گاری حمل بار", BuildingCategory.INDUSTRY),
    MARKET("بازار", BuildingCategory.INDUSTRY),

    // Food & Fishing
    GRANARY("انبار غله", BuildingCategory.FOOD),
    FARM("مزرعه گندم", BuildingCategory.FOOD),
    WINDMILL("آسیاب بادی", BuildingCategory.FOOD),
    BAKERY("نانوایی", BuildingCategory.FOOD),
    APPLE_ORCHARD("باغ سیب", BuildingCategory.FOOD),
    DAIRY_FARM("دامداری پنیر", BuildingCategory.FOOD),
    HUNTER("کلبه شکارچی", BuildingCategory.FOOD),
    FISHING_DOCK("اسکله ماهیگیری", BuildingCategory.FOOD),
    HOPS_FARM("مزرعه رازک", BuildingCategory.FOOD),
    BREWERY("کارگاه نوشیدنی", BuildingCategory.FOOD),

    // Town, Faith & Fear/Good Factor
    HOUSE("خانه رعیت", BuildingCategory.TOWN),
    INN("میخانه", BuildingCategory.TOWN),
    WELL("چاه آب", BuildingCategory.TOWN),
    APOTHECARY("داروخانه", BuildingCategory.TOWN),
    CHAPEL("نیایشگاه", BuildingCategory.TOWN),
    CHURCH("کلیسا", BuildingCategory.TOWN),
    CATHEDRAL("کلیسای جامع", BuildingCategory.TOWN),
    GARDEN("باغ سلطنتی", BuildingCategory.TOWN),
    STATUE("تندیس پادشاه", BuildingCategory.TOWN),
    MAYPOLE("دکل جشن", BuildingCategory.TOWN),
    STOCKS("چوب تنبیه", BuildingCategory.TOWN),
    GALLOWS("چوبه دار", BuildingCategory.TOWN),

    // Military & Weaponry
    BARRACKS("سربازخانه", BuildingCategory.MILITARY),
    ARMOURY("انبار اسلحه", BuildingCategory.MILITARY),
    MERCENARY_POST("اردوگاه مزدوران", BuildingCategory.MILITARY),
    ARCHERY_RANGE("میدان تیراندازی", BuildingCategory.MILITARY),
    STABLE("اصطبل", BuildingCategory.MILITARY),
    SIEGE_WORKSHOP("کارگاه محاصره", BuildingCategory.MILITARY),
    BLACKSMITH("آهنگری", BuildingCategory.MILITARY),
    ARMOURER("زره‌سازی", BuildingCategory.MILITARY),
    FLETCHER("کمان‌سازی", BuildingCategory.MILITARY),
    POLETURNER("نیزه‌سازی", BuildingCategory.MILITARY),
    OIL_SMELTER("دیگ قیر داغ", BuildingCategory.MILITARY),
}

enum class UnitType(val titleFa: String, val isCombat: Boolean) {
    WORKER("کارگر", false),
    OX_CART("ارابه گاو سنگ", false),
    WOMAN("زن", false),
    CHILD("کودک", false),
    CARAVAN("کاروان تجاری", false),
    SPEARMAN("نیزه‌دار", true),
    ARCHER("کماندار", true),
    CROSSBOWMAN("زوبین‌دار", true),
    MACEMAN("گرزدار", true),
    PIKEMAN("نیزه‌بلند", true),
    SWORDSMAN("شمشیرزن", true),
    ASSASSIN("مزدور سایه", true),
    FIRE_THROWER("آتش‌انداز", true),
    CAVALRY("شوالیه سواره", true),
    HORSE_ARCHER("کماندار سواره", true),
    BATTERING_RAM("دژکوب", true),
    CATAPULT("منجنیق", true),
    SIEGE_LADDER("نردبان محاصره", true),
    COMMANDER("فرمانده", true),
}

enum class AnimalType(val titleFa: String) {
    DEER("گوزن"),
    SHEEP("گوسفند"),
    WOLF("گرگ"),
    BIRD("پرنده"),
    FISH("ماهی"),
}

enum class WorkerTaskState {
    IDLE,
    WALK_TO_JOB,
    WORKING,
    CARRY_TO_WAREHOUSE,
}

enum class KeepUpgradeBranch(val titleFa: String, val descFa: String, val goldCost: Int, val stoneCost: Int, val woodCost: Int) {
    FORTIFICATION("استحکامات و برجک", "+۳۵۰ جان و +۸ آسیب دفاعی دژ", 140, 60, 20),
    TREASURY("خزانه و تجارت", "+۲۲۰ ظرفیت انبار و +۲۵ طلا", 120, 35, 30),
    GRAND_HALL("تالار فرماندهی", "+۱۰ جمعیت و +۳ افتخار", 160, 45, 40),
}

enum class UnitOrderType {
    IDLE,
    MOVE,
    ATTACK_UNIT,
    ATTACK_BUILDING,
    PATROL,
}

enum class GameSpeed(val multiplier: Float, val labelFa: String) {
    PAUSED(0f, "توقف"),
    NORMAL(1f, "۱×"),
    FAST(2f, "۲×"),
}

enum class FormationType(val titleFa: String) {
    LINE("خطی"),
    SQUARE("مربعی"),
    WEDGE("مثلثی"),
    COLUMN("ستونی"),
}

enum class TacticalOrderMode {
    NONE,
    ATTACK,
    PATROL,
}

enum class TaxLevel(val titleFa: String, val goldPerPop: Int, val happinessDelta: Int) {
    BRIBE("بخشش مالیات", -3, 16),
    NONE("بدون مالیات", 0, 10),
    LOW("کم", 1, 4),
    NORMAL("عادی", 1, -3),
    HIGH("سنگین", 2, -12),
    BRUTAL("ظالمانه", 4, -22),
}

enum class RationLevel(val titleFa: String, val foodMultiplier: Float, val happinessDelta: Int) {
    NONE("بی‌جیره", 0f, -18),
    HALF("نیمه‌جیره", 0.5f, -7),
    NORMAL("عادی", 1.0f, 3),
    EXTRA("اضافی", 1.5f, 10),
    DOUBLE("دوبرابر", 2.0f, 16),
}

enum class MatchOutcome { ONGOING, VICTORY, DEFEAT }

enum class Season(
    val titleFa: String,
    val cropMultiplier: Float,
    val woodMultiplier: Float,
    val huntMultiplier: Float,
) {
    SPRING("بهار", 1.15f, 1.0f, 1.10f),
    SUMMER("تابستان", 1.25f, 1.05f, 1.00f),
    AUTUMN("پاییز", 1.10f, 1.10f, 1.20f),
    WINTER("زمستان", 0.65f, 0.90f, 0.75f);

    companion object {
        fun fromMonth(month: Int): Season = when (((month - 1).mod(12)) + 1) {
            in 1..3 -> SPRING
            in 4..6 -> SUMMER
            in 7..9 -> AUTUMN
            else -> WINTER
        }
    }
}

data class TileData(
    val x: Int,
    val y: Int,
    val terrain: TerrainType,
    val variant: Int = 0,
    val elevation: Int = 0,
    val fog: FogState = FogState.UNEXPLORED,
    val resourceAmount: Int = 0,
)

data class BuildingEntity(
    val id: Int,
    val type: BuildingType,
    val faction: Faction,
    val x: Int,
    val y: Int,
    val hp: Int,
    val maxHp: Int,
    val level: Int = 1,
    val buildProgress: Float = 1f,
    val attackCooldown: Float = 0f,
    val rallyX: Int = x,
    val rallyY: Int = y,
    val assignedWorkerId: Int? = null,
    val npcSpawnTimer: Float = -1f, // > 0 countdown for HOUSE to spawn woman & child; -2 = already spawned
    val fortUpgradeLevel: Int = 0,
    val treasuryUpgradeLevel: Int = 0,
    val hallUpgradeLevel: Int = 0,
    val isOpen: Boolean = true,
) {
    val isComplete: Boolean get() = buildProgress >= 1f
}

data class UnitEntity(
    val id: Int,
    val type: UnitType,
    val faction: Faction,
    val x: Float,
    val y: Float,
    val hp: Int,
    val maxHp: Int,
    val attackCooldown: Float = 0f,
    val path: List<GridPoint> = emptyList(),
    val order: UnitOrderType = UnitOrderType.IDLE,
    val targetUnitId: Int? = null,
    val targetBuildingId: Int? = null,
    val facingLeft: Boolean = false,
    val animPhase: Float = 0f,
    val selected: Boolean = false,
    val assignedBuildingId: Int? = null,
    val workerState: WorkerTaskState = WorkerTaskState.IDLE,
    val workTimer: Float = 0f,
    val carryingLabelFa: String? = null,
    val carryingResource: ResourceType? = null,
    val carryingWeapon: String? = null,
    val carryingAmount: Int = 0,
    val workTargetTile: GridPoint? = null,
    val patrolOrigin: GridPoint? = null,
    val patrolTarget: GridPoint? = null,
    val morale: Int = 80,
    val xp: Int = 0,
    val rank: Int = 0,
)

data class AnimalEntity(
    val id: Int,
    val type: AnimalType,
    val x: Float,
    val y: Float,
    val targetX: Float,
    val targetY: Float,
    val speed: Float,
    val facingLeft: Boolean = false,
    val animPhase: Float = 0f,
    val waitTimer: Float = 0f,
)

data class ProjectileEntity(
    val id: Int,
    val faction: Faction,
    val startX: Float,
    val startY: Float,
    val targetX: Float,
    val targetY: Float,
    val progress: Float,
    val damage: Int,
    val targetUnitId: Int? = null,
    val targetBuildingId: Int? = null,
    val isBoulder: Boolean = false,
    val isFire: Boolean = false,
)

data class FloatingText(
    val id: Int,
    val text: String,
    val x: Float,
    val y: Float,
    val life: Float,
    val maxLife: Float,
    val isPositive: Boolean = true,
)

data class FallingTreeAnim(
    val id: Int,
    val x: Int,
    val y: Int,
    val variant: Int,
    val progress: Float,
    val fallRight: Boolean,
)

data class GridPoint(val x: Int, val y: Int)

data class ResourceStock(
    val gold: Int = 180,
    val wood: Int = 65,
    val stone: Int = 25,
    val iron: Int = 10,
    val pitch: Int = 5,
    val wheat: Int = 15,
    val flour: Int = 6,
    val bread: Int = 24,
    val apple: Int = 10,
    val cheese: Int = 8,
    val meat: Int = 12,
    val fish: Int = 10,
    val hops: Int = 5,
    val ale: Int = 4,
    val leather: Int = 4,
    // Armoury weapon & armor stockpile
    val spears: Int = 3,
    val bows: Int = 2,
    val crossbows: Int = 0,
    val maces: Int = 0,
    val pikes: Int = 0,
    val swords: Int = 2,
    val armor: Int = 1,
) {
    fun get(type: ResourceType): Int = when (type) {
        ResourceType.GOLD -> gold
        ResourceType.WOOD -> wood
        ResourceType.STONE -> stone
        ResourceType.IRON -> iron
        ResourceType.PITCH -> pitch
        ResourceType.WHEAT -> wheat
        ResourceType.FLOUR -> flour
        ResourceType.BREAD -> bread
        ResourceType.APPLE -> apple
        ResourceType.CHEESE -> cheese
        ResourceType.MEAT -> meat
        ResourceType.FISH -> fish
        ResourceType.HOPS -> hops
        ResourceType.ALE -> ale
        ResourceType.LEATHER -> leather
    }

    fun add(type: ResourceType, delta: Int, maxCap: Int = Int.MAX_VALUE): ResourceStock {
        val next = (get(type) + delta).coerceIn(0, maxCap)
        return when (type) {
            ResourceType.GOLD -> copy(gold = next)
            ResourceType.WOOD -> copy(wood = next)
            ResourceType.STONE -> copy(stone = next)
            ResourceType.IRON -> copy(iron = next)
            ResourceType.PITCH -> copy(pitch = next)
            ResourceType.WHEAT -> copy(wheat = next)
            ResourceType.FLOUR -> copy(flour = next)
            ResourceType.BREAD -> copy(bread = next)
            ResourceType.APPLE -> copy(apple = next)
            ResourceType.CHEESE -> copy(cheese = next)
            ResourceType.MEAT -> copy(meat = next)
            ResourceType.FISH -> copy(fish = next)
            ResourceType.HOPS -> copy(hops = next)
            ResourceType.ALE -> copy(ale = next)
            ResourceType.LEATHER -> copy(leather = next)
        }
    }

    val totalFood: Int get() = bread + apple + cheese + meat + fish
    val totalRawMaterials: Int get() = wood + stone + iron + pitch + leather
    val totalWeapons: Int get() = spears + bows + crossbows + maces + pikes + swords + armor
}

data class KingdomEvent(
    val id: Int,
    val messageFa: String,
    val timestampSeconds: Float,
    val isWarning: Boolean = false,
)

data class TechItem(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val goldCost: Int,
    val woodCost: Int = 0,
    val stoneCost: Int = 0,
    val ironCost: Int = 0,
    val unlocked: Boolean = false,
)

data class QuestItem(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val current: Int,
    val target: Int,
    val rewardGold: Int,
    val rewardStone: Int = 0,
    val completed: Boolean = false,
    val claimed: Boolean = false,
)

data class AchievementItem(
    val id: String,
    val titleFa: String,
    val unlocked: Boolean = false,
)

data class WorldStats(
    val population: Int = 6,
    val maxPopulation: Int = 6,
    val workers: Int = 3,
    val farmers: Int = 0,
    val artisans: Int = 0,
    val soldiers: Int = 0,
    val unemployed: Int = 3,
    val happiness: Int = 80,
    val fearFactor: Int = 0, // -5..+5 (negative=good/kind, positive=fear/strict)
    val honour: Int = 50,
    val taxLevel: TaxLevel = TaxLevel.LOW,
    val rationLevel: RationLevel = RationLevel.NORMAL,
    val dayNumber: Int = 1,
    val monthNumber: Int = 1,
    val yearNumber: Int = 1184,
    val timeOfDay: Float = 0.35f,
    val enemyWavesDefeated: Int = 0,
    val buildingsConstructed: Int = 0,
    val unitsTrained: Int = 0,
    val enemiesDefeated: Int = 0,
    val tradesCompleted: Int = 0,
    val fishCaught: Int = 0,
    val territoriesCaptured: Int = 1,
) {
    val season: Season get() = Season.fromMonth(monthNumber)
}

data class WorldChunk(
    val chunkX: Int,
    val chunkY: Int,
    val version: Int = 0,
)
