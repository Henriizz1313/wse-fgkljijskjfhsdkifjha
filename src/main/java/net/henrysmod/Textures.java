package net.henrysmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** Liest die Texturen aller geladenen Resource Packs und baut daraus das Pack "Henriizz Mix". */
public final class Textures {
	public record Cat(String name, String... paths) {}

	public record Variant(String packId, String label, String tags) {
		public Variant(String packId, String label) {
			this(packId, label, "");
		}

		/** Passt die Variante zur Suche (Name oder Stichwörter, z.B. "winter")? */
		public boolean matches(String q) {
			if (q == null || q.isBlank()) return true;
			String all = (label + " " + tags + " " + packId).toLowerCase(java.util.Locale.ROOT);
			for (String w : q.toLowerCase(java.util.Locale.ROOT).trim().split("\\s+")) if (!all.contains(w)) return false;
			return true;
		}
	}

	/** Gruppen für die Liste links: Name und Kategorien in dieser Reihenfolge. */
	public static final String[][] GROUPS = {
		{"Crystal PvP", "End Crystal", "Obsidian", "Respawn Anchor", "Glowstone"},
		{"Mace", "Mace", "Wind Charge", "Breeze Rod"},
		{"Waffen & Werkzeuge", "Sword", "Axe", "Spear", "Pickaxe", "Shovel"},
		{"Rüstung", "Helmet", "Chestplate", "Leggings", "Boots", "Elytra", "Shield"},
		{"Fernkampf", "Bow", "Arrows", "Crossbow", "Trident"},
		{"Heilung & Items", "Totem", "Golden Apple", "Ench. Golden Apple", "Ender Pearl", "Potions", "XP Bottle"},
		{"Welt", "Cobweb", "Fire", "TNT", "Cobblestone"},
		{"Oberfläche", "Inventory", "Hotbar", "Particles", "Effects"},
	};

	public static Cat cat(String name) {
		for (Cat c : CATS) if (c.name().equals(name)) return c;
		return CATS[0];
	}

	public static final String MIX_NAME = "Henriizz Mix";
	public static final String MIX_ID = "file/" + MIX_NAME;

	private static String[] ex(String pattern, String... mats) {
		String[] out = new String[mats.length];
		for (int i = 0; i < mats.length; i++) out[i] = pattern.replace("%", mats[i]);
		return out;
	}

	private static String[] both(String[] a, String[] b) {
		String[] out = java.util.Arrays.copyOf(a, a.length + b.length);
		System.arraycopy(b, 0, out, a.length, b.length);
		return out;
	}

	private static final String[] TOOLS = {"diamond", "netherite", "iron", "golden", "stone", "wooden", "copper"};
	private static final String[] ARMOR = {"diamond", "netherite", "iron", "golden", "chainmail", "leather", "copper"};

