package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;

/** Icon vor deinem Namen (Chat, Tab-Liste und Namensschild). Kommt aus der Pixel-Schrift assets/henrysmod/font/name_icons.json. */
public final class NameIcon {
	private static final StyleSpriteSource FONT = new StyleSpriteSource.Font(Identifier.of("henrysmod", "name_icons"));

	private NameIcon() {
	}

	/** Körper (wird eingefärbt), weißes H, Schein; BACK rückt genau um ein Zeichen zurück, damit alles übereinander liegt. */
	private static final char BODY = '\uE100', H = '\uE101', GLOW = '\uE102', BACK = '\uE103';

	/** Das Mod-Icon in einer Farbe. */
	public static MutableText icon(int color, boolean glow) {
		MutableText t = Text.empty();
		if (glow) t.append(part("" + GLOW + BACK, color));
		return t.append(part("" + BODY + BACK, color)).append(part("" + H, 0xFFFFFF));
	}

	private static MutableText part(String s, int color) {
		return Text.literal(s).setStyle(Style.EMPTY.withFont(FONT).withColor(color & 0xFFFFFF).withBold(false).withItalic(false).withoutShadow());
	}

	public static MutableText icon() {
		Config c = Config.get();
		return icon(c.iconColor, c.iconGlow);
	}

	/** Name über dem Kopf (Namensschild oder Text-Anzeige des Servers): nur das Icon davor setzen, kein zweiter Name. */
	public static Text tag(Text label) {
		return Config.get().iconF5 ? decorate(label) : label;
	}

	/** Soll Minecraft dein eigenes Namensschild in F5 zeigen? (nur wenn eingeschaltet) */
	public static boolean ownTag() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config c = Config.get();
		return c.iconOn && c.iconOwnTag && License.ok() && !mc.options.hudHidden && !mc.options.getPerspective().isFirstPerson()
			&& (mc.currentScreen == null || mc.currentScreen instanceof net.minecraft.client.gui.screen.ChatScreen);
	}

	private static boolean hasIcon(String s) {
		for (int i = 0; i < s.length(); i++) if (s.charAt(i) >= 0xE100 && s.charAt(i) < 0xE140) return true;
		return false;
	}

	private static String myName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? null : mc.getSession().getUsername();
	}

	/** Setzt vor jedes Vorkommen deines Namens das Icon. Gibt den Text unverändert zurück, wenn aus oder nicht enthalten. */
	public static Text decorate(Text msg) {
		if (msg == null || !Config.get().iconOn || !License.ok()) return msg;
		String name = myName();
		if (name == null || name.isEmpty()) return msg;
		String all = msg.getString();
		if (!all.contains(name) || hasIcon(all)) return msg;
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
