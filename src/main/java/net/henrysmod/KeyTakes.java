package net.henrysmod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Eigene Tastaturen aus Tipp-Aufnahmen (mp3, wav, ogg). Die Dateien liegen nur auf diesem PC. Heißt eine Aufnahme wie eine eingebaute Tastatur
 * (zum Beispiel „Creamy.wav“), spielt diese Tastatur ab dann die Aufnahme.
 */
public final class KeyTakes {
	public record Take(String id, String name, String version, KeyTake.Strokes strokes) {}

	private static volatile Map<String, Take> takes = Map.of();
	private static boolean asked;

	private KeyTakes() {
	}

	private static Path dir() {
		return SoundMixer.dir().resolve("tastatur");
	}

	private static String base(Path p) {
		String n = p.getFileName().toString();
		return n.substring(0, n.lastIndexOf('.'));
	}

	private static String boardId(String name) {
		String n = name.trim().toLowerCase(Locale.ROOT);
		for (CreamyKeys.Board b : CreamyKeys.BOARDS) if (n.equals(b.id()) || n.equals(b.name().toLowerCase(Locale.ROOT))) return b.id();
		return "own" + Integer.toHexString(n.hashCode());
	}

	/** Beim ersten Gebrauch im Hintergrund einlesen. */
	static void start() {
		if (asked) return;
		asked = true;
		run(KeyTakes::read);
	}

	private static void run(Runnable r) {
		Thread t = new Thread(r, "henrys-takes");
		t.setDaemon(true);
		t.start();
	}

	private static synchronized void read() {
		Map<String, Take> m = new TreeMap<>();
		if (Files.isDirectory(dir())) try (var st = Files.list(dir())) {
			for (Path p : st.filter(q -> Soundboard.audio(q.getFileName().toString())).sorted().toList()) try {
				String id = boardId(base(p)), v = Long.toHexString(Files.getLastModifiedTime(p).toMillis() ^ Files.size(p) << 20);
				Take old = takes.get(id);
				KeyTake.Strokes s = old != null && old.version().equals(v) ? old.strokes() : KeyTake.cut(Soundboard.read(p));
				if (s != null) m.put(id, new Take(id, base(p), v, s));
			} catch (Throwable e) {
				org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Tipp-Aufnahme {} lässt sich nicht lesen", p.getFileName(), e);
			}
		} catch (Exception ignored) {
		}
		takes = m;
	}

	/** Hereingezogene Dateien: Tipp-Aufnahmen werden Tastaturen, alles andere kommt zu den einzelnen Sounds. done bekommt beide Anzahlen. */
	public static void add(List<Path> files, java.util.function.BiConsumer<Integer, Integer> done) {
		asked = true;
		run(() -> {
			List<Path> rest = new ArrayList<>();
			int n = 0;
			for (Path p : files) try {
				if (!Soundboard.audio(p.getFileName().toString())) continue;
				if (KeyTake.cut(Soundboard.read(p)) == null) {
					rest.add(p);
					continue;
				}
				Files.createDirectories(dir());
				Files.copy(p, dir().resolve(p.getFileName().toString()), StandardCopyOption.REPLACE_EXISTING);
				n++;
			} catch (Throwable e) {
				rest.add(p);
			}
			read();
			int k = n, o = rest.isEmpty() ? 0 : SoundMixer.importFiles(rest);
			net.minecraft.client.MinecraftClient.getInstance().execute(() -> done.accept(k, o));
		});
	}

	/** Alle Kopien der Aufnahmen aus dem Mod-Ordner entfernen; die Dateien des Spielers bleiben, wo sie sind. */
	public static void clear() {
		if (Files.isDirectory(dir())) try (var st = Files.list(dir())) {
			for (Path p : st.toList()) if (Soundboard.audio(p.getFileName().toString())) Files.deleteIfExists(p);
		} catch (Exception ignored) {
		}
		takes = Map.of();
	}

	public static Map<String, Take> all() {
		start();
		return takes;
	}

	static KeyTake.Strokes get(String board) {
		Take t = takes.get(board);
		return t == null ? null : t.strokes();
	}

	static String version(String board) {
		Take t = all().get(board);
		return t == null ? "0" : t.version();
	}
}
