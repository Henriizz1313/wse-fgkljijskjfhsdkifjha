package net.henrysmod;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.MinecraftClient;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Online-Abgleich mit dem HenriizzMod-Server: meldet alle 45 s (und sofort nach Änderungen) Name, Key und Cosmetics
 * und bekommt die Liste aller Mod-Nutzer mit deren Cosmetics zurück.
 */
public final class Online {
	public static final String URL = "WIRD_BEIM_EINRICHTEN_GESETZT";
	private static final long INTERVAL = 45_000, ONLINE_MS = 120_000;
	private static final Gson GSON = new Gson();
	private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(8)).build();

	public record Player(String name, long seen, Cosmetics.Profile cos) {}

	private static volatile Map<String, Player> players = Map.of();
	private static volatile List<Player> list = List.of();
	private static volatile long clockOffset, nextMs;
	private static volatile boolean busy;
	private static volatile String status = "Verbinde ...";
	private static String lastSent = "";

	private Online() {
	}

	public static void tick() {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		if (mc.player == null || !cfg.onlineCos || !License.ok() || !URL.startsWith("https://")) return;
		String cos = GSON.toJson(Cosmetics.Profile.of(cfg));
		long now = System.currentTimeMillis();
		boolean changed = !cos.equals(lastSent);
		if (busy || (now < nextMs && !(changed && now > nextMs - INTERVAL + 5000))) return;
		busy = true;
		lastSent = cos;
		nextMs = now + INTERVAL;
		JsonObject body = new JsonObject();
		body.addProperty("name", License.accountName());
		body.addProperty("key", License.keyFor(License.accountName()));
		body.add("cos", JsonParser.parseString(cos));
		HttpRequest req = HttpRequest.newBuilder(URI.create(URL)).timeout(Duration.ofSeconds(10))
			.header("content-type", "application/json")
			.POST(HttpRequest.BodyPublishers.ofString(body.toString())).build();
		HTTP.sendAsync(req, HttpResponse.BodyHandlers.ofString()).whenComplete((r, e) -> {
			busy = false;
			if (e != null) {
				status = "Server nicht erreichbar";
				return;
			}
			if (r.statusCode() != 200) {
				status = "Fehler vom Server (" + r.statusCode() + ")";
				return;
			}
			try {
				parse(r.body());
				status = "";
			} catch (Exception ex) {
				status = "Antwort nicht lesbar";
			}
		});
	}

	private static void parse(String json) {
		JsonObject o = JsonParser.parseString(json).getAsJsonObject();
		clockOffset = o.get("now").getAsLong() - System.currentTimeMillis();
		JsonArray arr = o.getAsJsonArray("players");
		Map<String, Player> map = new HashMap<>();
		List<Player> l = new ArrayList<>();
		for (JsonElement el : arr) {
			JsonObject p = el.getAsJsonObject();
			Cosmetics.Profile cos = GSON.fromJson(p.get("cos"), Cosmetics.Profile.class);
			if (cos == null) cos = new Cosmetics.Profile();
			cos.fixNulls();
			Player pl = new Player(p.get("name").getAsString(), p.get("seen").getAsLong(), cos);
			map.put(pl.name().toLowerCase(), pl);
			l.add(pl);
		}
		players = map;
		list = l;
	}

	public static boolean isOnline(Player p) {
		return System.currentTimeMillis() + clockOffset - p.seen() < ONLINE_MS;
	}

	/** Cosmetics eines anderen Spielers, wenn er die Mod gerade online hat, sonst null. */
	public static Cosmetics.Profile profile(String name) {
		if (!Config.get().onlineCos) return null;
		Player p = players.get(name.toLowerCase());
		return p != null && isOnline(p) ? p.cos() : null;
	}

	public static List<Player> all() {
		return list;
	}

	public static long agoMs(Player p) {
		return System.currentTimeMillis() + clockOffset - p.seen();
	}

	public static String status() {
		if (!URL.startsWith("https://")) return "Server noch nicht eingerichtet";
		return status;
	}
}
