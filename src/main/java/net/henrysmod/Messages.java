package net.henrysmod;

import net.henrysmod.gui.MsgChatScreen;
import net.henrysmod.gui.Phone;
import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Private Nachrichten: erkennt /msg im Chat, zeigt sie als Benachrichtigung mit Ton und merkt sich die Gespräche bis zum Spielende. */
public final class Messages {
	public record Line(boolean mine, String text, String time) {}

	/** Gespräche, das neueste zuletzt. */
	public static final Map<String, List<Line>> CHATS = new LinkedHashMap<>();
	public static final Map<String, Integer> UNREAD = new java.util.HashMap<>();

	private record Pop(String name, String text, long ms, float[] at) {}

	private static final List<Pop> POPS = new ArrayList<>();
	private static String sentText = "";
	private static long sentMs;

	private static final String NAME = "([.*]?[A-Za-z0-9_]{2,16})", RANK = "(?:\\[[^\\]]{1,24}\\]\\s*|[^\\w\\s:\\[\\]]{1,4}\\s*){0,4}", ARROW = "\\s*(?:-+>|→|➜|➔|➡|⇒|⇨|►|▶|»|>)\\s*",
		ME = "(?:me|mir|mich|dir|dich|ich|you|du|yourself)", END = "\\s*(?:[\\])]\\s*[:»>|]?|[:»>|])\\s*(.+)$";
	private static final int F = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
	private static final Pattern IN_WHISPER = Pattern.compile("^" + RANK + NAME + "\\s+(?:whispers(?: to you)?|flüstert(?: dir)?(?: zu)?|messages you|schreibt dir)\\s*:\\s*(.+)$", F),
		IN_ARROW = Pattern.compile("^[^\\w:]{0,6}(?:(?:msg|pm|dm|nachricht)\\W{1,4})?" + RANK + NAME + ARROW + ME + END, F),
		IN_FROM = Pattern.compile("^[^\\w:]{0,6}(?:(?:msg|pm|dm|nachricht|message)\\s+)?(?:from|von)\\s*:?\\s+" + RANK + NAME + "\\s*(?:[\\])]\\s*[:»>]?|[:»>])\\s*(.+)$", F),
		IN_TAG = Pattern.compile("^\\W{0,3}(?:msg|pm|dm)\\W{1,4}" + RANK + NAME + "\\s*[:»]\\s*(.+)$", F),
		NAMES = Pattern.compile("^[^\\w:]{0,6}(?:(?:msg|pm|dm|nachricht)\\W{1,4})?" + RANK + NAME + ARROW + RANK + NAME + END, F),
		OUT_WHISPER = Pattern.compile("^(?:you whisper to|du flüsterst)\\s+" + RANK + NAME + "(?:\\s+zu)?\\s*:\\s*(.+)$", F),
		OUT_ARROW = Pattern.compile("^[^\\w:]{0,6}(?:(?:msg|pm|dm|nachricht)\\W{1,4})?" + ME + ARROW + RANK + NAME + END, F),
		OUT_TO = Pattern.compile("^[^\\w:]{0,6}(?:(?:msg|pm|dm|nachricht|message)\\s+)?(?:to|an)\\s*:?\\s+" + RANK + NAME + "\\s*(?:[\\])]\\s*[:»>]?|[:»>])\\s*(.+)$", F);

	private Messages() {
	}

	private static PlayerListEntry entry(String name) {
		var n = MinecraftClient.getInstance().getNetworkHandler();
		if (n == null) return null;
		for (PlayerListEntry e : n.getPlayerList()) if (e.getProfile().name().equalsIgnoreCase(name)) return e;
		return null;
	}

	/** Chatzeile prüfen: {"in" oder "out", Name, Text}, null = keine private Nachricht. */
	public static String[] parse(String raw, String self, java.util.function.Predicate<String> online) {
		String t = raw.replaceAll("§.", "").strip();
		Matcher m;
		if ((m = OUT_WHISPER.matcher(t)).matches() || (m = OUT_ARROW.matcher(t)).matches()) return new String[]{"out", m.group(1), m.group(2)};
		if ((m = IN_WHISPER.matcher(t)).matches() || (m = IN_ARROW.matcher(t)).matches()) return new String[]{"in", m.group(1), m.group(2)};
		// manche Server schreiben statt „mir“ deinen Namen hin
		if ((m = NAMES.matcher(t)).matches()) {
			if (m.group(2).equalsIgnoreCase(self)) return new String[]{"in", m.group(1), m.group(3)};
			if (m.group(1).equalsIgnoreCase(self)) return new String[]{"out", m.group(2), m.group(3)};
		}
		if ((m = IN_TAG.matcher(t)).matches() && online.test(m.group(1)) && !m.group(1).equalsIgnoreCase(self)) return new String[]{"in", m.group(1), m.group(2)};
		// „Von …:“ und „An …:“ könnten auch normaler Text sein: nur bei einem Spieler, der da ist
		if ((m = IN_FROM.matcher(t)).matches() && online.test(m.group(1))) return new String[]{"in", m.group(1), m.group(2)};
		if ((m = OUT_TO.matcher(t)).matches() && online.test(m.group(1))) return new String[]{"out", m.group(1), m.group(2)};
		return null;
	}

