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

	private Bot() {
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
		List<JsonObject> sent = new ArrayList<>(NEWS);
		HttpRequest q = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/game")).timeout(Duration.ofSeconds(4))
			.header("X-Bot-Key", key).header("Content-Type", "application/json").POST(HttpRequest.BodyPublishers.ofString(state(sent).toString())).build();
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
			try {
				for (var c : JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("do")) run(c.getAsString());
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
