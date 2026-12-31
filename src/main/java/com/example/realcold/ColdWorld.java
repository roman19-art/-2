package com.example.realcold;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

/** Что мод «видит» вокруг игрока: источники тепла, факелы и закрытые помещения. */
public final class ColdWorld {
    private static final TagKey<Block> TORCH_BLOCKS = BlockTags.create(new ResourceLocation(RealCold.MODID, "torches"));
    private static final TagKey<Item> TORCH_ITEMS = ItemTags.create(new ResourceLocation(RealCold.MODID, "torches"));

    /** strong: жар 0..1 от костра, лавы, огня или печи; torch: факел в руке или рядом. */
    public record Heat(double strong, boolean torch) { }

    private ColdWorld() { }

    public static Heat heat(ServerPlayer player) {
        Level level = player.level();
        Vec3 body = player.position().add(0, player.getBbHeight() / 2, 0);
        boolean torch = !player.isUnderWater()
                && (player.getMainHandItem().is(TORCH_ITEMS) || player.getOffhandItem().is(TORCH_ITEMS));
        double best = player.isOnFire() || player.isInLava() ? 1 : 0;
        double near = ColdConfig.NEAR.get();
        int torchRadius = ColdConfig.TORCH_RADIUS.get();
        int r = Math.max(torchRadius, Math.max(ColdConfig.MAGMA_RADIUS.get(), ColdConfig.FURNACE_RADIUS.get()));
        r = Math.max(r, Math.max(ColdConfig.CAMPFIRE_RADIUS.get(), ColdConfig.LAVA_RADIUS.get()));
        r = Math.max(r, ColdConfig.FIRE_RADIUS.get());

        BlockPos center = BlockPos.containing(body);
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -3, -r), center.offset(r, 3, r))) {
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) continue;
            double distance = body.distanceTo(Vec3.atCenterOf(pos));
            if (!torch && distance <= torchRadius && state.is(TORCH_BLOCKS)) torch = true;
            double strength;
            int radius;
            if (state.getBlock() instanceof CampfireBlock) {
                if (!state.getValue(CampfireBlock.LIT)) continue;
                strength = ColdConfig.CAMPFIRE.get();
                radius = ColdConfig.CAMPFIRE_RADIUS.get();
            } else if (state.getBlock() instanceof AbstractFurnaceBlock) {
                if (!state.getValue(AbstractFurnaceBlock.LIT)) continue;
                strength = ColdConfig.FURNACE.get();
                radius = ColdConfig.FURNACE_RADIUS.get();
            } else if (state.getBlock() instanceof BaseFireBlock) {
                strength = ColdConfig.FIRE.get();
                radius = ColdConfig.FIRE_RADIUS.get();
            } else if (state.getFluidState().is(FluidTags.LAVA) || state.is(Blocks.LAVA_CAULDRON)) {
                strength = ColdConfig.LAVA.get();
                radius = ColdConfig.LAVA_RADIUS.get();
            } else if (state.is(Blocks.MAGMA_BLOCK)) {
                strength = ColdConfig.MAGMA.get();
                radius = ColdConfig.MAGMA_RADIUS.get();
            } else {
                continue;
            }
            best = Math.max(best, ColdModel.heatAt(strength, radius, near, distance));
        }
        return new Heat(best, torch);
    }

    /** Есть ли что-то над позицией (стекло и листья тоже считаются крышей). */
    public static boolean roofed(Level level, BlockPos pos) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > pos.getY() + 1;
    }

    /** Закрытое помещение: по воздуху от головы нельзя добраться до открытого неба. */
    public static boolean sheltered(Level level, BlockPos head) {
        if (!roofed(level, head)) return false;
        int limit = ColdConfig.SHELTER_VOLUME.get();
        Set<BlockPos> seen = new HashSet<>();
        Deque<BlockPos> queue = new ArrayDeque<>();
        seen.add(head);
        queue.add(head);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.poll();
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (seen.contains(next) || !passable(level, next)) continue;
                if (!roofed(level, next)) return false;
                seen.add(next);
                if (seen.size() >= limit) return true; // большой зал или пещера
                queue.add(next);
            }
        }
        return true;
    }

    private static boolean passable(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        Block block = state.getBlock();
        if (block instanceof DoorBlock || block instanceof TrapDoorBlock || block instanceof FenceGateBlock) {
            return state.getValue(BlockStateProperties.OPEN);
        }
        return state.getCollisionShape(level, pos).isEmpty();
    }
}