	public static void message(String raw) {
		if (!Config.on("msg")) return;
		String[] p = parse(raw, MinecraftClient.getInstance().getSession().getUsername(), n -> entry(n) != null);
		if (p == null) return;
		if (p[0].equals("in")) incoming(p[1], p[2]);
		else outgoing(p[1], p[2]);
	}

	/** Schreibweise eines schon bekannten Gesprächs übernehmen. */
	private static String known(String name) {
		for (String k : CHATS.keySet()) if (k.equalsIgnoreCase(name)) return k;
		PlayerListEntry e = entry(name);
		return e == null ? name : e.getProfile().name();
	}

	private static void add(String name, boolean mine, String text) {
		List<Line> l = CHATS.remove(name);
		if (l == null) l = new ArrayList<>();
		l.add(new Line(mine, text, Phone.clock()));
		if (l.size() > 150) l.remove(0);
		CHATS.put(name, l);
		if (CHATS.size() > 40) CHATS.remove(CHATS.keySet().iterator().next());
	}

	public static void incoming(String name, String text) {
		if (!Config.on("msg")) return;
		String n = known(name);
		add(n, false, text);
		PhoneSound.tone();
		if (MinecraftClient.getInstance().currentScreen instanceof MsgChatScreen s && s.with(n)) return;
		UNREAD.merge(n, 1, Integer::sum);
		POPS.removeIf(p -> p.name.equals(n));
		POPS.add(0, new Pop(n, text, Util.getMeasuringTimeMs(), new float[4]));
		while (POPS.size() > 3) POPS.remove(POPS.size() - 1);
	}

	public static void outgoing(String name, String text) {
		// die eigene Zeile steht beim Schreiben im kleinen Chat schon drin
		if (text.strip().equals(sentText) && Util.getMeasuringTimeMs() - sentMs < 8000) {
			sentText = "";
			return;
		}
		add(known(name), true, text);
	}

	/** Zeile aus dem kleinen Chat abschicken; das /msg davor darf man auch ändern. */
	public static boolean send(String line) {
		line = line.strip();
		Matcher m = Pattern.compile("^/(?:msg|tell|w|m|whisper|dm|pm)\\s+(\\S+)\\s+(.+)$", F).matcher(line);
		if (line.startsWith("/") && !m.matches() && line.matches("(?i)/(msg|tell|w)(\\s+\\S*)?")) return false;
		if (!net.henrysmod.gui.CommandsScreen.run(line)) return false;
		if (m.matches()) {
			sentText = m.group(2).strip();
			sentMs = Util.getMeasuringTimeMs();
			add(known(m.group(1)), true, sentText);
		}
		return true;
	}

	/** Normale Minecraft-Nachricht: das Spiel sagt selbst, dass sie privat ist. true = war eine. */
	public static boolean vanilla(net.minecraft.network.message.SignedMessage signed, net.minecraft.network.message.MessageType.Parameters p) {
		var k = p.type().getKey().orElse(null);
		if (signed == null || k == null) return false;
		String t = signed.getContent().getString();
		if (k == net.minecraft.network.message.MessageType.MSG_COMMAND_INCOMING) incoming(p.name().getString(), t);
		else if (k == net.minecraft.network.message.MessageType.MSG_COMMAND_OUTGOING && p.targetName().isPresent()) outgoing(p.targetName().get().getString(), t);
		else return false;
		return true;
	}

	/** Letztes Gespräch, "" = keins. */
	public static String latest() {
		String r = "";
		for (String k : CHATS.keySet()) r = k;
		return POPS.isEmpty() ? r : POPS.get(0).name;
	}

	public static void openChat(String name) {
		MinecraftClient mc = MinecraftClient.getInstance();
		POPS.removeIf(p -> p.name.equals(name));
		mc.setScreen(new MsgChatScreen(mc.currentScreen instanceof net.henrysmod.gui.BaseScreen b ? b : null, name));
	}

