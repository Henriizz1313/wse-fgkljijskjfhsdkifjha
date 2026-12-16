package net.henrysmod;

/** Liste aller Cosmetics. tex = Datei in assets/henrysmod/textures/cosmetic. */
public final class Cosmetics {
	public record Item(String id, String name, String tex) {}

	public static final Item[] CAPES = {
		new Item("galaxy", "Galaxy Cape", "cape_galaxy"), new Item("fire", "Feuer Cape", "cape_fire"),
		new Item("ice", "Eis Cape", "cape_ice"), new Item("henriizz", "Henriizz Cape", "cape_henriizz"),
		new Item("rainbow", "Regenbogen Cape", "cape_rainbow"), new Item("christmas", "Weihnachts Cape", "cape_christmas"),
		new Item("ocean", "Ozean Cape", "cape_ocean"), new Item("lava", "Lava Cape", "cape_lava"),
		new Item("toxic", "Toxic Cape", "cape_toxic"), new Item("sunset", "Sunset Cape", "cape_sunset"),
		new Item("aurora", "Nordlicht Cape", "cape_aurora"), new Item("sakura", "Kirschblüten Cape", "cape_sakura"),
		new Item("ender", "Ender Cape", "cape_ender"), new Item("royal", "Königs Cape", "cape_royal"),
		new Item("checker", "Schachbrett Cape", "cape_checker"), new Item("lightning", "Blitz Cape", "cape_lightning"),
	};
	public static final Item[] WINGS = {
		new Item("angel", "Engelsflügel", "wings_angel"), new Item("dragon", "Drachenflügel", "wings_dragon"),
		new Item("demon", "Dämonenflügel", "wings_demon"), new Item("butterfly", "Schmetterling", "wings_butterfly"),
		new Item("crystal", "Kristallflügel", "wings_crystal"), new Item("phoenix", "Phönixflügel", "wings_phoenix"),
		new Item("bat", "Fledermausflügel", "wings_bat"), new Item("ice", "Eisflügel", "wings_ice"),
	};
	public static final Item[] HEAD = {
		new Item("halo", "Heiligenschein", "white"), new Item("crown", "Krone", "white"),
	};
	public static final Item[] AURA = {
		new Item("star", "Sternen-Aura", "white"), new Item("fire", "Feuer-Aura", "white"),
		new Item("soul", "Seelen-Aura", "white"), new Item("magic", "Magie-Aura", "white"),
	};

	public static String tex(Item[] list, String id) {
		for (Item i : list) if (i.id().equals(id)) return i.tex();
		return null;
	}
}
