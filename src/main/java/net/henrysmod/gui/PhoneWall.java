package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Hintergrundbild vom Handy: Farbverläufe, die live berechneten Szenen oder eigene Bilder aus config/henrysmod/handy. */
final class PhoneWall {
	static final String COLOR = "farbe:", FILE = "bild:";
	private static final String[] COLORS = {"Nachtblau", "Abendrot", "Lagune", "Beere", "Wald", "Glut", "Flieder", "Eis", "Gold", "Schwarz"};
	/** Je oben, unten, Lichtfleck. */
	private static final int[][] RGB = {{0xFF16265C, 0xFF060812, 0xFF4A7BFF}, {0xFFFF8A5C, 0xFF5B1A5E, 0xFFFFD27A}, {0xFF1FB6B0, 0xFF0B2A52, 0xFF8CFFE6},
		{0xFFC0266E, 0xFF2A0A3C, 0xFFFF8AC4}, {0xFF2F7A48, 0xFF08180F, 0xFFB6F27C}, {0xFFE0431F, 0xFF240608, 0xFFFFB04A}, {0xFF9A8CF0, 0xFF3A2A6E, 0xFFFFC8F4},
		{0xFFD4ECFA, 0xFF5B8DB8, 0xFFFFFFFF}, {0xFFE0B04A, 0xFF3C240A, 0xFFFFF0B8}, {0xFF16161C, 0xFF000000, 0xFF3A3A4C}};
	private static final int BIG = 2400, SMALL = 260;

	private static final class Pic {
		Identifier id;
		int w, h;
		boolean dead;
	}

	private static final Map<String, Pic> PICS = new HashMap<>();
	private static int count;
	private static float dim = -1;
	private static long dimMs, listMs;
	private static List<String> list = List.of();

	private PhoneWall() {
	}

	static Path dir() {
		return Backgrounds.customDir().resolveSibling("handy");
	}

	private static Path file(String key) {
		return dir().resolve(key.substring(FILE.length()));
	}

	/** Mitgelieferte: zuerst das normale Aussehen, dann Farben, dann Szenen. */
	static List<String> ready() {
		List<String> l = new ArrayList<>(List.of(""));
		for (String n : COLORS) l.add(COLOR + n);
		l.addAll(Backgrounds.scenes());
		return l;
	}

	/** Eigene Bilder, das neueste zuerst. */
	static List<String> own() {
		long now = Util.getMeasuringTimeMs();
		if (listMs != 0 && now - listMs < 2000) return list;
		listMs = now;
		try (var s = Files.list(dir())) {
			list = s.filter(f -> Files.isRegularFile(f) && image(f)).sorted(java.util.Comparator.comparingLong((Path f) -> -f.toFile().lastModified())).map(f -> FILE + f.getFileName()).toList();
		} catch (IOException e) {
			list = List.of();
		}
		return list;
	}

	static String label(String key) {
		if (key.isEmpty()) return "Standard";
		if (key.startsWith(COLOR)) return key.substring(COLOR.length());
		if (!key.startsWith(FILE)) return key;
		String n = key.substring(FILE.length());
		return n.substring(0, Math.max(1, n.lastIndexOf('.')));
	}

	private static boolean image(Path f) {
		return f.getFileName().toString().toLowerCase(Locale.ROOT).matches(".*\\.(png|jpe?g|bmp|gif)");
	}

	/** Bild übernehmen und gleich setzen; false = kein lesbares Bild. */
	static boolean use(Path src) {
		try {
			if (!image(src) || !readable(src)) return false;
			Files.createDirectories(dir());
			String n = src.getFileName().toString().replaceAll("[^\\p{L}0-9._ -]", "_");
			int dot = n.lastIndexOf('.');
			Path to = dir().resolve(n);
			// gleicher Name, anderes Bild: nichts überschreiben
			for (int i = 2; Files.exists(to) && Files.mismatch(src, to) != -1; i++) to = dir().resolve(n.substring(0, dot) + "-" + i + n.substring(dot));
			if (!Files.exists(to)) Files.copy(src, to);
			listMs = 0;
			set(FILE + to.getFileName());
			return true;
		} catch (IOException | RuntimeException e) {
			return false;
		}
	}

	/** Alle hereingezogenen Dateien; gibt die Meldung dazu zurück. */
	static String drop(List<Path> files) {
		int ok = 0;
		for (Path f : files) if (use(f)) ok++;
		return ok > 0 ? "Neuer Hintergrund!" : "Nur PNG, JPG, BMP und GIF gehen.";
	}

