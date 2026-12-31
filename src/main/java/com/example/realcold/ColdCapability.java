package com.example.realcold;

import java.util.Locale;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.capabilities.RegisterCapabilitiesEvent;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RealCold.MODID)
public final class ColdCapability {
    public static final Capability<Data> CAP = CapabilityManager.get(new CapabilityToken<>() { });

    public static final class Data {
        public double cold;      // 0 = тепло, 100 = замерзание
        public double wetness;   // 0..1
        /** Обморожение зон по ColdModel.Zone: голова, руки, ступни (0..100). */
        public final double[] frost = new double[ColdModel.Zone.values().length];
        // только в памяти сервера
        public final int[] frostStage = new int[frost.length]; // ColdModel.Frost.ordinal() по зонам
        public int shelterCooldown;
        public boolean sheltered;
        public double damageTimer;
        // последние показания для /realcold status
        public double rate, protection, night, heat;
        public boolean torch;
        public ColdModel.Climate climate = ColdModel.Climate.TEMPERATE;

        public CompoundTag save() {
            CompoundTag tag = new CompoundTag();
            tag.putDouble("cold", cold);
            tag.putDouble("wetness", wetness);
            for (ColdModel.Zone zone : ColdModel.Zone.values()) {
                tag.putDouble(key(zone), frost[zone.ordinal()]);
            }
            return tag;
        }

        public void load(CompoundTag tag) {
            cold = tag.getDouble("cold");
            wetness = tag.getDouble("wetness");
            for (ColdModel.Zone zone : ColdModel.Zone.values()) {
                frost[zone.ordinal()] = tag.getDouble(key(zone));
            }
        }

        private static String key(ColdModel.Zone zone) {
            return "frost_" + zone.name().toLowerCase(Locale.ROOT);
        }
    }

    private static final class Provider implements ICapabilitySerializable<CompoundTag> {
        private final Data data = new Data();
        private final LazyOptional<Data> optional = LazyOptional.of(() -> data);

        @Override
        public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
            return CAP.orEmpty(cap, optional);
        }

        @Override
        public CompoundTag serializeNBT() {
            return data.save();
        }

        @Override
        public void deserializeNBT(CompoundTag tag) {
            data.load(tag);
        }
    }

    /** Шина мода: подключается в конструкторе RealCold. */
    public static void register(RegisterCapabilitiesEvent event) {
        event.register(Data.class);
    }

    @SubscribeEvent
    public static void onAttach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof Player) {
            event.addCapability(new ResourceLocation(RealCold.MODID, "cold"), new Provider());
        }
    }

    /** После смерти ничего не копируем: игрок возрождается согретым и без обморожений. */
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (event.isWasDeath()) return;
        Player original = event.getOriginal();
        original.reviveCaps();
        original.getCapability(CAP).ifPresent(from ->
                event.getEntity().getCapability(CAP).ifPresent(to -> to.load(from.save())));
        original.invalidateCaps();
    }
}
