package dev.schemabot.bot;

import net.minecraft.block.*;
import net.minecraft.block.enums.SlabType;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.BlockItem;
import net.minecraft.item.ItemPlacementContext;
import net.minecraft.item.ItemStack;
import net.minecraft.state.property.Properties;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Szuka kliknięcia i obrotu gracza, które dadzą żądany stan bloku. */
public record Placement(BlockHitResult hit, float yaw, float pitch) {

    public static Placement find(MinecraftClient client, BlockPos target, BlockState wanted, ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item)) return null;
        ClientPlayerEntity player = client.player;
        Vec3d eye = player.getEyePos();
        double reach = player.getBlockInteractionRange() - 0.2;
        BlockState current = client.world.getBlockState(target);

        // druga połówka płyty
        if (current.getBlock() == wanted.getBlock() && wanted.contains(Properties.SLAB_TYPE)
                && wanted.get(Properties.SLAB_TYPE) == SlabType.DOUBLE) {
            Direction side = current.get(Properties.SLAB_TYPE) == SlabType.BOTTOM ? Direction.UP : Direction.DOWN;
            Vec3d point = Vec3d.ofCenter(target);
            if (eye.distanceTo(point) > reach) return null;
            return look(eye, point, new BlockHitResult(point, side, target, false));
        }
        if (!current.isReplaceable()) return null;

        float oldYaw = player.getYaw(), oldPitch = player.getPitch();
        try {
            for (Direction dir : Direction.values()) {
                BlockPos support = target.offset(dir);
                BlockState s = client.world.getBlockState(support);
                if (s.isReplaceable() || isInteractive(s)) continue;
                Direction side = dir.getOpposite();
                // trzy punkty na ścianie: środek, dół i góra (dla schodów i płyt)
                for (double dy : new double[]{0, -0.25, 0.25}) {
                    Vec3d point = Vec3d.ofCenter(support).add(Vec3d.of(side.getVector()).multiply(0.5));
                    if (side.getAxis().isHorizontal()) point = point.add(0, dy, 0);
                    if (eye.distanceTo(point) > reach) continue;
                    BlockHitResult hit = new BlockHitResult(point, side, support, false);
                    Placement natural = look(eye, point, hit);
                    float[][] looks = {{natural.yaw, natural.pitch}, {0, natural.pitch}, {90, natural.pitch},
                            {180, natural.pitch}, {-90, natural.pitch}, {natural.yaw, 89}, {natural.yaw, -89}};
                    for (float[] l : looks) {
                        player.setYaw(l[0]);
                        player.setPitch(l[1]);
                        ItemPlacementContext ctx = new ItemPlacementContext(player, Hand.MAIN_HAND, stack, hit);
                        if (!ctx.canPlace() || !ctx.getBlockPos().equals(target)) continue;
                        BlockState result = item.getBlock().getPlacementState(ctx);
                        if (result == null || !result.canPlaceAt(client.world, target)) continue;
                        boolean firstSlab = wanted.contains(Properties.SLAB_TYPE)
                                && wanted.get(Properties.SLAB_TYPE) == SlabType.DOUBLE && result.getBlock() == wanted.getBlock();
                        if (firstSlab || Matcher.matches(result, wanted)) return new Placement(hit, l[0], l[1]);
                    }
                }
            }
            return null;
        } finally {
            player.setYaw(oldYaw);
            player.setPitch(oldPitch);
        }
    }

    public static Placement look(Vec3d eye, Vec3d point, BlockHitResult hit) {
        Vec3d d = point.subtract(eye);
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        return new Placement(hit, MathHelper.wrapDegrees(yaw), pitch);
    }

    private static boolean isInteractive(BlockState s) {
        Block b = s.getBlock();
        return s.hasBlockEntity() || b instanceof DoorBlock || b instanceof TrapdoorBlock
                || b instanceof FenceGateBlock || b instanceof ButtonBlock || b instanceof LeverBlock
                || b instanceof BedBlock || b instanceof CraftingTableBlock || b instanceof AnvilBlock;
    }
}
