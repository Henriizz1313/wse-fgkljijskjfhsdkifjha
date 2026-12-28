package net.henrysmod;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.toast.SystemToast;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

/**
 * Umzug: sichert Einstellungen, eigene Dateien, Texture Packs und Minecraft-Einstellungen außerhalb des Launchers.
 * Wird die Mod in einem anderen Launcher aktiviert, kommt der letzte Stand desselben Accounts automatisch zurück.
 * Alles bleibt auf diesem PC; Aktivierungs-Keys werden nicht mitgesichert.
 */
public final class Backup {
	private static final Logger LOG = LoggerFactory.getLogger("henrysmod");
	private static final String CONFIG = "henrysmod.json", OPTIONS = "options.txt", INFO = "info.json", MOD = "mod", PACKS = "resourcepacks";
	/** Gehört zum Gerät oder zum Fenster und zieht nicht mit um. */
	private static final Set<String> KEEP = Set.of("version", "lastServer", "fullscreen", "fullscreenResolution", "overrideWidth", "overrideHeight", "soundDevice");
	private static final long LINK = 1 << 20, SPARE = 2L << 30;

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HENRIIZZ-Umzug");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});

	/** Ein gesicherter Stand: aus welchem Ordner und von wann. */
	public record Saved(Path dir, String from, long time) {}

	private static volatile boolean busy;
	private static volatile String progress = "";
	private static long small, full = -1;

	private Backup() {
	}

	// ------------------------------------------------------------ Orte

