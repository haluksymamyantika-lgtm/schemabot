package dev.schemabot.input;

import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.List;

public class Keys {
    public static KeyBinding GUI, SELECT, UP, DOWN, BOT;

    public static void register() {
        GUI = key("gui", GLFW.GLFW_KEY_U);
        SELECT = key("select", GLFW.GLFW_KEY_I);
        UP = key("up", GLFW.GLFW_KEY_HOME);
        DOWN = key("down", GLFW.GLFW_KEY_END);
        BOT = key("bot", GLFW.GLFW_KEY_Y);
    }

    private static KeyBinding key(String id, int code) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.schemabot." + id, InputUtil.Type.KEYSYM, code, "category.schemabot"));
    }

    public static List<KeyBinding> all() {
        return List.of(GUI, SELECT, UP, DOWN, BOT);
    }
}
