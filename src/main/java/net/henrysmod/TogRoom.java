package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import net.fabricmc.loader.api.FabricLoader;
import net.henrysmod.gui.SmoothTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.system.MemoryUtil;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Raum für „Zusammen gucken“: Der Besitzer schickt sein Video live an die Zuschauer, sie brauchen die Seite selbst gar nicht. Läuft wie das
 * Bildschirmteilen verschlüsselt über den Anruf-Server (niemand sieht eine IP-Adresse), aber getrennt vom Telefon und immer ohne Mikrofon.
 * Raum und Schlüssel werden aus einem Zufallswert berechnet, den nur die eingeladenen Mods bekommen.
 */
final class TogRoom {
	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("henrysmod");

	final byte[] seed;
	final int hostNo;
	private final boolean mine;
	private final String dir, room, key;
	private final Identifier id;
	private volatile boolean closed;
	/** Hat nicht geklappt. */
	volatile boolean failed;
	private volatile boolean joined;
	private Process proc;
	private volatile WebSocket ws;
	private volatile TelLink link;
	private CompletableFuture<?> queue = CompletableFuture.completedFuture(null);
	private int nextId;
	private final Map<Integer, CompletableFuture<JsonObject>> answers = new ConcurrentHashMap<>();
	private long askMs;
	private boolean asking;
	/** Letzter Stand vom Raum, für Fehlersuche. */
	volatile String info = "";

	TogRoom(byte[] seed, int hostNo, boolean mine, String dir) {
		this.seed = seed;
		this.hostNo = hostNo;
		this.mine = mine;
		this.dir = dir;
		room = "hz" + java.util.HexFormat.of().formatHex(hash(seed, "raum"), 0, 16);
		key = Base64.getEncoder().encodeToString(hash(seed, "schluessel"));
		id = Identifier.of("henrysmod", "zusammen_" + dir);
		Thread t = new Thread(this::run, "HenriizzMod-Zusammen");
		t.setDaemon(true);
		t.start();
	}

	private static byte[] hash(byte[] seed, String use) {
		try {
			MessageDigest d = MessageDigest.getInstance("SHA-256");
			d.update(seed);
			return d.digest(use.getBytes(StandardCharsets.US_ASCII));
		} catch (Exception e) {
			throw new IllegalStateException(e);
		}
	}

	boolean ready() {
		return joined && !failed && !closed;
	}

	private void run() {
		try {
			open();
			eval("__tel.nomic=true;__tel.link('" + link.url() + "')");
			eval("__tel.start('" + room + "','" + key + "','',''," + (mine ? "0" : String.format(Locale.ROOT, "%.3f", Math.max(0, Math.min(1, Config.get().hoVolume)))) + ",'{}',false)").get(25, TimeUnit.SECONDS);
			long end = System.currentTimeMillis() + 20_000;
			for (String s = ""; !s.equals("drin") && !s.equals("ton"); s = eval("__tel.t=Date.now(),__tel.st").get()) {
				if (closed) return;
				if (s.equals("fehler") || s.equals("ende") || System.currentTimeMillis() > end) throw new java.io.IOException("Raum: " + s);
				Thread.sleep(100);
			}
			joined = true;
			if (!mine) return;
			if (!eval("__tel.share(1080)").get(15, TimeUnit.SECONDS).equals("1")) throw new java.io.IOException("Teilen geht nicht");
			for (Runnable r : new Runnable[]{this::hear, this::watch}) {
				Thread t = new Thread(r, "HenriizzMod-Zusammen");
				t.setDaemon(true);
				t.start();
			}
			send();
		} catch (Exception e) {
			if (closed) return;
			LOG.warn("Zusammen gucken: {}", e.toString());
			failed = true;
			close();
		}
	}

	/** Jede halbe Sekunde vom Spiel: hält den Raum wach und merkt, wenn er weg ist. */
	void tick() {
		long now = Util.getMeasuringTimeMs();
		if (!joined || closed || asking || now - askMs < 1000) return;
		askMs = now;
		asking = true;
		eval("__tel.t=Date.now(),__tel.info()").whenComplete((r, e) -> {
			asking = false;
			if (closed || r == null || !r.startsWith("{")) return;
			info = r;
			String s = JsonParser.parseString(r).getAsJsonObject().get("st").getAsString();
			if (s.equals("fehler") || s.equals("ende")) {
				failed = true;
				close();
			}
		});
	}

	void volume() {
		if (!mine) eval(String.format(Locale.ROOT, "__tel.volume(%.3f)", Math.max(0, Math.min(1, Config.get().hoVolume))));
	}

