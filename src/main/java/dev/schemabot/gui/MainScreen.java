package dev.schemabot.gui;

import dev.schemabot.bot.BuilderBot;
import dev.schemabot.config.Config;
import dev.schemabot.schematic.SchematicManager;
import dev.schemabot.selection.Selection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.util.List;

public class MainScreen extends Screen {
    private TextFieldWidget name;
    private int page;

    public MainScreen() {
        super(Text.literal("SchemaBot"));
    }

    @Override
    protected void init() {
        int left = width / 2 - 155, right = width / 2 + 5;
        String typed = name == null ? "schemat" : name.getText();
        name = new TextFieldWidget(textRenderer, left, 30, 150, 20, Text.literal("Nazwa"));
        name.setText(typed);
        addDrawableChild(name);
        button("Zapisz zaznaczenie", left, 54, 150, () -> {
            SchematicManager.save(name.getText(), Selection.box());
            clearAndInit();
        });

        List<String> files = SchematicManager.list();
        int pages = Math.max(1, (files.size() + 4) / 5);
        page = Math.floorMod(page, pages);
        for (int i = 0; i < 5 && page * 5 + i < files.size(); i++) {
            String file = files.get(page * 5 + i);
            button("Wczytaj: " + file, left, 82 + i * 22, 150, () -> { SchematicManager.load(file); close(); });
        }
        if (pages > 1) button("Strona " + (page + 1) + "/" + pages, left, 194, 150, () -> { page++; clearAndInit(); });

        button(BuilderBot.active ? "Bot: STOP" : "Bot: START", right, 30, 150, () -> { close(); BuilderBot.toggle(client); });
        button("Lista materiałów", right, 54, 150, () -> client.setScreen(new MaterialScreen(this)));
        button("Klawisze", right, 78, 150, () -> client.setScreen(new KeybindScreen(this)));
        button("Sprzątanie: " + onOff(Config.INSTANCE.cleanup), right, 102, 150, () -> {
            Config.INSTANCE.cleanup = !Config.INSTANCE.cleanup;
            Config.save();
            clearAndInit();
        });
        button("Rusztowania: " + onOff(Config.INSTANCE.scaffolding), right, 126, 150, () -> {
            Config.INSTANCE.scaffolding = !Config.INSTANCE.scaffolding;
            Config.save();
            clearAndInit();
        });
        button("Opóźnienie: " + Config.INSTANCE.delayTicks + " t", right, 150, 150, () -> {
            Config.INSTANCE.delayTicks = Config.INSTANCE.delayTicks % 10 + 1;
            Config.save();
            clearAndInit();
        });
        button("Usuń hologram", right, 174, 150, SchematicManager::unload);
        button("Wyczyść zaznaczenie", right, 198, 150, Selection::clear);
    }

    private static String onOff(boolean value) {
        return value ? "TAK" : "NIE";
    }

    private void button(String label, int x, int y, int w, Runnable action) {
        addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> action.run()).dimensions(x, y, w, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFFFF);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