	static void set(String key) {
		Config.get().phWall = key;
		Config.save();
	}

	static void delete(String key) {
		if (!key.startsWith(FILE)) return;
		try {
			Files.deleteIfExists(file(key));
		} catch (IOException ignored) {
		}
		listMs = 0;
		if (Config.get().phWall.equals(key)) set("");
	}

	// ------------------------------------------------------------ Laden

	private static boolean readable(Path f) throws IOException {
		try (var in = ImageIO.createImageInputStream(f.toFile())) {
			return in != null && ImageIO.getImageReaders(in).hasNext();
		}
	}

	/** Bild lesen; sehr große Fotos gleich beim Lesen verkleinern, sonst brauchen sie zu viel Speicher. */
	private static BufferedImage read(Path f, int size) throws IOException {
		BufferedImage b;
		try (var in = ImageIO.createImageInputStream(f.toFile())) {
			var it = in == null ? null : ImageIO.getImageReaders(in);
			if (it == null || !it.hasNext()) throw new IOException("kein Bild");
			ImageReader r = it.next();
			try {
				r.setInput(in, true, true);
				var p = r.getDefaultReadParam();
				int step = Math.max(1, Math.max(r.getWidth(0), r.getHeight(0)) / (size * 2));
				p.setSourceSubsampling(step, step, 0, 0);
				b = r.read(0, p);
			} finally {
				r.dispose();
			}
		}
		return turn(b, f.toString().toLowerCase(Locale.ROOT).matches(".*\\.jpe?g") ? orientation(Files.readAllBytes(f)) : 1);
	}

	/** Handyfotos liegen oft quer in der Datei, die richtige Drehung steht in den EXIF-Daten. */
	static int orientation(byte[] d) {
		try {
			for (int i = 2; i + 4 < d.length && (d[i] & 0xFF) == 0xFF; ) {
				int m = d[i + 1] & 0xFF, len = (d[i + 2] & 0xFF) << 8 | d[i + 3] & 0xFF;
				if (m == 0xDA) return 1;
				if (m == 0xE1 && d[i + 4] == 'E' && d[i + 5] == 'x') {
					int t = i + 10;
					var b = java.nio.ByteBuffer.wrap(d).order(d[t] == 'I' ? java.nio.ByteOrder.LITTLE_ENDIAN : java.nio.ByteOrder.BIG_ENDIAN);
					int o = t + b.getInt(t + 4), n = b.getShort(o);
					for (int k = 0; k < n; k++) if (b.getShort(o + 2 + k * 12) == 0x112) return b.getShort(o + 10 + k * 12);
					return 1;
				}
				i += 2 + len;
			}
		} catch (RuntimeException ignored) {
			// kaputte Angaben: Bild so nehmen, wie es ist
		}
		return 1;
	}

	private static BufferedImage turn(BufferedImage b, int o) {
		if (o != 3 && o != 6 && o != 8) return b;
		int w = b.getWidth(), h = b.getHeight();
		AffineTransform t = new AffineTransform();
		if (o == 3) t.setTransform(-1, 0, 0, -1, w, h);
		else if (o == 6) t.setTransform(0, 1, -1, 0, h, 0);
		else t.setTransform(0, -1, 1, 0, 0, w);
		BufferedImage out = new BufferedImage(o == 3 ? w : h, o == 3 ? h : w, BufferedImage.TYPE_INT_ARGB);
		var g = out.createGraphics();
		g.drawImage(b, t, null);
		g.dispose();
		return out;
	}

	private static Pic pic(String key, int size) {
		String k = size + ":" + key;
		Pic p = PICS.get(k);
		if (p != null) return p;
		// vom großen Bild immer nur eins behalten
		if (size == BIG) free(BIG + ":");
		Pic n = new Pic();
		PICS.put(k, n);
		MinecraftClient mc = MinecraftClient.getInstance();
		Path f = file(key);
		Util.getIoWorkerExecutor().execute(() -> {
			try {
				BufferedImage b = read(f, size);
				double z = Math.min(1, size / (double) Math.max(b.getWidth(), b.getHeight()));
				NativeImage img = Backgrounds.toNative(Backgrounds.cover(b, Math.max(1, (int) Math.round(b.getWidth() * z)), Math.max(1, (int) Math.round(b.getHeight() * z))));
				mc.execute(() -> {
					if (PICS.get(k) != n) {
						img.close();
						return;
					}
					n.w = img.getWidth();
					n.h = img.getHeight();
					n.id = Identifier.of("henrysmod", "handy/" + count++);
					mc.getTextureManager().registerTexture(n.id, new SmoothTexture("henrysmod handy", img));
				});
			} catch (Exception | OutOfMemoryError e) {
				n.dead = true;
			}
		});
		return n;
	}

