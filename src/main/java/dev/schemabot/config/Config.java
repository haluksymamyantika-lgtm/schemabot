package dev.schemabot.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Ustawienia bota. Bindy zapisuje sam Minecraft w options.txt. */
public class Config {
    public int delayTicks = 4;
    public boolean cleanup = true;
    public boolean scaffolding = true;

    public static Config INSTANCE = new Config();
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("schemabot");
    }

    public static void load() {
        try {
            Path file = dir().resolve("config.json");
            if (Files.exists(file)) {
                Config loaded = GSON.fromJson(Files.readString(file), Config.class);
                if (loaded != null) INSTANCE = loaded;
            }
        } catch (IOException | RuntimeException e) {
            System.err.println("[SchemaBot] config: " + e);
        }
    }

    public static void save() {
        try {
            Files.createDirectories(dir());
            Files.writeString(dir().resolve("config.json"), GSON.toJson(INSTANCE));
        } catch (IOException e) {
            System.err.println("[SchemaBot] config: " + e);
        }
    }
}
