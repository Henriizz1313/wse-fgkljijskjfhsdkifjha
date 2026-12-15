package net.henrysmod;

public final class Themes {
	/** fx: "", "snow", "stars", "end", "embers", "bubbles" */
	public record Theme(String name, int accent, int accent2, int bg, String fx, boolean icicles, boolean lights) {}

	public static final Theme[] ALL = {
		new Theme("Violett", 0xFFA855F7, 0xFF22D3EE, 0xF00B0B13, "", false, false),
		new Theme("Cyan", 0xFF22D3EE, 0xFF4ADE80, 0xF0090F14, "", false, false),
		new Theme("Rot", 0xFFF43F5E, 0xFFFB923C, 0xF0130A0C, "", false, false),
		new Theme("Grün", 0xFF4ADE80, 0xFFA3E635, 0xF00A130D, "", false, false),
		new Theme("Gold", 0xFFFBBF24, 0xFFFB7185, 0xF0141008, "", false, false),
		new Theme("Weihnachten", 0xFFE5373B, 0xFF2FA84F, 0xF0101A14, "snow", true, true),
		new Theme("Eiswelt", 0xFF7FD6FF, 0xFFE6F7FF, 0xF00A1220, "snow", true, false),
		new Theme("Galaxy", 0xFFB06CFF, 0xFF4FA8FF, 0xF0070716, "stars", false, false),
		new Theme("End", 0xFFC27BFF, 0xFF7A3CCB, 0xF00D0817, "end", false, false),
		new Theme("Lava", 0xFFFF7A1A, 0xFFFFD23F, 0xF01A0A06, "embers", false, false),
		new Theme("Wasser", 0xFF3DB7FF, 0xFF7CF0E2, 0xF0061320, "bubbles", false, false),
	};

	public static Theme get(int i) {
		return ALL[Math.floorMod(i, ALL.length)];
	}
}
