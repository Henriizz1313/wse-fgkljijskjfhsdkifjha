package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;

/** Icon vor deinem Namen (Chat und Tab-Liste). Kommt aus der Pixel-Schrift assets/henrysmod/font/name_icons.json. */
public final class NameIcon {
	public static final String[] DESIGNS = {"Stern", "Krone", "Herz", "Blitz", "Diamant", "Flamme", "Mond", "Schwert", "Totenkopf", "Schild"};
	public static final int[] COLORS = {0xFFFFC21A, 0xFFFF8A1A, 0xFFFF3B3B, 0xFFFF5CC0, 0xFFB055FF, 0xFF6A7CFF,
		0xFF3DB7FF, 0xFF3CE6D8, 0xFF4AFF7A, 0xFFB8FF3D, 0xFFFFFFFF, 0xFF8A8A9A};
	private static final StyleSpriteSource FONT = new StyleSpriteSource.Font(Identifier.of("henrysmod", "name_icons"));

	private NameIcon() {
	}

	/** Nur das Icon-Zeichen in der gewählten Farbe. */
	public static MutableText icon(int design, int color) {
		return icon(design, color, Config.get().iconGlow);
	}

	public static MutableText icon(int design, int color, boolean glow) {
		char ch = (char) ((glow ? 0xE100 : 0xE120) + Math.floorMod(design, DESIGNS.length));
		return Text.literal(String.valueOf(ch)).setStyle(Style.EMPTY.withFont(FONT).withColor(color & 0xFFFFFF).withBold(false).withItalic(false).withoutShadow());
	}

	public static MutableText icon() {
		Config c = Config.get();
		return icon(c.iconDesign, c.iconColor);
	}

	private static String myName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? null : mc.getSession().getUsername();
	}

	/** Setzt vor jedes Vorkommen deines Namens das Icon. Gibt den Text unverändert zurück, wenn aus oder nicht enthalten. */
	public static Text decorate(Text msg) {
		if (msg == null || !Config.get().iconOn || !License.ok()) return msg;
		String name = myName();
		if (name == null || name.isEmpty() || !msg.getString().contains(name)) return msg;
		MutableText out = Text.empty();
		MutableText ic = icon();
		msg.visit((style, s) -> {
			int from = 0, at;
			while ((at = s.indexOf(name, from)) >= 0) {
				if (at > from) out.append(Text.literal(s.substring(from, at)).setStyle(style));
				out.append(ic.copy());
				out.append(Text.literal(" ").setStyle(style));
				out.append(Text.literal(name).setStyle(style));
				from = at + name.length();
			}
			if (from < s.length()) out.append(Text.literal(s.substring(from)).setStyle(style));
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}
}
