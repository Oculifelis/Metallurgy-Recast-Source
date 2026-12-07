package it.hurts.metallurgy_reforged.client;

import it.hurts.metallurgy_reforged.effect.VersionBridge;
import it.hurts.metallurgy_reforged.material.Materials;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;

/** Reuse the last scan while stationary and resolve each block's item tags once per scan. */
final class OreDetectorScan {
    private ClientLevel level;
    private BlockPos origin;
    private List<String> metals = List.of();
    private List<DetectorDisplay.Ore> ores = List.of();
    private int detected;
    private long nextScan;

    void clear() {
        level = null;
        origin = null;
        metals = List.of();
        ores = List.of();
        detected = 0;
    }

    boolean lit(int index) {
        return (detected & (1 << index)) != 0;
    }

    List<DetectorDisplay.Ore> ores() {
        return ores;
    }

    void update(ClientLevel currentLevel, BlockPos center, List<String> program, long tick) {
        if (currentLevel == level && center.equals(origin) && program.equals(metals) && tick < nextScan) return;
        level = currentLevel;
        origin = center.immutable();
        metals = List.copyOf(program);
        nextScan = tick + 5;
        detected = 0;
        var found = new ArrayList<DetectorDisplay.Ore>();
        var matches = new IdentityHashMap<Block, Integer>();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-8,-8,-8), center.offset(8,8,8))) {
            if (!level.hasChunkAt(pos)) continue;
            Block block = level.getBlockState(pos).getBlock();
            int mask = matches.computeIfAbsent(block, this::matchingSlots);
            if (mask == 0) continue;
            detected |= mask;
            String metal = metals.get(Integer.numberOfTrailingZeros(mask));
            found.add(new DetectorDisplay.Ore(pos.immutable(), Materials.BY_NAME.get(metal).color()));
        }
        ores = List.copyOf(found);
    }

    private int matchingSlots(Block block) {
        String id = BuiltInRegistries.BLOCK.getKey(block).toString();
        ItemStack stack = new ItemStack(block);
        int mask = 0;
        for (int i = 0; i < metals.size(); i++) {
            String metal = metals.get(i);
            if (Materials.isOre(id, metal) || VersionBridge.itemTag(stack, "ores/" + metal)) mask |= 1 << i;
        }
        return mask;
    }
}
