package dev.schemabot.bot;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/** Proste chodzenie: w linii prostej, ze skakaniem na przeszkodach. */
public class Movement {
    public static void walkTowards(MinecraftClient client, Vec3d goal) {
        Vec3d pos = client.player.getPos();
        float yaw = (float) Math.toDegrees(Math.atan2(goal.z - pos.z, goal.x - pos.x)) - 90f;
        client.player.setYaw(yaw);
        client.player.setPitch(20);
        // nie schodź z krawędzi większej niż 3 bloki (kucanie zatrzymuje na brzegu)
        BlockPos ahead = BlockPos.ofFloored(pos.add(Vec3d.fromPolar(0, yaw).multiply(0.8)));
        boolean drop = client.player.isOnGround();
        for (int i = 1; i <= 3 && drop; i++)
            drop = client.world.getBlockState(ahead.down(i)).getCollisionShape(client.world, ahead.down(i)).isEmpty();
        client.options.sneakKey.setPressed(drop);
        client.options.forwardKey.setPressed(true);
        client.options.jumpKey.setPressed(client.player.horizontalCollision);
    }

    /** Kucając idzie do celu klawiszami WSAD, niezależnie od tego, gdzie patrzy. */
    public static void drive(MinecraftClient client, Vec3d goal) {
        Vec3d d = goal.subtract(client.player.getPos());
        double yaw = Math.toRadians(client.player.getYaw());
        double ahead = -Math.sin(yaw) * d.x + Math.cos(yaw) * d.z;
        double left = Math.cos(yaw) * d.x + Math.sin(yaw) * d.z;
        client.options.sneakKey.setPressed(true);
        client.options.jumpKey.setPressed(false);
        client.options.forwardKey.setPressed(ahead > 0.3);
        client.options.backKey.setPressed(ahead < -0.3);
        client.options.leftKey.setPressed(left > 0.3);
        client.options.rightKey.setPressed(left < -0.3);
    }

    public static void stop(MinecraftClient client) {
        client.options.backKey.setPressed(false);
        client.options.leftKey.setPressed(false);
        client.options.rightKey.setPressed(false);
        client.options.forwardKey.setPressed(false);
        client.options.jumpKey.setPressed(false);
        client.options.sneakKey.setPressed(false);
    }
}
