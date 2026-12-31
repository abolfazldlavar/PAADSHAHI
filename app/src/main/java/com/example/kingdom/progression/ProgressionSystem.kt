package com.example.kingdom.progression

import com.example.kingdom.core.AchievementItem
import com.example.kingdom.core.BuildingEntity
import com.example.kingdom.core.BuildingType
import com.example.kingdom.core.Faction
import com.example.kingdom.core.QuestItem
import com.example.kingdom.core.TechItem
import com.example.kingdom.core.UnitEntity
import com.example.kingdom.core.WorldStats

object ProgressionSystem {
    fun initialTechs(): List<TechItem> = listOf(
        TechItem(
            id = "crop_rotation",
            titleFa = "تناوب زراعی",
            descriptionFa = "تولید مزارع گندم، نانوایی و شکارچی ۳۵٪ افزایش می‌یابد.",
            goldCost = 140, woodCost = 40,
        ),
        TechItem(
            id = "guild_charter",
            titleFa = "منشور اصناف",
            descriptionFa = "تولید اقتصاد و درآمد بازار ۲۵٪ بیشتر می‌شود.",
            goldCost = 180, woodCost = 30, stoneCost = 20,
        ),
        TechItem(
            id = "steel_forging",
            titleFa = "آهنگری فولاد",
            descriptionFa = "آسیب واحدهای نظامی ۲۵٪ و زره آن‌ها +۲ افزایش می‌یابد.",
            goldCost = 220, ironCost = 35,
        ),
        TechItem(
            id = "longbow_fletching",
            titleFa = "تیرسازی پیشرفته",
            descriptionFa = "برد تیراندازی کمانداران +۱.۲ خانه افزایش می‌یابد.",
            goldCost = 170, woodCost = 55,
        ),
        TechItem(
            id = "royal_festivals",
            titleFa = "جشن‌های سلطنتی",
            descriptionFa = "رضایت عمومی مردم به‌صورت دائمی +۸ بیشتر می‌شود.",
            goldCost = 150,
        ),
        TechItem(
            id = "fort_masonry",
            titleFa = "مهندسی حصار",
            descriptionFa = "استحکام دیوارها و برج‌ها در برابر حملات ۲۰٪ افزایش می‌یابد.",
            goldCost = 190, stoneCost = 55,
        ),
        TechItem(
            id = "royal_roads",
            titleFa = "راه و ارابه",
            descriptionFa = "درآمد بازار و تجارت کاروان‌ها ۲۰٪ بیشتر می‌شود.",
            goldCost = 165, woodCost = 45, stoneCost = 30,
        ),
        TechItem(
            id = "royal_diplomacy",
            titleFa = "دیپلماسی سلطنتی",
            descriptionFa = "اثربخشی هدایا و پیمان‌ها با پادشاهی‌های همسایه ۲۵٪ افزایش می‌یابد.",
            goldCost = 175,
        ),
        TechItem(
            id = "royal_infirmary",
            titleFa = "دارالشفای شاهی",
            descriptionFa = "سلامت عمومی و رضایت مردم +۶ بیشتر شده و اثر بیماری کاهش می‌یابد.",
            goldCost = 160, woodCost = 30,
        ),
    )

    fun initialQuests(): List<QuestItem> = listOf(
        QuestItem(
            id = "q_farms",
            titleFa = "تأمین نان پادشاهی",
            descriptionFa = "۲ مزرعه گندم بسازید.",
            current = 0, target = 2, rewardGold = 120, rewardStone = 25,
        ),
        QuestItem(
            id = "q_defense",
            titleFa = "حصار امن",
            descriptionFa = "۳ دیوار یا برج نگهبانی احداث کنید.",
            current = 0, target = 3, rewardGold = 150, rewardStone = 35,
        ),
        QuestItem(
            id = "q_army",
            titleFa = "تشکیل گارد سلطنتی",
            descriptionFa = "۴ واحد رزمی آموزش دهید.",
            current = 0, target = 4, rewardGold = 180, rewardStone = 40,
        ),
        QuestItem(
            id = "q_trade",
            titleFa = "احیای جاده ابریشم",
            descriptionFa = "۱ بازار بسازید و ۱ معامله تجاری انجام دهید.",
            current = 0, target = 1, rewardGold = 160, rewardStone = 30,
        ),
        QuestItem(
            id = "q_defeat_enemy",
            titleFa = "پیروزی در دره",
            descriptionFa = "دژ اصلی دشمن در شمال‌شرق نقشه را تصرف و نابود کنید.",
            current = 0, target = 1, rewardGold = 500, rewardStone = 100,
        ),
    )

    fun initialAchievements(): List<AchievementItem> = listOf(
        AchievementItem("a_builder", "معمار تازه‌کار (۵ ساختمان)"),
        AchievementItem("a_general", "سردار میدان (۱۰ دشمن شکست‌خورده)"),
        AchievementItem("a_merchant", "بازرگان بزرگ (۳ معامله)"),
        AchievementItem("a_prosperous", "پادشاهی مرفه (رضایت ۹۰+)"),
        AchievementItem("a_conqueror", "فاتح قلعه سیاه"),
    )

    fun evaluateQuests(
        quests: List<QuestItem>,
        buildings: List<BuildingEntity>,
        units: List<UnitEntity>,
        stats: WorldStats,
    ): List<QuestItem> {
        val playerB = buildings.filter { it.faction == Faction.PLAYER }
        val farmCount = playerB.count { it.type == BuildingType.FARM }
        val defCount = playerB.count { it.type == BuildingType.WALL || it.type == BuildingType.WATCHTOWER || it.type == BuildingType.GATE }
        val armyCount = units.count { it.faction == Faction.PLAYER && it.type.isCombat }
        val hasEnemyKeep = buildings.any { it.faction == Faction.ENEMY && it.type == BuildingType.KEEP }

        return quests.map { q ->
            val cur = when (q.id) {
                "q_farms" -> farmCount.coerceAtMost(q.target)
                "q_defense" -> defCount.coerceAtMost(q.target)
                "q_army" -> armyCount.coerceAtMost(q.target)
                "q_trade" -> stats.tradesCompleted.coerceAtMost(q.target)
                "q_defeat_enemy" -> if (!hasEnemyKeep) 1 else 0
                else -> q.current
            }
            q.copy(current = cur, completed = q.completed || cur >= q.target)
        }
    }

    fun evaluateAchievements(
        achievements: List<AchievementItem>,
        stats: WorldStats,
        enemyKeepAlive: Boolean,
    ): List<AchievementItem> = achievements.map { a ->
        val done = a.unlocked || when (a.id) {
            "a_builder" -> stats.buildingsConstructed >= 5
            "a_general" -> stats.enemiesDefeated >= 10
            "a_merchant" -> stats.tradesCompleted >= 3
            "a_prosperous" -> stats.happiness >= 90
            "a_conqueror" -> !enemyKeepAlive
            else -> false
        }
        a.copy(unlocked = done)
    }
}
