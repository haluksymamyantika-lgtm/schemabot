package dev.schemabot.gui;

import dev.schemabot.input.Keys;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

public class KeybindScreen extends Screen {
    private final Screen parent;
    private KeyBinding waiting;

    public KeybindScreen(Screen parent) {
        super(Text.literal("Klawisze (ESC anuluje, DELETE usuwa)"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int y = 36;
        for (KeyBinding key : Keys.all()) {
            Text label = Text.translatable(key.getTranslationKey()).append(": ")
                    .append(waiting == key ? Text.literal("> naciśnij <") : key.getBoundKeyLocalizedText());
            addDrawableChild(ButtonWidget.builder(label, b -> { waiting = key; clearAndInit(); })
                    .dimensions(width / 2 - 110, y, 220, 20).build());
            y += 24;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("Wróć"), b -> close())
                .dimensions(width / 2 - 50, y + 8, 100, 20).build());
    }

    private void bind(InputUtil.Key key) {
        waiting.setBoundKey(key);
        waiting = null;
        KeyBinding.updateKeysByCode();
        client.options.write();
        clearAndInit();
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (waiting == null) return super.keyPressed(keyCode, scanCode, modifiers);
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) { waiting = null; clearAndInit(); }
        else bind(keyCode == GLFW.GLFW_KEY_DELETE ? InputUtil.UNKNOWN_KEY : InputUtil.fromKeyCode(keyCode, scanCode));
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (waiting == null) return super.mouseClicked(x, y, button);
        bind(InputUtil.Type.MOUSE.createFromCode(button));
        return true;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredTextWithShadow(textRenderer, title, width / 2, 16, 0xFFFFFFFF);
    }

    @Override
    public void close() {
        client.setScreen(parent);
    }
}
