package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket;
import net.minecraft.registry.Registries;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Geld-Rechner: holt Preise mit /ah (das Fenster bleibt unsichtbar), merkt sie sich und schickt /pay. */
public final class Prices {
	/** Preise je Stück; eigener Preis > 0 geht immer vor. */
	public static class Entry {
		public double low, mid, avg, own;
		public int offers;
		public long time;
		/** Bild bei freier Suche. */
		public String icon = "";
	}

	/** key: Item-Kennung oder "q:Suchwort" für eine freie Suche. */
	public static class Line {
		public String key;
		public int count = 1;

		public Line() {
		}

		public Line(String key, int count) {
			this.key = key;
			this.count = count;
		}
	}

	record Offer(Item item, int count, double total) {
		double unit() {
			return total / Math.max(1, count);
		}
	}

	/** So lange gilt ein Preis als frisch. */
	public static final long FRESH = 10 * 60_000L;
	private static final long GAP = 1500, WAIT = 5000;

	private static final List<String> QUEUE = new ArrayList<>();
	/** Letzte Meldung je Eintrag, "" = alles gut. */
	private static final Map<String, String> NOTE = new HashMap<>();
	private static String now = "";
	private static List<String> words = List.of();
	private static int attempt;
	private static long sent, opened;
	private static ScreenHandler handler;
	private static int same, lastCount;
	private static String server = "";
	private static long paid;

	private Prices() {
	}

	// ------------------------------------------------------------ Preise

	public static Item item(String key) {
		if (key.startsWith("q:")) {
			Entry e = Config.get().gcPrices.get(key);
			Identifier id = e == null || e.icon == null || e.icon.isEmpty() ? null : Identifier.tryParse(e.icon);
			return id == null ? net.minecraft.item.Items.PAPER : Registries.ITEM.get(id);
		}
		Identifier id = Identifier.tryParse(key);
		return id == null ? net.minecraft.item.Items.PAPER : Registries.ITEM.get(id);
	}

	public static String name(String key) {
		return key.startsWith("q:") ? "„" + key.substring(2) + "“" : item(key).getName().getString();
	}

	/** Preis für ein Stück, 0 = noch keiner. */
	public static double unit(String key) {
		Entry e = Config.get().gcPrices.get(key);
		if (e == null) return 0;
		if (e.own > 0) return e.own;
		int m = Config.get().gcMode;
		return m == 1 ? e.mid : m == 2 ? e.avg : e.low;
	}

	public static double total() {
		double s = 0;
		for (Line l : Config.get().gcCart) s += unit(l.key) * l.count;
		return s;
	}

	public static boolean loading(String key) {
		return key.equals(now) || QUEUE.contains(key);
	}

	public static String note(String key) {
		return NOTE.getOrDefault(key, "");
	}

	/** Eigener Preis geht vor; alte Meldungen sind damit erledigt. */
	public static void own(String key, double v) {
		Config.get().gcPrices.computeIfAbsent(key, k -> new Entry()).own = v;
		NOTE.remove(key);
		Config.save();
	}

	/** Preis holen, wenn keiner da ist oder er alt ist (force = immer). */
	public static void fetch(String key, boolean force) {
		Entry e = Config.get().gcPrices.get(key);
		if (loading(key) || !force && e != null && (e.own > 0 || e.offers > 0 && System.currentTimeMillis() - e.time < FRESH)) return;
		NOTE.remove(key);
		if (MinecraftClient.getInstance().player == null) {
			NOTE.put(key, "Preise gibt es nur auf einem Server mit /ah");
			return;
		}
		QUEUE.add(key);
	}

	/** Menü zu: nichts Neues mehr abfragen. */
	public static void cancel() {
		QUEUE.clear();
	}

	// ------------------------------------------------------------ Abfrage

	/** Wonach auf /ah gesucht wird: englischer Name, dann das längste Wort daraus, dann der Name im Spiel. */
	private static List<String> words(String key) {
		if (key.startsWith("q:")) return List.of(key.substring(2));
		LinkedHashSet<String> out = new LinkedHashSet<>();
		String full = Identifier.of(key).getPath().replace('_', ' '), best = "";
		if (full.equals("totem of undying")) out.add("totem");
		out.add(full);
		for (String w : full.split(" ")) if (w.length() >= best.length()) best = w;
		out.add(best);
		out.add(name(key).toLowerCase(Locale.ROOT));
		return List.copyOf(out);
	}

	public static boolean pending() {
		return sent != 0 && !now.isEmpty();
	}

	/** Das Fenster der Auktion wurde unsichtbar angenommen; manche Server öffnen erst ein Lade-Fenster und dann ein zweites. */
	public static void opened(ScreenHandler h) {
		handler = h;
		opened = Util.getMeasuringTimeMs();
		same = 0;
		lastCount = -1;
	}

	/** Meldung des Servers während der Abfrage, damit man sieht, warum nichts kommt. */
	public static void message(String text) {
		if (pending() && handler == null && text != null && text.length() < 160
			&& text.toLowerCase(Locale.ROOT).matches("(?s).*(auktion|auction|\\bah\\b|warte|wait|cooldown|unbekannt|unknown|zeichen|keine items|no items).*")) server = text.replaceAll("§.", "").strip();
	}

