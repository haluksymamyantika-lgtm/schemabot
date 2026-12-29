package dev.schemabot.schematic;

import net.minecraft.block.BlockState;
import net.minecraft.block.enums.BedPart;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.block.enums.SlabType;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.state.property.Properties;

import java.util.*;

public class MaterialList {
    public record Entry(Item item, int count) {}

    /** Ile przedmiotów zużywa dany stan bloku (0 = druga połówka lub brak przedmiotu). */
    public static int cost(BlockState s) {
        if (s.isAir() || s.getBlock().asItem() == Items.AIR) return 0;
        if (s.contains(Properties.DOUBLE_BLOCK_HALF) && s.get(Properties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER) return 0;
        if (s.contains(Properties.BED_PART) && s.get(Properties.BED_PART) == BedPart.HEAD) return 0;
        if (s.contains(Properties.SLAB_TYPE) && s.get(Properties.SLAB_TYPE) == SlabType.DOUBLE) return 2;
        return 1;
    }

    public static List<Entry> of(Iterable<BlockState> states) {
        Map<Item, Integer> counts = new HashMap<>();
        for (BlockState s : states) {
            int c = cost(s);
            if (c > 0) counts.merge(s.getBlock().asItem(), c, Integer::sum);
        }
        return counts.entrySet().stream()
                .map(e -> new Entry(e.getKey(), e.getValue()))
                .sorted(Comparator.comparingInt(Entry::count).reversed())
                .toList();
    }
}
