package dev.schemabot.gui;

import dev.schemabot.schematic.MaterialList;
import dev.schemabot.schematic.Schematic;
import dev.schemabot.schematic.SchematicManager;
import dev.schemabot.selection.Selection;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

import java.util.Arrays;
import java.util.List;

public class MaterialScreen extends Screen {
    private final Screen parent;
    private List<MaterialList.Entry> entries = List.of();
    private int scroll;

    public MaterialScreen(Screen parent) {
        super(Text.literal("Lista materiałów"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        // zaznaczenie ma pierwszeństwo, inaczej wczytany schematic
        Schematic s = Selection.box() != null
                ? SchematicManager.capture("zaznaczenie", Selection.box()) : SchematicManager.loaded;
        entries = s == null ? List.of() : MaterialList.of(Arrays.asList(s.states()));
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b -> close())
                .dimensions(width / 2 - 50, height - 28, 100, 20).build());
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 12, 0xFFFFFFFF);
        int rows = Math.max(1, (height - 70) / 18);
        for (int i = 0; i < rows && scroll + i < entries.size(); i++) {
            var e = entries.get(scroll + i);
            int y = 30 + i * 18;
            context.drawItem(new ItemStack(e.item()), width / 2 - 100, y);
            int have = client.player.getInventory().count(e.item());
            context.drawTextWithShadow(textRenderer,
                    e.item().getName().getString() + ": " + e.count() + " (masz " + have + ")",
                    width / 2 - 78, y + 4, have >= e.count() ? 0xFF55FF55 : 0xFFFF5555);
        }
    }

    @Override
    public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(Math.max(0, entries.size() - 1), scroll - (int) Math.signum(vertical)));
        return true;
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
