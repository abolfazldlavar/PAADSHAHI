package com.example.kingdom.core

data class StoryPanel(
    val chapter: Int,
    val titleFa: String,
    val speakerFa: String,
    val speakerRoleFa: String,
    val dialogueFa: String,
    val objectiveFa: String,
    val mapTemplate: MapTemplate = MapTemplate.RIVER_VALLEY,
    val path: GamePath = GamePath.WAR,
    val isWarningTone: Boolean = false,
)

/**
 * Full Stronghold / Crusader inspired comic-style campaigns with original Persian storytelling:
 * - 12 War Campaign chapters spanning river valleys, desert citadels, cascades, and islands.
 * - 6 Peace Campaign chapters focusing on prosperity, fishing, farming, trade, and castle craft.
 */
object StoryCampaign {
    val warChapters: List<StoryPanel> = listOf(
        StoryPanel(
            chapter = 1,
            titleFa = "خاکستر دره",
            speakerFa = "سردار فرهاد",
            speakerRoleFa = "فرمانده گارد دژ",
            dialogueFa = "سرورم! کاروان‌های قحطی‌زده به دره رسیده‌اند. پیش از هجوم سپاه تاریک، نانوایی، اسکله ماهیگیری و دیوار سنگی را برپا کنید.",
            objectiveFa = "هدف: اقتصاد غذایی را پایدار کنید و خط دفاعی اول را بسازید.",
            mapTemplate = MapTemplate.RIVER_VALLEY,
            path = GamePath.WAR,
        ),
        StoryPanel(
            chapter = 2,
            titleFa = "طبل‌های آن‌سوی پل",
            speakerFa = "دیده‌بان رستم",
            speakerRoleFa = "رئیس دیده‌بانان آبشار",
            dialogueFa = "پرچم‌های سیاه پشت آبشار دیده شد! کمانداران دشمن به سمت پل‌ها حرکت می‌کنند. برج‌ها و پله‌های دیوار را آماده کنید.",
            objectiveFa = "هدف: یورش نخست را دفع کنید و برج‌های دفاعی بسازید.",
            mapTemplate = MapTemplate.TWIN_BRIDGES,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 3,
            titleFa = "کاروان‌های واحه",
            speakerFa = "تاجر سامان",
            speakerRoleFa = "نماینده کاروان‌سرا",
            dialogueFa = "در دل بیابان، آب از طلا باارزش‌تر است! واحه مرکزی را حفظ کنید تا قافله‌ها از راه برسند و خزانه پر شود.",
            objectiveFa = "هدف: بازار و اسکله کنار واحه را بسازید و از جاده دفاع کنید.",
            mapTemplate = MapTemplate.DESERT_OASIS,
            path = GamePath.WAR,
        ),
        StoryPanel(
            chapter = 4,
            titleFa = "دو رودخانه",
            speakerFa = "سردار فرهاد",
            speakerRoleFa = "فرمانده گارد دژ",
            dialogueFa = "دشمن از دو جناح پل‌ها پیشروی می‌کند. با نیزه‌داران و زوبین‌داران گذرگاه‌ها را ببندید.",
            objectiveFa = "هدف: گذرگاه‌های دو رود را مهار کرده و نیروی مهاجم را بشکنید.",
            mapTemplate = MapTemplate.TWO_RIVERS,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 5,
            titleFa = "گذرگاه شیر",
            speakerFa = "فرمانده کاوه",
            speakerRoleFa = "مهندس محاصره",
            dialogueFa = "این تنگه کوهستانی کلید شمال است! پله‌ها و برج‌های مدور بسازید تا تیراندازان بر ارتفاعات مسلط شوند.",
            objectiveFa = "هدف: تنگه کوهستانی را مستحکم کنید و دشمن را عقب برانید.",
            mapTemplate = MapTemplate.LION_HEART_PASS,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 6,
            titleFa = "سایه‌های ارگ شنی",
            speakerFa = "دیده‌بان رستم",
            speakerRoleFa = "رئیس دیده‌بانان",
            dialogueFa = "در گرمای شنزار، دژ سیاه با قیر داغ و تیراندازان سواره از خود دفاع می‌کند. با سپر و منجنیق نزدیک شوید!",
            objectiveFa = "هدف: کارگاه محاصره بسازید و به ارگ شنی یورش ببرید.",
            mapTemplate = MapTemplate.SAND_CITADEL,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 7,
            titleFa = "آبشارهای بلند",
            speakerFa = "ملکه شیرین",
            speakerRoleFa = "مشاور ارشد دربار",
            dialogueFa = "در ارتفاعات، معادن سنگ و آهن دست‌نخورده‌اند. زره و سلاح فولادی بسازید تا شوالیه‌ها شکست‌ناپذیر شوند.",
            objectiveFa = "هدف: معادن کوهستان را به کار اندازید و ارتش زره‌پوش بسازید.",
            mapTemplate = MapTemplate.HIGHLAND_CASCADES,
            path = GamePath.WAR,
        ),
        StoryPanel(
            chapter = 8,
            titleFa = "دهانه خاکستر",
            speakerFa = "فرمانده کاوه",
            speakerRoleFa = "مهندس محاصره",
            dialogueFa = "زمین پر از باتلاق‌های قیر است! دیگ‌های قیر داغ را روی دیوارها بگذارید و از آتش برای شکستن موج‌ها بهره ببرید.",
            objectiveFa = "هدف: قیر استخراج کرده و از آتش برای دفاع و حمله استفاده کنید.",
            mapTemplate = MapTemplate.VOLCANIC_CRATER,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 9,
            titleFa = "دلتای زمردین",
            speakerFa = "سردار فرهاد",
            speakerRoleFa = "فرمانده گارد دژ",
            dialogueFa = "انبوه جنگل‌ها و آب‌های آرام فرصتی عالی برای چوب و غذاست. ارتش بزرگی آماده کنید و از رود عبور نمایید.",
            objectiveFa = "هدف: لشکر بزرگی گردآوری کرده و مواضع دشمن را پاکسازی کنید.",
            mapTemplate = MapTemplate.EMERALD_DELTA,
            path = GamePath.WAR,
        ),
        StoryPanel(
            chapter = 10,
            titleFa = "استپ طلایی",
            speakerFa = "سوار ارشیا",
            speakerRoleFa = "فرمانده سواره‌نظام",
            dialogueFa = "در دشت باز هیچ پناهی نیست جز سرعت شوالیه‌ها و کمانداران سواره! صف دشمن را پیش از رسیدن به قلعه درهم بشکنید.",
            objectiveFa = "هدف: اصطبل برپا کنید و با سواره‌نظام بر دشت مسلط شوید.",
            mapTemplate = MapTemplate.GOLDEN_STEPPE,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 11,
            titleFa = "تنگه آهنین",
            speakerFa = "پادشاه",
            speakerRoleFa = "فرمانروای دره",
            dialogueFa = "آخرین حصار پیش از پایتخت دشمن همین تنگه است. دژکوب‌ها و منجنیق‌ها را جلو بفرستید و راه را بگشایید!",
            objectiveFa = "هدف: با ادوات سنگین محاصره استحکامات دشمن را درهم بشکنید.",
            mapTemplate = MapTemplate.IRON_FJORD,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
        StoryPanel(
            chapter = 12,
            titleFa = "تاج‌گذاری جزیره",
            speakerFa = "پادشاه",
            speakerRoleFa = "فرمانروای دره",
            dialogueFa = "این نبرد نهایی است! دژ مرکزی دشمن در جزیره سلطنتی منتظر ماست. پرچم پادشاهی را بر بلندترین برج برافرازید!",
            objectiveFa = "هدف: دژ اصلی دشمن در جزیره سلطنتی را فتح کنید.",
            mapTemplate = MapTemplate.ROYAL_ISLAND,
            path = GamePath.WAR,
            isWarningTone = true,
        ),
    )

    val peaceChapters: List<StoryPanel> = listOf(
        StoryPanel(
            chapter = 1,
            titleFa = "آغاز دهکده",
            speakerFa = "بزرگ ده، مهرزاد",
            speakerRoleFa = "سرپرست روستاییان",
            dialogueFa = "خوش آمدید سرورم! مردم به نان، خانه و سرپناه نیاز دارند. با آرامش نخستین دهکده را در کنار رود بسازید.",
            objectiveFa = "هدف: خانه، مزرعه و انبار غله را برای رفاه مردم برپا کنید.",
            mapTemplate = MapTemplate.RIVER_VALLEY,
            path = GamePath.PEACE,
        ),
        StoryPanel(
            chapter = 2,
            titleFa = "ساحل ماهیگیران",
            speakerFa = "صیاد بابک",
            speakerRoleFa = "رئیس صیادان دریاچه",
            dialogueFa = "دریاچه پر از ماهی‌های نقره‌ای است! اسکله ماهیگیری بسازید تا سفره مردم رنگین‌تر و محبوبیت شما بیشتر شود.",
            objectiveFa = "هدف: اسکله ماهیگیری بسازید و تنوع غذایی را بالا ببرید.",
            mapTemplate = MapTemplate.EMERALD_DELTA,
            path = GamePath.PEACE,
        ),
        StoryPanel(
            chapter = 3,
            titleFa = "کاروانسرای صحرا",
            speakerFa = "تاجر سامان",
            speakerRoleFa = "بازرگان ادویه",
            dialogueFa = "با ساخت بازار و تولید مازاد، کاروان‌ها از دورترین شهرها به سوی واحه شما روانه می‌شوند.",
            objectiveFa = "هدف: بازار برپا کنید و دادوستد کاروانی را آغاز نمایید.",
            mapTemplate = MapTemplate.DESERT_OASIS,
            path = GamePath.PEACE,
        ),
        StoryPanel(
            chapter = 4,
            titleFa = "باغ‌های آبشار",
            speakerFa = "ملکه شیرین",
            speakerRoleFa = "مشاور دربار",
            dialogueFa = "باغ‌های میوه، چاه‌های آب و نیایشگاه‌ها روحیه مردم را زنده می‌کند. با مهر حکومت کنید و افتخار بیندوزید.",
            objectiveFa = "هدف: عامل مهر و افتخار قلمرو را با ساختمان‌های شهری بالا ببرید.",
            mapTemplate = MapTemplate.HIGHLAND_CASCADES,
            path = GamePath.PEACE,
        ),
        StoryPanel(
            chapter = 5,
            titleFa = "جشن بزرگ",
            speakerFa = "بزرگ ده، مهرزاد",
            speakerRoleFa = "سرپرست جشن‌ها",
            dialogueFa = "مزارع رازک و کارگاه نوشیدنی را به میخانه برسانید تا مردم با شادی و آرامش به کار و آبادانی بپردازند.",
            objectiveFa = "هدف: زنجیره رازک، نوشیدنی و میخانه را راه‌اندازی کنید.",
            mapTemplate = MapTemplate.TWO_RIVERS,
            path = GamePath.PEACE,
        ),
        StoryPanel(
            chapter = 6,
            titleFa = "شکوه پادشاهی",
            speakerFa = "پادشاه",
            speakerRoleFa = "فرمانروای دره",
            dialogueFa = "اکنون زمان آن است که کلیسای جامع، تندیس و دیوارهای باشکوهی بسازید تا نام این سرزمین در تاریخ بماند.",
            objectiveFa = "هدف: قلعه و شهر خود را به اوج آبادانی و محبوبیت برسانید.",
            mapTemplate = MapTemplate.ROYAL_ISLAND,
            path = GamePath.PEACE,
        ),
    )

    val chapters: List<StoryPanel> get() = warChapters

    fun chaptersFor(mode: GameMode): List<StoryPanel> =
        if (mode.path == GamePath.PEACE) peaceChapters else warChapters

    fun getChapter(index: Int, mode: GameMode = GameMode.STORY): StoryPanel {
        val list = chaptersFor(mode)
        return list.getOrElse(index.coerceIn(0, list.lastIndex)) { list.first() }
    }
}
