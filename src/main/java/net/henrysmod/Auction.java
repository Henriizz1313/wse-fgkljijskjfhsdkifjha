package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * Auktion: Spieler bieten, indem sie dir Geld schicken (/pay). Mehrere Zahlungen eines Spielers werden zusammengezählt;
 * wenn die Zeit abläuft, gewinnt der Spieler mit der höchsten Summe.
 */
public final class Auction {
	/** Eine Zahlung: Betrag, Summe des Spielers davor und danach. */
	public record Payment(String name, double amount, double before, double after, long ms) {}

	/** Stand eines Spielers. */
	public static final class Bidder {
		public final String name;
		public double sum, best;
		public int count;
		/** Wann der aktuelle Wert erreicht wurde (bei Gleichstand gewinnt, wer zuerst da war). */
		long reached;

		Bidder(String name) {
			this.name = name;
		}

		public double value() {
			return Config.get().auSum ? sum : best;
		}
	}

	/** Verkaufte Auktion für die Statistik (steht in der Config). */
	public static final class Sale {
		public String item = "", winner = "";
		public int count = 1;
		public double sum;
		public long ms;
		public Map<String, Double> pays = new LinkedHashMap<>();
	}

	/** Zeile der Statistik. */
	public static final class Stat {
		public final String name;
		public double spent, biggest;
		public int wins, auctions;

		Stat(String name) {
			this.name = name;
		}
	}

	public enum State {NONE, LIVE, DONE}

	public static final List<Payment> PAYMENTS = new ArrayList<>();
	private static final Map<String, Bidder> BIDDERS = new LinkedHashMap<>();
	/** Nummer der Runde, damit der Bot jede nur einmal meldet. */
	static long run;
	private static State state = State.NONE;
	private static boolean paused, test, anti, showWinner;
	private static long endMs, pauseLeft, totalMs, doneMs, extendMs, startMs;
	private static double extendSec;
	private static int lastBeep;
	private static long nextTest;
	private static ItemStack live;
	private static final Random RND = new Random();

	private Auction() {
	}

	private static long now() {
		return Util.getMeasuringTimeMs();
	}

	public static State state() {
		return state;
	}

	public static boolean live() {
		return state == State.LIVE;
	}

	public static boolean paused() {
		return paused;
	}

	public static boolean test() {
		return test;
	}

	/** Läuft gerade der Anti-Snipe-Timer nach der eigentlichen Zeit? */
	public static boolean anti() {
		return state == State.LIVE && anti;
	}

	// ---- Item ----
	public static void setItem(ItemStack st) {
		live = st.copy();
		Config c = Config.get();
		c.auItem = Registries.ITEM.getId(st.getItem()).toString();
		c.auCount = st.getCount();
		c.auJson = StackIo.encode(st);
		Config.save();
	}

	public static ItemStack item() {
		if (live != null) return live;
		Config c = Config.get();
		if (c.auItem.isEmpty()) return ItemStack.EMPTY;
		ItemStack d = StackIo.decode(c.auJson);
		if (d.isEmpty()) {
			net.minecraft.util.Identifier id = net.minecraft.util.Identifier.tryParse(c.auItem);
			if (id == null) return ItemStack.EMPTY;
			d = new ItemStack(Registries.ITEM.get(id), Math.max(1, c.auCount));
			// ohne Welt lassen sich Verzauberungen nicht lesen: später noch einmal versuchen
			if (MinecraftClient.getInstance().world == null) return d;
		}
		return live = d;
	}

	// ---- Ablauf ----
	public static void start(boolean asTest) {
		if (!Config.on("auction") || Giveaway.active || item().isEmpty()) return;
		PAYMENTS.clear();
		BIDDERS.clear();
		Skins.clear();
		state = State.LIVE;
		run = System.currentTimeMillis();
		test = asTest;
		paused = false;
		anti = false;
		showWinner = false;
		totalMs = Math.max(5, Config.get().auDuration) * 1000L;
		startMs = now();
		endMs = startMs + totalMs;
		extendMs = 0;
		lastBeep = -1;
		nextTest = now() + 1500;
	}