	public static void tick(MinecraftClient mc) {
		if (mc.player == null) {
			QUEUE.clear();
			now = "";
			sent = 0;
			handler = null;
			return;
		}
		long ms = Util.getMeasuringTimeMs();
		if (now.isEmpty()) {
			if (QUEUE.isEmpty() || ms - sent < GAP && sent != 0 || HenrysMod.silentPending() || mc.currentScreen instanceof HandledScreen) return;
			now = QUEUE.remove(0);
			words = words(now);
			attempt = 0;
			send(mc);
			return;
		}
		if (attempt < 0) {
			// nächstes Suchwort, aber nicht zu schnell hintereinander
			if (ms - sent < GAP) return;
			attempt = -attempt;
			send(mc);
			return;
		}
		if (handler == null) {
			if (ms - sent > WAIT) finish(mc, null);
			return;
		}
		List<Offer> all = new ArrayList<>();
		ItemStack sample = null;
		for (Slot s : handler.slots) {
			if (s.inventory == mc.player.getInventory() || s.getStack().isEmpty()) continue;
			Offer o = offer(s.getStack());
			if (o != null && fits(o)) all.add(o);
			else if (o == null && !now.startsWith("q:") && s.getStack().getItem() == item(now)) sample = s.getStack();
		}
		same = all.size() == lastCount ? same + 1 : 0;
		lastCount = all.size();
		// fertig, sobald sich nichts mehr ändert; ohne Treffer etwas länger warten
		if (all.isEmpty() ? ms - opened < 2500 : same < 6) return;
		if (all.isEmpty() && sample != null) {
			var log = org.slf4j.LoggerFactory.getLogger("henrysmod");
			log.info("Geld-Rechner: kein Preis lesbar bei {}: {}", name(now), lines(sample));
			server = "Angebot gefunden, aber der Preis ist nicht lesbar";
		}
		finish(mc, all);
	}

	private static boolean fits(Offer o) {
		return now.startsWith("q:") || o.item() == item(now);
	}

	private static void send(MinecraftClient mc) {
		server = "";
		handler = null;
		sent = Util.getMeasuringTimeMs();
		mc.player.networkHandler.sendChatCommand(Config.get().gcCmd.replace("%s", words.get(attempt)));
	}

	private static void finish(MinecraftClient mc, List<Offer> found) {
		if (handler != null) {
			mc.player.networkHandler.sendPacket(new CloseHandledScreenC2SPacket(handler.syncId));
			if (mc.player.currentScreenHandler == handler) mc.player.currentScreenHandler = mc.player.playerScreenHandler;
			handler = null;
		}
		if (found != null && !found.isEmpty()) {
			store(now, found);
			NOTE.remove(now);
		} else {
			// Fenster kam, aber ohne Treffer: mit einem anderen Suchwort noch einmal
			if (found != null && server.isEmpty() && attempt + 1 < words.size()) {
				attempt = -(attempt + 1);
				sent = Util.getMeasuringTimeMs();
				return;
			}
			NOTE.put(now, !server.isEmpty() ? server : found == null ? "Der Server hat nicht geantwortet" : "Gerade kein Angebot auf /ah");
		}
		now = "";
		sent = Util.getMeasuringTimeMs();
	}

	static void store(String key, List<Offer> found) {
		double[] u = found.stream().mapToDouble(Offer::unit).sorted().toArray();
		Entry e = Config.get().gcPrices.computeIfAbsent(key, k -> new Entry());
		e.low = u[0];
		e.mid = u.length % 2 == 1 ? u[u.length / 2] : (u[u.length / 2 - 1] + u[u.length / 2]) / 2;
		e.avg = java.util.Arrays.stream(u).average().orElse(0);
		e.offers = u.length;
		e.own = 0;
		e.time = System.currentTimeMillis();
		if (key.startsWith("q:")) e.icon = Registries.ITEM.getId(found.get(0).item()).toString();
		Config.save();
	}

	// ------------------------------------------------------------ Preis aus dem Angebot lesen

	private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
	private static final String CUR = "[$€⛃⛁🪙]|coins?\\b|dollar\\b|euro\\b|münzen\\b|taler\\b";
	private static final Pattern AMOUNT = Pattern.compile("(" + CUR + ")?\\s*((?<![\\d.,])\\d{1,3}(?:[ \\u00a0\\u202f'’]\\d{3})+(?:[.,]\\d+)?(?!\\d)|\\d[\\d.,]*\\d|\\d)\\s*(mio\\.?|mrd\\.?|tsd\\.?|millionen|million|[kmbt](?![a-zäöü]))?\\s*(" + CUR + ")?");
	private static final Pattern SKIP = Pattern.compile("verkäufer|verkaufer|seller|anbieter|läuft|endet|ablauf|expire|restzeit|zeit:|time|kontostand|balance|guthaben|gebühr|\\bfee\\b|steuer|\\btax\\b|menge|anzahl|amount:|quantity|\\bid\\b|klick|click|seite|page");
	private static final Pattern PIECE = Pattern.compile("(pro|per|je|/)\\s*(stück|stk|st\\b|item|piece|unit|1\\b)|stückpreis|unit price|einzelpreis|\\beach\\b");
	private static final Pattern PRICE = Pattern.compile("preis|price|kosten|kostet|\\bcost|sofortkauf|buy ?now|buy it now|\\bbin\\b|kaufen für|buy for");

