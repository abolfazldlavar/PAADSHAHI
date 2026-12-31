package com.example.kingdom.world

import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.Faction
import com.example.kingdom.core.ResourceStock
import com.example.kingdom.core.ResourceType
import com.example.kingdom.core.Season
import kotlin.random.Random

enum class WorldEventType(
    val titleFa: String,
    val descriptionFa: String,
    val isPositive: Boolean,
    val cropModifier: Float = 1.0f,
) {
    RAIN_BLESSING("باران برکت", "بارش آرام محصول مزارع را پربارتر کرد.", true, 1.25f),
    FESTIVAL("جشن مردمی", "شادی در خیابان‌ها رضایت مردم را بالا برد.", true, 1.0f),
    MERCHANT_CARAVAN("کاروان بازرگانان", "بازرگانان هدیه و طلای تجارت آوردند.", true, 1.0f),
    STONE_VEIN("کشف رگه سنگ", "معدن‌کاران رگه تازه سنگ و آهن یافتند.", true, 1.0f),
    DROUGHT("خشکسالی", "گرمای شدید تولید مزارع را کاهش داد.", false, 0.72f),
    WINTER_FROST("یخبندان زمستانی", "سرما بخش کوچکی از ذخیره غذا را فاسد کرد.", false, 0.65f),
    MINOR_FIRE("آتش‌سوزی جزئی", "یکی از ساختمان‌ها خسارت دید و نیاز به تعمیر دارد.", false, 1.0f),
    MILD_SICKNESS("بیماری خفیف", "شایعه تب باعث کاهش موقت رضایت مردم شد.", false, 0.90f),
}

data class ActiveWorldEvent(
    val type: WorldEventType,
    val daysRemaining: Int,
)

data class WorldEventOutcome(
    val event: ActiveWorldEvent,
    val resources: ResourceStock,
    val buildings: List<BuildingEntity>,
    val happinessDelta: Int,
    val messageFa: String,
)

object WorldEventSystem {
    fun rollSeasonalEvent(
        season: Season,
        dayNumber: Int,
        seed: Long,
        chance: Float = 0.55f,
    ): WorldEventType? {
        val rng = Random(seed xor (dayNumber.toLong() * 31337L))
        if (rng.nextFloat() > chance) return null
        val pool = when (season) {
            Season.SPRING -> listOf(
                WorldEventType.RAIN_BLESSING,
                WorldEventType.FESTIVAL,
                WorldEventType.MERCHANT_CARAVAN,
                WorldEventType.MILD_SICKNESS,
            )
            Season.SUMMER -> listOf(
                WorldEventType.DROUGHT,
                WorldEventType.MERCHANT_CARAVAN,
                WorldEventType.STONE_VEIN,
                WorldEventType.MINOR_FIRE,
            )
            Season.AUTUMN -> listOf(
                WorldEventType.FESTIVAL,
                WorldEventType.RAIN_BLESSING,
                WorldEventType.STONE_VEIN,
                WorldEventType.MERCHANT_CARAVAN,
            )
            Season.WINTER -> listOf(
                WorldEventType.WINTER_FROST,
                WorldEventType.MILD_SICKNESS,
                WorldEventType.FESTIVAL,
                WorldEventType.STONE_VEIN,
            )
        }
        return pool[rng.nextInt(pool.size)]
    }

    fun applyEventImmediate(
        type: WorldEventType,
        resources: ResourceStock,
        buildings: List<BuildingEntity>,
        storageCap: Int,
        hasInfirmaryTech: Boolean = false,
        hasRoadsTech: Boolean = false,
    ): WorldEventOutcome {
        var nextRes = resources
        var nextBuildings = buildings
        var happyDelta = 0
        val roadMult = if (hasRoadsTech) 1.2f else 1.0f

        val detail = when (type) {
            WorldEventType.RAIN_BLESSING -> {
                nextRes = nextRes.add(ResourceType.WHEAT, 16, storageCap)
                happyDelta = 4
                "باران برکت: +۱۶ گندم و +۴ رضایت مردم."
            }
            WorldEventType.FESTIVAL -> {
                happyDelta = 10
                "جشن مردمی در شهر برپا شد: +۱۰ رضایت."
            }
            WorldEventType.MERCHANT_CARAVAN -> {
                val gold = (65 * roadMult).toInt()
                nextRes = nextRes.add(ResourceType.GOLD, gold, Int.MAX_VALUE)
                    .add(ResourceType.WOOD, 10, storageCap)
                "کاروان بازرگانان رسید: +$gold طلا و +۱۰ چوب."
            }
            WorldEventType.STONE_VEIN -> {
                nextRes = nextRes.add(ResourceType.STONE, 18, storageCap)
                    .add(ResourceType.IRON, 6, storageCap)
                "کشف رگه تازه: +۱۸ سنگ و +۶ آهن."
            }
            WorldEventType.DROUGHT -> {
                happyDelta = -5
                "خشکسالی آغاز شد! تولید مزارع موقتاً کاهش می‌یابد."
            }
            WorldEventType.WINTER_FROST -> {
                nextRes = nextRes.add(ResourceType.WHEAT, -6, storageCap)
                    .add(ResourceType.APPLE, -4, storageCap)
                happyDelta = -4
                "یخبندان زمستانی: بخشی از غلات و میوه از بین رفت."
            }
            WorldEventType.MINOR_FIRE -> {
                val target = buildings.firstOrNull { it.faction == Faction.PLAYER && it.isComplete && it.hp > 60 }
                if (target != null) {
                    val dmg = (target.maxHp * 0.22f).toInt().coerceIn(25, 90)
                    val newHp = (target.hp - dmg).coerceAtLeast(20)
                    nextBuildings = buildings.map { if (it.id == target.id) it.copy(hp = newHp) else it }
                    "آتش‌سوزی جزئی به ${target.type.titleFa} خسارت زد (-$dmg جان)؛ تعمیر کنید!"
                } else {
                    "آتش‌سوزی جزئی به‌سرعت مهار شد."
                }
            }
            WorldEventType.MILD_SICKNESS -> {
                happyDelta = if (hasInfirmaryTech) -3 else -9
                if (hasInfirmaryTech) {
                    "دارالشفای شاهی بیماری خفیف را مهار کرد (-۳ رضایت)."
                } else {
                    "بیماری خفیف در شهر پخش شد (-۹ رضایت)."
                }
            }
        }

        return WorldEventOutcome(
            event = ActiveWorldEvent(type = type, daysRemaining = 2),
            resources = nextRes,
            buildings = nextBuildings,
            happinessDelta = happyDelta,
            messageFa = detail,
        )
    }
}
