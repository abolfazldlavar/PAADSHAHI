package com.example.kingdom.diplomacy

import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.ResourceType

enum class DiplomaticStatus(val titleFa: String) {
    ALLY("متحد"),
    TRUCE("آتش‌بس"),
    PEACE("صلح"),
    WAR("در جنگ"),
}

enum class DiplomacyAction(val titleFa: String) {
    GIFT("هدیه ۶۰ طلا"),
    TRADE_PACT("پیمان تجارت"),
    TRUCE("آتش‌بس"),
    ALLIANCE("اتحاد"),
    DEMAND_TRIBUTE("مطالبه خراج"),
    DECLARE_WAR("اعلام جنگ"),
}

data class NeighborKingdom(
    val id: String,
    val nameFa: String,
    val rulerFa: String,
    val specialtyFa: String,
    val relation: Int, // -100..+100
    val status: DiplomaticStatus,
)

data class DiplomacyOutcome(
    val kingdoms: List<NeighborKingdom>,
    val resources: ResourceStock,
    val messageFa: String,
    val success: Boolean,
    val isWarning: Boolean = false,
)

object DiplomacySystem {
    fun initialKingdoms(): List<NeighborKingdom> = listOf(
        NeighborKingdom(
            id = "sistan",
            nameFa = "امیرنشین سیستان",
            rulerFa = "امیر فرهاد",
            specialtyFa = "گندم و تجارت",
            relation = 35,
            status = DiplomaticStatus.PEACE,
        ),
        NeighborKingdom(
            id = "tabaristan",
            nameFa = "سرزمین طبرستان",
            rulerFa = "اسپهبد آرش",
            specialtyFa = "چوب و جنگلداری",
            relation = 10,
            status = DiplomaticStatus.PEACE,
        ),
        NeighborKingdom(
            id = "zagros",
            nameFa = "دژ زاگرس",
            rulerFa = "سردار بهرام",
            specialtyFa = "آهن و سواره‌نظام",
            relation = -25,
            status = DiplomaticStatus.WAR,
        ),
    )

    /**
     * Multiplies the enemy raid timer interval:
     * alliances/truces slow raids significantly while multiple active wars accelerate them.
     */
    fun raidIntervalMultiplier(kingdoms: List<NeighborKingdom>): Float {
        if (kingdoms.isEmpty()) return 1f
        val wars = kingdoms.count { it.status == DiplomaticStatus.WAR }
        val allies = kingdoms.count { it.status == DiplomaticStatus.ALLY }
        val truces = kingdoms.count { it.status == DiplomaticStatus.TRUCE }
        val mult = 1.0f - (wars - 1) * 0.18f + allies * 0.25f + truces * 0.12f
        return mult.coerceIn(0.60f, 1.85f)
    }

    /** Passive trade gold bonus per economy tick from allied/peaceful relations. */
    fun tradeGoldBonus(kingdoms: List<NeighborKingdom>): Int {
        var bonus = 0
        for (k in kingdoms) {
            bonus += when {
                k.status == DiplomaticStatus.ALLY -> 14
                k.status == DiplomaticStatus.PEACE && k.relation >= 40 -> 8
                k.status == DiplomaticStatus.TRUCE -> 4
                else -> 0
            }
        }
        return bonus
    }

