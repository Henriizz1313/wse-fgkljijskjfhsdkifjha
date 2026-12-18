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
		new Item("seraph", "Seraph", "wings_seraph", 0xFFFFE08A),
		new Item("sky_angel", "Himmelsengel", "wings_sky_angel", 0xFF9FD0FF),
		new Item("light", "Lichtflügel", "wings_light", 0xFFCFF4FF),
		new Item("raven", "Rabe", "wings_raven", 0xFF55555F),
		new Item("phoenix", "Phönix", "wings_phoenix", 0xFFFF7A1A),
		new Item("soulfire", "Seelenfeuer", "wings_soulfire", 0xFF3DC8FF),
		new Item("sapphire_dragon", "Saphir-Drache", "wings_sapphire_dragon", 0xFF3D8CFF),
		new Item("void_wyvern", "Void-Wyvern", "wings_void_wyvern", 0xFF9B3BFF),
		new Item("bone", "Knochenflügel", "wings_bone", 0xFFC070FF),
		new Item("azure_butterfly", "Azur-Falter", "wings_azure_butterfly", 0xFF55B8FF),
		new Item("frost_fairy", "Frost-Fee", "wings_frost_fairy", 0xFFBFEAFF),
		new Item("rose_fairy", "Rosen-Fee", "wings_rose_fairy", 0xFFFF8CC8),
		new Item("neonblade", "Neon-Klingen", "wings_neonblade", 0xFF28DCFF),
		new Item("mecha", "Mecha", "wings_mecha", 0xFFFF463C),
		new Item("tansanit", "Tansanit", "wings_tansanit", 0xFF8C7CFF),
		new Item("leaf", "Blätterranke", "wings_leaf", 0xFF7FD45A),
		new Item("constellation", "Sternbild", "wings_constellation", 0xFFBFD8FF),
		new Item("hex", "Energie-Waben", "wings_hex", 0xFF3CFFE6),
	};
	public static final Item[] HEAD = {
		new Item("halo", "Heiligenschein", "white", 0xFFFFE066),
		new Item("frost_halo", "Frost-Halo", "white", 0xFF8FD8FF),
		new Item("obsidian_halo", "Obsidian-Halo", "white", 0xFF7A3CE0),
		new Item("crown", "Goldkrone", "white", 0xFFFFC21A),
		new Item("royal_crown", "Königskrone", "white", 0xFFFFD45A),
		new Item("amethyst_crown", "Amethyst-Krone", "white", 0xFFB98CFF),
		new Item("crystal", "Schwebender Kristall", "white", 0xFF5CE1FF),
		new Item("horns", "Dämonenhörner", "white", 0xFFFF3B3B),
		new Item("horns_malachit", "Malachit-Hörner", "white", 0xFF5CFF7A),
		new Item("horns_rhodonit", "Rhodonit-Hörner", "white", 0xFFFF7AC8),
		new Item("horns_tansanit", "Tansanit-Hörner", "white", 0xFF9A8CFF),
		new Item("orbit", "Sternenkreis", "white", 0xFFFFF0A0),
		new Item("flame", "Flammenkrone", "white", 0xFFFF7A1A),
		new Item("bandana_frost", "Frost-Bandana", "bandana_frost", 0xFF8FD8FF),
		new Item("bandana_flame", "Flammen-Bandana", "bandana_flame", 0xFFFF7A1A),
		new Item("bandana_galaxy", "Galaxie-Bandana", "bandana_galaxy", 0xFFB06CFF),
		new Item("bandana_toxic", "Gift-Bandana", "bandana_toxic", 0xFF9CFF5A),
		new Item("bandana_blossom", "Blüten-Bandana", "bandana_blossom", 0xFFFF8AB8),
		new Item("bandana_classic", "Klassik-Bandana", "bandana_classic", 0xFFD02A2A),
		new Item("beanie_red", "Strickmütze Rot-Weiß", "white", 0xFFD23A3A),
		new Item("beanie_nordic", "Nordische Mütze", "white", 0xFF26457A),
		new Item("beanie_pine", "Tannen-Mütze", "white", 0xFF4E7D3A),
		new Item("headphones", "Kopfhörer-Mütze", "white", 0xFF6FD6C4),
		new Item("bear", "Bären-Mütze", "white", 0xFF8A5A3A),
		new Item("penguin", "Pinguin-Mütze", "white", 0xFF4E6A9A),
		new Item("sheep", "Schaf-Mütze", "white", 0xFFF4F2EE),
		new Item("slime", "Schleim-Mütze", "white", 0xFF7FD45A),
		new Item("shark", "Hai-Mütze", "white", 0xFF6F92B8),
		new Item("frog", "Frosch-Mütze", "white", 0xFF52C44A),
		new Item("creeper", "Creeper-Mütze", "white", 0xFF5CB84A),
		new Item("straw", "Strohhut", "white", 0xFFE9C46A),
		new Item("cap", "Basecap", "white", 0xFF2D4F8C),
		new Item("beret", "Barett", "white", 0xFFD2503A),
		new Item("jester", "Narrenkappe", "white", 0xFFC0392B),
		new Item("pancakes", "Pfannkuchen", "white", 0xFFE0A45A),
		new Item("wreath_lotus", "Blütenkranz", "white", 0xFFFFC8DC),
		new Item("wreath_sun", "Sonnenblumenkranz", "white", 0xFFFFD21A),
		new Item("bunny_ears", "Hasenohren", "white", 0xFFF5A3B8),
		new Item("eyeballs", "Wackelaugen", "white", 0xFF8A3A9A),
		new Item("love", "Liebesblasen", "white", 0xFFFF7AB0),
		new Item("zzz", "Müde Zzz", "white", 0xFF4FB4FF),
	};
	public static final Item[] AURA = {
		new Item("star", "Sterne", "white", 0xFFFFFFFF),
		new Item("fire", "Feuer", "white", 0xFFFF9A2A),
		new Item("soul", "Seelenfeuer", "white", 0xFF3FD8FF),
		new Item("magic", "Magie", "white", 0xFFB9A5FF),
		new Item("snow", "Schneeflocken", "white", 0xFFEAF6FF),
		new Item("blizzard", "Schneesturm", "white", 0xFFBFE4FF),
		new Item("hearts", "Herzen", "white", 0xFFFF5A8A),
		new Item("notes", "Musiknoten", "white", 0xFF5CE1FF),
		new Item("sakura", "Kirschblüten", "white", 0xFFFFA8C8),
		new Item("leaves", "Herbstblätter", "white", 0xFFFF9A2A),
		new Item("bubbles", "Seifenblasen", "white", 0xFF9FE8FF),
		new Item("glitter", "Goldglitzer", "white", 0xFFFFD84A),
		new Item("galaxy", "Galaxie", "white", 0xFFB06CFF),
		new Item("toxic", "Giftdampf", "white", 0xFF8CFF4A),
		new Item("embers", "Glut", "white", 0xFFFF5A1A),
		new Item("ender", "Ender", "white", 0xFFD07AFF),
		new Item("electric", "Elektro", "white", 0xFF9FD8FF),
		new Item("rainbow", "Regenbogen", "white", 0xFFFF6AD5),
		new Item("fireflies", "Glühwürmchen", "white", 0xFFD8FF6A),
		new Item("void", "Leere", "white", 0xFF6A3ACF),
	};
	public static final Item[] PETS = {
		new Item("fox", "Fuchs", "white", 0xFFE37C30),
		new Item("dog", "Hund", "white", 0xFFD9D4CC),
		new Item("cat", "Katze", "white", 0xFF3A3A44),
		new Item("bunny", "Hase", "white", 0xFFF2F0F0),
		new Item("penguin", "Pinguin", "white", 0xFF2A2A38),
		new Item("dragon", "Mini-Drache", "white", 0xFF9B5CFF),
	};
	/** Glint-artige Muster, die über den Skin laufen. */
	public static final Item[] OVERLAYS = {
		new Item("aurora", "Nordlicht", "overlay_aurora", 0xFF40FFAA),
		new Item("heavenly", "Himmlisch", "overlay_heavenly", 0xFFFFDC5A),
		new Item("frost", "Frost", "overlay_frost", 0xFF78C8FF),
		new Item("lotus", "Lotus", "overlay_lotus", 0xFFFF78BE),
		new Item("poppy", "Mohn", "overlay_poppy", 0xFFFF3C32),
		new Item("cornflower", "Kornblume", "overlay_cornflower", 0xFF4678FF),
		new Item("clover", "Klee", "overlay_clover", 0xFF3CFF5A),
		new Item("marigold", "Ringelblume", "overlay_marigold", 0xFFFF8C1E),
		new Item("lightning", "Gewitter", "overlay_lightning", 0xFF96DCFF),
		new Item("galaxy", "Galaxie", "overlay_galaxy", 0xFFAA46FF),
		new Item("rainbow", "Regenbogen", "overlay_rainbow", 0xFFFF6AD5),
		new Item("ember", "Glut", "overlay_ember", 0xFFFF4614),
	};
	/** Augen für deinen Skin. */
	public static final Item[] EYES = {
		new Item("glow", "Leuchtaugen", "white", 0xFF5CE1FF),
		new Item("anime", "Anime", "white", 0xFF3D8CFF),
		new Item("hearts", "Herzaugen", "white", 0xFFFF5A9A),
		new Item("stars", "Sternenaugen", "white", 0xFFFFE066),
		new Item("angry", "Böse", "white", 0xFFFF2A2A),
		new Item("cyber", "Cyber", "white", 0xFF3CFFE6),
		new Item("fire", "Feueraugen", "white", 0xFFFF7A1A),
		new Item("ender", "Ender", "white", 0xFFD07AFF),
		new Item("hypno", "Hypnose", "white", 0xFFB055FF),
		new Item("sleepy", "Müde", "white", 0xFF2A2A30),
		new Item("tears", "Tränen", "white", 0xFF2A2A30),
		new Item("rainbow", "Regenbogen", "white", 0xFFFF6AD5),
		new Item("laser", "Laseraugen", "white", 0xFFFF2A2A),
		new Item("galaxy", "Galaxie", "white", 0xFF6A3ACF),
		new Item("cat", "Katzenaugen", "white", 0xFFFFD21A),
		new Item("ghost", "Geisteraugen", "white", 0xFFE8F8FF),
		new Item("wink", "Zwinkern", "white", 0xFF2A2A30),
	};
	/** Accessoires: Schwerter auf dem Rücken und Mini-Me. */
	public static final Item[] ACCESSORIES = {
		new Item("katana_frost", "Frost-Katana", "white", 0xFF6FCBFF),
		new Item("katana_ember", "Glut-Katana", "white", 0xFFFF7A2A),
		new Item("katana_violet", "Violett-Katana", "white", 0xFFB86AFF),
		new Item("katana_jade", "Jade-Katana", "white", 0xFF5CFFC8),
		new Item("katana_crimson", "Purpur-Katana", "white", 0xFFFF5A6A),
		new Item("sword_moon", "Mondlicht-Schwert", "white", 0xFFA8D8FF),
		new Item("katana_malachit", "Malachit-Katana", "white", 0xFF5CFF7A),
		new Item("katana_rhodonit", "Rhodonit-Katana", "white", 0xFFFF5CC0),
		new Item("katana_tansanit", "Tansanit-Katana", "white", 0xFF8C7CFF),
		new Item("minime_shoulder", "Mini-Me Schulter", "white", 0xFFFFD08A),
		new Item("minime_charm", "Mini-Me Anhänger", "white", 0xFFFFD08A),
		new Item("minime_back", "Mini-Me Huckepack", "white", 0xFFFFD08A),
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
	/** Ausgewählte Cosmetics eines Spielers (eigene aus der Config, andere vom Online-Server). */
	public static final class Profile {
		public String cosCape = "", cosWings = "", cosHead = "", cosEyes = "", cosAura = "", cosPet = "", cosOverlay = "", cosAcc = "";
		public boolean cosHeadSpin = true, cosSwordSide = false;
		/** Name, wenn das Profil als Avatar gespeichert ist. */
		public String name = "";

		/** Die Cosmetics dieses Profils anlegen. */
		public void apply(net.henrysmod.Config c) {
			fixNulls();
			c.cosCape = cosCape;
			c.cosWings = cosWings;
			c.cosHead = cosHead;
			c.cosEyes = cosEyes;
			c.cosAura = cosAura;
			c.cosPet = cosPet;
			c.cosOverlay = cosOverlay;
			c.cosAcc = cosAcc;
			c.cosHeadSpin = cosHeadSpin;
			c.cosSwordSide = cosSwordSide;
		}

		/** Gleiche Cosmetics (Name egal)? */
		public boolean same(Profile o) {
			fixNulls();
			o.fixNulls();
			return cosCape.equals(o.cosCape) && cosWings.equals(o.cosWings) && cosHead.equals(o.cosHead) && cosEyes.equals(o.cosEyes)
				&& cosAura.equals(o.cosAura) && cosPet.equals(o.cosPet) && cosOverlay.equals(o.cosOverlay) && cosAcc.equals(o.cosAcc)
				&& cosHeadSpin == o.cosHeadSpin && cosSwordSide == o.cosSwordSide;
		}

		public static Profile of(net.henrysmod.Config c) {
			Profile p = new Profile();
			p.cosCape = c.cosCape;
			p.cosWings = c.cosWings;
			p.cosHead = c.cosHead;
			p.cosEyes = c.cosEyes;
			p.cosAura = c.cosAura;
			p.cosPet = c.cosPet;
			p.cosOverlay = c.cosOverlay;
			p.cosAcc = c.cosAcc;
			p.cosHeadSpin = c.cosHeadSpin;
			p.cosSwordSide = c.cosSwordSide;
			p.fixNulls();
			return p;
		}

		public void fixNulls() {
			if (cosCape == null) cosCape = "";
			if (cosWings == null) cosWings = "";
			if (cosHead == null) cosHead = "";
			if (cosEyes == null) cosEyes = "";
			if (cosAura == null) cosAura = "";
			if (cosPet == null) cosPet = "";
			if (cosOverlay == null) cosOverlay = "";
			if (cosAcc == null) cosAcc = "";
			if (name == null) name = "";
		}

		public boolean any() {
			return !(cosCape + cosWings + cosHead + cosEyes + cosAura + cosPet + cosOverlay + cosAcc).isEmpty();
		}
	}

	public static int capeFrame(double timeSec) {
		return (int) Math.floor(timeSec * CAPE_FPS) % CAPE_FRAMES;
	}
}
