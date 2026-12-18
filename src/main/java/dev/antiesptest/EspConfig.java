// Java 21, Fabric client mod, Minecraft 1.21.11
package dev.antiesptest;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;

public final class EspConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("esptest.json");

    public static EspConfig I = new EspConfig();

    public boolean master = true;
    public boolean players = true;
    public boolean hostiles = true;
    public boolean passives = true;
    public boolean items = true;
    public boolean blocks = true;
    public boolean showStats = true;

    public int block_radius = 32;
    public int block_scan_ticks = 20;
    public int block_cap = 4096;
    public int entity_range = 128;

    public Map<String, Boolean> block_toggles = new LinkedHashMap<>();

    static {
        I.defaults();
    }

    private void defaults() {
        String[] ids = {
            "minecraft:diamond_ore", "minecraft:deepslate_diamond_ore",
            "minecraft:emerald_ore", "minecraft:deepslate_emerald_ore",
            "minecraft:ancient_debris", "minecraft:gold_ore",
            "minecraft:deepslate_gold_ore", "minecraft:iron_ore",
            "minecraft:deepslate_iron_ore", "minecraft:redstone_ore",
            "minecraft:deepslate_redstone_ore", "minecraft:lapis_ore",
            "minecraft:deepslate_lapis_ore", "minecraft:coal_ore",
            "minecraft:deepslate_coal_ore", "minecraft:nether_gold_ore",
            "minecraft:nether_quartz_ore", "minecraft:spawner",
            "minecraft:chest", "minecraft:trapped_chest",
            "minecraft:ender_chest", "minecraft:barrel",
            "minecraft:shulker_box", "minecraft:furnace",
            "minecraft:end_portal_frame"
        };
        for (String id : ids) block_toggles.putIfAbsent(id, false);
        block_toggles.put("minecraft:diamond_ore", true);
        block_toggles.put("minecraft:deepslate_diamond_ore", true);
        block_toggles.put("minecraft:ancient_debris", true);
        block_toggles.put("minecraft:chest", true);
        block_toggles.put("minecraft:spawner", true);
    }

    public static void load() {
        try {
            if (Files.exists(FILE)) {
                EspConfig loaded = GSON.fromJson(Files.readString(FILE), EspConfig.class);
                if (loaded != null) {
                    I = loaded;
                    I.defaults();
                    I.block_radius = Math.max(8, Math.min(64, I.block_radius));
                    I.block_scan_ticks = Math.max(1, Math.min(100, I.block_scan_ticks));
                }
            }
        } catch (Exception e) {
            System.err.println("[esptest] config load failed: " + e);
        }
    }

    public static void save() {
        try {
            Files.writeString(FILE, GSON.toJson(I));
        } catch (Exception e) {
            System.err.println("[esptest] config save failed: " + e);
        }
    }
}
