package net.henrysmod;

/**
 * Liste aller Cosmetics. tex = Datei in assets/henrysmod/textures/cosmetic (ohne .png).
 * Capes sind Animationen: FRAMES Bilder untereinander, dazu <tex>_glow.png als Leucht-Ebene.
 * Flügel: <tex>.png und <tex>_glow.png. color = Akzentfarbe für Menü und Leuchten.
 */
public final class Cosmetics {
	public record Item(String id, String name, String tex, int color) {}

	/** Bilder pro Cape-Animation, Bildgröße in Pixeln. */
	public static final int CAPE_FRAMES = 8, CAPE_W = 120, CAPE_H = 192;
	public static final double CAPE_FPS = 6.0;

	public static final Item[] CAPES = {
		new Item("neon_purple", "Neon Blitz Lila", "cape_neon_purple", 0xFFB055FF),
		new Item("neon_blue", "Neon Blitz Blau", "cape_neon_blue", 0xFF3DB7FF),
		new Item("neon_green", "Neon Blitz Grün", "cape_neon_green", 0xFF4AFF7A),
		new Item("neon_red", "Neon Blitz Rot", "cape_neon_red", 0xFFFF3B3B),
		new Item("galaxy", "Galaxie", "cape_galaxy2", 0xFFC27BFF),
		new Item("ocean", "Ozean", "cape_ocean2", 0xFF3DD8FF),
		new Item("inferno", "Inferno", "cape_inferno", 0xFFFF7A1A),
		new Item("sakura", "Kirschblüte", "cape_sakura2", 0xFFFF7AB0),
		new Item("snowstorm", "Schneesturm", "cape_snowstorm", 0xFFA8E4FF),
		new Item("matrix", "Matrix", "cape_matrix", 0xFF3CFF7A),
		new Item("plasma_pink", "Pink Plasma", "cape_plasma_pink", 0xFFFF3FB0),
		new Item("plasma_white", "Marmor", "cape_plasma_white", 0xFFD8D8E4),
		new Item("plasma_cyan", "Cyan Plasma", "cape_plasma_cyan", 0xFF46E6FF),
		new Item("aurora", "Nordlicht", "cape_aurora2", 0xFF5CFFB0),
		new Item("ghost", "Geist", "cape_ghost", 0xFF5AE0FF),
		new Item("pumpkin", "Kürbis", "cape_pumpkin", 0xFFFF8A1A),
		new Item("ender", "Ender-Sterne", "cape_ender2", 0xFFB478FF),
		new Item("rainbow", "Regenbogen", "cape_rainbow2", 0xFFFFFFFF),
		new Item("henriizz", "Henriizz", "cape_henriizz2", 0xFF9B5CFF),
		new Item("sunflower", "Sonnenblume", "cape_sunflower", 0xFFFFC21A),
		new Item("synthwave", "Synthwave", "cape_synthwave", 0xFFFF40C8),
	};
	public static final Item[] WINGS = {
		new Item("sky_angel", "Himmelsengel", "wings_sky_angel", 0xFF9FD0FF),
		new Item("golden_angel", "Goldener Engel", "wings_golden_angel", 0xFFFFD36B),
		new Item("heavenly", "Himmlisch", "wings_heavenly", 0xFFFFFFFF),
		new Item("silver", "Silber", "wings_silver", 0xFFD8DCFF),
		new Item("raven", "Rabe", "wings_raven", 0xFF55555F),
		new Item("phoenix", "Phönix", "wings_phoenix2", 0xFFFF7A1A),
		new Item("nitro", "Nitro", "wings_nitro", 0xFFFF4FE0),
		new Item("sapphire_dragon", "Saphir-Drache", "wings_sapphire_dragon", 0xFF3D8CFF),
		new Item("crimson_dragon", "Purpur-Drache", "wings_crimson_dragon", 0xFFFF4040),
		new Item("void_wyvern", "Void-Wyvern", "wings_void_wyvern", 0xFF9B3BFF),
		new Item("icy_dragon", "Eis-Drache", "wings_icy_dragon", 0xFFBDEBFF),
		new Item("shadow_dragon", "Schatten-Drache", "wings_shadow_dragon", 0xFF6A6C7A),
		new Item("azure_butterfly", "Azur-Falter", "wings_azure_butterfly", 0xFF55B8FF),
		new Item("nether_butterfly", "Nether-Falter", "wings_nether_butterfly", 0xFFA04BFF),
		new Item("end_butterfly", "End-Falter", "wings_end_butterfly", 0xFF40FFD8),
		new Item("frost_fairy", "Frost-Fee", "wings_frost_fairy", 0xFFCFEFFF),
		new Item("bloomleaf", "Blütenblatt", "wings_bloomleaf", 0xFFFF5C9A),
		new Item("neonblade", "Neon-Klingen", "wings_neonblade", 0xFF28DCFF),
		new Item("pinkblade", "Pink-Klingen", "wings_pinkblade", 0xFFFF6EC8),
		new Item("malachit", "Malachit", "wings_malachit", 0xFF5CFF7A),
		new Item("rhodonit", "Rhodonit", "wings_rhodonit", 0xFFFF5CC0),
		new Item("tansanit", "Tansanit", "wings_tansanit", 0xFF8C7CFF),
	};
	public static final Item[] HEAD = {
		new Item("halo", "Heiligenschein", "white", 0xFFFFE066),
		new Item("crown", "Krone", "white", 0xFFFFC21A),
		new Item("crystal", "Schwebender Kristall", "white", 0xFF5CE1FF),
		new Item("horns", "Dämonenhörner", "white", 0xFFFF3B3B),
		new Item("orbit", "Sternenkreis", "white", 0xFFFFF0A0),
		new Item("flame", "Flammenkrone", "white", 0xFFFF7A1A),
	};
	public static final Item[] AURA = {
		new Item("star", "Sternen-Aura", "white", 0xFFFFFFFF), new Item("fire", "Feuer-Aura", "white", 0xFFFF9A2A),
		new Item("soul", "Seelen-Aura", "white", 0xFF3FD8FF), new Item("magic", "Magie-Aura", "white", 0xFFB9A5FF),
	};
	public static final Item[] PETS = {
		new Item("fox", "Fuchs", "white", 0xFFE37C30),
		new Item("dog", "Hund", "white", 0xFFD9D4CC),
		new Item("cat", "Katze", "white", 0xFF3A3A44),
		new Item("bunny", "Hase", "white", 0xFFF2F0F0),
		new Item("penguin", "Pinguin", "white", 0xFF2A2A38),
		new Item("dragon", "Mini-Drache", "white", 0xFF9B5CFF),
	};

	public static Item find(Item[] list, String id) {
		for (Item i : list) if (i.id().equals(id)) return i;
		return null;
	}

	public static String tex(Item[] list, String id) {
		Item i = find(list, id);
		return i == null ? null : i.tex();
	}

	/** Aktuelles Animationsbild eines Capes. */
	public static int capeFrame(double timeSec) {
		return (int) Math.floor(timeSec * CAPE_FPS) % CAPE_FRAMES;
	}
}