	// ------------------------------------------------------------ Besitzer: nur das Video rausschicken

	/** Ausschnitt vom Video auf der Seite (Anteile), null = gerade keins zu sehen oder etwas liegt darüber. */
	private volatile float[] crop;
	private record Frame(byte[] d, int w, int h, float[] crop, long at) {}

	private final AtomicReference<Frame> fresh = new AtomicReference<>();
	private volatile Frame ready;
	private final byte[][] ring = new byte[6][];
	private int ringAt;

	/** Neues Bild der Seite (RGBA). Geht erst raus, wenn die Seite danach bestätigt hat, dass dort wirklich nur das Video war. */
	void frame(long px, int w, int h) {
		float[] k = crop;
		if (!mine || closed || k == null) return;
		int x = Math.max(0, Math.round(k[0] * w)), y = Math.max(0, Math.round(k[1] * h)), cw = Math.min(w - x, Math.round(k[2] * w)), ch = Math.min(h - y, Math.round(k[3] * h));
		if (cw < 64 || ch < 64) return;
		int[] z = TelFrame.fit(cw, ch, 1920, 1080);
		int n = 8 + z[0] * z[1] * 3 / 2, i = ringAt = (ringAt + 1) % ring.length;
		if (ring[i] == null || ring[i].length != n) ring[i] = new byte[n];
		TelFrame.i420rgba(px, w, x, y, cw, ch, ring[i], 8, z[0], z[1]);
		fresh.set(new Frame(ring[i], z[0], z[1], k, System.nanoTime()));
	}

	/** Fragt laufend, wo das Video liegt, und gibt die Bilder frei. */
	private void watch() {
		while (!closed) try {
			long t = System.nanoTime();
			String r = HoloWeb.state == HoloWeb.State.ON ? HoloWeb.ask("__holo.spot()").completeOnTimeout("", 2, TimeUnit.SECONDS).get() : "";
			float[] k = null;
			String[] a = r.split("\\|");
			if (a.length == 4) {
				k = new float[4];
				for (int i = 0; i < 4; i++) k[i] = Float.parseFloat(a[i]);
			}
			Frame f = fresh.get();
			if (f != null && f.at <= t) {
				fresh.compareAndSet(f, null);
				if (Arrays.equals(f.crop, k)) ready = f;
			}
			if (!Arrays.equals(crop, k)) crop = k;
			Thread.sleep(15);
		} catch (Exception e) {
			crop = null;
			if (e instanceof InterruptedException) return;
		}
	}

	private void send() throws InterruptedException {
		Frame last = null;
		long sentAt = 0, due = 0;
		while (!closed) {
			TelLink l = link;
			if (l == null || !l.open()) {
				Thread.sleep(50);
				continue;
			}
			if (!l.ready(400) && System.nanoTime() - sentAt < 1_000_000_000L) continue;
			long rest = due - System.nanoTime();
			if (rest > 1_000_000) Thread.sleep(rest / 1_000_000);
			// nichts Neues: das letzte Bild nochmal, damit es bei den anderen stehen bleibt
			for (long end = System.nanoTime() + 200_000_000L; ready == last && System.nanoTime() < end && !closed; ) Thread.sleep(2);
			Frame f = ready;
			sentAt = System.nanoTime();
			due = Math.max(due, sentAt - 20_000_000L) + 1_000_000_000L / l.fps;
			if (f == null) f = dark();
			last = f;
			TelLink.head(f.d, 1, f.w, f.h);
			l.send(f.d, f.d.length);
		}
	}

	private static Frame dark() {
		byte[] d = new byte[8 + 640 * 360 * 3 / 2];
		Arrays.fill(d, 8, 8 + 640 * 360, (byte) 16);
		Arrays.fill(d, 8 + 640 * 360, d.length, (byte) 128);
		return new Frame(d, 640, 360, null, 0);
	}

