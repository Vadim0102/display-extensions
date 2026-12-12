package pw.cmdev.fox.displayextensions;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DisplayCollisionConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("Display Extensions");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("display-extensions.json");
    private static final DisplayCollisionConfig INSTANCE = load();

    public boolean blockDisplayCollisions = true;
    public boolean itemDisplayCollisions = true;
    public boolean playerCollisions = true;
    public boolean otherEntityCollisions = true;

    private DisplayCollisionConfig() {}

    public static DisplayCollisionConfig get() {
        return INSTANCE;
    }

    public static void reload() {
        DisplayCollisionConfig loaded = load();
        INSTANCE.blockDisplayCollisions = loaded.blockDisplayCollisions;
        INSTANCE.itemDisplayCollisions = loaded.itemDisplayCollisions;
        INSTANCE.playerCollisions = loaded.playerCollisions;
        INSTANCE.otherEntityCollisions = loaded.otherEntityCollisions;
    }

    private static DisplayCollisionConfig load() {
        DisplayCollisionConfig config = new DisplayCollisionConfig();
        if (Files.exists(FILE)) {
            try {
                JsonObject json = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
                if (json.has("blockDisplayCollisions")) {
                    config.blockDisplayCollisions = json.get("blockDisplayCollisions").getAsBoolean();
                }
                if (json.has("itemDisplayCollisions")) {
                    config.itemDisplayCollisions = json.get("itemDisplayCollisions").getAsBoolean();
                }
                if (json.has("playerCollisions")) {
                    config.playerCollisions = json.get("playerCollisions").getAsBoolean();
                }
                if (json.has("otherEntityCollisions")) {
                    config.otherEntityCollisions = json.get("otherEntityCollisions").getAsBoolean();
                }
            } catch (IOException | RuntimeException exception) {
                LOGGER.error("Could not read configuration from {}", FILE, exception);
            }
        }
        config.save();
        return config;
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, GSON.toJson(this));
        } catch (IOException exception) {
            LOGGER.error("Could not save configuration to {}", FILE, exception);
        }
    }
}
