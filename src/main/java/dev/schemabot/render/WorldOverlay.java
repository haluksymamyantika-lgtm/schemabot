package dev.schemabot.render;

import dev.schemabot.bot.Errors;
import dev.schemabot.schematic.SchematicManager;
import dev.schemabot.selection.Selection;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.VertexRendering;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.BlockBox;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

public class WorldOverlay {
    public static void register() {
        WorldRenderEvents.AFTER_TRANSLUCENT.register(WorldOverlay::render);
    }

    private static void render(WorldRenderContext context) {
        MinecraftClient client = MinecraftClient.getInstance();
        MatrixStack matrices = context.matrixStack();
        if (matrices == null || client.world == null) return;
        Vec3d cam = context.camera().getPos();
        VertexConsumerProvider.Immediate buffers = client.getBufferBuilders().getEntityVertexConsumers();
        matrices.push();
        matrices.translate(-cam.x, -cam.y, -cam.z);

        // warstwy rysujemy po kolei: najpierw wypełnienia, potem linie
        VertexConsumer fill = buffers.getBuffer(RenderLayer.getDebugFilledBox());
        BlockBox sel = Selection.box();
        if (sel != null) VertexRendering.drawFilledBox(matrices, fill,
                sel.getMinX() - 0.002, sel.getMinY() - 0.002, sel.getMinZ() - 0.002,
                sel.getMaxX() + 1.002, sel.getMaxY() + 1.002, sel.getMaxZ() + 1.002, 0.2f, 0.4f, 1f, 0.15f);
        hologram(client, matrices, fill, cam);
        buffers.draw(RenderLayer.getDebugFilledBox());

        VertexConsumer lines = buffers.getBuffer(RenderLayer.getLines());
        if (sel != null) VertexRendering.drawBox(matrices, lines,
                sel.getMinX(), sel.getMinY(), sel.getMinZ(),
                sel.getMaxX() + 1, sel.getMaxY() + 1, sel.getMaxZ() + 1, 0.2f, 0.5f, 1f, 1f);
        if (Selection.pos1 != null && sel == null) outline(matrices, lines, Selection.pos1, 0.2f, 0.5f, 1f);
        if (SchematicManager.loaded != null) {
            BlockPos o = SchematicManager.origin;
            var s = SchematicManager.loaded;
            VertexRendering.drawBox(matrices, lines, o.getX(), o.getY(), o.getZ(),
                    o.getX() + s.sizeX(), o.getY() + s.sizeY(), o.getZ() + s.sizeZ(), 1f, 1f, 1f, 0.8f);
            for (BlockPos pos : Errors.list)
                if (pos.getSquaredDistance(cam) < 64 * 64) outline(matrices, lines, pos, 1f, 0.1f, 0.1f);
        }
        buffers.draw(RenderLayer.getLines());
        matrices.pop();
    }

    /** Hologram: półprzezroczyste kostki w kolorze mapowym bloku. */
    private static void hologram(MinecraftClient client, MatrixStack matrices, VertexConsumer fill, Vec3d cam) {
        var s = SchematicManager.loaded;
        if (s == null) return;
        int drawn = 0;
        for (int i = 0; i < s.states().length && drawn < 8000; i++) {
            BlockState wanted = s.states()[i];
            if (wanted.isAir()) continue;
            BlockPos pos = SchematicManager.origin.add(s.offset(i));
            if (pos.getSquaredDistance(cam) > 48 * 48 || !client.world.getBlockState(pos).isReplaceable()) continue;
            int c = wanted.getMapColor(client.world, pos).color;
            if (c == 0) c = 0xCCEEFF;
            VertexRendering.drawFilledBox(matrices, fill,
                    pos.getX() + 0.1, pos.getY() + 0.1, pos.getZ() + 0.1,
                    pos.getX() + 0.9, pos.getY() + 0.9, pos.getZ() + 0.9,
                    (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f, 0.4f);
            drawn++;
        }
    }

    private static void outline(MatrixStack m, VertexConsumer lines, BlockPos p, float r, float g, float b) {
        VertexRendering.drawBox(m, lines, p.getX() - 0.003, p.getY() - 0.003, p.getZ() - 0.003,
                p.getX() + 1.003, p.getY() + 1.003, p.getZ() + 1.003, r, g, b, 1f);
    }
}