	/** Nur der Ton vom Holo-Browser, nie das Mikrofon oder anderes vom PC. */
	private void hear() {
		WinCom.Sound s = null;
		long of = 0, tryMs = 0;
		try {
			for (; !closed; Thread.sleep(15)) {
				long p = HoloWeb.state == HoloWeb.State.ON ? HoloWeb.pid() : 0;
				if (s != null && p != of) {
					s.close();
					s = null;
					eval("__tel.sound(false)");
				}
				if (s == null && p != 0 && System.currentTimeMillis() - tryMs > 5000 && !Boolean.getBoolean("henrysmod.stumm")) {
					tryMs = System.currentTimeMillis();
					try {
						s = new WinCom.Sound((int) p, false);
						of = p;
						eval("__tel.sound(true)");
					} catch (RuntimeException | LinkageError e) {
						LOG.warn("Zusammen gucken: Ton geht nicht: {}", e.toString());
					}
				}
				if (s == null) continue;
				byte[] b = s.read();
				TelLink l = link;
				if (b.length == 0 || l == null) continue;
				byte[] d = new byte[8 + b.length];
				d[0] = 2;
				// jeder stellt seine Lautstärke selbst ein, also die vom Besitzer wieder herausrechnen
				float k = 1 / Math.max(0.02f, Math.min(1, Config.get().hoVolume));
				for (int i = 0; i + 1 < b.length; i += 2) {
					int v = Math.max(-32768, Math.min(32767, Math.round((short) (b[i] & 255 | b[i + 1] << 8) * k)));
					d[8 + i] = (byte) v;
					d[9 + i] = (byte) (v >> 8);
				}
				l.send(d, d.length);
			}
		} catch (InterruptedException ignored) {
			// fertig
		} finally {
			if (s != null) s.close();
		}
	}

	// ------------------------------------------------------------ Zuschauer: Bild zeigen

	private record Pic(ByteBuffer px, int w, int h) {}

	private final AtomicReference<Pic> got = new AtomicReference<>();
	private volatile long wantMs, gotMs;
	private SmoothTexture tex;
	private boolean has;

	private void got(byte[] d, int fmt, int w, int h) {
		if (closed || mine) return;
		Pic old = got.getAndSet(new Pic(TelFrame.rgba(d, 8, fmt, w, h), w, h));
		if (old != null) MemoryUtil.memFree(old.px);
		gotMs = Util.getMeasuringTimeMs();
		wantMs = 0;
	}

	/** Kommt gerade ein Bild an? */
	boolean live() {
		return !mine && !closed && gotMs > 0 && Util.getMeasuringTimeMs() - gotMs < 6000;
	}

	/** Nächstes Bild bestellen; auch wenn das Hologramm kurz verdeckt ist, sonst sieht es aus, als käme nichts an. */
	void want() {
		long now = Util.getMeasuringTimeMs();
		TelLink l = link;
		if (mine || l == null || wantMs != 0 && now - wantMs < 1500) return;
		wantMs = now;
		l.want(1920);
	}

	Identifier texture() {
		if (!live()) return null;
		want();
		Pic p = got.getAndSet(null);
		if (p != null) {
			if (tex == null || tex.getImage() == null || tex.getImage().getWidth() != p.w || tex.getImage().getHeight() != p.h) {
				tex = new SmoothTexture("henrysmod zusammen", new NativeImage(p.w, p.h, false));
				MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
			}
			MemoryUtil.memCopy(MemoryUtil.memAddress(p.px), tex.getImage().imageId(), (long) p.w * p.h * 4);
			tex.upload();
			MemoryUtil.memFree(p.px);
			has = true;
		}
		return has ? id : null;
	}

	float ratio() {
		return has && tex.getImage() != null ? tex.getImage().getWidth() / (float) tex.getImage().getHeight() : 16 / 9f;
	}

	// ------------------------------------------------------------ Unsichtbarer Browser

	private synchronized CompletableFuture<JsonObject> send(String method, JsonObject p) {
		CompletableFuture<JsonObject> f = new CompletableFuture<>();
		WebSocket s = ws;
		if (s == null) {
			f.completeExceptionally(new IllegalStateException("aus"));
			return f;
		}
		JsonObject o = new JsonObject();
		int n = ++nextId;
		o.addProperty("id", n);
		o.addProperty("method", method);
		o.add("params", p);
		answers.put(n, f);
		String t = o.toString();
		queue = queue.handle((x, e) -> null).thenCompose(x -> s.sendText(t, true));
		return f.orTimeout(15, TimeUnit.SECONDS).whenComplete((x, e) -> answers.remove(n));
	}

	private static JsonObject one(String k, String v) {
		JsonObject o = new JsonObject();
		o.add(k, new JsonPrimitive(v));
		return o;
	}

	CompletableFuture<String> eval(String code) {
		JsonObject p = one("expression", code);
		p.addProperty("awaitPromise", true);
		p.addProperty("returnByValue", true);
		return send("Runtime.evaluate", p).thenApply(r -> {
			try {
				return r.getAsJsonObject("result").getAsJsonObject("result").get("value").getAsString();
			} catch (Exception e) {
				return "";
			}
		});
	}

