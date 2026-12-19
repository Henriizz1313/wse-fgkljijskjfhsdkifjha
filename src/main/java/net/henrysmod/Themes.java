package net.henrysmod;

public final class Themes {
	/** fx: "", "snow", "stars", "end", "embers", "bubbles" */
	public record Theme(String name, int accent, int accent2, int bg, String fx, boolean icicles, boolean lights) {}

	public static final Theme[] ALL = {
		new Theme("Sakura", 0xFFFF7EB6, 0xFFFFC2DC, 0xF0180C14, "sakura", false, false),
		new Theme("Winterwunder", 0xFFE5373B, 0xFF2FA84F, 0xF0101A14, "snow", true, true),
		new Theme("Eispalast", 0xFF7FD6FF, 0xFFE6F7FF, 0xF00A1220, "snow", true, false),
		new Theme("Polarlicht", 0xFF4AFFB0, 0xFF8A6BFF, 0xF0060E14, "aurora", false, false),
		new Theme("Galaxie", 0xFFB06CFF, 0xFF4FA8FF, 0xF0070716, "stars", false, false),
		new Theme("Ozean", 0xFF3DB7FF, 0xFF7CF0E2, 0xF0061320, "bubbles", false, false),
		new Theme("Vulkan", 0xFFFF7A1A, 0xFFFFD23F, 0xF01A0A06, "embers", false, false),
		new Theme("Herbst", 0xFFFF9A3A, 0xFFE0502A, 0xF0160E08, "leaves", false, false),
		new Theme("Glühwürmchen", 0xFFC8FF5A, 0xFF5AE0A0, 0xF0081208, "fireflies", false, false),
		new Theme("Regennacht", 0xFF7AA8D8, 0xFFB8D0F0, 0xF00A0E14, "rain", false, false),
		new Theme("Neon-City", 0xFFFF3AD8, 0xFF3AF0FF, 0xF00C0618, "neon", false, false),
		new Theme("Gold-Luxus", 0xFFFFC83A, 0xFFFFF0B0, 0xF0120E06, "glitter", false, false),
		new Theme("Ender", 0xFFC27BFF, 0xFF7A3CCB, 0xF00D0817, "end", false, false),
		new Theme("Clean Violett", 0xFFA855F7, 0xFF22D3EE, 0xF00B0B13, "", false, false),
		new Theme("Clean Cyan", 0xFF22D3EE, 0xFF4ADE80, 0xF0090F14, "", false, false),
	};


	public static Theme get(int i) {
		return ALL[Math.floorMod(i, ALL.length)];
	}
}