	public static final Cat[] CATS = {
		new Cat("End Crystal", "entity/end_crystal/end_crystal", "item/end_crystal"),
		new Cat("Obsidian", "block/obsidian"),
		new Cat("Respawn Anchor", "block/respawn_anchor_top", "block/respawn_anchor_top_off", "block/respawn_anchor_bottom",
			"block/respawn_anchor_side0", "block/respawn_anchor_side1", "block/respawn_anchor_side2", "block/respawn_anchor_side3", "block/respawn_anchor_side4"),
		new Cat("Glowstone", "block/glowstone"),
		new Cat("TNT", "block/tnt_side", "block/tnt_top", "block/tnt_bottom"),
		new Cat("Mace", "item/mace"),
		new Cat("Wind Charge", "item/wind_charge"),
		new Cat("Breeze Rod", "item/breeze_rod"),
		new Cat("Sword", ex("item/%_sword", TOOLS)),
		new Cat("Axe", ex("item/%_axe", TOOLS)),
		new Cat("Spear", both(ex("item/%_spear", TOOLS), ex("item/%_spear_in_hand", TOOLS))),
		new Cat("Pickaxe", ex("item/%_pickaxe", TOOLS)),
		new Cat("Shovel", ex("item/%_shovel", TOOLS)),
		new Cat("Helmet", ex("item/%_helmet", ARMOR)),
		new Cat("Chestplate", ex("item/%_chestplate", ARMOR)),
		new Cat("Leggings", ex("item/%_leggings", ARMOR)),
		new Cat("Boots", ex("item/%_boots", ARMOR)),
		new Cat("Elytra", "item/elytra", "entity/equipment/wings/elytra"),
		new Cat("Shield", "entity/shield_base_nopattern", "entity/shield_base"),
		new Cat("Bow", "item/bow", "item/bow_pulling_0", "item/bow_pulling_1", "item/bow_pulling_2"),
		new Cat("Arrows", "item/arrow", "item/spectral_arrow", "entity/projectiles/arrow"),
		new Cat("Crossbow", "item/crossbow_standby", "item/crossbow_pulling_0", "item/crossbow_pulling_1", "item/crossbow_pulling_2", "item/crossbow_arrow", "item/crossbow_firework"),
		new Cat("Trident", "item/trident", "entity/trident"),
		new Cat("Totem", "item/totem_of_undying"),
		new Cat("Golden Apple", "item/golden_apple"),
		new Cat("Ench. Golden Apple", "item/enchanted_golden_apple"),
		new Cat("Ender Pearl", "item/ender_pearl"),
		new Cat("Potions", "item/potion", "item/splash_potion", "item/lingering_potion", "item/glass_bottle"),
		new Cat("XP Bottle", "item/experience_bottle"),
		new Cat("Cobweb", "block/cobweb"),
		new Cat("Cobblestone", "block/cobblestone"),
		new Cat("Fire", "block/fire_0", "block/fire_1"),
		new Cat("Inventory", "gui/container/inventory"),
		new Cat("Hotbar", "gui/sprites/hud/hotbar", "gui/sprites/hud/hotbar_selection", "gui/sprites/hud/heart/full", "gui/sprites/hud/heart/container",
			"gui/sprites/hud/food_full", "gui/sprites/hud/food_empty"),
		new Cat("Particles", "particle/flame", "particle/soul_fire_flame", "particle/heart", "particle/critical_hit", "particle/enchanted_hit"),
		new Cat("Effects", "misc/enchanted_glint_item", "misc/enchanted_glint_armor"),
	};

	private static final Map<String, BufferedImage> CACHE = new java.util.concurrent.ConcurrentHashMap<>();

	/** Texturen, die es in Minecraft nicht gibt: der Ench. Golden Apple nutzt dort die Textur vom normalen Golden Apple. */
	private static final Map<String, String> ALIAS = Map.of("item/enchanted_golden_apple", "item/golden_apple");
	private static final Map<String, java.util.Set<String>> ZIP_INDEX = new java.util.concurrent.ConcurrentHashMap<>();

	/** Alle Packs im resourcepacks-Ordner (aktiviert oder nicht), als "file/Name". */
	public static List<String> folderPacks() {
		List<String> out = new ArrayList<>();
		try (Stream<Path> st = Files.list(MinecraftClient.getInstance().getResourcePackDir())) {
			st.forEach(p -> {
				String n = p.getFileName().toString();
				if (n.equals(MIX_NAME)) return;
				if (Files.isDirectory(p) && Files.exists(p.resolve("pack.mcmeta"))) out.add("file/" + n);
				else if (n.toLowerCase().endsWith(".zip")) out.add("file/" + n);
			});
		} catch (Exception ignored) {
		}
		out.sort(String::compareToIgnoreCase);
		return out;
	}

	private static Path packPath(String packId) {
		return MinecraftClient.getInstance().getResourcePackDir().resolve(packId.substring(5));
	}

