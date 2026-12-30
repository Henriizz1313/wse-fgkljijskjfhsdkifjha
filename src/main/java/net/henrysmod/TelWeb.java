package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Der Ton beim Telefonieren: ein eigener unsichtbarer Browser, getrennt von Holo-TV und ohne Anmeldungen. Er läuft nur während eines Gesprächs
 * oder beim Aussuchen der Geräte. Das Mikrofon geht erst an, wenn beide im Gespräch sind (Tel.join), und mit dem Auflegen wieder aus.
 */
final class TelWeb {
	private static final ExecutorService WORK = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HenriizzMod-Telefon");
		t.setDaemon(true);
		return t;
	});
	private static Process proc;
	private static volatile WebSocket ws;
	private static volatile String host = "";
	private static CompletableFuture<?> queue = CompletableFuture.completedFuture(null);
	private static int nextId;
	private static final Map<Integer, CompletableFuture<JsonObject>> ANSWERS = new ConcurrentHashMap<>();

	private TelWeb() {
	}

	private static JsonObject obj(Object... kv) {
		JsonObject o = new JsonObject();
		for (int i = 0; i < kv.length; i += 2) {
			if (kv[i + 1] instanceof Boolean b) o.addProperty((String) kv[i], b);
			else if (kv[i + 1] instanceof com.google.gson.JsonElement e) o.add((String) kv[i], e);
			else o.addProperty((String) kv[i], String.valueOf(kv[i + 1]));
		}
		return o;
	}

	private static synchronized CompletableFuture<JsonObject> send(String method, JsonObject p) {
		CompletableFuture<JsonObject> f = new CompletableFuture<>();
		WebSocket s = ws;
		if (s == null) {
			f.completeExceptionally(new IllegalStateException("aus"));
			return f;
		}
		JsonObject o = obj("method", method, "params", p);
		o.addProperty("id", ++nextId);
		ANSWERS.put(nextId, f);
		String t = o.toString();
		queue = queue.handle((x, e) -> null).thenCompose(x -> s.sendText(t, true));
		return f.orTimeout(15, TimeUnit.SECONDS);
	}

	private static CompletableFuture<String> eval(String code) {
		return send("Runtime.evaluate", obj("expression", code, "awaitPromise", true, "returnByValue", true)).thenApply(r -> {
			try {
				return r.getAsJsonObject("result").getAsJsonObject("result").get("value").getAsString();
			} catch (Exception e) {
				return "";
			}
		});
	}

	private static final class Ears implements WebSocket.Listener {
		private final StringBuilder buf = new StringBuilder();

		@Override
		public CompletionStage<?> onText(WebSocket s, CharSequence d, boolean last) {
			buf.append(d);
			if (last) {
				try {
					JsonObject o = JsonParser.parseString(buf.toString()).getAsJsonObject();
					var f = o.has("id") ? ANSWERS.remove(o.get("id").getAsInt()) : null;
					if (f != null) f.complete(o);
				} catch (Exception ignored) {
					// nichts für uns
				}
				buf.setLength(0);
			}
			s.request(1);
			return null;
		}
	}

	/** Browser starten (falls er aus ist) und die leere Seite des Servers öffnen. */
	private static void ready(String h) throws Exception {
		if (ws == null || proc == null || !proc.isAlive()) {
			kill();
			String exe = HoloWeb.exe();
			if (exe == null) throw new IllegalStateException("Kein Chrome oder Edge gefunden");
			Path dir = FabricLoader.getInstance().getConfigDir().resolve("henrysmod-browser").resolve("telefon").toAbsolutePath(), port = dir.resolve("DevToolsActivePort");
			Files.createDirectories(dir);
			HoloWeb.closeOld(port);
			List<String> cmd = new ArrayList<>(List.of(exe, "--headless=new", "--remote-debugging-port=0", "--user-data-dir=" + dir, "--no-first-run", "--no-default-browser-check", "--disable-extensions", "--disable-sync", "--window-size=300,200",
				"--autoplay-policy=no-user-gesture-required", "--use-fake-ui-for-media-stream", "--disable-backgrounding-occluded-windows", "--disable-renderer-backgrounding", "--disable-background-timer-throttling", "--disk-cache-size=30000000"));
			// Testläufe: kein Ton und nie das echte Mikrofon
			if (Boolean.getBoolean("henrysmod.stumm")) cmd.addAll(List.of("--mute-audio", "--use-fake-device-for-media-stream"));
			cmd.add("about:blank");
			proc = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
			long end = System.currentTimeMillis() + 20_000;
			List<String> l = List.of();
			while (l.size() < 2) {
				if (System.currentTimeMillis() > end) throw new java.io.IOException("Browser antwortet nicht");
				Thread.sleep(40);
				if (Files.exists(port)) l = Files.readAllLines(port);
			}
			HttpClient http = HttpClient.newHttpClient();
			String target = null;
			while (target == null) {
				if (System.currentTimeMillis() > end) throw new java.io.IOException("keine Seite");
				for (var e : JsonParser.parseString(http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + l.get(0).strip() + "/json/list")).build(), HttpResponse.BodyHandlers.ofString()).body()).getAsJsonArray())
					if (e.getAsJsonObject().get("type").getAsString().equals("page")) target = e.getAsJsonObject().get("webSocketDebuggerUrl").getAsString();
				if (target == null) Thread.sleep(50);
			}
			ANSWERS.clear();
			queue = CompletableFuture.completedFuture(null);
			host = "";
			ws = http.newWebSocketBuilder().buildAsync(URI.create(target), new Ears()).get(10, TimeUnit.SECONDS);
			send("Page.enable", new JsonObject());
			var per = new com.google.gson.JsonArray();
			per.add("audioCapture");
			send("Browser.grantPermissions", obj("permissions", per));
			String js;
			try (var in = TelWeb.class.getResourceAsStream("/assets/henrysmod/tel.js")) {
				js = new String(in.readAllBytes(), StandardCharsets.UTF_8);
			}
			send("Page.addScriptToEvaluateOnNewDocument", obj("source", js)).get();
		}
		if (!host.equals(h)) {
			send("Page.navigate", obj("url", "https://" + h + "/config.js")).get();
			host = h;
		}
		for (int i = 0; i < 60; i++) {
			if (eval("String(location.host==='" + h + "'&&!!window.__tel&&document.readyState==='complete')").get().equals("true")) return;
			Thread.sleep(100);
		}
		throw new java.io.IOException("Der Anruf-Server antwortet nicht");
	}

	private static String quote(String s) {
		return new com.google.gson.JsonPrimitive(s).toString();
	}

	static void start(String h, String room, String key, String me, Consumer<String> fail) {
		Config c = Config.get();
		WORK.execute(() -> {
			try {
				if (host.equals(h)) host = "";
				ready(h);
				eval("__tel.start(" + quote(room) + "," + quote(key) + "," + quote(c.telMic) + "," + quote(c.telOut) + "," + String.format(Locale.ROOT, "%.2f", c.telVol) + "," + quote(me) + "," + c.telNoise + ")").get(25, TimeUnit.SECONDS);
			} catch (Exception e) {
				LoggerFactory.getLogger("henrysmod").warn("Telefon: Ton startet nicht: {}", e.toString());
				MinecraftClient.getInstance().execute(() -> fail.accept(e.getMessage() != null && e.getMessage().startsWith("Kein Chrome") ? e.getMessage() : "Der Ton startet nicht"));
			}
		});
	}

	/** Stand vom Gespräch als JSON; hält die Seite zugleich wach. */
	static CompletableFuture<String> info() {
		return ws == null ? CompletableFuture.completedFuture("") : eval("__tel.t=Date.now(),__tel.info()").exceptionally(e -> "");
	}

	static CompletableFuture<String> share() {
		return eval("__tel.share()");
	}

	static void unshare() {
		if (ws != null) eval("__tel.unshare()");
	}

	/** Nächstes Bild vom eigenen Bildschirm (JPEG als Base64). */
	static CompletableFuture<String> frame(String jpg) {
		return eval("__tel.frame('" + jpg + "')");
	}

	/** Neuestes Bild vom anderen: „Nummer,JPEG“, „=“ ohne Neues. */
	static CompletableFuture<String> view(int w, int last) {
		return eval("__tel.view(" + w + "," + last + ")");
	}

	static void mute(boolean on) {
		if (ws != null) eval("__tel.mute(" + on + ")");
	}

	static void noise(boolean on) {
		if (ws != null) eval("__tel.noise(" + on + ")");
	}

	static void volume(float v) {
		if (ws != null) eval("__tel.volume(" + String.format(Locale.ROOT, "%.2f", v) + ")");
	}

	static void out(String label) {
		if (ws != null) eval("__tel.sink(" + quote(label) + ")");
	}

	/** Angeschlossene Geräte: {"in" oder "out", Name}. Öffnet das Mikrofon nicht. */
	static void devices(String h, Consumer<List<String[]>> then) {
		WORK.execute(() -> {
			List<String[]> l = new ArrayList<>();
			try {
				ready(host.isEmpty() ? h : host);
				for (var e : JsonParser.parseString(eval("__tel.devices()").get()).getAsJsonArray()) l.add(new String[]{e.getAsJsonArray().get(0).getAsString(), e.getAsJsonArray().get(1).getAsString()});
			} catch (Exception e) {
				LoggerFactory.getLogger("henrysmod").warn("Telefon: Geräte nicht lesbar: {}", e.toString());
			}
			MinecraftClient.getInstance().execute(() -> then.accept(l));
		});
	}

	static boolean running() {
		return proc != null;
	}

	/** Auflegen: Mikrofon sofort loslassen und Browser schließen. */
	static void stop() {
		if (ws != null) eval("__tel.stop()");
		WORK.execute(TelWeb::kill);
	}

	private static void kill() {
		Process p = proc;
		if (ws != null) try {
			send("Browser.close", new JsonObject()).get(2, TimeUnit.SECONDS);
		} catch (Exception ignored) {
		}
		ws = null;
		proc = null;
		host = "";
		try {
			if (p != null && !p.waitFor(3, TimeUnit.SECONDS)) HoloWeb.end(p);
		} catch (InterruptedException ignored) {
		}
	}

	static void shutdown() {
		if (proc != null) kill();
	}
}
