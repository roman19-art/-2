package com.example.realcold;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * config/realcold-common.toml: все коэффициенты механики.
 * Скорости указаны в пунктах шкалы (0..100) в секунду: 2.5 значит «вся шкала за 40 секунд».
 */
public final class ColdConfig {
    private static final ForgeConfigSpec.Builder B = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue CREATIVE_IMMUNE = flag(B, "general.creative_immune", "Креатив и наблюдатель не мёрзнут");
    public static final ForgeConfigSpec.BooleanValue EFFECTS = flag(B, "general.status_effects", "Эффекты от замерзания");

    // Климат по температуре биома (снежный = там, где идёт снег, в том числе высоко в горах)
    private static final ForgeConfigSpec.DoubleValue COOL_BELOW = num(B, "climate.cool_below", 0.5, -1, 2, "Ниже: прохладный (тайга)");
    private static final ForgeConfigSpec.DoubleValue WARM_FROM = num(B, "climate.warm_from", 0.95, -1, 2, "Отсюда: жаркий (пустыня, джунгли)");

    // Скорость замерзания на открытом воздухе, днём и ночью
    private static final ForgeConfigSpec.DoubleValue SNOWY_DAY = rate("freeze.snowy_day", 0.8, "Снежный биом, день");
    private static final ForgeConfigSpec.DoubleValue SNOWY_NIGHT = rate("freeze.snowy_night", 2.5, "Снежный биом, ночь");
    private static final ForgeConfigSpec.DoubleValue COOL_DAY = rate("freeze.cool_day", 0.35, "Прохладный биом, день");
    private static final ForgeConfigSpec.DoubleValue COOL_NIGHT = rate("freeze.cool_night", 1.6, "Прохладный биом, ночь");
    private static final ForgeConfigSpec.DoubleValue TEMPERATE_DAY = rate("freeze.temperate_day", 0, "Умеренный биом, день");
    private static final ForgeConfigSpec.DoubleValue TEMPERATE_NIGHT = rate("freeze.temperate_night", 1.2, "Умеренный биом, ночь (0 = нет ночного холода)");
    private static final ForgeConfigSpec.DoubleValue WARM_DAY = rate("freeze.warm_day", 0, "Жаркий биом, день");
    private static final ForgeConfigSpec.DoubleValue WARM_NIGHT = rate("freeze.warm_night", 0, "Жаркий биом, ночь");
    public static final ForgeConfigSpec.IntValue NIGHT_START = whole(B, "night.start", 13000, 0, 24000, "Начало ночи, тики");
    public static final ForgeConfigSpec.IntValue NIGHT_END = whole(B, "night.end", 23000, 0, 24000, "Конец ночи, тики");
    public static final ForgeConfigSpec.IntValue NIGHT_RAMP = whole(B, "night.ramp", 1000, 0, 6000, "Сумерки и рассвет, тики");

    private static final ForgeConfigSpec.DoubleValue INDOOR = num(B, "modifiers.indoor", 0.35, 0, 1, "Доля дневного мороза в закрытом помещении");
    private static final ForgeConfigSpec.DoubleValue RAIN_MULT = num(B, "modifiers.rain", 1.25, 1, 5, "Множитель в дождь");
    private static final ForgeConfigSpec.DoubleValue SNOWFALL_MULT = num(B, "modifiers.snowfall", 1.25, 1, 5, "Множитель в снегопад");
    private static final ForgeConfigSpec.DoubleValue STORM_MULT = num(B, "modifiers.storm", 1.5, 1, 5, "Множитель в грозу и метель");
    public static final ForgeConfigSpec.DoubleValue SPRINT_MULT = num(B, "modifiers.sprinting", 0.75, 0, 1, "Бег согревает");
    public static final ForgeConfigSpec.IntValue HUNGRY_BELOW = whole(B, "modifiers.hungry_below", 6, 0, 20, "Голоден, если еды меньше");
    public static final ForgeConfigSpec.DoubleValue HUNGRY_MULT = num(B, "modifiers.hungry", 1.25, 1, 5, "Голодный мёрзнет быстрее");
    public static final ForgeConfigSpec.IntValue CAVE_DEPTH = whole(B, "modifiers.cave_depth", 16, 0, 200, "Глубже этого под уровнем моря климат мягкий");