	private final class Ears implements WebSocket.Listener {
		private final StringBuilder buf = new StringBuilder();

		@Override
		public CompletionStage<?> onText(WebSocket s, CharSequence d, boolean last) {
			buf.append(d);
			if (last) {
				try {
					JsonObject o = JsonParser.parseString(buf.toString()).getAsJsonObject();
					var f = o.has("id") ? answers.remove(o.get("id").getAsInt()) : null;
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

	private void open() throws Exception {
		String exe = Browsers.auto();
		if (exe == null) throw new IllegalStateException("Kein passender Browser gefunden");
		Path d = FabricLoader.getInstance().getConfigDir().resolve("henrysmod-browser").resolve(dir).toAbsolutePath(), port = d.resolve("DevToolsActivePort");
		Files.createDirectories(d);
		HoloWeb.closeOld(port);
		link = new TelLink(this::got);
		if (closed) {
			link.close();
			return;
		}
		List<String> cmd = new ArrayList<>(List.of(exe, "--headless=new", "--remote-debugging-port=0", "--user-data-dir=" + d, "--no-first-run", "--no-default-browser-check", "--disable-extensions", "--disable-sync", "--window-size=300,200",
			"--autoplay-policy=no-user-gesture-required", "--disable-backgrounding-occluded-windows", "--disable-renderer-backgrounding", "--disable-background-timer-throttling", "--disk-cache-size=30000000",
			"--disable-features=CalculateNativeWinOcclusion,LocalNetworkAccessChecks,LocalNetworkAccessChecksWebSockets,BlockInsecurePrivateNetworkRequests"));
		if (Boolean.getBoolean("henrysmod.stumm")) cmd.add("--mute-audio");
		cmd.add("about:blank");
		proc = new ProcessBuilder(cmd).redirectErrorStream(true).redirectOutput(ProcessBuilder.Redirect.DISCARD).start();
		long end = System.currentTimeMillis() + 20_000;
		List<String> l = List.of();
		while (l.size() < 2) {
			if (closed || System.currentTimeMillis() > end) throw new java.io.IOException("Browser antwortet nicht");
			Thread.sleep(40);
			if (Files.exists(port)) l = Files.readAllLines(port);
		}
		HttpClient http = HttpClient.newHttpClient();
		String target = null;
		while (target == null) {
			if (closed || System.currentTimeMillis() > end) throw new java.io.IOException("keine Seite");
			for (var e : JsonParser.parseString(http.send(HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + l.get(0).strip() + "/json/list")).build(), HttpResponse.BodyHandlers.ofString()).body()).getAsJsonArray())
				if (e.getAsJsonObject().get("type").getAsString().equals("page")) target = e.getAsJsonObject().get("webSocketDebuggerUrl").getAsString();
			if (target == null) Thread.sleep(50);
		}
		ws = http.newWebSocketBuilder().buildAsync(URI.create(target), new Ears()).get(10, TimeUnit.SECONDS);
		send("Page.enable", new JsonObject());
		String js;
		try (var in = TogRoom.class.getResourceAsStream("/assets/henrysmod/tel.js")) {
			js = new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
		send("Page.addScriptToEvaluateOnNewDocument", one("source", js)).get();
		String h = Tel.HOSTS[hostNo];
		send("Page.navigate", one("url", "https://" + h + "/config.js")).get();
		for (int i = 0; i < 80; i++) {
			if (eval("String(location.host==='" + h + "'&&!!window.__tel&&document.readyState==='complete')").get().equals("true")) return;
			Thread.sleep(100);
		}
		throw new java.io.IOException("Der Server antwortet nicht");
	}

	void close() {
		if (closed) return;
		closed = true;
		Thread t = new Thread(this::kill, "HenriizzMod-Zusammen-Ende");
		t.setDaemon(true);
		t.start();
		Pic p = got.getAndSet(null);
		if (p != null) MemoryUtil.memFree(p.px);
	}

	/** Raum verlassen und Browser schließen. */
	void kill() {
		closed = true;
		if (ws != null) try {
			eval("__tel.stop()").get(1, TimeUnit.SECONDS);
		} catch (Exception ignored) {
			// dann eben hart
		}
		if (ws != null) send("Browser.close", new JsonObject());
		if (link != null) link.close();
		Process p = proc;
		if (p != null) try {
			if (!p.waitFor(2, TimeUnit.SECONDS)) HoloWeb.end(p);
		} catch (InterruptedException e) {
			HoloWeb.end(p);
		}
		ws = null;
	}
}
