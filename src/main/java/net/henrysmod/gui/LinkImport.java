package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;

import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.function.Consumer;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lädt ein Bild aus einem Link (z.B. aus der Zwischenablage) herunter. Klappt mit direkten Bild-Links
 * (PNG/JPG/GIF/BMP) und mit Seiten-Links, die ein Vorschaubild angeben (z.B. Pinterest-Pins).
 * Das Bild landet nur auf dem eigenen PC.
 */
public final class LinkImport {
	private static final long MAX = 120L * 1024 * 1024;
	private static final String UA = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Safari/537.36";
	private static final HttpClient HTTP = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
	private static volatile boolean busy;

	private LinkImport() {
	}

	public static boolean busy() {
		return busy;
	}

	/**
	 * Startet den Download im Hintergrund. done bekommt die heruntergeladene Datei (auf dem Haupt-Thread),
	 * fail eine Fehlermeldung.
	 */
	public static void start(String link, Consumer<Path> done, Consumer<String> fail) {
		MinecraftClient mc = MinecraftClient.getInstance();
		String url = link == null ? "" : link.trim();
		if (!url.startsWith("http://") && !url.startsWith("https://")) {
			if (busy) return;
			busy = true;
			Thread t = new Thread(() -> {
				Path f = net.henrysmod.ImgConvert.clipboard();
				mc.execute(() -> {
					busy = false;
					if (f != null) done.accept(f);
					else fail.accept("Nichts kopiert. Im Browser Rechtsklick aufs Bild → „Bild kopieren“, dann nochmal klicken.");
				});
			}, "HenriizzMod-Zwischenablage");
			t.setDaemon(true);
			t.start();
			return;
		}
		if (busy) return;
		busy = true;
		Thread t = new Thread(() -> {
			try {
				Path f = fetch(url, 0);
				mc.execute(() -> {
					busy = false;
					done.accept(f);
				});
			} catch (Exception e) {
				String msg = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
				mc.execute(() -> {
					busy = false;
					fail.accept(msg);
				});
			}
		}, "HenriizzMod-LinkImport");
		t.setDaemon(true);
		t.start();
	}

	private static Path fetch(String url, int depth) throws Exception {
		HttpRequest req = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(30)).header("User-Agent", UA)
			.header("Accept", "image/avif,image/webp,image/png,image/jpeg,image/gif,video/mp4,text/html;q=0.9,*/*;q=0.8").GET().build();
		HttpResponse<InputStream> res = HTTP.send(req, HttpResponse.BodyHandlers.ofInputStream());
		if (res.statusCode() >= 400) {
			res.body().close();
			throw new Exception("Link nicht erreichbar (Fehler " + res.statusCode() + ").");
		}
		byte[] data;
		try (InputStream in = res.body()) {
			data = readLimited(in);
		}
		String ext = ext(data);
		if (ext != null) {
			String base = name(res.uri().getPath());
			Path dir = Files.createTempDirectory("henriizz-link");
			Path f = dir.resolve(base + "." + ext);
			Files.write(f, data);
			return f;
		}
		if (isWebp(data) || data.length > 12 && data[4] == 'f' && data[5] == 't' && data[6] == 'y' && data[7] == 'p') {
			Path raw = Files.createTempDirectory("henriizz-link").resolve(name(res.uri().getPath()) + ".img");
			Files.write(raw, data);
			Path png = net.henrysmod.ImgConvert.png(raw);
			if (png == null) throw new Exception("Windows kann dieses Bild nicht lesen. Bitte als PNG oder JPG speichern.");
			return png;
		}
		// HTML-Seite: Vorschaubild suchen (og:image, z.B. bei Pinterest)
		if (depth >= 2) throw new Exception("Unter dem Link wurde kein Bild gefunden.");
		String html = new String(data, 0, Math.min(data.length, 3_000_000), StandardCharsets.UTF_8);
		String img = findImage(html);
		if (img == null) throw new Exception("Unter dem Link wurde kein Bild gefunden. Tipp: Rechtsklick aufs Bild → Bildadresse kopieren.");
		img = img.replace("&amp;", "&");
		if (img.startsWith("//")) img = "https:" + img;
		else if (img.startsWith("/")) img = res.uri().resolve(img).toString();
		// Pinterest: wenn möglich die Original-Größe nehmen
		if (img.contains("i.pinimg.com/")) {
			String orig = img.replaceFirst("i\\.pinimg\\.com/[0-9a-z]+x[0-9a-z]*/", "i.pinimg.com/originals/");
			if (!orig.equals(img)) {
				try {
					return fetch(orig, depth + 1);
				} catch (Exception ignored) {
				}
			}
		}
		return fetch(img, depth + 1);
	}

	private static String findImage(String html) {
		String[] pats = {
			"<meta[^>]+property=[\"']og:video(?::url|:secure_url)?[\"'][^>]+content=[\"']([^\"']+\\.mp4[^\"']*)[\"']",
			"<meta[^>]+property=[\"']og:image(?::secure_url)?[\"'][^>]+content=[\"']([^\"']+)[\"']",
			"<meta[^>]+content=[\"']([^\"']+)[\"'][^>]+property=[\"']og:image[\"']",
			"<meta[^>]+name=[\"']twitter:image[\"'][^>]+content=[\"']([^\"']+)[\"']",
			"\"(https://i\\.pinimg\\.com/originals/[^\"]+\\.(?:gif|jpg|jpeg|png))\"",
			"\"(https://i\\.pinimg\\.com/[^\"]+\\.(?:gif|jpg|jpeg|png))\""
		};
		for (String p : pats) {
			Matcher m = Pattern.compile(p, Pattern.CASE_INSENSITIVE).matcher(html);
			if (m.find()) return m.group(1);
		}
		return null;
	}

	private static byte[] readLimited(InputStream in) throws Exception {
		java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
		byte[] buf = new byte[65536];
		int n;
		long total = 0;
		while ((n = in.read(buf)) > 0) {
			total += n;
			if (total > MAX) throw new Exception("Die Datei ist zu groß (über 120 MB).");
			out.write(buf, 0, n);
		}
		return out.toByteArray();
	}

	private static String ext(byte[] d) {
		if (d.length < 8) return null;
		if ((d[0] & 0xFF) == 0x89 && d[1] == 'P' && d[2] == 'N' && d[3] == 'G') return "png";
		if ((d[0] & 0xFF) == 0xFF && (d[1] & 0xFF) == 0xD8) return "jpg";
		if (d[0] == 'G' && d[1] == 'I' && d[2] == 'F') return "gif";
		if (d[0] == 'B' && d[1] == 'M') return "bmp";
		if (d[4] == 'f' && d[5] == 't' && d[6] == 'y' && d[7] == 'p' && !new String(d, 8, Math.min(3, d.length - 8), StandardCharsets.US_ASCII).matches("avi|hei|mif|")) return "mp4";
		return null;
	}

	private static boolean isWebp(byte[] d) {
		return d.length > 12 && d[0] == 'R' && d[1] == 'I' && d[2] == 'F' && d[3] == 'F' && d[8] == 'W' && d[9] == 'E' && d[10] == 'B' && d[11] == 'P';
	}

	private static String name(String path) {
		String n = path == null ? "" : path.substring(path.lastIndexOf('/') + 1);
		int dot = n.lastIndexOf('.');
		if (dot > 0) n = n.substring(0, dot);
		n = n.replaceAll("[^A-Za-z0-9_-]", "_");
		if (n.length() > 32) n = n.substring(0, 32);
		if (n.isEmpty()) n = "bild";
		return "link_" + n;
	}
}
