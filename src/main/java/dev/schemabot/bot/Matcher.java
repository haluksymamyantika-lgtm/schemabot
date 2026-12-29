package dev.schemabot.bot;

import net.minecraft.block.BlockState;
import net.minecraft.state.property.Properties;
import net.minecraft.state.property.Property;

import java.util.List;

public class Matcher {
    // Tylko właściwości zależne od sposobu postawienia; reszta (połączenia płotów itp.) wynika z sąsiadów.
    private static final List<Property<?>> CHECKED = List.of(
            Properties.FACING, Properties.HORIZONTAL_FACING, Properties.AXIS, Properties.HORIZONTAL_AXIS,
            Properties.SLAB_TYPE, Properties.BLOCK_HALF, Properties.BLOCK_FACE);

    public static boolean matches(BlockState current, BlockState wanted) {
        if (wanted.isAir()) return current.isAir();
        if (current.getBlock() != wanted.getBlock()) return false;
        for (Property<?> p : CHECKED)
            if (wanted.contains(p) && !current.get(p).equals(wanted.get(p))) return false;
        return true;
    }
}
