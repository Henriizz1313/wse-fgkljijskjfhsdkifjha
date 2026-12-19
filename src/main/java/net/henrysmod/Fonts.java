package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.resource.ResourcePackManager;

import java.awt.Font;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

/**
 * Modul "Schriftart": nutzt die auf dem PC installierten Schriften (TTF/OTF) und legt die gewählte als
 * Minecraft-Standardschrift in das Resource Pack "Henriizz Schrift".
 */
public final class Fonts {
	public record F(String name, Path file) {}

	public static final String PACK_NAME = "Henriizz Schrift";
	public static final String PACK_ID = "file/" + PACK_NAME;
	private static volatile List<F> list;
	private static volatile boolean loading;
	private static final Map<Path, Font> AWT = new HashMap<>();

	private Fonts() {
	}

	/** Alle brauchbaren Schriften (wird beim ersten Aufruf im Hintergrund gesucht). */
	public static List<F> list() {
		if (list == null && !loading) {
			loading = true;
			Thread t = new Thread(Fonts::scan, "henrysmod-fonts");
			t.setDaemon(true);
			t.start();
		}
		return list == null ? List.of() : list;
	}

	public static boolean loading() {
		return list == null;
	}

	private static void scan() {
		List<Path> dirs = new ArrayList<>();
		String win = System.getenv("WINDIR"), local = System.getenv("LOCALAPPDATA");
		if (win != null) dirs.add(Paths.get(win, "Fonts"));
		if (local != null) dirs.add(Paths.get(local, "Microsoft", "Windows", "Fonts"));
		String home = System.getProperty("user.home");
		dirs.add(Paths.get("/usr/share/fonts"));
		dirs.add(Paths.get(home, ".local", "share", "fonts"));
		dirs.add(Paths.get("/Library/Fonts"));
		dirs.add(Paths.get(home, "Library", "Fonts"));
		List<F> out = new ArrayList<>();
		Set<String> seen = new HashSet<>();
		for (Path d : dirs) {
			if (!Files.isDirectory(d)) continue;
			try (Stream<Path> st = Files.walk(d, 3)) {
				for (Path p : (Iterable<Path>) st::iterator) {
					String n = p.getFileName().toString().toLowerCase(Locale.ROOT);
					if (!(n.endsWith(".ttf") || n.endsWith(".otf"))) continue;
					try {
						Font f = Font.createFont(Font.TRUETYPE_FONT, p.toFile());
						// Symbol-Schriften ohne normale Buchstaben überspringen
						if (f.canDisplayUpTo("Abc xyz 0123 äöü ÄÖÜ ß!?") != -1) continue;
						String name = f.getFontName(Locale.GERMANY);
						if (name == null || name.isBlank() || !seen.add(name.toLowerCase(Locale.ROOT))) continue;
						out.add(new F(name, p));
					} catch (Throwable ignored) {
					}
				}
			} catch (Exception ignored) {
			}
		}
		out.sort(Comparator.comparing(f -> f.name().toLowerCase(Locale.ROOT)));
		list = out;
	}

	public static F find(String file) {
		if (file == null || file.isEmpty()) return null;
		for (F f : list()) if (f.file().toString().equals(file)) return f;
		return null;
	}

	/** Java-Schrift zum Zeichnen der Vorschau. */
	public static synchronized Font awt(F f) {
		return AWT.computeIfAbsent(f.file(), p -> {
			try {
				return Font.createFont(Font.TRUETYPE_FONT, p.toFile());
			} catch (Throwable e) {
				return new Font(Font.SANS_SERIF, Font.PLAIN, 10);
			}
		});
	}

	/** Schreibt das Pack und lädt neu. f == null: zurück zur Minecraft-Schrift. */
	public static String apply(F f, float size) {
		MinecraftClient mc = MinecraftClient.getInstance();
		try {
			Path root = mc.getResourcePackDir().resolve(PACK_NAME);
			ResourcePackManager rpm = mc.getResourcePackManager();
			if (f == null) {
				rpm.disable(PACK_ID);
				mc.options.refreshResourcePacks(rpm);
				mc.reloadResources();
				return "Minecraft-Schrift wiederhergestellt";
			}
			if (Files.exists(root)) {
				try (Stream<Path> st = Files.walk(root)) {
					st.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
				}
			}
			Path fontDir = root.resolve("assets/minecraft/font");
			Files.createDirectories(fontDir);
			Files.writeString(root.resolve("pack.mcmeta"),
				"{\"pack\":{\"description\":\"Henriizz Schrift\",\"pack_format\":75,\"min_format\":34,\"max_format\":99}}");
			Files.copy(f.file(), fontDir.resolve("henriizz_font.ttf"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			String json = "{\"providers\":[" +
				"{\"type\":\"reference\",\"id\":\"minecraft:include/space\"}," +
				"{\"type\":\"ttf\",\"file\":\"minecraft:henriizz_font.ttf\",\"size\":" + size + ",\"oversample\":4.0,\"shift\":[0.0,1.0]}," +
				"{\"type\":\"reference\",\"id\":\"minecraft:include/default\"}]}";
			Files.writeString(fontDir.resolve("default.json"), json);
			rpm.scanPacks();
			rpm.enable(PACK_ID);
			mc.options.refreshResourcePacks(rpm);
			mc.reloadResources();
			return "Schrift \"" + f.name() + "\" angewendet";
		} catch (Exception e) {
			return "Fehler: " + e.getMessage();
		}
	}
}