    private static final ForgeConfigSpec.DoubleValue WATER_SNOWY = rate("water.snowy_rate", 5, "Ледяная вода");
    private static final ForgeConfigSpec.DoubleValue WATER_COOL = rate("water.cool_rate", 2.5, "Холодная вода");
    private static final ForgeConfigSpec.DoubleValue WATER_TEMPERATE = rate("water.temperate_rate", 1.2, "Прохладная вода");
    private static final ForgeConfigSpec.DoubleValue WATER_WARM = rate("water.warm_rate", 0, "Тёплая вода");
    private static final ForgeConfigSpec.DoubleValue POWDER = rate("water.powder_snow", 4, "Рыхлый снег");
    public static final ForgeConfigSpec.DoubleValue WADING = num(B, "water.wading_immersion", 0.3, 0, 1, "Погружение по колено");

    // Кожаная броня: доля защиты каждого предмета. Полный набор = 1.0 = сухой игрок не мёрзнет.
    public static final ForgeConfigSpec.DoubleValue HELMET = num(B, "armor.leather_helmet", 0.15, 0, 1, "Кожаный шлем");
    public static final ForgeConfigSpec.DoubleValue CHESTPLATE = num(B, "armor.leather_chestplate", 0.40, 0, 1, "Кожаная куртка");
    public static final ForgeConfigSpec.DoubleValue LEGGINGS = num(B, "armor.leather_leggings", 0.30, 0, 1, "Кожаные штаны");
    public static final ForgeConfigSpec.DoubleValue BOOTS = num(B, "armor.leather_boots", 0.15, 0, 1, "Кожаные ботинки");
    public static final ForgeConfigSpec.DoubleValue OTHER_ARMOR = num(B, "armor.other_armor_factor", 0.25, 0, 1, "Другая броня: доля от кожаной в том же слоте");
    private static final ForgeConfigSpec.DoubleValue ARMOR_MAX = num(B, "armor.max_protection", 1, 0, 1, "Потолок защиты (0.9 = сложнее)");
    private static final ForgeConfigSpec.DoubleValue WATER_ARMOR = num(B, "armor.water_factor", 0.25, 0, 1, "Доля защиты, остающаяся в воде");

    private static final ForgeConfigSpec.DoubleValue SOAK = num(B, "wetness.soak_per_second", 0.5, 0, 1, "Намокание в воде");
    private static final ForgeConfigSpec.DoubleValue RAIN_GAIN = num(B, "wetness.rain_per_second", 0.02, 0, 1, "Намокание под дождём");
    private static final ForgeConfigSpec.DoubleValue SNOW_GAIN = num(B, "wetness.snow_per_second", 0.005, 0, 1, "Намокание под снегом");
    private static final ForgeConfigSpec.DoubleValue RAIN_SHIELD = num(B, "wetness.armor_rain_shield", 0.8, 0, 1, "Насколько полный набор спасает от дождя");
    private static final ForgeConfigSpec.DoubleValue DRY = num(B, "wetness.dry_per_second", 0.01, 0, 1, "Высыхание");
    private static final ForgeConfigSpec.DoubleValue HEAT_DRY = num(B, "wetness.heat_dry_per_second", 0.1, 0, 1, "Высыхание у огня");
    private static final ForgeConfigSpec.DoubleValue WET_PENALTY = num(B, "wetness.armor_penalty", 0.6, 0, 1, "Сколько защиты теряет мокрая одежда");
    private static final ForgeConfigSpec.DoubleValue WET_CHILL = rate("wetness.chill", 0.5, "Мороз от полной мокрости");

    // Сильные источники тепла
    private static final ForgeConfigSpec.DoubleValue WARM_RATE = rate("heat.warm_per_second", 11, "Согревание вплотную: 11 = вся шкала за ~9 с");
    public static final ForgeConfigSpec.DoubleValue NEAR = num(B, "heat.full_power_distance", 2, 0, 8, "Полная сила до этого расстояния");
    public static final ForgeConfigSpec.DoubleValue CAMPFIRE = num(B, "heat.campfire_strength", 1, 0, 1, "Костёр");
    public static final ForgeConfigSpec.IntValue CAMPFIRE_RADIUS = whole(B, "heat.campfire_radius", 5, 1, 8, "Радиус костра");
    public static final ForgeConfigSpec.DoubleValue LAVA = num(B, "heat.lava_strength", 1, 0, 1, "Лава");
    public static final ForgeConfigSpec.IntValue LAVA_RADIUS = whole(B, "heat.lava_radius", 5, 1, 8, "Радиус лавы");
    public static final ForgeConfigSpec.DoubleValue FIRE = num(B, "heat.fire_strength", 1, 0, 1, "Огонь");
    public static final ForgeConfigSpec.IntValue FIRE_RADIUS = whole(B, "heat.fire_radius", 4, 1, 8, "Радиус огня");
    public static final ForgeConfigSpec.DoubleValue FURNACE = num(B, "heat.furnace_strength", 0.9, 0, 1, "Горящая печь");
    public static final ForgeConfigSpec.IntValue FURNACE_RADIUS = whole(B, "heat.furnace_radius", 4, 1, 8, "Радиус печи");
    public static final ForgeConfigSpec.DoubleValue MAGMA = num(B, "heat.magma_strength", 0.5, 0, 1, "Магмовый блок");
    public static final ForgeConfigSpec.IntValue MAGMA_RADIUS = whole(B, "heat.magma_radius", 3, 1, 8, "Радиус магмы");

