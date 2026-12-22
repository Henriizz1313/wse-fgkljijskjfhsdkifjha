package net.henrysmod;

/** Designs der Mod: Farben und eine eigene kleine Szene (gezeichnet in ThemeFx). */
public final class Themes {
	/** fx = Kennung der Szene. */
	public record Theme(String name, String info, int accent, int accent2, int bg, String fx) {}

	public static final Theme[] ALL = {
		new Theme("Kirschblütennacht", "Mond und Blüten im Wind", 0xFFFF86BC, 0xFFB79CFF, 0xF01A0D1C, "sakura"),
		new Theme("Weihnachtszauber", "Lichterkette und Schnee", 0xFFF0474B, 0xFF3FC46A, 0xF00D1A16, "xmas"),
		new Theme("Frostkristall", "Eisblumen und Nebel", 0xFF86DCFF, 0xFFDDF4FF, 0xF0081424, "frost"),
		new Theme("Nordlicht", "Leuchtende Himmelsbänder", 0xFF46F5AE, 0xFF8F7BFF, 0xF0050F18, "aurora"),
		new Theme("Sternennebel", "Nebel und Sternschnuppen", 0xFFB57BFF, 0xFF58B4FF, 0xF0080718, "nebula"),
		new Theme("Tiefsee", "Lichtstrahlen und Quallen", 0xFF38BDF8, 0xFF7DF5E1, 0xF0041424, "sea"),
		new Theme("Lavaglut", "Flammen und Funken", 0xFFFF7A2A, 0xFFFFD04A, 0xF01A0905, "lava"),
		new Theme("Ahornwind", "Buntes Laub im Sturm", 0xFFFF9340, 0xFFE8543A, 0xF0190E08, "maple"),
		new Theme("Zauberwald", "Glühwürmchen im Nebel", 0xFFB9F55C, 0xFF52E0A4, 0xF0071409, "forest"),
		new Theme("Gewitternacht", "Regen und ferne Blitze", 0xFF82B4F0, 0xFFC9DCF7, 0xF0090D16, "storm"),
		new Theme("Synthwave", "Neonsonne und Gitter", 0xFFFF4FD0, 0xFF3CE8FF, 0xF0120620, "synth"),
		new Theme("Goldrausch", "Goldstaub und Glanz", 0xFFFFCB45, 0xFFFFEFB5, 0xF0140F05, "gold"),
		new Theme("Endportal", "Runen und Ender-Funken", 0xFFC68AFF, 0xFF4FE0C0, 0xF00B0714, "end"),
		new Theme("Amethyst", "Schwebende Kristalle", 0xFFA66BFF, 0xFFE3B8FF, 0xF00F0A1C, "crystal"),
		new Theme("Klares Glas", "Ruhige Lichtpunkte", 0xFF2FD6F0, 0xFF6EF0B4, 0xF0081218, "glass"),
		new Theme("Blutmond", "Roter Mond und Fledermäuse", 0xFFFF4A56, 0xFFFF9A6A, 0xF0160609, "blood"),
		new Theme("Zuckerwatte", "Wolken und Herzen", 0xFFFF9AD5, 0xFF9AD8FF, 0xF01A1226, "candy"),
		new Theme("Mitternacht", "Schlicht, nur Mond und Sterne", 0xFFAEBBFF, 0xFFE8ECFF, 0xF0080A14, "night"),
	};

	public static Theme get(int i) {
		return ALL[Math.floorMod(i, ALL.length)];
	}
}
