package dev.schemabot.bot;

import dev.schemabot.schematic.SchematicManager;
import net.minecraft.block.BlockState;
import net.minecraft.block.enums.SlabType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/** Bloki złe, zbędne i rusztowania (na czerwono, do usunięcia). */
public class Errors {
    public static final Set<BlockPos> scaffolds = new HashSet<>();
    public static List<BlockPos> list = List.of();

    public static void refresh(MinecraftClient client) {
        List<BlockPos> out = new ArrayList<>();
        var s = SchematicManager.loaded;
        if (s != null) {
            for (int i = 0; i < s.states().length; i++) {
                BlockPos pos = SchematicManager.origin.add(s.offset(i));
                BlockState now = client.world.getBlockState(pos);
                BlockState wanted = s.states()[i];
                // płyny nie są obsługiwane
                if (now.isAir() || !now.getFluidState().isEmpty() && now.isReplaceable()) continue;
                boolean halfSlab = now.getBlock() == wanted.getBlock() && wanted.contains(Properties.SLAB_TYPE)
                        && wanted.get(Properties.SLAB_TYPE) == SlabType.DOUBLE;
                if (!halfSlab && !Matcher.matches(now, wanted)) out.add(pos);
            }
            for (BlockPos pos : scaffolds)
                if (!SchematicManager.inside(pos) && !client.world.getBlockState(pos).isAir()) out.add(pos);
        }
        list = out;
    }
}