	public static long remainingMs() {
		if (state != State.LIVE) return 0;
		return paused ? pauseLeft : Math.max(0, endMs - now());
	}

	/** Anteil der Restzeit (1 = voll). */
	public static float progress() {
		return totalMs <= 0 ? 0 : Math.min(1f, remainingMs() / (float) totalMs);
	}

	public static void togglePause() {
		if (state != State.LIVE) return;
		if (paused) endMs = now() + pauseLeft;
		else pauseLeft = Math.max(0, endMs - now());
		paused = !paused;
	}

	public static void addTime(int sec) {
		if (state != State.LIVE) return;
		long left = remainingMs() + sec * 1000L;
		if (paused) pauseLeft = left;
		else endMs = now() + left;
		totalMs = Math.max(totalMs, left);
		extendMs = now();
		extendSec = sec;
	}

	/** Sekunden der letzten Verlängerung (für die Anzeige) oder 0. */
	public static int justExtended() {
		return extendMs != 0 && now() - extendMs < 3500 ? (int) extendSec : 0;
	}

	/** Abbrechen: kein Verkauf, nichts landet in der Statistik. */
	public static void cancel() {
		reset();
	}

	public static void reset() {
		state = State.NONE;
		anti = false;
		showWinner = false;
		paused = false;
		test = false;
		PAYMENTS.clear();
		BIDDERS.clear();
	}

	public static void onPayment(String name, double amount) {
		if (state != State.LIVE) return;
		Bidder old = leader();
		Bidder b = BIDDERS.computeIfAbsent(name.toLowerCase(Locale.ROOT), k -> new Bidder(name));
		double before = b.sum;
		double val = b.value();
		b.sum += amount;
		b.best = Math.max(b.best, amount);
		b.count++;
		if (b.value() > val) b.reached = now();
		PAYMENTS.add(new Payment(b.name, amount, before, b.sum, now()));
		Skins.get(b.name);
		Config c = Config.get();
		// Anti-Snipe: jedes neue Gebot gibt allen anderen wieder die volle Zusatz-Zeit
		if (anti && c.auAntiReset) {
			totalMs = c.auAntiSec * 1000L;
			if (paused) pauseLeft = totalMs;
			else endMs = now() + totalMs;
		}
		if (c.auSound) {
			boolean lead = leader() == b && old != b;
			SoundMixer.playVanilla(lead ? "entity.player.levelup" : "entity.experience_orb.pickup", lead ? 1.5f : 1.1f, 0.5f);
		}
	}

	/** Letzte Zahlung zurücknehmen (z. B. wenn du sie dem Spieler zurückgeschickt hast). */
	public static void undo() {
		if (state != State.LIVE || PAYMENTS.isEmpty()) return;
		PAYMENTS.remove(PAYMENTS.size() - 1);
		List<Payment> all = new ArrayList<>(PAYMENTS);
		BIDDERS.clear();
		for (Payment p : all) {
			Bidder b = BIDDERS.computeIfAbsent(p.name().toLowerCase(Locale.ROOT), k -> new Bidder(p.name()));
			double val = b.value();
			b.sum += p.amount();
			b.best = Math.max(b.best, p.amount());
			b.count++;
			if (b.value() > val) b.reached = p.ms();
		}
	}

	/** Alle Bieter, der höchste zuerst. */
	public static List<Bidder> ranking() {
		return rank(BIDDERS.values());
	}

	private static List<Bidder> rank(Collection<Bidder> in) {
		List<Bidder> out = new ArrayList<>(in);
		out.sort(Comparator.comparingDouble((Bidder b) -> -b.value()).thenComparingLong(b -> b.reached));
		return out;
	}

	/** Führender Spieler (muss das Mindestgebot erreicht haben) oder null. */
	public static Bidder leader() {
		if (BIDDERS.isEmpty()) return null;
		Bidder b = ranking().get(0);
		return b.value() + 1e-6 >= minBid() ? b : null;
	}

	public static double minBid() {
		String s = Config.get().auMin;
		return s == null || s.isBlank() ? 0 : Config.parseAmount(s);
	}

	public static double income() {
		double s = 0;
		for (Payment p : PAYMENTS) s += p.amount();
		return s;
	}

