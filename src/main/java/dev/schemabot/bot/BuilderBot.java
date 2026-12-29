package dev.schemabot.bot;

import dev.schemabot.SchemaBotClient;
import dev.schemabot.config.Config;
import dev.schemabot.schematic.MaterialList;
import dev.schemabot.schematic.SchematicManager;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public class BuilderBot {
    public static boolean active;
    private static int wait, clock, stuck, followTicks;
    private static BlockPos target, breaking;
    private static Vec3d driveGoal;
    private static Placement pending;
    private static double bestDistance;
    private static final Map<BlockPos, Integer> attempts = new HashMap<>();
    private static final Set<BlockPos> skipped = new HashSet<>();

    public static void toggle(MinecraftClient client) {
        if (active) { stop(client, "Zatrzymano."); return; }
        if (SchematicManager.loaded == null) { SchemaBotClient.chat("Najpierw wczytaj schematic."); return; }
        skipped.clear();
        attempts.clear();
        active = true;
        retarget(null);
        SchemaBotClient.chat("Start budowania (wersja 2: stawianie w ruchu).");
    }

    public static void stop(MinecraftClient client, String reason) {
        active = false;
        pending = null;
        breaking = null;
        driveGoal = null;
        Movement.stop(client);
        if (client.interactionManager != null) client.interactionManager.cancelBlockBreaking();
        SchemaBotClient.chat(reason);
    }

    /** Zmiana świata lub schematica: czyścimy cały stan. */
    public static void reset() {
        if (active) stop(MinecraftClient.getInstance(), "Zatrzymano.");
        Errors.scaffolds.clear();
        Errors.list = List.of();
        skipped.clear();
        attempts.clear();
        target = null;
    }

    public static void tick(MinecraftClient client) {
        if (SchematicManager.loaded == null) return;
        if (clock++ % 10 == 0) Errors.refresh(client);
        if (!active) return;
        if (client.currentScreen != null) { Movement.stop(client); return; }
        if (!client.player.isAlive()) { stop(client, "Gracz nie żyje, stop."); return; }
        if (driveGoal != null) Movement.drive(client, driveGoal);
        if (wait > 0) { wait--; return; }
        if (pending != null) { finishPlacement(client); return; }
        if (breaking != null) { continueBreaking(client); return; }

        List<BlockPos> todo = todo(client);
        Set<Item> missing = new HashSet<>();
        BlockPos next = null;
        for (BlockPos pos : todo) {
            Item item = SchematicManager.wanted(pos).getBlock().asItem();
            if (Inventory.find(client, item) < 0) { missing.add(item); continue; }
            // lista jest już ułożona po kolei, bierzemy pierwszy możliwy
            if (next == null) next = pos;
        }
        if (next != null) { build(client, next); return; }
        if (!missing.isEmpty()) { stop(client, "Brakuje materiałów: " + missingReport(client)); return; }
        if (Config.INSTANCE.cleanup && clean(client)) return;
        stop(client, skipped.isEmpty() ? "Gotowe!" : "Koniec. Nie udało się obsłużyć " + skipped.size()
                + " pozycji, np. " + skipped.iterator().next().toShortString());
    }

    private static List<BlockPos> todo(MinecraftClient client) {
        var s = SchematicManager.loaded;
        List<BlockPos> out = new ArrayList<>();
        for (int i = 0; i < s.states().length; i++) {
            BlockState wanted = s.states()[i];
            if (MaterialList.cost(wanted) == 0) continue;
            BlockPos pos = SchematicManager.origin.add(s.offset(i));
            if (!skipped.contains(pos) && !Matcher.matches(client.world.getBlockState(pos), wanted)) out.add(pos);
        }
        // warstwa po warstwie, rząd po rzędzie, co drugi rząd w przeciwną stronę
        out.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY)
                .thenComparingInt(BuilderBot::row)
                .thenComparingInt(p -> row(p) % 2 == 0 ? along(p) : -along(p)));
        return out;
    }

    /** Rzędy biegną wzdłuż dłuższego boku schematica. */
    private static boolean rowsAlongZ() {
        return SchematicManager.loaded.sizeZ() >= SchematicManager.loaded.sizeX();
    }

    private static int row(BlockPos p) {
        BlockPos r = p.subtract(SchematicManager.origin);
        return rowsAlongZ() ? r.getX() : r.getZ();
    }

    private static int along(BlockPos p) {
        BlockPos r = p.subtract(SchematicManager.origin);
        return rowsAlongZ() ? r.getZ() : r.getX();
    }

    /** Idzie za budowanym rzędem i stawia bloki w ruchu. true = cel jeszcze za daleko. */
    private static boolean follow(MinecraftClient client, BlockPos pos) {
        Vec3d me = client.player.getPos();
        // tylko gdy stoimy na budowanej warstwie
        if (Math.abs(me.y - (pos.getY() + 1)) > 0.6 || followTicks++ > 60) {
            if (driveGoal != null) Movement.stop(client);
            driveGoal = null;
            return false;
        }
        Direction dir = rowsAlongZ()
                ? (row(pos) % 2 == 0 ? Direction.SOUTH : Direction.NORTH)
                : (row(pos) % 2 == 0 ? Direction.EAST : Direction.WEST);
        driveGoal = Vec3d.ofCenter(pos.offset(dir.getOpposite())).add(0, 0.5, 0);
        Movement.drive(client, driveGoal);
        return Math.hypot(pos.getX() + 0.5 - me.x, pos.getZ() + 0.5 - me.z) > 2.2;
    }

    private static String missingReport(MinecraftClient client) {
        List<BlockState> states = todo(client).stream().map(SchematicManager::wanted).toList();
        StringJoiner out = new StringJoiner(", ");
        for (var e : MaterialList.of(states)) {
            int have = client.player.getInventory().count(e.item());
            if (have < e.count()) out.add(e.item().getName().getString() + " x" + (e.count() - have));
        }
        return out.toString();
    }

    private static void retarget(BlockPos pos) {
        target = pos;
        stuck = 0;
        followTicks = 0;
        bestDistance = Double.MAX_VALUE;
    }

    private static void skip(BlockPos pos, String why) {
        skipped.add(pos);
        SchemaBotClient.chat("Pomijam " + pos.toShortString() + ": " + why);
        retarget(null);
    }

    private static void build(MinecraftClient client, BlockPos pos) {
        if (!pos.equals(target)) retarget(pos);
        BlockState wanted = SchematicManager.wanted(pos);
        BlockState now = client.world.getBlockState(pos);
        boolean slabStep = now.getBlock() == wanted.getBlock() && wanted.contains(net.minecraft.state.property.Properties.SLAB_TYPE)
                && wanted.get(net.minecraft.state.property.Properties.SLAB_TYPE) == net.minecraft.block.enums.SlabType.DOUBLE;
        if (!now.isReplaceable() && !slabStep) {
            if (Config.INSTANCE.cleanup) startBreaking(client, pos);
            else skip(pos, "zajęte przez inny blok");
            return;
        }
        if (standsIn(client, pos)) { escape(client, pos); return; }
        if (follow(client, pos)) return;

        Item item = wanted.getBlock().asItem();
        int slot = Inventory.find(client, item);
        if (!Inventory.hold(client, slot)) { wait = 4; return; }
        Placement p = Placement.find(client, pos, wanted, client.player.getInventory().getStack(slot));
        if (p != null) {
            if (attempts.merge(pos, 1, Integer::sum) > 4) { skip(pos, "blok nie chce się poprawnie postawić"); return; }
            aim(client, p);
            return;
        }
        // brak oparcia: stawiamy rusztowanie od dołu
        if (Config.INSTANCE.scaffolding && hasNoSupport(client, pos)) {
            BlockPos base = pos.down();
            for (int i = 0; i < 16 && hasNoSupport(client, base); i++) base = base.down();
            if (!hasNoSupport(client, base)) { placeScaffold(client, base, pos); return; }
        }
        approach(client, pos);
    }

    private static boolean hasNoSupport(MinecraftClient client, BlockPos pos) {
        for (Direction d : Direction.values())
            if (!client.world.getBlockState(pos.offset(d)).isReplaceable()) return false;
        return true;
    }

    private static void placeScaffold(MinecraftClient client, BlockPos pos, BlockPos goal) {
        Item item = Inventory.scaffoldItem(client);
        if (item == null) { stop(client, "Brakuje bloków na rusztowanie (ziemia, bruk, netherrack lub kamień)."); return; }
        if (standsIn(client, pos)) { escape(client, pos); return; }
        int slot = Inventory.find(client, item);
        if (!Inventory.hold(client, slot)) { wait = 4; return; }
        BlockState state = net.minecraft.block.Block.getBlockFromItem(item).getDefaultState();
        Placement p = Placement.find(client, pos, state, client.player.getInventory().getStack(slot));
        if (p == null) { approach(client, pos.equals(client.player.getBlockPos().down()) ? goal : pos); return; }
        Errors.scaffolds.add(pos.toImmutable());
        aim(client, p);
    }

    private static void aim(MinecraftClient client, Placement p) {
        if (driveGoal == null) Movement.stop(client);
        client.options.sneakKey.setPressed(true);
        client.player.setYaw(p.yaw());
        client.player.setPitch(p.pitch());
        pending = p;
        stuck = 0;
        wait = 1; // serwer musi dostać obrót i kucanie przed kliknięciem
    }

    private static void finishPlacement(MinecraftClient client) {
        client.player.setYaw(pending.yaw());
        client.player.setPitch(pending.pitch());
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND, pending.hit());
        client.player.swingHand(Hand.MAIN_HAND);
        if (driveGoal == null) client.options.sneakKey.setPressed(false);
        pending = null;
        wait = Math.max(1, Config.INSTANCE.delayTicks);
    }

    private static boolean standsIn(MinecraftClient client, BlockPos pos) {
        return client.player.getBoundingBox().intersects(new Box(pos));
    }

    private static void escape(MinecraftClient client, BlockPos pos) {
        // pod nogami: podskocz i postaw; z boku: odsuń się
        if (client.player.getBlockY() == pos.getY() && Config.INSTANCE.scaffolding) {
            client.options.forwardKey.setPressed(false);
            client.options.jumpKey.setPressed(true);
        } else {
            Vec3d away = client.player.getPos().subtract(Vec3d.ofCenter(pos));
            if (away.horizontalLengthSquared() < 0.01) away = new Vec3d(1, 0, 0);
            Movement.walkTowards(client, client.player.getPos().add(away.x * 4, 0, away.z * 4));
        }
        if (++stuck > 100) skip(pos, "nie mogę się odsunąć");
    }

    /** Idź w stronę celu; jeśli jest za wysoko, buduj słup pod sobą. */
    private static void approach(MinecraftClient client, BlockPos pos) {
        Vec3d center = Vec3d.ofCenter(pos);
        Vec3d me = client.player.getPos();
        double horizontal = Math.hypot(center.x - me.x, center.z - me.z);
        double distance = client.player.getEyePos().distanceTo(center);
        if (distance < bestDistance - 0.25) { bestDistance = distance; stuck = 0; }
        else if (++stuck > 160) { skip(pos, "nie mogę dojść"); Movement.stop(client); return; }

        if (horizontal > 2.5) { Movement.walkTowards(client, center); return; }
        if (pos.getY() > me.y + 2 && Config.INSTANCE.scaffolding) { pillar(client); return; }
        // za blisko lub zły kąt: obejdź blok z innej strony
        double angle = (clock / 20) * Math.PI / 2;
        Movement.walkTowards(client, center.add(Math.cos(angle) * 3, 0, Math.sin(angle) * 3));
    }

    private static void pillar(MinecraftClient client) {
        client.options.forwardKey.setPressed(false);
        client.options.sneakKey.setPressed(false);
        client.options.jumpKey.setPressed(true);
        BlockPos below = client.player.getBlockPos().down();
        if (!client.world.getBlockState(below).isReplaceable()) return;
        Item item = Inventory.scaffoldItem(client);
        if (item == null) { stop(client, "Brakuje bloków na rusztowanie."); return; }
        if (!Inventory.hold(client, Inventory.find(client, item))) return;
        BlockPos support = below.down();
        if (client.world.getBlockState(support).isReplaceable()) return;
        client.player.setPitch(90);
        Vec3d point = Vec3d.ofCenter(support).add(0, 0.5, 0);
        client.interactionManager.interactBlock(client.player, Hand.MAIN_HAND,
                new BlockHitResult(point, Direction.UP, support, false));
        client.player.swingHand(Hand.MAIN_HAND);
        Errors.scaffolds.add(below.toImmutable());
        stuck = 0;
    }

    /** Sprzątanie od góry do dołu. */
    private static boolean clean(MinecraftClient client) {
        Errors.refresh(client);
        BlockPos next = Errors.list.stream()
                .filter(p -> !skipped.contains(p))
                .min(Comparator.<BlockPos>comparingInt(p -> -p.getY())
                        .thenComparingDouble(p -> client.player.getPos().squaredDistanceTo(Vec3d.ofCenter(p))))
                .orElse(null);
        if (next == null) return false;
        driveGoal = null;
        if (!next.equals(target)) retarget(next);
        startBreaking(client, next);
        return true;
    }

    private static void startBreaking(MinecraftClient client, BlockPos pos) {
        BlockState state = client.world.getBlockState(pos);
        // skrzyń i innych pojemników nie niszczymy, żeby nie zgubić zawartości
        if (state.hasBlockEntity() || state.getHardness(client.world, pos) < 0) { skip(pos, "nie niszczę tego bloku"); return; }
        if (client.player.getEyePos().distanceTo(Vec3d.ofCenter(pos)) > client.player.getBlockInteractionRange() - 0.3) {
            approach(client, pos);
            return;
        }
        Movement.stop(client);
        Inventory.holdBestTool(client, state);
        breaking = pos;
        stuck = 0;
    }

    private static void continueBreaking(MinecraftClient client) {
        if (client.world.getBlockState(breaking).isAir()) {
            Errors.scaffolds.remove(breaking);
            breaking = null;
            wait = Config.INSTANCE.delayTicks;
            return;
        }
        if (++stuck > 600) { skip(breaking, "nie da się zniszczyć"); breaking = null; return; }
        Vec3d center = Vec3d.ofCenter(breaking);
        Placement p = Placement.look(client.player.getEyePos(), center, null);
        client.player.setYaw(p.yaw());
        client.player.setPitch(p.pitch());
        Vec3d d = client.player.getEyePos().subtract(center);
        client.interactionManager.updateBlockBreakingProgress(breaking, Direction.getFacing(d.x, d.y, d.z));
        client.player.swingHand(Hand.MAIN_HAND);
    }
}
