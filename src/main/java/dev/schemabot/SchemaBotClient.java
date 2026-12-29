package dev.schemabot;

import dev.schemabot.bot.BuilderBot;
import dev.schemabot.config.Config;
import dev.schemabot.gui.MainScreen;
import dev.schemabot.input.Keys;
import dev.schemabot.render.WorldOverlay;
import dev.schemabot.schematic.SchematicManager;
import dev.schemabot.selection.Selection;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;

public class SchemaBotClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Config.load();
        Keys.register();
        WorldOverlay.register();
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            BuilderBot.reset();
            SchematicManager.unload();
            Selection.clear();
        });
    }

    private void tick(MinecraftClient client) {
        if (client.player == null || client.world == null) return;
        while (Keys.GUI.wasPressed()) client.setScreen(new MainScreen());
        while (Keys.SELECT.wasPressed()) Selection.mark(client);
        while (Keys.UP.wasPressed()) SchematicManager.move(1);
        while (Keys.DOWN.wasPressed()) SchematicManager.move(-1);
        while (Keys.BOT.wasPressed()) BuilderBot.toggle(client);
        BuilderBot.tick(client);
    }

    public static void chat(String message) {
        MinecraftClient client = MinecraftClient.getInstance();
        if (client.player != null) client.player.sendMessage(Text.literal("§b[SchemaBot]§r " + message), false);
    }
}
