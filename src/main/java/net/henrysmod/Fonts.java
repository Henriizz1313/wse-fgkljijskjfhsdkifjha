package net.henrysmod;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackManager;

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

	/** Eigene Schrift-ID: die Minecraft-Schrift bleibt unverändert, damit spezielle Namen (Client-/Server-Schriften, Leucht-Effekte) erhalten bleiben. */
	public static final net.minecraft.util.Identifier FONT_ID = net.minecraft.util.Identifier.of("henriizz", "custom");
	private static final net.minecraft.text.StyleSpriteSource CUSTOM = new net.minecraft.text.StyleSpriteSource.Font(FONT_ID);
	private static boolean ready;
	private static long readyChecked;

	private static void write(Path root, Path ttf, float size) throws Exception {
		Path fontDir = root.resolve("assets/henriizz/font");
		Files.createDirectories(fontDir);
		Files.writeString(root.resolve("pack.mcmeta"),
			"{\"pack\":{\"description\":\"Henriizz Schrift\",\"pack_format\":75,\"min_format\":69,\"max_format\":99}}");
		Files.copy(ttf, fontDir.resolve("henriizz_font.ttf"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
		// Sonderzeichen (Private Use Area), die Server/Clients für Namen und Icons nutzen, nie aus der eigenen Schrift nehmen
		StringBuilder skip = new StringBuilder();
		for (int cp = 0xE000; cp <= 0xF8FF; cp++) skip.append(String.format("\\u%04x", cp));
		String json = "{\"providers\":[" +
			"{\"type\":\"reference\",\"id\":\"minecraft:include/space\"}," +
			"{\"type\":\"ttf\",\"file\":\"henriizz:henriizz_font.ttf\",\"size\":" + size + ",\"oversample\":4.0,\"shift\":[0.0,1.0],\"skip\":\"" + skip + "\"}," +
			"{\"type\":\"reference\",\"id\":\"minecraft:default\"}]}";
		Files.writeString(fontDir.resolve("custom.json"), json);
		readyChecked = 0;
	}

	/** Alte Version des Packs (ersetzte die Minecraft-Schrift) beim Start auf die neue Art umschreiben. */
	public static void migrate() {
		// alte Kopfdaten der eigenen Packs: Minecraft meldete dafür bei jedem Start einen Fehler
		for (String pack : new String[]{PACK_NAME, "Henriizz Mix"}) try {
			Path meta = MinecraftClient.getInstance().getResourcePackDir().resolve(pack).resolve("pack.mcmeta");
			if (Files.exists(meta) && Files.readString(meta).contains("\"min_format\":34"))
				Files.writeString(meta, Files.readString(meta).replace("\"min_format\":34", "\"min_format\":69"));
		} catch (Exception ignored) {
		}
		try {
			Config c = Config.get();
			Path root = MinecraftClient.getInstance().getResourcePackDir().resolve(PACK_NAME);
			Path old = root.resolve("assets/minecraft/font/default.json");
			if (!Files.exists(old)) return;
			Path ttf = root.resolve("assets/minecraft/font/henriizz_font.ttf");
			Path tmp = Files.createTempFile("henriizz_font", ".ttf");
			Files.copy(ttf, tmp, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
			try (Stream<Path> st = Files.walk(root.resolve("assets/minecraft"))) {
				st.sorted(Comparator.reverseOrder()).forEach(p -> p.toFile().delete());
			}
			write(root, tmp, c.gameFontSize > 0 ? c.gameFontSize : 9f);
			Files.deleteIfExists(tmp);
		} catch (Throwable ignored) {
		}
	}

	/** Ist die eigene Schrift geladen (Pack aktiv)? Wird alle 2 Sekunden neu geprüft. */
	private static boolean ready() {
		long now = System.currentTimeMillis();
		if (now - readyChecked > 2000) {
			readyChecked = now;
			try {
				ready = Config.get().gameFont != null && !Config.get().gameFont.isEmpty()
					&& MinecraftClient.getInstance().getResourceManager().getResource(net.minecraft.util.Identifier.of("henriizz", "font/custom.json")).isPresent();
			} catch (Throwable t) {
				ready = false;
			}
		}
		return ready;
	}

	/** Ist die eigene Schrift gerade aktiv? */
	public static boolean active() {
		return ready();
	}

	/** Marke für Wörter, die in der Minecraft-Schrift bleiben. */
	private static final net.minecraft.text.StyleSpriteSource KEEP = new net.minecraft.text.StyleSpriteSource.Font(net.minecraft.util.Identifier.of("henriizz", "keep"));

	/** Text, der immer in der Minecraft-Schrift erscheint (für Vorschauen). */
	public static net.minecraft.text.MutableText keep(String s, int rgb) {
		return net.minecraft.text.Text.literal(s).setStyle(net.minecraft.text.Style.EMPTY.withFont(KEEP).withColor(rgb & 0xFFFFFF));
	}

	/** Vom TextRenderer aufgerufen: Standard-Schrift auf die eigene umleiten, markierte Wörter zurück auf die Minecraft-Schrift. */
	public static net.minecraft.text.StyleSpriteSource redirect(net.minecraft.text.StyleSpriteSource src) {
		if (KEEP.equals(src)) return net.minecraft.text.StyleSpriteSource.DEFAULT;
		return net.minecraft.text.StyleSpriteSource.DEFAULT.equals(src) && ready() ? CUSTOM : src;
	}

	/** Eigene Hex-Farbe, eigener Schatten oder verschleiert: gehört zu einem gestalteten Namen oder Rang. */
	private static boolean special(net.minecraft.text.Style st) {
		if (st.isObfuscated() || st.getShadowColor() != null) return true;
		net.minecraft.text.TextColor col = st.getColor();
		return col != null && col.getName().startsWith("#");
	}

	/**
	 * Entscheidet Wort für Wort: normale Wörter nehmen die eigene Schrift. Spielernamen, gestaltete Wörter (Farbverlauf, Leuchten)
	 * und Wörter mit Zeichen, die es in der Schrift nicht gibt, bleiben KOMPLETT in der Minecraft-Schrift. Nie wird innerhalb
	 * eines Wortes gemischt.
	 */
	public static net.minecraft.text.OrderedText words(net.minecraft.text.OrderedText text) {
		return visitor -> {
			List<net.minecraft.text.Style> styles = new ArrayList<>();
			it.unimi.dsi.fastutil.ints.IntArrayList cps = new it.unimi.dsi.fastutil.ints.IntArrayList(), idx = new it.unimi.dsi.fastutil.ints.IntArrayList();
			text.accept((i, st, cp) -> {
				idx.add(i);
				styles.add(st);
				cps.add(cp);
				return true;
			});
			int n = cps.size();
			for (int a = 0; a < n; ) {
				int b = a;
				while (b < n && cps.getInt(b) != ' ') b++;
				boolean keep = keep(styles, cps, a, b);
				for (int k = a; k < Math.min(n, b + 1); k++) {
					net.minecraft.text.Style st = styles.get(k);
					if (keep && k < b && net.minecraft.text.StyleSpriteSource.DEFAULT.equals(st.getFont())) st = st.withFont(KEEP);
					if (!visitor.accept(idx.getInt(k), st, cps.getInt(k))) return false;
				}
				a = b + 1;
			}
			return true;
		};
	}

	private static boolean keep(List<net.minecraft.text.Style> styles, it.unimi.dsi.fastutil.ints.IntArrayList cps, int a, int b) {
		if (a >= b) return false;
		StringBuilder part = new StringBuilder();
		boolean names = Config.get().fontNames;
		for (int k = a; k <= b; k++) {
			int cp = k < b ? cps.getInt(k) : ' ';
			if (k < b && (special(styles.get(k)) || KEEP.equals(styles.get(k).getFont()) || !shows(cp))) return true;
			// Namen stecken oft in Klammern oder vor einem Doppelpunkt: <Name>, [Rang]Name:
			if (cp < 128 && (Character.isLetterOrDigit(cp) || cp == '_')) part.append((char) Character.toLowerCase(cp));
			else {
				if (names && part.length() > 2 && names().contains(part.toString())) return true;
				part.setLength(0);
			}
		}
		return false;
	}

	private static Set<String> names = Set.of();
	private static long namesAt;

	/** Namen aller Spieler auf dem Server (klein geschrieben), jede Sekunde aufgefrischt. */
	private static Set<String> names() {
		long now = System.currentTimeMillis();
		if (now - namesAt > 1000) {
			namesAt = now;
			Set<String> out = new HashSet<>();
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.getSession() != null) out.add(mc.getSession().getUsername().toLowerCase(Locale.ROOT));
			if (mc.getNetworkHandler() != null)
				for (var e : mc.getNetworkHandler().getPlayerList()) out.add(e.getProfile().name().toLowerCase(Locale.ROOT));
			names = out;
		}
		return names;
	}

	private static volatile Font face;
	private static volatile String faceOf = "";
	private static final Map<Integer, Boolean> SHOWS = new java.util.concurrent.ConcurrentHashMap<>();

	/** Kennt die eigene Schrift dieses Zeichen? */
	private static boolean shows(int cp) {
		if (cp >= 0xE000 && cp <= 0xF8FF) return false;
		if (cp < 0x7F) return true;
		String want = Config.get().gameFont;
		if (!want.equals(faceOf)) {
			faceOf = want;
			face = null;
			SHOWS.clear();
			Thread t = new Thread(() -> {
				try {
					Font f = Font.createFont(Font.TRUETYPE_FONT, Path.of(want).toFile());
					if (want.equals(faceOf)) face = f;
				} catch (Throwable ignored) {
				}
			}, "henrysmod-fontface");
			t.setDaemon(true);
			t.start();
		}
		Font f = face;
		return f == null || SHOWS.computeIfAbsent(cp, f::canDisplay);
	}

	/** Namensschild oder Tab-Eintrag: bleibt mit Rang und allem Drum und Dran in der Minecraft-Schrift. */
	public static net.minecraft.text.Text name(net.minecraft.text.Text t) {
		if (t == null || !Config.get().fontNames || !active()) return t;
		net.minecraft.text.MutableText out = net.minecraft.text.Text.empty();
		t.visit((st, s) -> {
			out.append(net.minecraft.text.Text.literal(s).setStyle(net.minecraft.text.StyleSpriteSource.DEFAULT.equals(st.getFont()) ? st.withFont(KEEP) : st));
			return java.util.Optional.empty();
		}, net.minecraft.text.Style.EMPTY);
		return out;
	}

	/** Enthält der Text den Namen eines Spielers auf dem Server? */
	public static boolean hasName(String s) {
		StringBuilder part = new StringBuilder();
		for (int k = 0; k <= s.length(); k++) {
			char ch = k < s.length() ? s.charAt(k) : ' ';
			if (ch < 128 && (Character.isLetterOrDigit(ch) || ch == '_')) part.append(Character.toLowerCase(ch));
			else {
				if (part.length() > 2 && names().contains(part.toString())) return true;
				part.setLength(0);
			}
		}
		return false;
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
			write(root, f.file(), size);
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
