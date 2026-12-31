package com.example.realcold;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;
import net.minecraft.world.item.ItemStack;

/** Что надето на игроке и насколько это греет: общая защита тела и закрытость каждой зоны. */
public final class ColdGear {
    private static final EquipmentSlot[] ARMOR_SLOTS =
            {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private ColdGear() { }

    /** Теплота предмета в своём слоте: 1 = полноценная тёплая вещь, 0 = не греет. */
    public static double warmth(ItemStack stack) {
        if (!(stack.getItem() instanceof ArmorItem item)) return 0;
        return item.getMaterial() == ArmorMaterials.LEATHER ? 1 : ColdConfig.OTHER_ARMOR.get();
    }

    /** Защита всего тела, 0..1: доля слота из конфига умножается на теплоту надетого. */
    public static double protection(Player player) {
        if (player.isSleeping()) return 1; // под одеялом
        double sum = 0;
        for (EquipmentSlot slot : ARMOR_SLOTS) sum += share(slot) * warmth(player.getItemBySlot(slot));
        return sum;
    }

    /** Закрытость зоны тела, 0..1: голова и ступни зависят от шлема и ботинок, руки от рукавов куртки. */
    public static double cover(Player player, ColdModel.Zone zone) {
        if (player.isSleeping()) return 1;
        return switch (zone) {
            case HEAD -> warmth(player.getItemBySlot(EquipmentSlot.HEAD));
            case FEET -> warmth(player.getItemBySlot(EquipmentSlot.FEET));
            case HANDS -> warmth(player.getItemBySlot(EquipmentSlot.CHEST)) * ColdConfig.SLEEVES.get();
        };
    }

    private static double share(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ColdConfig.HELMET.get();
            case CHEST -> ColdConfig.CHESTPLATE.get();
            case LEGS -> ColdConfig.LEGGINGS.get();
            case FEET -> ColdConfig.BOOTS.get();
            default -> 0.0;
        };
    }
}
