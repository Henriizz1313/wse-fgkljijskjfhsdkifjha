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
		return Config.get().iconF5 ? decorate(label, true) : label;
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

	/** Chat-Nachricht: Icon vor deinen Namen, mit Rang davor ganz links neben den Rang. */
	public static Text decorate(Text msg) {
		return decorate(msg, false);
	}

	/** label = Namensschild oder Tab-Liste; dort darf der Rang auch aus normal geschriebenen Wörtern bestehen. Unverändert, wenn aus oder nicht enthalten. */
	public static Text decorate(Text msg, boolean label) {
		if (msg == null || !Config.get().iconOn || !License.ok()) return msg;
		String name = myName();
		if (name == null || name.isEmpty()) return msg;
		String all = msg.getString();
		if (!all.contains(name) || hasIcon(msg)) return msg;
		java.util.TreeSet<Integer> spots = new java.util.TreeSet<>();
		for (int at = all.indexOf(name); at >= 0; at = all.indexOf(name, at + name.length())) spots.add(start(all, at, at + name.length(), label));
		MutableText out = Text.empty();
		MutableText ic = icon();
		int[] pos = {0};
		msg.visit((style, s) -> {
			int from = 0;
			for (int p : spots.subSet(pos[0], pos[0] + s.length())) {
				int at = p - pos[0];
				if (at > from) out.append(Text.literal(s.substring(from, at)).setStyle(style));
				// Leerzeichen ohne den Stil des Rangs: dessen Schrift hat oft keins
				out.append(ic.copy()).append(Text.literal(" "));
				from = at;
			}
			if (from < s.length()) out.append(Text.literal(s.substring(from)).setStyle(style));
			pos[0] += s.length();
			return Optional.empty();
		}, Style.EMPTY);
		return out;
	}

	private static final java.util.Set<String> WORDS = java.util.Set.of("von", "vom", "an", "am", "für", "mit", "und", "du", "ich", "der", "die", "das", "dein", "from", "to", "by", "of", "for", "with", "and", "you", "me", "the", "hat", "has", "ist", "is");

	/** Stelle fürs Icon: vor dem Rang (PREMIUM, [VIP], Rang-Bildchen), der direkt links vom Namen steht; ohne Rang der Name selbst. */
	static int start(String s, int at, int end, boolean label) {
		// im Chat zählen [Klammern] und normale Wörter nur, wenn der Name der Absender ist: „[VIP] Name: Hallo“
		boolean sender = label || sender(s, end);
		int pos = at, i = at, words = label ? 3 : sender ? 1 : 0;
		for (int n = 0; n < 6; n++) {
			int e = i;
			while (e > 0 && s.charAt(e - 1) == ' ') e--;
			if (e == 0 || s.charAt(e - 1) == '\n') break;
			char last = s.charAt(e - 1);
			int b = e;
			if (last == ']' || last == ')' || last == '}') {
				int open = s.lastIndexOf(last == ']' ? '[' : last == ')' ? '(' : '{', e - 1);
				if (!sender || open < 0 || s.substring(open, e).matches("\\D?\\d{1,2}:\\d{2}.*")) break;
				b = open;
			} else {
				while (b > 0 && s.charAt(b - 1) != ' ' && s.charAt(b - 1) != '\n' && s.charAt(b - 1) != ']' && s.charAt(b - 1) != '<') b--;
				String w = s.substring(b, e);
				int kind = kind(w);
				// klebt ohne Leerzeichen am Namen: nur Rang-Bildchen gehören dazu
				if (kind == 0 || e == at && kind != 3) break;
				if (kind == 1 && --words < 0) break;
			}
			pos = i = b;
		}
		return pos;
	}

	/** 0 = gehört nicht zum Rang, 1 = normales Wort, 2 = GROSS geschrieben, 3 = Bildchen aus einem Server-Paket. */
	private static int kind(String w) {
		boolean letter = false, lower = false, glyph = false;
		for (int i = 0; i < w.length(); ) {
			int c = w.codePointAt(i);
			i += Character.charCount(c);
			if (Character.getType(c) == Character.PRIVATE_USE) glyph = true;
			else if (Character.isLetter(c)) {
				letter = true;
				// Kapitälchen (ᴘʀᴇᴍɪᴜᴍ) zählen als groß
				if (Character.isLowerCase(c) && !(c >= 0x1D00 && c < 0x1DC0 || c >= 0x250 && c < 0x2B0 || c == 0xA731 || c == 0xA730)) lower = true;
			} else if ("<>:»«›‹→➜➤|/,.!?=\"'".indexOf(c) >= 0) return 0;
		}
		if (glyph) return 3;
		if (!letter) return 0;
		return WORDS.contains(w.toLowerCase(java.util.Locale.ROOT)) ? 0 : lower ? 1 : w.codePointCount(0, w.length()) > 1 ? 2 : 0;
	}

	/** Folgt auf den Namen (nach einem möglichen [Clan]) ein Trennzeichen wie in „Name: Hallo“? */
	private static boolean sender(String s, int i) {
		for (int n = 0; n < 3; n++) {
			while (i < s.length() && s.charAt(i) == ' ') i++;
			if (i >= s.length()) return false;
			char c = s.charAt(i);
			if (":»›→➜➤|>".indexOf(c) >= 0) return true;
			int close = c == '[' ? s.indexOf(']', i) : c == '(' ? s.indexOf(')', i) : -1;
			if (close < 0) return false;
			i = close + 1;
		}
		return false;
	}
}
