package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

import java.util.Optional;
import java.util.TreeMap;

/** Icon rechts neben deinem Namen und den Namen von allen mit der Mod (Chat, Tab-Liste und Namensschild). Kommt aus der Pixel-Schrift assets/henrysmod/font/name_icons.json. */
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

	/** Name über dem Kopf (Namensschild oder Text-Anzeige des Servers): nur das Icon daneben setzen, kein zweiter Name. */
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

	private static boolean hasIcon(Text t) {
		return t.visit((style, str) -> !str.isEmpty() && FONT.equals(style.getFont()) ? Optional.of(true) : Optional.<Boolean>empty(), Style.EMPTY).isPresent();
	}

	private static String myName() {
		MinecraftClient mc = MinecraftClient.getInstance();
		return mc == null || mc.getSession() == null ? null : mc.getSession().getUsername();
	}

	/** Chat-Nachricht, Namensschild oder Tab-Liste: Icon direkt rechts neben deinen Namen und die Namen von allen mit der Mod. Ränge davor bleiben, wie sie sind. */
	public static Text decorate(Text msg) {
		Config c = Config.get();
		if (msg == null || !c.iconOn && !c.iconOthers || !License.ok()) return msg;
		String name = c.iconOn ? myName() : null;
		if ((name == null || name.isEmpty()) && Online.icons().isEmpty()) return msg;
		String all = msg.getString();
		TreeMap<Integer, MutableText> spots = new TreeMap<>();
		if (c.iconOthers) Online.icons().forEach((n, i) -> find(all, n, spots, i));
		if (name != null && !name.isEmpty()) find(all, name, spots, new Look(c.iconColor, c.iconGlow));
		if (spots.isEmpty() || hasIcon(msg)) return msg;
		MutableText out = Text.empty();
		int[] pos = {0};
		msg.visit((style, s) -> {
			int from = 0;
			for (var e : spots.subMap(pos[0], false, pos[0] + s.length(), true).entrySet()) {
				int at = e.getKey() - pos[0];
				out.append(Text.literal(s.substring(from, at)).setStyle(style));
				// Leerzeichen ohne den Stil des Namens: dessen Schrift hat oft keins
				out.append(Text.literal(" ")).append(e.getValue());
				from = at;
			}
			if (from < s.length()) out.append(Text.literal(s.substring(from)).setStyle(style));
			pos[0] += s.length();
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	/** Aussehen vom Icon eines Spielers. */
	public record Look(int color, boolean glow) {}

	/** Alle Stellen direkt hinter diesem Namen; nur ganze Namen, „Tim“ steckt nicht in „Timmy“. */
	private static void find(String all, String name, TreeMap<Integer, MutableText> spots, Look l) {
		for (int at = all.indexOf(name); at >= 0; at = all.indexOf(name, at + name.length())) {
			int end = at + name.length();
			if ((at == 0 || !word(all.charAt(at - 1)) || at > 1 && all.charAt(at - 2) == '§') && (end == all.length() || !word(all.charAt(end)))) spots.put(end, icon(l.color, l.glow));
		}
	}

	private static boolean word(char c) {
		return c == '_' || c >= '0' && c <= '9' || c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z';
	}
}
