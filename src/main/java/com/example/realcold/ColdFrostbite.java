package com.example.realcold;

import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/** Обморожение головы, рук и ступней: считает сервер вместе с общей шкалой холода, раз в 0,5 с. */
public final class ColdFrostbite {
    private static final UUID HEALTH_ID = UUID.fromString("3b9a6d1e-52c7-4a3f-8e0d-6f2b1c7d9a44");

    private ColdFrostbite() { }

    public static void update(ServerPlayer player, ColdCapability.Data data, ColdModel.Env env,
                              ColdModel.Params params, double dt) {
        double exposure = ColdModel.frostExposure(env, params);
        int deep = 0;
        for (ColdModel.Zone zone : ColdModel.Zone.values()) {
            int i = zone.ordinal();
            double before = data.frost[i];
            data.frost[i] = ColdModel.frostStep(before, exposure, ColdGear.cover(player, zone), env, params, dt);
            ColdModel.Frost old = ColdModel.frostStage(before, params);
            ColdModel.Frost stage = ColdModel.frostStage(data.frost[i], params);
            data.frostStage[i] = stage.ordinal();
            if (stage.compareTo(old) > 0) {
                player.displayClientMessage(Component.translatable(
                        "message.realcold.frost." + lower(zone.name()) + "." + lower(stage.name())), true);
            }
            if (ColdConfig.EFFECTS.get()) symptoms(player, zone, stage);
            if (stage == ColdModel.Frost.DEEP) deep++;
        }
        setHealthLoss(player, deep * ColdConfig.FROST_HEALTH.get());
    }

    /** Креатив и наблюдатель: обморожения нет, потери здоровья тоже. */
    public static void clear(ServerPlayer player, ColdCapability.Data data) {
        Arrays.fill(data.frost, 0);
        Arrays.fill(data.frostStage, 0);
        setHealthLoss(player, 0);
    }

    /** Поверхностное: зона плохо работает. Глубокое: слабость, темнота в глазах и потеря здоровья. */
    private static void symptoms(ServerPlayer player, ColdModel.Zone zone, ColdModel.Frost stage) {
        if (stage.compareTo(ColdModel.Frost.SUPERFICIAL) < 0) return;
        boolean deep = stage == ColdModel.Frost.DEEP;
        switch (zone) {
            case FEET -> ColdEvents.effect(player, MobEffects.MOVEMENT_SLOWDOWN, deep ? 1 : 0);
            case HANDS -> {
                ColdEvents.effect(player, MobEffects.DIG_SLOWDOWN, deep ? 1 : 0);
                if (deep) ColdEvents.effect(player, MobEffects.WEAKNESS, 0);
            }
            case HEAD -> {
                if (deep) ColdEvents.effect(player, MobEffects.DARKNESS, 0);
            }
        }
    }

    /** Временно уменьшает максимум здоровья; модификатор не сохраняется в мире, а пересоздаётся отсюда. */
    private static void setHealthLoss(ServerPlayer player, double loss) {
        AttributeInstance health = player.getAttribute(Attributes.MAX_HEALTH);
        if (health == null) return;
        AttributeModifier current = health.getModifier(HEALTH_ID);
        if (current == null ? loss <= 0 : Math.abs(current.getAmount() + loss) < 1.0E-6) return;
        health.removeModifier(HEALTH_ID);
        if (loss > 0) {
            health.addTransientModifier(new AttributeModifier(
                    HEALTH_ID, "realcold.frostbite", -loss, AttributeModifier.Operation.ADDITION));
        }
        if (player.getHealth() > player.getMaxHealth()) player.setHealth(player.getMaxHealth());
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
