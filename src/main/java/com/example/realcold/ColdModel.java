package com.example.realcold;

/**
 * Вся математика холода без зависимостей от Minecraft (проверяется обычным javac).
 *
 * Шкала cold: 0 = тепло, 100 = замерзание. Коэффициенты лежат в ColdConfig.
 *
 *   защита  = сумма_брони * (1 - мокрость * штраф) * (в воде: * waterArmorFactor)
 *   мороз   = (воздух_или_вода + мокрость * wetChill) * (1 - защита) * тело        [пунктов/с]
 *   cold   += (мороз * факел * (1 - жар) - жар * warmRate - отдых) * dt
 *   факел дополнительно греет на torchRate, но только пока cold выше torchFloor
 *
 * Обморожение зон (голова, руки, ступни), у каждой своя шкала 0..100:
 *   кожа   = (воздух_или_рыхлый_снег + мокрость * wetChill) * тело                  [пунктов/с, воду не считаем]
 *   рост   = max(0, кожа - frostThreshold) * frostRate * (1 - закрытость_зоны) * (1 + мокрость * frostWetBoost)
 *   зона  += (рост * факел * (1 - жар) - жар * frostHeatRecovery - отдых) * dt
 *
 * жар (0..1) = лучший костёр/лава/огонь/печь с учётом расстояния; отдых действует, когда роста нет.
 */
public final class ColdModel {
    public static final double MAX = 100;
    /** Мороз меньше этого считается нулём (погрешности вроде 1 - (0.15 + 0.4 + 0.3 + 0.15)). */
    private static final double NO_FREEZE = 0.01;

    public enum Climate { WARM, TEMPERATE, COOL, SNOWY }

    public enum Stage { WARM, SHIVER, SLOW, HEAVY, FREEZING }

    /** Зоны тела, которые обмораживаются отдельно друг от друга. */
    public enum Zone { HEAD, HANDS, FEET }

    /** Стадии обморожения зоны: озноб, поверхностное, глубокое. */
    public enum Frost { NONE, NIP, SUPERFICIAL, DEEP }

    /** Коэффициенты; заполняются из конфига в ColdConfig.params(). */
    public static final class Params {
        public double coolBelow, warmFrom;
        public double snowyDay, snowyNight, coolDay, coolNight, temperateDay, temperateNight, warmDay, warmNight;
        public double waterSnowy, waterCool, waterTemperate, waterWarm, powderSnow;
        public double indoor, rainMult, snowfallMult, stormMult;
        public double armorMax, waterArmorFactor, armorRainShield;
        public double soakRate, rainGain, snowGain, dryRate, heatDryRate, wetPenalty, wetChill;
        public double warmRate, recovery, torchSlow, torchRate, torchFloor;
        public double shiverAt, slowAt, heavyAt;
        public double frostThreshold, frostRate, frostWetBoost, frostRecovery, frostHeatRecovery;
        public double frostNip, frostSuperficial, frostDeep;
    }

    /** Что происходит с игроком прямо сейчас; собирается в ColdEvents. */
    public static final class Env {
        public Climate climate = Climate.TEMPERATE;
        public double night;           // 0 = день, 1 = ночь
        public boolean sheltered;      // закрытое помещение
        public boolean rain, snowfall, storm;
        public double immersion;       // 0 = сухо, 1 = по грудь и глубже
        public boolean warmWater;      // тёплый океан
        public boolean powderSnow;
        public double armor;           // 0..1, сумма защиты надетой брони
        public double wetness;         // 0..1
        public double bodyFactor = 1;  // бег и голод
        public double heat;            // 0..1, жар от сильного источника
        public boolean torch;
    }

    private ColdModel() { }

    public static Climate climate(double biomeTemp, boolean snowsHere, Params p) {
        if (snowsHere) return Climate.SNOWY;
        if (biomeTemp < p.coolBelow) return Climate.COOL;
        return biomeTemp < p.warmFrom ? Climate.TEMPERATE : Climate.WARM;
    }

    /** 0 днём, 1 с start по end, между ними плавный переход длиной ramp тиков. */
    public static double nightFactor(long dayTime, long start, long end, long ramp) {
        long t = Math.floorMod(dayTime, 24000L);
        if (t >= start && t <= end) return 1;
        if (t < start && t >= start - ramp) return (t - (start - ramp)) / (double) ramp;
        if (t > end && t <= end + ramp) return 1 - (t - end) / (double) ramp;
        return 0;
    }

    /** Доля закрытости после сырости и воды: мокрая одежда греет хуже, в воде почти не греет. */
    public static double shield(double dry, Env e, Params p) {
        return clamp(dry, 0, p.armorMax) * (1 - e.wetness * p.wetPenalty)
                * (1 - e.immersion * (1 - p.waterArmorFactor));
    }

    /** Защита всего тела (сумма надетой брони) с учётом сырости и воды, 0..1. */
    public static double protection(Env e, Params p) {
        return shield(e.armor, e, p);
    }

