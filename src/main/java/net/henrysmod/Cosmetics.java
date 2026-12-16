package net.henrysmod;

/** Liste aller Cosmetics. tex = Datei in assets/henrysmod/textures/cosmetic. */
public final class Cosmetics {
	public record Item(String id, String name, String tex) {}

	public static final Item[] CAPES = {
		new Item("galaxy", "Galaxy Cape", "cape_galaxy"), new Item("fire", "Feuer Cape", "cape_fire"),
		new Item("ice", "Eis Cape", "cape_ice"), new Item("henriizz", "Henriizz Cape", "cape_henriizz"),
		new Item("rainbow", "Regenbogen Cape", "cape_rainbow"), new Item("christmas", "Weihnachts Cape", "cape_christmas"),
	};
	public static final Item[] WINGS = {
		new Item("angel", "Engelsflügel", "wings_angel"), new Item("dragon", "Drachenflügel", "wings_dragon"),
		new Item("demon", "Dämonenflügel", "wings_demon"), new Item("butterfly", "Schmetterling", "wings_butterfly"),
		new Item("crystal", "Kristallflügel", "wings_crystal"),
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
