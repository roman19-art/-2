package com.example.realcold;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.Locale;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Серверная логика: только сервер считает холод, клиент показывает присланное. */
@Mod.EventBusSubscriber(modid = RealCold.MODID)
public final class ColdEvents {
    private static final int PERIOD = 10;            // расчёт и синхронизация раз в 10 тиков
    private static final double DT = PERIOD / 20.0;  // то есть каждые 0,5 с
    private static final int SHELTER_EVERY = 4;      // помещение перепроверяется раз в 2 с
    private static final ResourceKey<DamageType> HYPOTHERMIA =
            ResourceKey.create(Registries.DAMAGE_TYPE, new ResourceLocation(RealCold.MODID, "hypothermia"));

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        if (player.tickCount % PERIOD != 0 || !player.isAlive()) return;
        player.getCapability(ColdCapability.CAP).ifPresent(data -> update(player, data));
    }

    private static boolean immune(ServerPlayer player) {
        return ColdConfig.CREATIVE_IMMUNE.get() && (player.isCreative() || player.isSpectator());
    }

    private static void update(ServerPlayer player, ColdCapability.Data data) {
        if (immune(player)) {
            data.cold = 0;
            data.wetness = 0;
            data.damageTimer = 0;
            data.protection = 0;
            ColdFrostbite.clear(player, data);
            ColdNetwork.send(player, data, false);
            return;
        }
        ColdModel.Params params = ColdConfig.params();
        ColdModel.Env env = sense(player, data, params);
        data.wetness = ColdModel.wetness(data.wetness, env, params, DT);
        env.wetness = data.wetness;

        double before = data.cold;
        data.cold = ColdModel.next(before, ColdModel.freeze(env, params), env, params, DT);

        data.rate = (data.cold - before) / DT;
        data.protection = ColdModel.protection(env, params);
        data.night = env.night;
        data.heat = env.heat;
        data.torch = env.torch;
        data.climate = env.climate;

        ColdModel.Stage stage = ColdModel.stage(data.cold, params);
        if (stage.compareTo(ColdModel.stage(before, params)) > 0) {
            player.displayClientMessage(Component.translatable("message.realcold." + lower(stage.name())), true);
        }
        applyStage(player, data, stage);
        ColdFrostbite.update(player, data, env, params, DT);
        ColdNetwork.send(player, data, env.heat > 0 || env.torch);
    }

    /** Собирает всё об окружении и экипировке игрока. */
    private static ColdModel.Env sense(ServerPlayer player, ColdCapability.Data data, ColdModel.Params params) {
        Level level = player.level();
        BlockPos pos = player.blockPosition();
        BlockPos head = BlockPos.containing(player.getX(), player.getEyeY(), player.getZ());
        Holder<Biome> biome = level.getBiome(pos);
        DimensionType dimension = level.dimensionType();
        ColdModel.Env env = new ColdModel.Env();

        if (data.shelterCooldown-- <= 0) {
            data.sheltered = ColdWorld.sheltered(level, head);
            data.shelterCooldown = SHELTER_EVERY - 1;
        }
        env.sheltered = data.sheltered || player.isSleeping();

        boolean snowsHere = biome.value().coldEnoughToSnow(pos);
        if (dimension.ultraWarm()) {
            env.climate = ColdModel.Climate.WARM;
        } else if (env.sheltered && pos.getY() < level.getSeaLevel() - ColdConfig.CAVE_DEPTH.get()) {
            env.climate = ColdModel.Climate.TEMPERATE; // глубоко под землёй климат мягкий
        } else if (biome.is(Biomes.FROZEN_OCEAN) || biome.is(Biomes.DEEP_FROZEN_OCEAN)) {
            env.climate = ColdModel.Climate.SNOWY;
        } else if (biome.is(Biomes.COLD_OCEAN) || biome.is(Biomes.DEEP_COLD_OCEAN)) {
            env.climate = ColdModel.Climate.COOL;
        } else {
            env.climate = ColdModel.climate(biome.value().getBaseTemperature(), snowsHere, params);
        }
        env.warmWater = biome.is(Biomes.WARM_OCEAN) || biome.is(Biomes.LUKEWARM_OCEAN)
                || biome.is(Biomes.DEEP_LUKEWARM_OCEAN);

        if (dimension.hasSkyLight() && !dimension.hasFixedTime()) {
            env.night = ColdModel.nightFactor(level.getDayTime(), ColdConfig.NIGHT_START.get(),
                    ColdConfig.NIGHT_END.get(), ColdConfig.NIGHT_RAMP.get());
        }
        if (level.isRaining() && !env.sheltered && !ColdWorld.roofed(level, head)) {
            env.storm = level.isThundering();
            env.snowfall = snowsHere;
            env.rain = level.isRainingAt(head);
        }

        if (player.isUnderWater() || player.isInWater() && level.getFluidState(pos.above()).is(FluidTags.WATER)) {
            env.immersion = 1;
        } else if (player.isInWater()) {
            env.immersion = ColdConfig.WADING.get();
        }
        env.powderSnow = player.isInPowderSnow;
        env.armor = ColdGear.protection(player);
        if (player.isSprinting()) env.bodyFactor *= ColdConfig.SPRINT_MULT.get();
        if (player.getFoodData().getFoodLevel() < ColdConfig.HUNGRY_BELOW.get()) {
            env.bodyFactor *= ColdConfig.HUNGRY_MULT.get();
        }

        ColdWorld.Heat heat = ColdWorld.heat(player);
        env.heat = heat.strong();
        env.torch = heat.torch();
        return env;
    }

    private static void applyStage(ServerPlayer player, ColdCapability.Data data, ColdModel.Stage stage) {
        if (stage != ColdModel.Stage.WARM) {
            player.causeFoodExhaustion((float) (ColdConfig.SHIVER_EXHAUSTION.get() * DT)); // дрожь
        }
        if (ColdConfig.EFFECTS.get()) {
            switch (stage) {
                case SLOW -> effect(player, MobEffects.MOVEMENT_SLOWDOWN, 0);
                case HEAVY -> {
                    effect(player, MobEffects.MOVEMENT_SLOWDOWN, 1);
                    effect(player, MobEffects.DIG_SLOWDOWN, 0);
                }
                case FREEZING -> {
                    effect(player, MobEffects.MOVEMENT_SLOWDOWN, 2);
                    effect(player, MobEffects.DIG_SLOWDOWN, 1);
                    effect(player, MobEffects.WEAKNESS, 0);
                }
                default -> { }
            }
        }
        if (stage == ColdModel.Stage.FREEZING) {
            data.damageTimer += DT;
            if (data.damageTimer >= ColdConfig.DAMAGE_SECONDS.get()) {
                data.damageTimer = 0;
                DamageSource source = new DamageSource(player.level().registryAccess()
                        .registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HYPOTHERMIA));
                player.hurt(source, ColdConfig.DAMAGE.get().floatValue());
            }
        } else {
            data.damageTimer = 0;
        }
    }

    /** Короткий «окружающий» эффект: не мигает и сам пропадает, когда причина исчезла. Общий для холода и обморожения. */
    static void effect(ServerPlayer player, MobEffect effect, int amplifier) {
        player.addEffect(new MobEffectInstance(effect, 60, amplifier, true, false, true));
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> frost = Commands.literal("frost")
                .requires(source -> source.hasPermission(2));
        for (ColdModel.Zone zone : ColdModel.Zone.values()) {
            frost.then(Commands.literal(lower(zone.name()))
                    .then(Commands.argument("value", DoubleArgumentType.doubleArg(0, ColdModel.MAX))
                            .executes(ctx -> setFrost(ctx.getSource(), zone,
                                    DoubleArgumentType.getDouble(ctx, "value")))));
        }
        event.getDispatcher().register(Commands.literal("realcold")
                .then(Commands.literal("status").executes(ctx -> status(ctx.getSource())))
                .then(Commands.literal("set").requires(source -> source.hasPermission(2))
                        .then(Commands.argument("value", DoubleArgumentType.doubleArg(0, ColdModel.MAX))
                                .executes(ctx -> set(ctx.getSource(),
                                        DoubleArgumentType.getDouble(ctx, "value")))))
                .then(frost));
    }

    private static int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.getCapability(ColdCapability.CAP).ifPresent(data -> {
            source.sendSuccess(() -> Component.translatable(
                    "commands.realcold.status",
                    format(data.cold), String.format(Locale.ROOT, "%+.1f", data.rate),
                    format(data.protection * 100), format(data.wetness * 100),
                    Component.translatable("climate.realcold." + lower(data.climate.name())),
                    format(data.night * 100), yesNo(data.sheltered), format(data.heat * 100),
                    yesNo(data.torch)), false);
            source.sendSuccess(() -> Component.translatable("commands.realcold.frost",
                    format(data.frost[ColdModel.Zone.HEAD.ordinal()]),
                    format(data.frost[ColdModel.Zone.HANDS.ordinal()]),
                    format(data.frost[ColdModel.Zone.FEET.ordinal()])), false);
        });
        if (immune(player)) {
            source.sendSuccess(() -> Component.translatable("commands.realcold.immune"), false);
        }
        return 1;
    }

    private static int set(CommandSourceStack source, double value) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.getCapability(ColdCapability.CAP).ifPresent(data -> data.cold = value);
        source.sendSuccess(() -> Component.translatable("commands.realcold.set", format(value)), true);
        return 1;
    }

    private static int setFrost(CommandSourceStack source, ColdModel.Zone zone, double value)
            throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        player.getCapability(ColdCapability.CAP).ifPresent(data -> data.frost[zone.ordinal()] = value);
        source.sendSuccess(() -> Component.translatable("commands.realcold.frost_set",
                Component.translatable("zone.realcold." + lower(zone.name())), format(value)), true);
        return 1;
    }

    private static Component yesNo(boolean value) {
        return Component.translatable(value ? "gui.yes" : "gui.no");
    }

    private static String format(double value) {
        return String.format(Locale.ROOT, "%.1f", value);
    }

    private static String lower(String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