    /** Мороз воздуха: климат, время суток, погода и помещение. Пунктов шкалы в секунду, без брони. */
    public static double airFreeze(Env e, Params p) {
        double day = byClimate(e.climate, p.warmDay, p.temperateDay, p.coolDay, p.snowyDay);
        if (e.sheltered) return day * p.indoor;
        double night = byClimate(e.climate, p.warmNight, p.temperateNight, p.coolNight, p.snowyNight);
        double cold = day + (night - day) * e.night;
        if (e.storm) cold *= p.stormMult;
        else if (e.snowfall) cold *= p.snowfallMult;
        else if (e.rain) cold *= p.rainMult;
        return cold;
    }

    private static double wetChill(Env e, Params p) {
        return e.climate != Climate.WARM ? e.wetness * p.wetChill : 0;
    }

    /** Всё, что холодит тело без учёта брони: воздух, вода, рыхлый снег и сырость. */
    public static double rawFreeze(Env e, Params p) {
        double water = e.warmWater ? p.waterWarm
                : byClimate(e.climate, p.waterWarm, p.waterTemperate, p.waterCool, p.waterSnowy);
        double cold = Math.max(airFreeze(e, p), water * e.immersion);
        if (e.powderSnow) cold = Math.max(cold, p.powderSnow);
        return (cold + wetChill(e, p)) * e.bodyFactor;
    }

    /** Мороз для общей шкалы в пунктах за секунду (без учёта источников тепла). */
    public static double freeze(Env e, Params p) {
        return rawFreeze(e, p) * (1 - protection(e, p));
    }

    /** Мороз для кожи: воздух и рыхлый снег. Вода не обмораживает, она переохлаждает. */
    public static double frostExposure(Env e, Params p) {
        double cold = airFreeze(e, p);
        if (e.powderSnow) cold = Math.max(cold, p.powderSnow);
        return (cold + wetChill(e, p)) * e.bodyFactor;
    }

    public static double wetness(double now, Env e, Params p, double dt) {
        if (e.immersion > 0) {
            // в воде намокаем до уровня погружения; суше от этого не становимся
            return clamp(Math.max(now, Math.min(e.immersion, now + p.soakRate * dt)), 0, 1);
        }
        double armor = clamp(e.armor, 0, 1);
        double gain = e.rain ? p.rainGain * (1 - p.armorRainShield * armor)
                : e.snowfall ? p.snowGain * (1 - armor) : 0;
        double dry = (gain > 0 ? 0 : p.dryRate) + e.heat * p.heatDryRate;
        return clamp(now + (gain - dry) * dt, 0, 1);
    }

    /** Новое значение шкалы через dt секунд. */
    public static double next(double cold, double freeze, Env e, Params p, double dt) {
        double gain = freeze * (e.torch ? p.torchSlow : 1) * (1 - e.heat);
        double loss = e.heat * p.warmRate + (freeze < NO_FREEZE ? p.recovery : 0);
        double value = cold + (gain - loss) * dt;
        if (e.torch && value > p.torchFloor) value = Math.max(p.torchFloor, value - p.torchRate * dt);
        return clamp(value, 0, MAX);
    }

    /**
     * Новое обморожение зоны через dt секунд.
     * exposure: frostExposure; cover: закрытость зоны 0..1 до учёта сырости и воды.
     */
    public static double frostStep(double level, double exposure, double cover, Env e, Params p, double dt) {
        double open = 1 - shield(cover, e, p);
        double gain = Math.max(0, exposure - p.frostThreshold) * p.frostRate * open
                * (1 + e.wetness * p.frostWetBoost) * (e.torch ? p.torchSlow : 1) * (1 - e.heat);
        double loss = e.heat * p.frostHeatRecovery + (gain > NO_FREEZE ? 0 : p.frostRecovery);
        return clamp(level + (gain - loss) * dt, 0, MAX);
    }

    public static Frost frostStage(double level, Params p) {
        if (level >= p.frostDeep) return Frost.DEEP;
        if (level >= p.frostSuperficial) return Frost.SUPERFICIAL;
        return level >= p.frostNip ? Frost.NIP : Frost.NONE;
    }

    /** Сила источника на расстоянии: до near полная, дальше линейно до нуля на radius. */
    public static double heatAt(double strength, double radius, double near, double distance) {
        if (distance <= near) return strength;
        if (distance >= radius) return 0;
        return strength * (radius - distance) / (radius - near);
    }

    public static Stage stage(double cold, Params p) {
        if (cold >= MAX) return Stage.FREEZING;
        if (cold >= p.heavyAt) return Stage.HEAVY;
        if (cold >= p.slowAt) return Stage.SLOW;
        return cold >= p.shiverAt ? Stage.SHIVER : Stage.WARM;
    }

    private static double byClimate(Climate c, double warm, double temperate, double cool, double snowy) {
        return switch (c) {
            case WARM -> warm;
            case TEMPERATE -> temperate;
            case COOL -> cool;
            case SNOWY -> snowy;
        };
    }

    public static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }
}