	private static void free(String start) {
		var tm = MinecraftClient.getInstance().getTextureManager();
		PICS.entrySet().removeIf(e -> {
			if (!e.getKey().startsWith(start)) return false;
			if (e.getValue().id != null) tm.destroyTexture(e.getValue().id);
			return true;
		});
	}

	static void freeSmall() {
		free(SMALL + ":");
	}

	// ------------------------------------------------------------ Zeichnen

	private static boolean picture(DrawContext c, String key, int size, int x, int y, int w, int h, float part) {
		Pic p = pic(key, size);
		if (p.id == null) return false;
		float k = Math.min(p.w / (float) w, p.h / (float) h);
		int rw = Math.max(1, Math.round(w * k)), rh = Math.max(1, Math.round(h * k));
		c.drawTexture(RenderPipelines.GUI_TEXTURED, p.id, x, y, (p.w - rw) * part, (p.h - rh) * part, w, h, rw, rh, p.w, p.h, 0xFFFFFFFF);
		return true;
	}

	private static void color(DrawContext c, int i, int x, int y, int w, int h, float round) {
		int[] v = RGB[Math.max(0, i)];
		Ui.rgrad(c, x, y, w, h, round, v[0], v[1]);
		c.enableScissor(x, y, x + w, y + h);
		Ui.glowDot(c, x + w / 5, y + h / 7, Math.round(w * 1.3f), Ui.alpha(v[2], 0x70));
		Ui.glowDot(c, x + w * 9 / 10, y + h * 4 / 5, w, Ui.alpha(v[2], 0x38));
		c.disableScissor();
	}

	/** Kleine Vorschau in der Auswahl. */
	static void thumb(DrawContext c, String key, int x, int y, int w, int h) {
		if (key.isEmpty()) {
			c.fillGradient(x, y, x + w, y + h, Ui.lerp(0xFF15151F, Config.get().accent(), 0.35f), 0xFF08080D);
		} else if (key.startsWith(COLOR)) color(c, List.of(COLORS).indexOf(key.substring(COLOR.length())), x, y, w, h, 1);
		else if (key.startsWith(FILE)) {
			if (!picture(c, key, SMALL, x, y, w, h, 0.5f)) c.fill(x, y, x + w, y + h, 0xFF1A1C28);
		} else Backgrounds.still(c, Backgrounds.index(key), x, y, w, h);
	}

	/** Aufs Display; ow, oh = Größe nach dem Übergang, px = Bildpunkte je Einheit. false = normales Aussehen zeigen. */
	static boolean draw(DrawContext c, int x, int y, int w, int h, int ow, int oh, float px, boolean home) {
		Config cfg = Config.get();
		String key = cfg.phWall;
		if (key.isEmpty()) return false;
		if (key.startsWith(COLOR)) color(c, List.of(COLORS).indexOf(key.substring(COLOR.length())), x, y, w, h, 13);
		else if (key.startsWith(FILE)) {
			if (!picture(c, key, BIG, x, y, w, h, cfg.phWallPos)) return false;
		} else {
			int i = Backgrounds.index(key);
			float z = Math.min(1, 640f / Math.max(1, ow * px));
			if (!SceneShader.draw(c, i, false, x, y, w, h, Math.round(ow * px * z), Math.round(oh * px * z), true)) Backgrounds.still(c, i, x, y, w, h);
		}
		// in den Apps dunkler, damit man alles lesen kann
		long now = Util.getMeasuringTimeMs();
		float to = home ? 1 - cfg.phBright : 1 - cfg.phBright * 0.36f;
		dim = dim < 0 || now - dimMs > 400 ? to : dim + (to - dim) * (1 - (float) Math.exp(-(now - dimMs) / 90f));
		dimMs = now;
		c.fill(x, y, x + w, y + h, Math.round(255 * dim) << 24);
		c.fillGradient(x, y, x + w, y + 46, 0x58000000, 0);
		return true;
	}
}