	public static boolean sold() {
		return state == State.DONE && leader() != null;
	}

	/** Millisekunden seit dem Ende (für die Anzeige „VERKAUFT“). */
	public static long sinceDone() {
		return state == State.DONE ? now() - doneMs : Long.MAX_VALUE;
	}

	private static void finish() {
		state = State.DONE;
		doneMs = now();
		Bidder w = leader();
		Config c = Config.get();
		if (c.auSound) {
			if (w != null) {
				SoundMixer.playVanilla("ui.toast.challenge_complete", 1.2f, 0.6f);
				SoundMixer.playVanilla("block.anvil.land", 1.6f, 0.3f);
			} else SoundMixer.playVanilla("block.note_block.bass", 0.7f, 0.7f);
		}
		showWinner = w != null && c.auWinner;
		if (w == null || test) return;
		Sale s = new Sale();
		s.item = item().getName().getString();
		s.count = item().getCount();
		s.winner = w.name;
		s.sum = w.value();
		s.ms = System.currentTimeMillis();
		for (Bidder b : ranking()) s.pays.put(b.name, b.sum);
		c.auHistory.add(s);
		Bot.winner("auction", s.winner, s.count + "x " + s.item, s.sum);
		while (c.auHistory.size() > 300) c.auHistory.remove(0);
		Config.save();
	}

	/** Gewinner-Fenster öffnen; steckst du gerade in einem anderen Menü (Kiste, Chat), wartet es bis zu 30 Sekunden. */
	private static void popWinner() {
		if (!showWinner) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		if (now() - doneMs > 30000) showWinner = false;
		else if (mc.currentScreen == null || mc.currentScreen instanceof net.henrysmod.gui.AuctionScreen) {
			showWinner = false;
			Bidder w = leader();
			if (w != null) mc.setScreen(new net.henrysmod.gui.AuctionWinnerScreen(mc.currentScreen, w.name, w.value(), item(), ranking().size(), PAYMENTS.size(), Config.get().auHammer));
		}
	}

	public static void tick() {
		if (state == State.DONE) popWinner();
		if (state != State.LIVE) return;
		if (test && !paused && now() >= nextTest) {
			String[] n = {"Steve", "Alex", "Notch", "jeb_", "Dinnerbone", "Grumm"};
			double[] a = {5000, 10000, 25000, 50000, 100000, 100000, 250000};
			onPayment(n[RND.nextInt(n.length)], a[RND.nextInt(a.length)]);
			nextTest = now() + 1200 + RND.nextInt(3200);
		}
		long left = remainingMs();
		if (!paused && left <= 0) {
			Config c = Config.get();
			if (c.auAnti && !anti) {
				anti = true;
				totalMs = Math.max(1, c.auAntiSec) * 1000L;
				endMs = now() + totalMs;
				lastBeep = -1;
				if (c.auSound) SoundMixer.playVanilla("block.bell.use", 1.3f, 0.7f);
				return;
			}
			finish();
			return;
		}
		int sec = (int) Math.ceil(left / 1000.0);
		if (!paused && sec <= 5 && sec != lastBeep && Config.get().auSound) SoundMixer.playVanilla("block.note_block.hat", 1f + (5 - sec) * 0.12f, 0.6f);
		lastBeep = sec;
	}

	// ---- Statistik ----
	/** Spieler, die am meisten ausgegeben haben (alle verkauften Auktionen). */
	public static List<Stat> topSpenders() {
		Map<String, Stat> m = new LinkedHashMap<>();
		for (Sale s : Config.get().auHistory) {
			for (Map.Entry<String, Double> e : s.pays.entrySet()) {
				if (e.getValue() == null) continue;
				Stat st = m.computeIfAbsent(e.getKey().toLowerCase(Locale.ROOT), k -> new Stat(e.getKey()));
				st.spent += e.getValue();
				st.auctions++;
				st.biggest = Math.max(st.biggest, e.getValue());
				if (e.getKey().equalsIgnoreCase(s.winner)) st.wins++;
			}
		}
		List<Stat> out = new ArrayList<>(m.values());
		out.sort(Comparator.comparingDouble(s -> -s.spent));
		return out;
	}
}
