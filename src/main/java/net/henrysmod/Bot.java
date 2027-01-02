package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

/**
 * Verbindung zum Henriizz-Bot, der auf demselben PC läuft (Ordner bot/). Nur wenn der Bot dort seine Datei abgelegt hat,
 * und nur an 127.0.0.1. Die Mod meldet Giveaway und Auktion, der Bot schickt Start und Stopp von der Website.
 */
public final class Bot {
	private static final Path FILE = Path.of(System.getProperty("henrysmod.bot", System.getProperty("user.home") + "/.henriizz-bot.json"));
	private static final List<JsonObject> NEWS = new ArrayList<>();
	private static HttpClient http;
	private static String key = "";
	private static int port, count;
	private static long next;
	private static boolean busy;

	// ---- Start- und Pausen-Bild, nur für den Besitzer
	private static final List<JsonObject> WISH = new ArrayList<>();
	private static JsonObject stream;
	private static long end = -1;

	private Bot() {
	}

	private static boolean streaming() {
		return License.owner() && Config.on("stream");
	}

	/** Läuft der Bot auf diesem PC? */
	public static boolean on() {
		return port != 0;
	}

	/** Was gerade eingestellt ist, null ohne Bot. */
	public static JsonObject stream() {
		return port == 0 ? null : stream;
	}

	/** Restzeit vom Countdown: -1 = steht, 0 = fertig. */
	public static long left() {
		return end < 0 || port == 0 ? -1 : Math.max(0, end - Util.getMeasuringTimeMs());
	}

	public static String site() {
		return "http://localhost:" + port + "/";
	}

	/** Ändert eine Einstellung wie „start.bild“ oder schickt los, plus und stopp. */
	public static void set(String k, Object v) {
		if (stream == null || !License.owner()) return;
		JsonObject o = new JsonObject();
		o.addProperty("k", k);
		if (v instanceof Number n) o.addProperty("v", n);
		else if (v instanceof Boolean b) o.addProperty("v", b);
		else if (v != null) o.addProperty("v", v.toString());
		// beim Ziehen und Tippen zählt nur der letzte Wert
		if (v != null) WISH.removeIf(w -> w.get("k").getAsString().equals(k));
		WISH.add(o);
		int dot = k.indexOf('.');
		if (dot > 0) stream.getAsJsonObject(k.substring(0, dot)).add(k.substring(dot + 1), o.get("v"));
		next = Math.min(next, Util.getMeasuringTimeMs() + 200);
	}

	/** Ein Gewinner, damit der Bot ihn im Twitch-Chat nennen kann. */
	static void winner(String kind, String name, String prize, double sum) {
		if (port == 0) return;
		JsonObject o = new JsonObject();
		o.addProperty("id", System.currentTimeMillis() + "-" + ++count);
		o.addProperty("kind", kind);
		o.addProperty("name", name);
		o.addProperty("prize", prize);
		o.addProperty("sum", sum > 0 ? Pay.show(sum) : "");
		NEWS.add(o);
		if (NEWS.size() > 10) NEWS.remove(0);
	}

