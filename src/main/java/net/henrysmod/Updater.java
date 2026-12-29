package net.henrysmod;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

/** Automatische Updates: im Hintergrund nachsehen und laden, beim Schließen des Spiels tauschen (UpdateSwap). */
public final class Updater {
	private static final Logger LOG = LoggerFactory.getLogger("henrysmod");
	private static final String INFO = "https://raw.githubusercontent.com/Henriizz1313/wse-fgkljijskjfhsdkifjha/main/update.json";
	private static final long EVERY = 20 * 60_000L;
	private static final int TRIES = 3;

	private static volatile String status = "";
	/** Geladen und geprüft, wartet auf das Schließen. */
	private static volatile UpdateInfo ready;
	private static volatile boolean told;
	private static Path mod;

	private Updater() {
	}

	public static String version() {
		return FabricLoader.getInstance().getModContainer("henrysmod").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	/** Kurzer Stand für die Einstellungen. */
	public static String status() {
		return status;
	}

	private static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod-update").toAbsolutePath();
	}

	private static Path file(UpdateInfo u) {
		return dir().resolve(u.version() + ".jar");
	}

	public static void start() {
		try {
			var origin = FabricLoader.getInstance().getModContainer("henrysmod").orElseThrow().getOrigin();
			if (origin.getKind() != net.fabricmc.loader.api.metadata.ModOrigin.Kind.PATH || origin.getPaths().size() != 1) return;
			Path p = origin.getPaths().get(0).toAbsolutePath();
			if (!Files.isRegularFile(p) || !p.toString().endsWith(".jar")) return;
			// manche Launcher legen den Mod-Ordner nur als Verknüpfung an
			mod = p.getParent().toRealPath().resolve(p.getFileName());
		} catch (Exception e) {
			LOG.warn("Update: Mod-Datei nicht gefunden", e);
			return;
		}
		Thread t = new Thread(Updater::loop, "Henriizz-Update");
		t.setDaemon(true);
		t.start();
		Runtime.getRuntime().addShutdownHook(new Thread(Updater::swap, "Henriizz-Update-Tausch"));
	}

	private static void loop() {
		try {
			Thread.sleep(8000);
			while (true) {
				if (Config.get().autoUpdate) try {
					check();
				} catch (InterruptedException e) {
					throw e;
				} catch (Exception e) {
					status = "Gerade keine Verbindung";
					LOG.info("Update: {}", e.toString());
				}
				Thread.sleep(EVERY);
			}
		} catch (InterruptedException ignored) {
		}
	}

	private static void check() throws Exception {
		try (HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(15)).build()) {
			var r = http.send(HttpRequest.newBuilder(URI.create(INFO)).timeout(Duration.ofSeconds(20)).build(), HttpResponse.BodyHandlers.ofString());
			if (r.statusCode() != 200) throw new java.io.IOException("Antwort " + r.statusCode());
			UpdateInfo u = UpdateInfo.read(r.body());
			boolean newer = u.newerThan(version());
			if (newer && ready != null && !u.newerThan(ready.version())) return;
			// noch neuer als das schon geladene Update: das alte zählt nicht mehr
			ready = null;
			clean(newer ? u : null);
			if (!newer) {
				status = "Du hast die neueste Version";
				return;
			}
			if (tries(u) >= TRIES) {
				// der Launcher holt wohl immer die alte Datei zurück: nicht ewig weiterversuchen
				status = "Update klappt nicht von allein, bitte einmal selbst installieren";
				if (!told) toast(status);
				told = true;
				return;
			}
			Path f = file(u);
			if (!good(f, u)) {
				load(http, u, f);
				if (!good(f, u)) {
					Files.deleteIfExists(f);
					throw new java.io.IOException("Datei kam nicht heil an");
				}
			}
			ready = u;
			status = Lang.t("Bereit, starte Minecraft neu:") + " " + u.version();
			LOG.info("Update: {} ist bereit für {}", u.version(), mod);
			toast(Lang.t("Update bereit, starte Minecraft neu"));
		}
	}

	private static boolean good(Path f, UpdateInfo u) throws Exception {
		return Files.isRegularFile(f) && Files.size(f) == u.size() && UpdateSwap.sha256(f).equals(u.sha256());
	}

	private static void load(HttpClient http, UpdateInfo u, Path f) throws Exception {
		Files.createDirectories(dir());
		Path part = f.resolveSibling(f.getFileName() + ".part");
		var r = http.send(HttpRequest.newBuilder(URI.create(u.url())).timeout(Duration.ofSeconds(30)).build(), HttpResponse.BodyHandlers.ofInputStream());
		try (var in = r.body(); var out = Files.newOutputStream(part)) {
			if (r.statusCode() != 200) throw new java.io.IOException("Antwort " + r.statusCode());
			byte[] b = new byte[1 << 16];
			long sum = 0;
			for (int n; (n = in.read(b)) > 0; ) {
				sum += n;
				if (sum > u.size()) throw new java.io.IOException("Datei zu groß");
				out.write(b, 0, n);
				status = Lang.t("Update wird geladen") + " " + sum * 100 / u.size() + "%";
			}
		}
		Files.move(part, f, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
	}

	/** Alte geladene Dateien weg, nur die gebrauchte bleibt. */
	private static void clean(UpdateInfo keep) {
		if (!Files.isDirectory(dir())) return;
		try (var st = Files.list(dir())) {
			for (Path p : st.toList()) {
				String n = p.getFileName().toString();
				if (keep != null && (n.equals(keep.version() + ".jar") || n.equals("versuche.txt"))) continue;
				if (n.matches("[\\d.]+\\.jar(\\.part)?|versuche\\.txt")) Files.deleteIfExists(p);
			}
		} catch (Exception ignored) {
			// noch in Benutzung: beim nächsten Mal
		}
	}

	private static int tries(UpdateInfo u) {
		try {
			String[] s = Files.readString(dir().resolve("versuche.txt")).strip().split(" ");
			return s[0].equals(u.version()) ? Integer.parseInt(s[1]) : 0;
		} catch (Exception e) {
			return 0;
		}
	}

	/** Beim Beenden: das Tausch-Programm aus der neuen Datei starten, es wartet auf das Ende dieses Prozesses. */
	private static void swap() {
		UpdateInfo u = ready;
		if (u == null || !Config.get().autoUpdate) return;
		try {
			Files.writeString(dir().resolve("versuche.txt"), u.version() + " " + (tries(u) + 1));
			String exe = ProcessHandle.current().info().command().filter(c -> c.toLowerCase(java.util.Locale.ROOT).matches(".*[/\\\\]javaw?(\\.exe)?")).orElse(Path.of(System.getProperty("java.home"), "bin", "java").toString());
			ProcessBuilder b = new ProcessBuilder(List.of(exe, "-Xmx64m", "-cp", file(u).toString(), "net.henrysmod.UpdateSwap",
				String.valueOf(ProcessHandle.current().pid()), file(u).toString(), mod.toString(), u.sha256()));
			b.environment().remove("JAVA_TOOL_OPTIONS");
			b.environment().remove("_JAVA_OPTIONS");
			b.directory(dir().toFile()).redirectErrorStream(true).redirectOutput(dir().resolve("tausch.log").toFile());
			b.start();
		} catch (Exception e) {
			LOG.warn("Update: Tausch nicht gestartet", e);
		}
	}

	private static void toast(String text) {
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.execute(() -> SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal("Henriizz Mod"), Text.literal(Lang.t(text))));
	}
}