    fun applyAction(
        kingdoms: List<NeighborKingdom>,
        kingdomId: String,
        action: DiplomacyAction,
        resources: ResourceStock,
        storageCap: Int,
        hasDiplomacyTech: Boolean = false,
    ): DiplomacyOutcome {
        val target = kingdoms.firstOrNull { it.id == kingdomId }
            ?: return DiplomacyOutcome(kingdoms, resources, "پادشاهی مورد نظر یافت نشد.", false, true)
        val relBoost = if (hasDiplomacyTech) 1.25f else 1.0f

        return when (action) {
            DiplomacyAction.GIFT -> {
                val cost = 60
                if (resources.gold < cost) {
                    return DiplomacyOutcome(kingdoms, resources, "برای ارسال هدیه به $cost طلا نیاز است.", false, true)
                }
                val gain = (20 * relBoost).toInt()
                val nextRel = (target.relation + gain).coerceIn(-100, 100)
                val nextStatus = if (target.status == DiplomaticStatus.WAR && nextRel >= 0) DiplomaticStatus.TRUCE else target.status
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = nextRel, status = nextStatus) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources.add(ResourceType.GOLD, -cost, Int.MAX_VALUE),
                    "هدیه سلطنتی برای ${target.nameFa} فرستاده شد (روابط +$gain).",
                    true,
                )
            }
            DiplomacyAction.TRADE_PACT -> {
                if (target.status == DiplomaticStatus.WAR) {
                    return DiplomacyOutcome(kingdoms, resources, "در زمان جنگ با ${target.nameFa} امکان پیمان تجارت نیست.", false, true)
                }
                if (target.relation < 15) {
                    return DiplomacyOutcome(kingdoms, resources, "برای پیمان تجارت، روابط با ${target.nameFa} باید دست‌کم +۱۵ باشد.", false, true)
                }
                val gain = (10 * relBoost).toInt()
                val bonusGold = 45
                val bonusRes = when (target.id) {
                    "sistan" -> ResourceType.WHEAT
                    "tabaristan" -> ResourceType.WOOD
                    else -> ResourceType.IRON
                }
                val bonusAmt = if (bonusRes == ResourceType.IRON) 8 else 18
                val nextRel = (target.relation + gain).coerceIn(-100, 100)
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = nextRel) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources.add(ResourceType.GOLD, bonusGold, Int.MAX_VALUE).add(bonusRes, bonusAmt, storageCap),
                    "پیمان تجارت با ${target.nameFa} بسته شد (+$bonusGold طلا، +$bonusAmt ${bonusRes.titleFa}).",
                    true,
                )
            }
            DiplomacyAction.TRUCE -> {
                if (target.status != DiplomaticStatus.WAR) {
                    return DiplomacyOutcome(kingdoms, resources, "هم‌اکنون با ${target.nameFa} در حال جنگ نیستید.", false, false)
                }
                val fee = if (hasDiplomacyTech) 70 else 95
                if (resources.gold < fee) {
                    return DiplomacyOutcome(kingdoms, resources, "برای آتش‌بس با ${target.nameFa} به $fee طلا نیاز است.", false, true)
                }
                val nextRel = (target.relation + (18 * relBoost).toInt()).coerceIn(-100, 100)
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = nextRel, status = DiplomaticStatus.TRUCE) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources.add(ResourceType.GOLD, -fee, Int.MAX_VALUE),
                    "آتش‌بس رسمی با ${target.nameFa} برقرار شد (-$fee طلا).",
                    true,
                )
            }
            DiplomacyAction.ALLIANCE -> {
                if (target.status == DiplomaticStatus.ALLY) {
                    return DiplomacyOutcome(kingdoms, resources, "هم‌اکنون با ${target.nameFa} متحد هستید.", false, false)
                }
                if (target.relation < 55 || target.status == DiplomaticStatus.WAR) {
                    return DiplomacyOutcome(kingdoms, resources, "برای اتحاد، روابط با ${target.nameFa} باید دست‌کم +۵۵ و بدون جنگ باشد.", false, true)
                }
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = (it.relation + 15).coerceIn(-100, 100), status = DiplomaticStatus.ALLY) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources,
                    "پیمان اتحاد سلطنتی با ${target.nameFa} امضا شد! یورش‌ها کندتر می‌شوند.",
                    true,
                )
            }
            DiplomacyAction.DEMAND_TRIBUTE -> {
                val tribute = if (target.status == DiplomaticStatus.ALLY) 35 else 75
                val penalty = if (target.status == DiplomaticStatus.ALLY) 28 else 22
                val nextRel = (target.relation - penalty).coerceIn(-100, 100)
                val nextStatus = if (nextRel <= -45) DiplomaticStatus.WAR else target.status
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = nextRel, status = nextStatus) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources.add(ResourceType.GOLD, tribute, Int.MAX_VALUE),
                    if (nextStatus == DiplomaticStatus.WAR) {
                        "مطالبه خراج از ${target.nameFa} (+$tribute طلا) باعث شعله‌ور شدن جنگ شد!"
                    } else {
                        "خراج از ${target.nameFa} دریافت شد (+$tribute طلا، روابط -$penalty)."
                    },
                    true,
                    isWarning = nextStatus == DiplomaticStatus.WAR,
                )
            }
            DiplomacyAction.DECLARE_WAR -> {
                if (target.status == DiplomaticStatus.WAR) {
                    return DiplomacyOutcome(kingdoms, resources, "هم‌اکنون با ${target.nameFa} در جنگ هستید.", false, true)
                }
                val updated = kingdoms.map {
                    if (it.id == kingdomId) it.copy(relation = (it.relation - 45).coerceIn(-100, 100), status = DiplomaticStatus.WAR) else it
                }
                DiplomacyOutcome(
                    updated,
                    resources,
                    "جنگ علیه ${target.nameFa} اعلام شد! برای دفاع آماده شوید.",
                    true,
                    isWarning = true,
                )
            }
        }
    }
}