	static String plain(String s) {
		StringBuilder b = new StringBuilder();
		for (char ch : s.replaceAll("§.", "").toCharArray()) {
			int i = SMALL.indexOf(ch);
			b.append(i >= 0 ? (char) ('a' + i) : ch);
		}
		return b.toString().toLowerCase(Locale.ROOT).strip();
	}

	private static List<String> lines(ItemStack st) {
		List<String> out = new ArrayList<>();
		var lore = st.get(DataComponentTypes.LORE);
		if (lore != null) lore.lines().forEach(t -> out.add(plain(t.getString())));
		return out;
	}

	static Offer offer(ItemStack st) {
		double v = price(lines(st), st.getCount());
		return v > 0 ? new Offer(st.getItem(), st.getCount(), v) : null;
	}

	/** Gesamtpreis eines Angebots aus seinen Textzeilen, 0 = nichts gefunden. */
	static double price(List<String> lines, int count) {
		double best = 0, piece = 0;
		int score = 1;
		boolean next = false;
		for (String l : lines) {
			boolean unit = PIECE.matcher(l).find();
			Matcher k = PRICE.matcher(l);
			boolean key = k.find();
			int from = key ? k.start() : 0;
			if (!key && SKIP.matcher(l).find()) {
				next = false;
				continue;
			}
			double v = 0;
			boolean cur = false;
			for (Matcher m = AMOUNT.matcher(l); m.find(); ) {
				boolean c = m.group(1) != null || m.group(4) != null;
				if (cur || !c && (v > 0 || m.start(2) < from)) continue;
				v = number(m.group(2), m.group(3));
				cur = c;
			}
			if (v <= 0) {
				if (!l.isEmpty()) next = key;
				continue;
			}
			int sc = (key || next ? 3 : 0) + (cur ? 2 : 0);
			next = false;
			if (unit) {
				if (sc >= 2) piece = v;
			} else if (sc > score) {
				score = sc;
				best = v;
			}
		}
		return best > 0 ? best : piece * count;
	}

	/** Zahl mit Punkt, Komma oder Leerzeichen und Kürzel: 1.234.567 | 1,5k | 1.234,50 | 2 mio. */
	public static double number(String n, String suf) {
		n = n.replaceAll("[ \\u00a0\\u202f'’]", "");
		suf = suf == null ? "" : suf.replace(".", "");
		int dot = n.lastIndexOf('.'), com = n.lastIndexOf(',');
		if (dot >= 0 && com >= 0) n = dot > com ? n.replace(",", "") : n.replace(".", "").replace(',', '.');
		else if (dot >= 0 || com >= 0) {
			char sep = dot >= 0 ? '.' : ',';
			int at = Math.max(dot, com);
			boolean many = n.indexOf(sep) != at, group = n.length() - at - 1 == 3 && suf.isEmpty() && !n.startsWith("0");
			n = many || group ? n.replace(String.valueOf(sep), "") : n.replace(',', '.');
		}
		double v;
		try {
			v = Double.parseDouble(n);
		} catch (NumberFormatException e) {
			return 0;
		}
		return v * switch (suf) {
			case "k", "tsd" -> 1e3;
			case "m", "mio", "million", "millionen" -> 1e6;
			case "b", "mrd" -> 1e9;
			case "t" -> 1e12;
			default -> 1;
		};
	}

	/** Eingabe des Spielers: "10k", "1,5m", "2.000", "$500"; 0 = ungültig. */
	public static double typed(String s) {
		Matcher m = Pattern.compile("\\s*[$€]?\\s*(\\d[\\d.,' ]*)\\s*(k|m|mio|mrd|b|t|tsd)?\\.?\\s*[$€]?\\s*").matcher(s.toLowerCase(Locale.ROOT));
		return m.matches() ? number(m.group(1).strip(), m.group(2)) : 0;
	}

	// ------------------------------------------------------------ Bezahlen

	public static boolean nameOk(String n) {
		return n.matches("[.*]?[A-Za-z0-9_]{2,20}");
	}

	public static boolean payReady() {
		return Util.getMeasuringTimeMs() - paid > 2000 || paid == 0;
	}

	/** Schickt /pay sofort ab; direkt danach ist der Knopf kurz gesperrt, damit ein Doppelklick nicht zweimal zahlt. */
	public static boolean pay(String name, long sum) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (mc.player == null || !nameOk(name) || sum <= 0 || !payReady()) return false;
		paid = Util.getMeasuringTimeMs();
		mc.player.networkHandler.sendChatCommand("pay " + name + " " + sum);
		return true;
	}
}
