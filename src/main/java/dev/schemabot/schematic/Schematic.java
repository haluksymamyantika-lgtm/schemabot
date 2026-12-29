package dev.schemabot.schematic;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;

/** Niezmienny blok danych: stany w kolejności y, z, x. */
public record Schematic(String name, int sizeX, int sizeY, int sizeZ, BlockState[] states) {
    public BlockState get(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= sizeX || y >= sizeY || z >= sizeZ) return Blocks.AIR.getDefaultState();
        return states[(y * sizeZ + z) * sizeX + x];
    }

    public BlockPos offset(int index) {
        return new BlockPos(index % sizeX, index / (sizeX * sizeZ), (index / sizeX) % sizeZ);
    }
}
