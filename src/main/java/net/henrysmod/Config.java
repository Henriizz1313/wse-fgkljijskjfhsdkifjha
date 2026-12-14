package net.henrysmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

public class Config {
	public static final int[] ACCENTS = {0xFFA855F7, 0xFF22D3EE, 0xFFF43F5E, 0xFF4ADE80, 0xFFFBBF24};
	public static final String[] ACCENT_NAMES = {"Violett", "Cyan", "Rot", "Grün", "Gold"};
	public static final float[] UI_SCALES = {0.8f, 0.9f, 1.0f, 1.1f, 1.25f};

	public boolean enabled = true;
	public float uiScale = 1.0f;
	public int theme = 0;

	public Set<String> lockedItems = new LinkedHashSet<>();

	public int lootMode = 0; // 0 Standard, 1 Flach, 2 Statisch, 3 Nur drehen
	public float lootScaleAll = 1.0f;
	public Map<String, Float> lootScale = new HashMap<>();

	public float handMain = 1.0f;
	public float handOff = 1.0f;

	public float totemSize = 1.0f;

	public int fxMace = 1;
	public int fxHit = 0;
	public int fxKill = 0;

	public String lastInvSee = "";

	private static Config instance;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod.json");
	}

	public static Config get() {
		if (instance == null) load();
		return instance;
	}

	public static void load() {
		try {
			Path p = path();
			if (Files.exists(p)) instance = GSON.fromJson(Files.readString(p), Config.class);
		} catch (Exception ignored) {
		}
		if (instance == null) instance = new Config();
		if (instance.lockedItems == null) instance.lockedItems = new LinkedHashSet<>();
		if (instance.lootScale == null) instance.lootScale = new HashMap<>();
	}

	public static void save() {
		try {
			Files.writeString(path(), GSON.toJson(get()));
		} catch (Exception ignored) {
		}
	}

	public int accent() {
		return ACCENTS[Math.floorMod(theme, ACCENTS.length)];
	}

	public static boolean isLocked(ItemStack stack) {
		Config c = get();
		if (!c.enabled || c.lockedItems.isEmpty() || stack == null || stack.isEmpty()) return false;
		return c.lockedItems.contains(Registries.ITEM.getId(stack.getItem()).toString());
	}

	public float lootScaleFor(String id) {
		Float f = lootScale.get(id);
		return f != null ? f : lootScaleAll;
	}
}
