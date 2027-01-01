package net.henrysmod;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Welche Browser auf dem PC sind. Holo-TV steuert sie über die Entwickler-Schnittstelle von Chromium, darum gehen nur Browser mit dieser Technik
 * (Firefox hat eine andere). Gesucht wird an den üblichen Orten und in der Browserliste von Windows, falls jemand woanders installiert hat.
 */
public final class Browsers {
	public record Kind(String id, String name, String... paths) {}

	/** Reihenfolge = was „Automatisch“ nimmt. */
	public static final List<Kind> ALL = List.of(
		new Kind("chrome", "Google Chrome", "\\Google\\Chrome\\Application\\chrome.exe", "/Applications/Google Chrome.app/Contents/MacOS/Google Chrome", "/usr/bin/google-chrome"),
		new Kind("edge", "Microsoft Edge", "\\Microsoft\\Edge\\Application\\msedge.exe", "/Applications/Microsoft Edge.app/Contents/MacOS/Microsoft Edge", "/usr/bin/microsoft-edge"),
		new Kind("brave", "Brave", "\\BraveSoftware\\Brave-Browser\\Application\\brave.exe", "/Applications/Brave Browser.app/Contents/MacOS/Brave Browser", "/usr/bin/brave-browser", "/usr/bin/brave"),
		new Kind("vivaldi", "Vivaldi", "\\Vivaldi\\Application\\vivaldi.exe", "/Applications/Vivaldi.app/Contents/MacOS/Vivaldi", "/usr/bin/vivaldi", "/usr/bin/vivaldi-stable"),
		new Kind("operagx", "Opera GX", "\\Programs\\Opera GX\\opera.exe", "\\Opera GX\\opera.exe", "/Applications/Opera GX.app/Contents/MacOS/Opera"),
		new Kind("opera", "Opera", "\\Programs\\Opera\\opera.exe", "\\Opera\\opera.exe", "/Applications/Opera.app/Contents/MacOS/Opera", "/usr/bin/opera"),
		new Kind("yandex", "Yandex", "\\Yandex\\YandexBrowser\\Application\\browser.exe", "/Applications/Yandex.app/Contents/MacOS/Yandex"),
		new Kind("chromium", "Chromium", "\\Chromium\\Application\\chrome.exe", "/Applications/Chromium.app/Contents/MacOS/Chromium", "/usr/bin/chromium", "/usr/bin/chromium-browser"));

	private static final Pattern EXE = Pattern.compile("[A-Za-z]:\\\\[^\"\\r\\n]*?\\.exe");
	/** Was Windows selbst als Browser kennt. */
	private static volatile List<String> listed = List.of();
	private static volatile Map<String, String> found;

	private Browsers() {
	}

	private static String find(Kind k) {
		for (String p : k.paths) {
			if (p.startsWith("/")) {
				if (Files.isRegularFile(Path.of(p))) return p;
				continue;
			}
			for (String env : new String[]{"ProgramFiles", "ProgramFiles(x86)", "LOCALAPPDATA"}) {
				String d = System.getenv(env);
				if (d != null && Files.isRegularFile(Path.of(d + p))) return d + p;
			}
		}
		for (String e : listed) if (k.id.equals(id(e)) && Files.isRegularFile(Path.of(e))) return e;
		return null;
	}

	/** Zu welchem Browser gehört das Programm? */
	static String id(String exe) {
		String n = exe.toLowerCase(java.util.Locale.ROOT).replace('/', '\\');
		String f = n.substring(n.lastIndexOf('\\') + 1);
		return f.contains("edge") || f.contains("microsoft") ? "edge" : f.startsWith("brave") ? "brave" : f.startsWith("vivaldi") ? "vivaldi" : f.startsWith("opera") ? n.contains("opera gx") ? "operagx" : "opera"
			: n.contains("yandex") ? "yandex" : n.contains("chromium") ? "chromium" : f.contains("chrome") ? "chrome" : "";
	}

	/** Gefundene Browser: Kennung -> Programm. */
	public static Map<String, String> found() {
		Map<String, String> m = found;
		if (m == null) {
			m = look();
			rescan();
		}
		return m;
	}

	private static Map<String, String> look() {
		Map<String, String> m = new LinkedHashMap<>();
		for (Kind k : ALL) {
			String e = find(k);
			if (e != null) m.put(k.id, e);
		}
		found = m;
		return m;
	}

	/** Nochmal suchen (ein Browser kam gerade dazu); die Liste von Windows kommt im Hintergrund. */
	public static void rescan() {
		look();
		if (net.minecraft.util.Util.getOperatingSystem() != net.minecraft.util.Util.OperatingSystem.WINDOWS) return;
		CompletableFuture.runAsync(() -> {
			List<String> l = new java.util.ArrayList<>();
			for (String root : new String[]{"HKLM", "HKCU"}) try {
				Process p = new ProcessBuilder("reg", "query", root + "\\SOFTWARE\\Clients\\StartMenuInternet", "/s", "/ve").redirectErrorStream(true).start();
				Matcher t = EXE.matcher(new String(p.getInputStream().readAllBytes(), java.nio.charset.Charset.defaultCharset()));
				while (t.find()) l.add(t.group());
			} catch (Exception ignored) {
				// dann eben nur die üblichen Orte
			}
			listed = l;
			look();
		});
	}

	/** Chrome zuerst, sonst was da ist; fürs Telefon immer so. */
	static String auto() {
		return found().values().stream().findFirst().orElse(null);
	}

	/** Programm für Holo-TV: der ausgesuchte Browser, fehlt er, der automatische. */
	static String chosen() {
		String e = found().get(Config.get().hoBrowser);
		return e != null ? e : auto();
	}

	/** Kennung vom Browser, den Holo-TV gerade nimmt, oder leer. */
	public static String current() {
		String e = chosen();
		return e == null ? "" : id(e);
	}

	public static String name(String id) {
		for (Kind k : ALL) if (k.id.equals(id)) return k.name;
		return "Browser";
	}

	/** Hat der Spieler sein Konto in diesem Browser schon eingerichtet? */
	public static boolean mine(String id) {
		Config c = Config.get();
		return id.equals("chrome") ? c.hoMine : c.hoOwn.contains(id);
	}

	public static void setMine(String id) {
		Config c = Config.get();
		if (id.equals("chrome")) c.hoMine = true;
		else if (!c.hoOwn.contains(id)) c.hoOwn.add(id);
		Config.save();
	}
}
