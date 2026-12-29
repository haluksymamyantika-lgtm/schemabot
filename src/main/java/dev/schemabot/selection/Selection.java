package dev.schemabot.selection;

import dev.schemabot.SchemaBotClient;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;

public class Selection {
    public static BlockPos pos1, pos2;

    public static void mark(MinecraftClient client) {
        BlockPos pos = client.crosshairTarget instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                ? hit.getBlockPos() : client.player.getBlockPos();
        if (pos1 == null || pos2 != null) {
            pos1 = pos.toImmutable();
            pos2 = null;
            SchemaBotClient.chat("Poz 1: " + pos1.toShortString());
        } else {
            pos2 = pos.toImmutable();
            SchemaBotClient.chat("Poz 2: " + pos2.toShortString());
        }
    }

    public static BlockBox box() {
        return pos1 == null || pos2 == null ? null : BlockBox.create(pos1, pos2);
    }

    public static void clear() {
        pos1 = pos2 = null;
    }
}