	static void tick() {
		long now = Util.getMeasuringTimeMs();
		if (busy || now < next) return;
		next = now + 1500;
		if (port == 0 && !find()) {
			next = now + 15000;
			return;
		}
		if (!License.ok()) return;
		busy = true;
		List<JsonObject> sent = new ArrayList<>(NEWS), wish = new ArrayList<>(WISH);
		JsonObject state = state(sent);
		if (streaming()) {
			com.google.gson.JsonArray w = new com.google.gson.JsonArray();
			wish.forEach(w::add);
			state.add("stream", w);
		}
		if (SubAlarm.wantsFollowers()) state.addProperty("folgt", true);
		HttpRequest q = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/game")).timeout(Duration.ofSeconds(4))
			.header("X-Bot-Key", key).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(state.toString())).build();
		MinecraftClient mc = MinecraftClient.getInstance();
		http.sendAsync(q, HttpResponse.BodyHandlers.ofString()).whenComplete((r, e) -> mc.execute(() -> {
			busy = false;
			if (e != null || r.statusCode() != 200) {
				// Bot aus oder neu gestartet: später die Datei neu lesen
				port = 0;
				next = Util.getMeasuringTimeMs() + 10000;
				return;
			}
			NEWS.removeAll(sent);
			WISH.removeIf(w -> wish.stream().anyMatch(x -> x == w));
			try {
				JsonObject a = JsonParser.parseString(r.body()).getAsJsonObject();
				// während noch etwas wartet, bleibt stehen, was man gerade angeklickt hat
				if (!a.has("stream")) stream = null;
				else if (WISH.isEmpty()) {
					stream = a.getAsJsonObject("stream");
					end = stream.get("left").isJsonNull() ? -1 : Util.getMeasuringTimeMs() + stream.get("left").getAsLong();
				}
				if (a.has("folgt")) SubAlarm.followers(a.getAsJsonArray("folgt"));
				for (var c : a.getAsJsonArray("do")) run(c.getAsString());
			} catch (Exception ignored) {
			}
		}));
	}

	private static boolean find() {
		try {
			if (!Files.exists(FILE)) return false;
			JsonObject o = JsonParser.parseString(Files.readString(FILE)).getAsJsonObject();
			key = o.get("key").getAsString();
			port = o.get("port").getAsInt();
			if (http == null) http = HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(2)).build();
			return port > 0;
		} catch (Exception e) {
			return false;
		}
	}

	private static JsonObject state(List<JsonObject> news) {
		JsonObject o = new JsonObject(), g = new JsonObject(), a = new JsonObject();
		MinecraftClient mc = MinecraftClient.getInstance();
		o.addProperty("name", License.accountName());
		o.addProperty("world", mc.world != null);
		g.addProperty("module", Config.on("giveaway"));
		g.addProperty("on", Giveaway.active);
		g.addProperty("run", Giveaway.run);
		g.addProperty("paused", Giveaway.paused());
		g.addProperty("count", Giveaway.entrants.size());
		g.addProperty("left", Giveaway.active && !Giveaway.timeless() ? Giveaway.remainingMs() : 0);
		g.addProperty("item", Giveaway.prize().isEmpty() ? "" : Giveaway.prize().getCount() + "x " + Giveaway.prize().getName().getString());
		a.addProperty("module", Config.on("auction"));
		a.addProperty("on", Auction.live());
		a.addProperty("run", Auction.run);
		a.addProperty("test", Auction.test());
		a.addProperty("paused", Auction.paused());
		a.addProperty("left", Auction.remainingMs());
		a.addProperty("item", Auction.item().isEmpty() ? "" : Auction.item().getCount() + "x " + Auction.item().getName().getString());
		Auction.Bidder l = Auction.leader();
		a.addProperty("leader", l == null ? "" : l.name + "  ·  " + Pay.show(l.value()));
		o.add("giveaway", g);
		o.add("auction", a);
		com.google.gson.JsonArray n = new com.google.gson.JsonArray();
		news.forEach(n::add);
		o.add("news", n);
		return o;
	}

	private static void run(String cmd) {
		if (MinecraftClient.getInstance().world == null) return;
		switch (cmd) {
			case "ga_start" -> {
				if (!Giveaway.active) Giveaway.start();
			}
			case "ga_pause" -> Giveaway.togglePause();
			case "ga_draw" -> Giveaway.drawNow();
			case "ga_stop" -> Giveaway.stop();
			case "au_start" -> {
				if (!Auction.live()) Auction.start(false);
			}
			case "au_pause" -> Auction.togglePause();
			case "au_stop" -> {
				if (Auction.live()) Auction.cancel();
			}
			default -> {
			}
		}
	}
}