	private static Path base() {
		String own = System.getProperty("henrysmod.backup"), os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT), home = System.getProperty("user.home"), app = System.getenv("APPDATA");
		if (own != null) return Path.of(own);
		if (os.contains("win")) return (app != null ? Path.of(app) : Path.of(home, "AppData", "Roaming")).resolve("HenriizzMod");
		return os.contains("mac") ? Path.of(home, "Library", "Application Support", "HenriizzMod") : Path.of(home, ".local", "share", "HenriizzMod");
	}

	private static Path game() {
		return FabricLoader.getInstance().getGameDir().toAbsolutePath().normalize();
	}

	private static Path account() {
		return base().resolve(License.accountName().trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_.-]", "_"));
	}

	private static Path mine() {
		return account().resolve(Integer.toHexString(game().toString().toLowerCase(Locale.ROOT).hashCode()));
	}

	private static Path modDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod");
	}

	private static Path configFile() {
		return FabricLoader.getInstance().getConfigDir().resolve(CONFIG);
	}

	/** Alle Stände dieses Accounts, der neueste zuerst. */
	public static List<Saved> list() {
		List<Saved> out = new ArrayList<>();
		if (License.accountName().isBlank() || !Files.isDirectory(account())) return out;
		try (var st = Files.list(account())) {
			for (Path d : st.toList()) try {
				if (!Files.exists(d.resolve(CONFIG))) continue;
				JsonObject o = JsonParser.parseString(Files.readString(d.resolve(INFO))).getAsJsonObject();
				out.add(new Saved(d, o.get("from").getAsString(), o.get("time").getAsLong()));
			} catch (Exception ignored) {
				// halb geschriebener Stand: überspringen
			}
		} catch (IOException ignored) {
		}
		out.sort((a, b) -> Long.compare(b.time(), a.time()));
		return out;
	}

	public static boolean isMine(Saved s) {
		return s.dir().equals(mine());
	}

	/** Lesbarer Name des Launchers zu einem Spielordner. */
	public static String launcher(String from) {
		String l = from.toLowerCase(Locale.ROOT).replace('\\', '/');
		String[][] known = {{"norisk", "NoRisk Client"}, {"modrinth", "Modrinth"}, {"prismlauncher", "Prism Launcher"}, {"curseforge", "CurseForge"}, {"lunarclient", "Lunar Client"}, {"feather", "Feather"}, {"labymod", "LabyMod"}, {"multimc", "MultiMC"}, {"atlauncher", "ATLauncher"}, {"badlion", "Badlion"}, {".minecraft", "Minecraft Launcher"}};
		for (String[] k : known) if (l.contains(k[0])) return k[1];
		return "Launcher";
	}

	// ------------------------------------------------------------ Sichern

	/** Einstellungen wurden gespeichert: gleich danach sichern. */
	public static void touch() {
		small = Util.getMeasuringTimeMs() + 4000;
	}

	/** Texture Packs neu geladen: auch die Dateien abgleichen. */
	public static void touchFiles() {
		full = Util.getMeasuringTimeMs() + 8000;
	}

	private static boolean may() {
		return !busy && Config.get().bkOn && License.ok();
	}

	public static void tick() {
		long now = Util.getMeasuringTimeMs();
		if (full == -1) full = now + 10_000;
		boolean f = full > 0 && now > full, s = small > 0 && now > small;
		if (!f && !s) return;
		if (f) full = 0;
		small = 0;
		if (may()) submit(f);
	}

	private static java.util.concurrent.Future<?> submit(boolean files) {
		Path dir = mine(), packs = MinecraftClient.getInstance().getResourcePackDir(), opt = MinecraftClient.getInstance().options.getOptionsFile().toPath();
		return WORKER.submit(() -> {
			try {
				save(dir, packs, opt, files);
			} catch (Throwable e) {
				LOG.warn("Umzug: Sichern hat nicht geklappt", e);
			}
		});
	}

	/** Beim Beenden noch einmal schnell den letzten Stand sichern. */
	public static void stop() {
		if (!may()) return;
		try {
			submit(false).get(4, TimeUnit.SECONDS);
		} catch (Exception ignored) {
		}
	}

	private static void save(Path dir, Path packs, Path opt, boolean files) throws IOException {
		if (!Files.exists(configFile())) return;
		JsonObject cfg;
		try {
			cfg = JsonParser.parseString(Files.readString(configFile())).getAsJsonObject();
		} catch (RuntimeException e) {
			return; // wird gerade geschrieben, beim nächsten Mal
		}
		cfg.remove("licenseKey");
		Files.createDirectories(dir);
		write(dir.resolve(CONFIG), cfg.toString());
		if (Files.exists(opt)) write(dir.resolve(OPTIONS), Files.readString(opt));
		if (files) {
			mirror(modDir(), dir.resolve(MOD), true, true);
			mirror(packs, dir.resolve(PACKS), true, true);
		}
		JsonObject info = new JsonObject();
		info.addProperty("from", game().toString());
		info.addProperty("time", System.currentTimeMillis());
		write(dir.resolve(INFO), info.toString());
	}

	/** Erst daneben schreiben, dann tauschen: so gibt es nie eine halbe Datei. */
	private static void write(Path to, String text) throws IOException {
		Path tmp = to.resolveSibling(to.getFileName() + ".tmp");
		Files.writeString(tmp, text);
		Files.move(tmp, to, StandardCopyOption.REPLACE_EXISTING);
	}

	/**
	 * Ordner abgleichen. replace = geänderte Dateien ersetzen, prune = im Ziel löschen, was es in der Quelle nicht mehr gibt
	 * (nur für unsere eigene Sicherung). Gibt zurück, wie viele Dateien nicht gingen.
	 */
	private static int mirror(Path from, Path to, boolean replace, boolean prune) throws IOException {
		if (!Files.isDirectory(from)) return 0;
		int[] bad = {0};
		Files.walkFileTree(from, new SimpleFileVisitor<>() {
			@Override
			public FileVisitResult visitFile(Path f, BasicFileAttributes a) {
				String rel = from.relativize(f).toString();
				if (!a.isRegularFile() || rel.endsWith(".tmp")) return FileVisitResult.CONTINUE;
				try {
					Path t = to.resolve(rel);
					if (Files.exists(t) && (!replace || Files.size(t) == a.size() && Files.getLastModifiedTime(t).toMillis() / 2000 == a.lastModifiedTime().toMillis() / 2000)) return FileVisitResult.CONTINUE;
					progress = f.getFileName().toString();
					put(f, t, a.size(), rel);
				} catch (IOException | RuntimeException e) {
					bad[0]++;
					LOG.warn("Umzug: {} ging nicht ({})", rel, e.toString());
				}
				return FileVisitResult.CONTINUE;
			}

			@Override
			public FileVisitResult visitFileFailed(Path f, IOException e) {
				bad[0]++;
				return FileVisitResult.CONTINUE;
			}
		});
		if (prune && bad[0] == 0 && Files.isDirectory(to)) try (var st = Files.walk(to)) {
			for (Path t : st.sorted(java.util.Comparator.reverseOrder()).toList())
				if (!t.equals(to) && !Files.exists(from.resolve(to.relativize(t).toString()))) try {
					Files.delete(t);
				} catch (IOException ignored) {
				}
		}
		return bad[0];
	}

	private static void put(Path f, Path t, long size, String rel) throws IOException {
		Files.createDirectories(t.getParent());
		Path tmp = t.resolveSibling(t.getFileName() + ".tmp");
		Files.deleteIfExists(tmp);
		boolean done = false;
		// Große fertige Dateien (Zip, Video, Bild) auf derselben Platte nur verknüpfen: kostet keinen Platz.
		// Selbst gemalte Texturen und Ordner-Packs werden echt kopiert, weil die Mod sie später ändert.
		boolean fixed = rel.toLowerCase(Locale.ROOT).matches(".*\\.(zip|mp4|webm|mov|gif|png|jpe?g|mp3|ogg|wav)") && !rel.startsWith("custom") && (rel.endsWith(".zip") || f.startsWith(modDir()) || f.toString().contains(java.io.File.separator + MOD + java.io.File.separator));
		if (size >= LINK && fixed) try {
			Files.createLink(tmp, f);
			done = true;
		} catch (IOException | UnsupportedOperationException ignored) {
		}
		if (!done) {
			if (Files.getFileStore(t.getParent()).getUsableSpace() < size + SPARE) throw new IOException("zu wenig freier Speicherplatz");
			Files.copy(f, tmp, StandardCopyOption.COPY_ATTRIBUTES);
		}
		Files.move(tmp, t, StandardCopyOption.REPLACE_EXISTING);
	}

	// ------------------------------------------------------------ Zurückholen

	public static boolean busy() {
		return busy;
	}

	/** Datei, die gerade kopiert wird. */
	public static String progress() {
		return progress;
	}

	/** Holt einen Stand; done bekommt am Ende (im Spiel-Thread) true, wenn alles geklappt hat. */
	public static void restore(Saved s, boolean packs, boolean options, Consumer<Boolean> done) {
		if (busy) return;
		busy = true;
		progress = "";
		MinecraftClient mc = MinecraftClient.getInstance();
		mc.options.write();
		Path packDir = mc.getResourcePackDir(), opt = mc.options.getOptionsFile().toPath();
		WORKER.submit(() -> {
			int bad = 0;
			boolean ok = false;
			try {
				bad += mirror(s.dir().resolve(MOD), modDir(), true, false);
				if (packs && Files.isDirectory(s.dir().resolve(PACKS))) {
					// fremde Packs, die es hier schon gibt, bleiben unberührt; nur die von der Mod gebauten werden ersetzt
					bad += mirror(s.dir().resolve(PACKS), packDir, false, false);
					try (var st = Files.list(s.dir().resolve(PACKS))) {
						for (Path p : st.toList()) if (Files.isDirectory(p) && p.getFileName().toString().startsWith("Henriizz ")) bad += mirror(p, packDir.resolve(p.getFileName().toString()), true, false);
					}
				}
				if (Files.exists(configFile())) Files.copy(configFile(), configFile().resolveSibling(CONFIG + ".vorher"), StandardCopyOption.REPLACE_EXISTING);
				write(configFile(), Files.readString(s.dir().resolve(CONFIG)));
				Path from = s.dir().resolve(OPTIONS);
				if ((options || packs) && Files.exists(from) && Files.exists(opt)) {
					Files.copy(opt, opt.resolveSibling(OPTIONS + ".vorher"), StandardCopyOption.REPLACE_EXISTING);
					write(opt, merge(Files.readString(opt), Files.readString(from), packs, options));
				}
				ok = true;
			} catch (Throwable e) {
				LOG.warn("Umzug: Holen hat nicht geklappt", e);
			}
			boolean fine = ok, all = ok && bad == 0;
			mc.execute(() -> {
				try {
					if (fine) apply(mc);
				} catch (Throwable e) {
					LOG.warn("Umzug: Übernehmen hat nicht geklappt", e);
				} finally {
					busy = false;
				}
				if (fine) SystemToast.add(mc.getToastManager(), SystemToast.Type.PERIODIC_NOTIFICATION, Text.literal("Henriizz Mod"), Text.literal(Lang.t(all ? "Deine Einstellungen sind wieder da" : "Einstellungen geholt, aber ein paar Dateien fehlen")));
				done.accept(fine);
			});
		});
	}

	static String merge(String now, String saved, boolean packs, boolean options) {
		Map<String, String> m = new LinkedHashMap<>();
		now.lines().forEach(l -> split(l, m));
		Map<String, String> add = new LinkedHashMap<>();
		saved.lines().forEach(l -> split(l, add));
		add.forEach((k, v) -> {
			boolean pack = k.equals("resourcePacks") || k.equals("incompatibleResourcePacks");
			if (pack ? packs : options && !KEEP.contains(k)) m.put(k, v);
		});
		StringBuilder b = new StringBuilder();
		m.forEach((k, v) -> b.append(k).append(':').append(v).append('\n'));
		return b.toString();
	}

	private static void split(String line, Map<String, String> to) {
		int i = line.indexOf(':');
		if (i > 0) to.put(line.substring(0, i), line.substring(i + 1));
	}

	private static void apply(MinecraftClient mc) {
		Config.reload();
		mc.options.load();
		mc.getLanguageManager().setLanguage(mc.options.language);
		mc.getResourcePackManager().scanPacks();
		mc.options.addResourcePackProfilesToManager(mc.getResourcePackManager());
		mc.onResolutionChanged();
		mc.reloadResources();
	}
}
