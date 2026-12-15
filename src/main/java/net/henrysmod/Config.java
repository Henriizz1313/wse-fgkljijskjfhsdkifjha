package net.henrysmod;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Config {
	public static final float[] UI_SCALES = {0.8f, 0.9f, 1.0f, 1.1f, 1.25f};

	public boolean enabled = true;
	public float uiScale = 1.0f;
	public int theme = 0;

	public Set<String> lockedItems = new LinkedHashSet<>();
	public Set<String> cleanHit = new LinkedHashSet<>();

	public int lootMode = 0;
	public float lootScaleAll = 1.0f;
	public Map<String, Float> lootScale = new HashMap<>();

	public float handMain = 1.0f;
	public float handOff = 1.0f;
	public float totemSize = 1.0f;

	public int fxMace = 1;
	public int fxHit = 2;
	public int fxKill = 3;
	public boolean shockwave = true;
	public float shockAlpha = 0.7f;
	public boolean killLightning = true;

	public String lastInvSee = "";
	public List<Snap> snaps = new ArrayList<>();
	public int activeSnap = -1;
	public boolean showPreview = true;
	public float previewScale = 1.0f;

	// Giveaways
	public String gaItem = "";
	public int gaCount = 1;
	public int gaDuration = 120;
	public String gaFee = "1000";
	public int gaMin = 3;
	public int gaX = 10;
	public int gaY = 10;
	public boolean gaCopy = true;
	public boolean gaHud = true;
	public String gaRegex = "(\\w{3,16})\\s+(?:hat dir|sent you|paid you|has paid you|bezahlte dir|hat Ihnen)\\D*?([\\d.,]+\\s*[kKmMbB]?)";

	// Rounded UI
	public float roundRadius = 4f;
	public boolean roundMenu = true;
	public boolean roundAllButtons = false;
	public boolean roundHotbar = true;

	// Sound Mixer: Ereignis -> Auswahl ("" = Standard, "p:Name" = Preset, "f:datei.mp3" = eigene Datei)
	public Map<String, String> sounds = new HashMap<>();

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
		if (instance.cleanHit == null) instance.cleanHit = new LinkedHashSet<>();
		if (instance.lootScale == null) instance.lootScale = new HashMap<>();
		if (instance.snaps == null) instance.snaps = new ArrayList<>();
		if (instance.sounds == null) instance.sounds = new HashMap<>();
		if (instance.gaRegex == null || instance.gaRegex.isEmpty()) instance.gaRegex = new Config().gaRegex;
	}

	public static void save() {
		try {
			Files.writeString(path(), GSON.toJson(get()));
		} catch (Exception ignored) {
		}
	}

	public int accent() {
		return Themes.get(theme).accent();
	}

	private static String idOf(ItemStack s) {
		return Registries.ITEM.getId(s.getItem()).toString();
	}

	public static boolean isLocked(ItemStack stack) {
		Config c = get();
		if (!c.enabled || c.lockedItems.isEmpty() || stack == null || stack.isEmpty()) return false;
		return c.lockedItems.contains(idOf(stack));
	}

	public static boolean isCleanHit(ItemStack stack) {
		Config c = get();
		if (!c.enabled || c.cleanHit.isEmpty() || stack == null || stack.isEmpty()) return false;
		return c.cleanHit.contains(idOf(stack));
	}

	public float lootScaleFor(String id) {
		Float f = lootScale.get(id);
		return f != null ? f : lootScaleAll;
	}

	/** "2.5k" -> 2500, "1m" -> 1000000 */
	public static double parseAmount(String s) {
		try {
			s = s.trim().replace(" ", "").replace(",", "");
			double mult = 1;
			char last = Character.toLowerCase(s.charAt(s.length() - 1));
			if (last == 'k') mult = 1e3;
			else if (last == 'm') mult = 1e6;
			else if (last == 'b') mult = 1e9;
			if (mult != 1) s = s.substring(0, s.length() - 1);
			return Double.parseDouble(s) * mult;
		} catch (Exception e) {
			return 0;
		}
	}
}