	private static boolean hasDisk(String packId, String entry) {
		try {
			Path p = packPath(packId);
			if (Files.isDirectory(p)) return Files.exists(p.resolve(entry));
			java.util.Set<String> idx = ZIP_INDEX.get(packId);
			if (idx == null) {
				idx = new java.util.HashSet<>();
				try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) {
					var en = z.entries();
					while (en.hasMoreElements()) idx.add(en.nextElement().getName());
				}
				ZIP_INDEX.put(packId, idx);
			}
			return idx.contains(entry);
		} catch (Exception e) {
			return false;
		}
	}

	private static byte[] readDisk(String packId, String entry) {
		try {
			if (!hasDisk(packId, entry)) return null;
			Path p = packPath(packId);
			if (Files.isDirectory(p)) return Files.readAllBytes(p.resolve(entry));
			try (java.util.zip.ZipFile z = new java.util.zip.ZipFile(p.toFile())) {
				var e = z.getEntry(entry);
				if (e == null) return null;
				try (InputStream in = z.getInputStream(e)) {
					return in.readAllBytes();
				}
			}
		} catch (Exception e) {
			return null;
		}
	}

	private static String entry(String path) {
		return "assets/minecraft/textures/" + path + ".png";
	}
	private static final BufferedImage MISSING = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);

	private static ResourceManager rm() {
		return MinecraftClient.getInstance().getResourceManager();
	}

	private static Identifier id(String path) {
		return Identifier.of("minecraft", "textures/" + path + ".png");
	}

	public static Path customDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("custom");
	}

	public static Path customFile(String path) {
		return customDir().resolve(path.replace('/', '_') + ".png");
	}

	public static String label(String packId) {
		if (packId.equals("vanilla")) return "Minecraft (Original)";
		if (packId.equals("custom")) return "Meine eigene Textur";
		if (StyleArt.is(packId)) {
			StyleData.Look l = StyleArt.look(packId);
			return l == null ? packId : l.name() + (StyleArt.eyesOnly(packId) ? " (nur Augen)" : "");
		}
		String n = packId.startsWith("file/") ? packId.substring(5) : packId;
		if (n.toLowerCase().endsWith(".zip")) n = n.substring(0, n.length() - 4);
		return n;
	}

	/** Alle Packs (auch nicht aktivierte im Ordner), die die Haupt-Textur der Kategorie liefern. */
	public static List<Variant> variants(Cat c) {
		List<Variant> out = new ArrayList<>();
		String main = c.paths()[0];
		try {
			for (Resource r : rm().getAllResources(id(main))) {
				String p = r.getPackId();
				if (p.equals("vanilla")) out.add(new Variant(p, label(p)));
			}
			if (out.isEmpty() && ALIAS.containsKey(main)) out.add(new Variant("vanilla", label("vanilla")));
			for (String pid : folderPacks()) if (hasDisk(pid, entry(main))) out.add(new Variant(pid, label(pid)));
			for (Resource r : rm().getAllResources(id(main))) {
				String p = r.getPackId();
				if (p.equals("vanilla") || p.startsWith("file/") || p.startsWith("fabric")) continue;
				boolean dup = false;
				for (Variant v : out) if (v.packId().equals(p)) dup = true;
				if (!dup) out.add(new Variant(p, label(p)));
			}
		} catch (Exception ignored) {
		}
		if (Config.get().customs.contains(main) && Files.exists(customFile(main))) out.add(new Variant("custom", label("custom")));
		// eingebaute Varianten (für jede Kategorie)
		boolean totem = c.name().equals("Totem");
		for (StyleData.Theme t : StyleData.THEMES) {
			if (t.id().equals("formen")) {
				// nur dort zeigen, wo es wirklich anders aussieht
				if (StyleForm.covers(c.name())) for (StyleData.Look l : t.looks()) out.add(new Variant(StyleArt.PREFIX + l.id(), l.name(), t.name() + " " + t.tags()));
				continue;
			}
			for (StyleData.Look l : t.looks()) out.add(new Variant(StyleArt.PREFIX + l.id(), l.name(), t.name() + " " + t.tags() + (totem ? " mütze hut" : "")));
			if (totem) for (StyleData.Look l : t.looks()) out.add(new Variant(StyleArt.PREFIX + l.id() + StyleArt.EYES, l.name(), t.name() + " " + t.tags() + " nur augen"));
		}
		return out;
	}

	/** Ist das Bild schon berechnet? (die Vorschauen rechnen pro Bild nur ein paar neue aus, damit nichts ruckelt) */
	public static boolean ready(String packId, String path) {
		return CACHE.containsKey(packId + "|" + path);
	}

	/** Ist das Bild aus dem aktiven Pack schon geladen? */
	public static boolean readyEffective(String path) {
		return CACHE.containsKey("eff|" + path);
	}

	public static BufferedImage image(String packId, String path) {
		String key = packId + "|" + path;
		BufferedImage img = CACHE.get(key);
		if (img != null) return img == MISSING ? null : img;
		img = MISSING;
		try {
			if (packId.equals("custom")) {
				Path f = customFile(path);
				if (Files.exists(f)) img = ImageIO.read(f.toFile());
			} else if (StyleArt.is(packId)) {
				img = StyleArt.render(packId, path, image("vanilla", path));
			} else if (packId.startsWith("file/") && !packId.equals(MIX_ID)) {
				byte[] b = readDisk(packId, entry(path));
				if (b != null) img = ImageIO.read(new java.io.ByteArrayInputStream(b));
			} else {
				for (Resource r : rm().getAllResources(id(path))) {
					if (r.getPackId().equals(packId)) {
						try (InputStream in = r.getInputStream()) {
							img = ImageIO.read(in);
						}
					}
				}
				if ((img == null || img == MISSING) && packId.equals("vanilla") && ALIAS.containsKey(path)) img = image("vanilla", ALIAS.get(path));
			}
		} catch (Exception ignored) {
		}
		if (img == null) img = MISSING;
		CACHE.put(key, img);
		return img == MISSING ? null : img;
	}

	/** Die Textur, die gerade im Spiel aktiv ist (oberstes Pack). */
	public static BufferedImage effectiveCached(String path) {
		String key = "eff|" + path;
		BufferedImage img = CACHE.get(key);
		if (img == null) {
			img = effective(path);
			CACHE.put(key, img == null ? MISSING : img);
		}
		return img == MISSING ? null : img;
	}

	public static BufferedImage effective(String path) {
		try {
			if (ALIAS.containsKey(path) && !exists(path)) return effective(ALIAS.get(path));
			List<Resource> rs = rm().getAllResources(id(path));
			if (!rs.isEmpty()) {
				try (InputStream in = rs.get(rs.size() - 1).getInputStream()) {
					return ImageIO.read(in);
				}
			}
		} catch (Exception ignored) {
		}
		return null;
	}

	public static boolean exists(String path) {
		try {
			return !rm().getAllResources(id(path)).isEmpty();
		} catch (Exception e) {
			return false;
		}
	}

	/** Zeichnet ein Bild (nur das erste Bild bei Animationen) als Pixel-Raster, höchstens 32x32 Zellen. */
	public static void draw(DrawContext c, BufferedImage img, int x, int y, int size) {
		if (img == null) {
			c.fill(x, y, x + size, y + size, 0x33FFFFFF);
			return;
		}
		int w = img.getWidth();
		int fw = Math.min(w, img.getHeight() >= w ? w : img.getHeight());
		int n = Math.min(32, fw);
		float cell = size / (float) n;
		int step = Math.max(1, fw / n);
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++) {
				int argb = img.getRGB(Math.min(w - 1, i * step), Math.min(img.getHeight() - 1, j * step));
				if ((argb >>> 24) < 16) continue;
				int x0 = x + Math.round(i * cell), y0 = y + Math.round(j * cell);
				int x1 = x + Math.round((i + 1) * cell), y1 = y + Math.round((j + 1) * cell);
				c.fill(x0, y0, Math.max(x1, x0 + 1), Math.max(y1, y0 + 1), argb | 0xFF000000);
			}
		}
	}

	private static void copy(String packId, String path, Path root) throws Exception {
		Path out = root.resolve("assets/minecraft/textures/" + path + ".png");
		if (StyleArt.is(packId)) {
			BufferedImage img = image(packId, path);
			if (img == null) return;
			Files.createDirectories(out.getParent());
			ImageIO.write(img, "png", out.toFile());
			// Animationen: die Original-Animationsdaten übernehmen
			for (Resource r : rm().getAllResources(Identifier.of("minecraft", "textures/" + path + ".png.mcmeta"))) {
				if (!r.getPackId().equals("vanilla")) continue;
				try (InputStream in = r.getInputStream()) {
					Files.write(root.resolve("assets/minecraft/textures/" + path + ".png.mcmeta"), in.readAllBytes());
				}
			}
			return;
		}
		if (packId.equals("custom")) {
			Path f = customFile(path);
			if (Files.exists(f)) {
				Files.createDirectories(out.getParent());
				Files.copy(f, out, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			}
			return;
		}
		if (packId.startsWith("file/")) {
			byte[] b = readDisk(packId, entry(path));
			if (b != null) {
				Files.createDirectories(out.getParent());
				Files.write(out, b);
				byte[] meta = readDisk(packId, entry(path) + ".mcmeta");
				if (meta != null) Files.write(root.resolve(entry(path) + ".mcmeta"), meta);
			}
			return;
		}
		if (packId.equals("vanilla") && ALIAS.containsKey(path) && !exists(path)) {
			BufferedImage img = image("vanilla", path);
			if (img != null) {
				Files.createDirectories(out.getParent());
				ImageIO.write(img, "png", out.toFile());
			}
			return;
		}
		for (Resource r : rm().getAllResources(id(path))) {
			if (!r.getPackId().equals(packId)) continue;
			Files.createDirectories(out.getParent());
			try (InputStream in = r.getInputStream()) {
				Files.write(out, in.readAllBytes());
			}
		}
		for (Resource r : rm().getAllResources(Identifier.of("minecraft", "textures/" + path + ".png.mcmeta"))) {
			if (!r.getPackId().equals(packId)) continue;
			try (InputStream in = r.getInputStream()) {
				Files.write(root.resolve("assets/minecraft/textures/" + path + ".png.mcmeta"), in.readAllBytes());
			}
		}
	}

	/** Texturen der alten Styles (vor 3.0) aus Auswahl und Pack nehmen, damit im Spiel nichts davon übrig bleibt. */
	static boolean dropOld(Config cfg) {
		java.util.Set<String> old = new java.util.HashSet<>();
		for (Map<String, String> m : List.of(cfg.mix, cfg.mixApplied)) m.entrySet().removeIf(e -> {
			boolean gone = e.getValue() != null && (e.getValue().startsWith("art:") || e.getValue().startsWith("gen:"));
			if (gone) old.add(e.getKey());
			return gone;
		});
		if (old.isEmpty()) return false;
		Path root = FabricLoader.getInstance().getGameDir().resolve("resourcepacks").resolve(MIX_NAME);
		try {
			for (Cat c : CATS) if (old.contains(c.name())) for (String p : c.paths()) {
				Files.deleteIfExists(root.resolve(entry(p)));
				Files.deleteIfExists(root.resolve(entry(p) + ".mcmeta"));
			}
			if (old.contains("Potions")) Files.deleteIfExists(root.resolve(entry("item/potion_overlay")));
			if (old.contains("Ench. Golden Apple")) Files.deleteIfExists(root.resolve("assets/minecraft/models/item/enchanted_golden_apple.json"));
			if (old.contains("Helmet") || old.contains("Chestplate") || old.contains("Leggings") || old.contains("Boots")) for (String mat : ARMOR) for (String d : new String[]{"humanoid/", "humanoid_leggings/"})
				Files.deleteIfExists(root.resolve(entry("entity/equipment/" + d + (mat.equals("golden") ? "gold" : mat))));
		} catch (Exception ignored) {
		}
		return true;
	}

	/** Schreibt das Pack "Henriizz Mix" in den resourcepacks-Ordner. */
	public static void build() throws Exception {
		MinecraftClient mc = MinecraftClient.getInstance();
		Path root = mc.getResourcePackDir().resolve(MIX_NAME);
		if (Files.exists(root)) {
			try (Stream<Path> st = Files.walk(root)) {
				st.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
			}
		}
		Files.createDirectories(root);
		Files.writeString(root.resolve("pack.mcmeta"),
			"{\"pack\":{\"description\":\"Henriizz Mix\",\"pack_format\":75,\"min_format\":69,\"max_format\":99}}");
		Fonts.packIcon(root);
		Config cfg = Config.get();
		for (Cat cat : CATS) {
			String pack = cfg.mix.get(cat.name());
			if (pack == null || pack.isEmpty()) continue;
			for (String p : cat.paths()) copy(pack, p, root);
			if (cat.name().equals("Ench. Golden Apple")) {
				// eigenes Modell, damit der Ench. Golden Apple seine eigene Textur nutzt (statt der vom normalen Golden Apple)
				Path model = root.resolve("assets/minecraft/models/item/enchanted_golden_apple.json");
				Files.createDirectories(model.getParent());
				Files.writeString(model, "{\"parent\":\"minecraft:item/generated\",\"textures\":{\"layer0\":\"minecraft:item/enchanted_golden_apple\"}}");
			}
		}
		armorEntities(cfg, root);
		for (String p : cfg.customs) {
			Path f = customFile(p);
			if (!Files.exists(f)) continue;
			boolean covered = false;
			for (Cat cat : CATS) if (cfg.mix.get(cat.name()) != null && java.util.Arrays.asList(cat.paths()).contains(p)) covered = true;
			if (!covered || "custom".equals(cfg.mix.get(catOf(p)))) copy("custom", p, root);
		}
		CACHE.clear();
		ZIP_INDEX.clear();
	}

	private static boolean set(String pack) {
		return pack != null && !pack.isEmpty() && !pack.equals("vanilla");
	}

	/**
	 * Getragene Rüstung (F5): die Styles für Helm, Brustplatte und Schuhe teilen sich eine Datei (humanoid), Hose hat eine eigene.
	 * Jeder Teil bekommt nur seinen Bereich (Kopf / Körper+Arme / Beine) aus dem gewählten Style.
	 */
	private static void armorEntities(Config cfg, Path root) {
		String helm = cfg.mix.get("Helmet"), chest = cfg.mix.get("Chestplate"), legs = cfg.mix.get("Leggings"), boots = cfg.mix.get("Boots");
		for (String mat : ARMOR) {
			String em = mat.equals("golden") ? "gold" : mat;
			String hp = "entity/equipment/humanoid/" + em, lp = "entity/equipment/humanoid_leggings/" + em;
			try {
				if (set(helm) || set(chest) || set(boots)) {
					BufferedImage van = image("vanilla", hp);
					if (van != null) {
						BufferedImage out = new BufferedImage(van.getWidth(), van.getHeight(), BufferedImage.TYPE_INT_ARGB);
						out.getGraphics().drawImage(van, 0, 0, null);
						boolean any = region(out, helm, hp, 0, 0, 64, 16) | region(out, chest, hp, 16, 16, 40, 16) | region(out, boots, hp, 0, 16, 16, 16);
						if (any) write(root, hp, out);
					}
				}
				if (set(legs)) {
					BufferedImage img = image(legs, lp);
					if (img != null) write(root, lp, img);
				}
			} catch (Exception ignored) {
			}
		}
	}

	/** Bereich (in 64x32-Pixeln) aus dem Style-Bild in out übernehmen; Auflösung wird angepasst. */
	private static boolean region(BufferedImage out, String pack, String path, int x0, int y0, int w, int h) {
		if (!set(pack)) return false;
		BufferedImage src = image(pack, path);
		if (src == null) return false;
		double kx = out.getWidth() / 64.0, ky = out.getHeight() / 32.0;
		double sx = src.getWidth() / (double) out.getWidth(), sy = src.getHeight() / (double) out.getHeight();
		for (int y = (int) (y0 * ky); y < (int) ((y0 + h) * ky); y++)
			for (int x = (int) (x0 * kx); x < (int) ((x0 + w) * kx); x++) {
				int px = Math.min(src.getWidth() - 1, (int) (x * sx)), py = Math.min(src.getHeight() - 1, (int) (y * sy));
				out.setRGB(x, y, src.getRGB(px, py));
			}
		return true;
	}

	private static void write(Path root, String path, BufferedImage img) throws Exception {
		Path out = root.resolve(entry(path));
		Files.createDirectories(out.getParent());
		ImageIO.write(img, "png", out.toFile());
	}

	private static String catOf(String path) {
		for (Cat c : CATS) if (java.util.Arrays.asList(c.paths()).contains(path)) return c.name();
		return "";
	}

	/** Baut das Pack, aktiviert es und lädt die Ressourcen neu. */
	public static String applyAndReload() {
		MinecraftClient mc = MinecraftClient.getInstance();
		try {
			build();
			ResourcePackManager rpm = mc.getResourcePackManager();
			rpm.scanPacks();
			rpm.enable(MIX_ID);
			mc.options.refreshResourcePacks(rpm);
			mc.reloadResources();
			Config.get().mixApplied = new HashMap<>(Config.get().mix);
			Config.save();
			return "Pack \"" + MIX_NAME + "\" angewendet";
		} catch (Exception e) {
			return "Fehler: " + e.getMessage();
		}
	}
}
