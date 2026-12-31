package ru.bix.maniac;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/bix_maniac.json: every questionable or optional feature can be switched off. */
public final class Config {
    public boolean autoHealPotion = true;
    public boolean pearlTrajectories = true;
    public boolean enemyEffects = true;
    public boolean lowFire = true;
    public boolean hideParticles = true;
    /** false: the 1 minute timer restarts only when a player damages you. */
    public boolean hitsExtendCombat = false;
    public float musicVolume = 0.6f;

    private static Config current = new Config();

    public static Config get() {
        return current;
    }

    static void load() {
        Gson gson = new GsonBuilder().setPrettyPrinting().create();
        Path file = FabricLoader.getInstance().getConfigDir().resolve("bix_maniac.json");
        try {
            if (Files.exists(file)) {
                Config loaded = gson.fromJson(Files.readString(file), Config.class);
                if (loaded != null) current = loaded;
            }
            Files.writeString(file, gson.toJson(current));
        } catch (Exception e) {
            BixManiacClient.LOG.warn("Cannot read config/bix_maniac.json, using defaults", e);
        }
    }
}