    // Факел: слабый источник
    private static final ForgeConfigSpec.DoubleValue TORCH_SLOW = num(B, "torch.freeze_multiplier", 0.6, 0, 1, "Во сколько раз факел замедляет мороз");
    private static final ForgeConfigSpec.DoubleValue TORCH_RATE = rate("torch.warm_per_second", 1, "Слабое согревание");
    private static final ForgeConfigSpec.DoubleValue TORCH_FLOOR = num(B, "torch.floor", 45, 0, 100, "Ниже этого значения факел не согреет");
    public static final ForgeConfigSpec.IntValue TORCH_RADIUS = whole(B, "torch.radius", 3, 1, 8, "Радиус поставленного факела");
    private static final ForgeConfigSpec.DoubleValue RECOVERY = rate("body.recovery_per_second", 2, "Отдых, когда мороза нет");

    private static final ForgeConfigSpec.DoubleValue SHIVER_AT = num(B, "levels.shiver", 30, 0, 100, "Озноб и расход сытости");
    private static final ForgeConfigSpec.DoubleValue SLOW_AT = num(B, "levels.slowness", 50, 0, 100, "Медлительность");
    private static final ForgeConfigSpec.DoubleValue HEAVY_AT = num(B, "levels.heavy", 75, 0, 100, "Медлительность II и усталость");
    public static final ForgeConfigSpec.DoubleValue SHIVER_EXHAUSTION = num(B, "levels.shiver_exhaustion", 0.1, 0, 4, "Расход сытости в секунду");
    public static final ForgeConfigSpec.DoubleValue DAMAGE = num(B, "freezing.damage", 1, 0, 20, "Урон при шкале 100 (2 = сердце)");
    public static final ForgeConfigSpec.DoubleValue DAMAGE_SECONDS = num(B, "freezing.interval_seconds", 2, 0.5, 60, "Интервал урона");
    public static final ForgeConfigSpec.IntValue SHELTER_VOLUME = whole(B, "shelter.max_volume", 400, 16, 2000, "Воздушных блоков проверять в помещении");

    // Обморожение зон (голова, руки, ступни): у каждой своя шкала 0..100
    public static final ForgeConfigSpec.DoubleValue SLEEVES = num(B, "armor.sleeves_hand_cover", 0.5, 0, 1, "Защита рук от куртки (рукава): доля её теплоты");
    private static final ForgeConfigSpec.DoubleValue FROST_THRESHOLD = num(B, "frostbite.exposure_threshold", 1.5, 0, 20, "Мороз кожи (пунктов/с) ниже этого не обмораживает: в снегах днём нет, ночью есть");
    private static final ForgeConfigSpec.DoubleValue FROST_RATE = rate("frostbite.rate", 1.2, "Прирост обморожения в секунду за каждый пункт мороза выше порога (открытая зона)");
    private static final ForgeConfigSpec.DoubleValue FROST_WET = num(B, "frostbite.wet_boost", 1, 0, 5, "Мокрая кожа мёрзнет быстрее: +100% при полной мокрости");
    private static final ForgeConfigSpec.DoubleValue FROST_RECOVERY = rate("frostbite.recovery_per_second", 0.15, "Отогревание без огня");
    private static final ForgeConfigSpec.DoubleValue FROST_HEAT = rate("frostbite.heat_recovery_per_second", 0.8, "Отогревание вплотную к костру");
    private static final ForgeConfigSpec.DoubleValue FROST_NIP = num(B, "frostbite.nip_at", 25, 0, 100, "Зона немеет: предупреждение");
    private static final ForgeConfigSpec.DoubleValue FROST_SUPERFICIAL = num(B, "frostbite.superficial_at", 55, 0, 100, "Зона плохо работает: замедление ног, усталость рук");
    private static final ForgeConfigSpec.DoubleValue FROST_DEEP = num(B, "frostbite.deep_at", 85, 0, 100, "Глубокое: слабость рук, темнота в глазах, меньше здоровья");
    public static final ForgeConfigSpec.DoubleValue FROST_HEALTH = num(B, "frostbite.deep_health_loss", 2, 0, 10, "Здоровье (2 = сердце), которое забирает каждая зона с глубоким обморожением");

