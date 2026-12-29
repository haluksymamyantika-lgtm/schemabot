package dev.schemabot.schematic;

import dev.schemabot.SchemaBotClient;
import dev.schemabot.bot.BuilderBot;
import dev.schemabot.config.Config;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.nbt.*;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

public class SchematicManager {
    private static final int MAX_VOLUME = 500_000;
    public static Schematic loaded;
    public static BlockPos origin;

    private static Path dir() throws IOException {
        return Files.createDirectories(Config.dir().resolve("schematics"));
    }

    /** Odczyt zaznaczonego obszaru ze świata (tylko załadowane chunki). */
    public static Schematic capture(String name, BlockBox box) {
        MinecraftClient client = MinecraftClient.getInstance();
        int sx = box.getBlockCountX(), sy = box.getBlockCountY(), sz = box.getBlockCountZ();
        if ((long) sx * sy * sz > MAX_VOLUME) return null;
        BlockState[] states = new BlockState[sx * sy * sz];
        int i = 0;
        for (int y = 0; y < sy; y++)
            for (int z = 0; z < sz; z++)
                for (int x = 0; x < sx; x++)
                    states[i++] = client.world.getBlockState(
                            new BlockPos(box.getMinX() + x, box.getMinY() + y, box.getMinZ() + z));
        return new Schematic(name, sx, sy, sz, states);
    }

    public static void save(String rawName, BlockBox box) {
        if (box == null) { SchemaBotClient.chat("Najpierw zaznacz Poz 1 i Poz 2."); return; }
        String name = rawName.replaceAll("[^\\p{L}\\p{N}_-]", "_");
        if (name.isBlank()) name = "schemat";
        Schematic s = capture(name, box);
        if (s == null) { SchemaBotClient.chat("Obszar jest za duży (limit " + MAX_VOLUME + ")."); return; }

        Map<BlockState, Integer> palette = new LinkedHashMap<>();
        int[] data = new int[s.states().length];
        for (int i = 0; i < data.length; i++)
            data[i] = palette.computeIfAbsent(s.states()[i], k -> palette.size());

        NbtList list = new NbtList();
        palette.keySet().forEach(state -> list.add(NbtHelper.fromBlockState(state)));
        NbtCompound root = new NbtCompound();
        root.putInt("x", s.sizeX());
        root.putInt("y", s.sizeY());
        root.putInt("z", s.sizeZ());
        root.put("palette", list);
        root.putIntArray("data", data);
        try {
            NbtIo.writeCompressed(root, dir().resolve(name + ".nbt"));
            SchemaBotClient.chat("Zapisano: " + name);
        } catch (IOException e) {
            SchemaBotClient.chat("Błąd zapisu: " + e.getMessage());
        }
    }

    public static List<String> list() {
        try (Stream<Path> files = Files.list(dir())) {
            return files.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".nbt"))
                    .map(n -> n.substring(0, n.length() - 4))
                    .sorted().toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    public static void load(String name) {
        MinecraftClient client = MinecraftClient.getInstance();
        try {
            NbtCompound root = NbtIo.readCompressed(dir().resolve(name + ".nbt"), NbtSizeTracker.ofUnlimitedBytes());
            NbtList list = root.getList("palette", NbtElement.COMPOUND_TYPE);
            var blocks = client.world.getRegistryManager().getOrThrow(RegistryKeys.BLOCK);
            BlockState[] palette = new BlockState[list.size()];
            for (int i = 0; i < palette.length; i++) palette[i] = NbtHelper.toBlockState(blocks, list.getCompound(i));
            int x = root.getInt("x"), y = root.getInt("y"), z = root.getInt("z");
            int[] data = root.getIntArray("data");
            if (x <= 0 || y <= 0 || z <= 0 || (long) x * y * z > MAX_VOLUME || data.length != x * y * z)
                throw new IOException("uszkodzony plik");
            BlockState[] states = new BlockState[data.length];
            for (int i = 0; i < data.length; i++) states[i] = palette[data[i]];
            BuilderBot.reset();
            loaded = new Schematic(name, x, y, z, states);
            origin = client.player.getBlockPos();
            SchemaBotClient.chat("Wczytano " + name + " od Twojej pozycji (w stronę +X i +Z).");
        } catch (IOException | RuntimeException e) {
            SchemaBotClient.chat("Nie można wczytać: " + e.getMessage());
        }
    }

    public static void unload() {
        BuilderBot.reset();
        loaded = null;
        origin = null;
    }

    public static void move(int dy) {
        if (loaded == null) return;
        BuilderBot.reset();
        origin = origin.up(dy);
        SchemaBotClient.chat("Wysokość schematica: Y=" + origin.getY());
    }

    public static BlockState wanted(BlockPos pos) {
        BlockPos r = pos.subtract(origin);
        return loaded.get(r.getX(), r.getY(), r.getZ());
    }

    public static boolean inside(BlockPos pos) {
        BlockPos r = pos.subtract(origin);
        return r.getX() >= 0 && r.getY() >= 0 && r.getZ() >= 0
                && r.getX() < loaded.sizeX() && r.getY() < loaded.sizeY() && r.getZ() < loaded.sizeZ();
    }
}