	/** Kopf des Spielers, ohne Skin sein Anfangsbuchstabe. */
	public static void head(DrawContext c, String name, int x, int y, int size) {
		PlayerListEntry e = entry(name);
		if (e != null) {
			PlayerSkinDrawer.draw(c, e.getSkinTextures(), x, y, size);
			return;
		}
		int col = 0xFF000000 | java.awt.Color.HSBtoRGB((name.hashCode() & 255) / 255f, 0.55f, 0.75f);
		Ui.rrad(c, x, y, size, size, size / 4f, col);
		c.drawCenteredTextWithShadow(MinecraftClient.getInstance().textRenderer, name.substring(0, 1).toUpperCase(Locale.ROOT), x + size / 2, y + size / 2 - 4, 0xFFFFFFFF);
	}

	// ------------------------------------------------------------ Benachrichtigung

	private static final int W = 190, H = 38;

	/** Benachrichtigungen zeichnen: links oder rechts, im Handy-Modus oben, bei offenem Handy auf dem Display. */
	public static void render(DrawContext c) {
		if (POPS.isEmpty()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs(), life = Math.round(Math.max(2, cfg.msgTime) * 1000);
		POPS.removeIf(p -> now - p.ms > life);
		if (POPS.isEmpty()) return;
		c.createNewRootLayer();
		int sw = c.getScaledWindowWidth();
		float[] disp = cfg.phone && mc.currentScreen instanceof net.henrysmod.gui.BaseScreen ? Phone.display() : null;
		// im kleinen Chat auf die andere Seite, damit nichts verdeckt wird
		int side = mc.currentScreen instanceof MsgChatScreen ? 1 - cfg.msgSide : cfg.msgSide;
		for (int i = 0; i < POPS.size(); i++) {
			Pop p = POPS.get(i);
			// auf dem Handy liegt nur die neueste oben
			if (disp != null && i > 0) {
				p.at[2] = 0;
				continue;
			}
			float in = Math.min(1, (now - p.ms) / 260f), out = Math.min(1, (life - (now - p.ms)) / 220f), k = (1 - (1 - in) * (1 - in) * (1 - in)) * out;
			float z = disp != null ? Math.min(1, (disp[2] - 12) / W) * (disp[2] > disp[3] ? Math.min(1, disp[3] / 240) : 1) : 1, w = W * z, h = H * z, x, y;
			if (disp != null) {
				x = disp[0] + (disp[2] - w) / 2;
				y = disp[1] + 15 * z + i * (h + 3 * z) - (1 - k) * (h + 14 * z);
			} else if (cfg.phone) {
				x = (sw - w) / 2;
				y = 6 + i * (h + 4) - (1 - k) * (h + 12);
			} else {
				x = side == 0 ? 6 - (1 - k) * (w + 12) : sw - w - 6 + (1 - k) * (w + 12);
				y = 26 + i * (h + 4);
			}
			p.at[0] = x;
			p.at[1] = y;
			p.at[2] = w;
			p.at[3] = h;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x, y);
			c.getMatrices().scale(z, z);
			if (disp == null) Ui.shadow(c, 0, 2, W, H, 10, 0x90000000);
			int acc = cfg.phone ? 0xFFFFFFFF : cfg.accent();
			Ui.rrad(c, 0, 0, W, H, 12, Ui.alpha(acc, cfg.phone ? 0x50 : 0xB0));
			Ui.rgrad(c, 1, 1, W - 2, H - 2, 11, 0xF4343440, 0xF422222C);
			head(c, p.name, 9, 9, 20);
			var tr = mc.textRenderer;
			c.drawTextWithShadow(tr, tr.trimToWidth(p.name, W - 80), 36, 8, 0xFFFFFFFF);
			String when = now - p.ms < 60_000 ? Lang.t("jetzt") : "";
			c.drawTextWithShadow(tr, when, W - 10 - tr.getWidth(when), 8, 0xFF9C9CB0);
			String t = p.text;
			int max = W - 46;
			if (tr.getWidth(t) > max) t = tr.trimToWidth(t, max - 6) + "…";
			c.drawTextWithShadow(tr, t, 36, 21, 0xFFD2D2E0);
			c.getMatrices().popMatrix();
		}
	}

	/** Klick auf eine Benachrichtigung öffnet den kleinen Chat. */
	public static boolean click(double mx, double my) {
		for (Pop p : POPS) if (p.at[2] > 0 && mx >= p.at[0] && mx < p.at[0] + p.at[2] && my >= p.at[1] && my < p.at[1] + p.at[3]) {
			Ui.click();
			openChat(p.name);
			return true;
		}
		return false;
	}
}