    public static final ForgeConfigSpec SPEC = B.build();

    // config/realcold-client.toml: только внешний вид
    private static final ForgeConfigSpec.Builder C = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue OVERLAY = flag(C, "overlay.enabled", "Иней по краям экрана");
    public static final ForgeConfigSpec.DoubleValue OVERLAY_START = num(C, "overlay.start", 10, 0, 90, "С какого значения шкалы виден иней");
    public static final ForgeConfigSpec.DoubleValue OVERLAY_ALPHA = num(C, "overlay.max_alpha", 0.95, 0, 1, "Непрозрачность инея на максимуме");
    public static final ForgeConfigSpec.BooleanValue VIGNETTE = flag(C, "overlay.head_vignette", "Тёмные края экрана при обмороженной голове");
    public static final ForgeConfigSpec.BooleanValue HUD = flag(C, "hud.enabled", "Полоски холода и защиты");
    public static final ForgeConfigSpec CLIENT_SPEC = C.build();

    public static ColdModel.Params params() {
        ColdModel.Params p = new ColdModel.Params();
        p.coolBelow = COOL_BELOW.get();
        p.warmFrom = WARM_FROM.get();
        p.snowyDay = SNOWY_DAY.get();
        p.snowyNight = SNOWY_NIGHT.get();
        p.coolDay = COOL_DAY.get();
        p.coolNight = COOL_NIGHT.get();
        p.temperateDay = TEMPERATE_DAY.get();
        p.temperateNight = TEMPERATE_NIGHT.get();
        p.warmDay = WARM_DAY.get();
        p.warmNight = WARM_NIGHT.get();
        p.waterSnowy = WATER_SNOWY.get();
        p.waterCool = WATER_COOL.get();
        p.waterTemperate = WATER_TEMPERATE.get();
        p.waterWarm = WATER_WARM.get();
        p.powderSnow = POWDER.get();
        p.indoor = INDOOR.get();
        p.rainMult = RAIN_MULT.get();
        p.snowfallMult = SNOWFALL_MULT.get();
        p.stormMult = STORM_MULT.get();
        p.armorMax = ARMOR_MAX.get();
        p.waterArmorFactor = WATER_ARMOR.get();
        p.armorRainShield = RAIN_SHIELD.get();
        p.soakRate = SOAK.get();
        p.rainGain = RAIN_GAIN.get();
        p.snowGain = SNOW_GAIN.get();
        p.dryRate = DRY.get();
        p.heatDryRate = HEAT_DRY.get();
        p.wetPenalty = WET_PENALTY.get();
        p.wetChill = WET_CHILL.get();
        p.warmRate = WARM_RATE.get();
        p.recovery = RECOVERY.get();
        p.torchSlow = TORCH_SLOW.get();
        p.torchRate = TORCH_RATE.get();
        p.torchFloor = TORCH_FLOOR.get();
        p.shiverAt = SHIVER_AT.get();
        p.slowAt = SLOW_AT.get();
        p.heavyAt = HEAVY_AT.get();
        p.frostThreshold = FROST_THRESHOLD.get();
        p.frostRate = FROST_RATE.get();
        p.frostWetBoost = FROST_WET.get();
        p.frostRecovery = FROST_RECOVERY.get();
        p.frostHeatRecovery = FROST_HEAT.get();
        p.frostNip = FROST_NIP.get();
        p.frostSuperficial = FROST_SUPERFICIAL.get();
        p.frostDeep = FROST_DEEP.get();
        return p;
    }

    private static ForgeConfigSpec.BooleanValue flag(ForgeConfigSpec.Builder b, String path, String comment) {
        return b.comment(comment).define(path, true);
    }

    private static ForgeConfigSpec.DoubleValue num(ForgeConfigSpec.Builder b, String path, double def,
                                                   double min, double max, String comment) {
        return b.comment(comment).defineInRange(path, def, min, max);
    }

    private static ForgeConfigSpec.DoubleValue rate(String path, double def, String comment) {
        return num(B, path, def, 0, 100, comment);
    }

    private static ForgeConfigSpec.IntValue whole(ForgeConfigSpec.Builder b, String path, int def,
                                                  int min, int max, String comment) {
        return b.comment(comment).defineInRange(path, def, min, max);
    }
}
