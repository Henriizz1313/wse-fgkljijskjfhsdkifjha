package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Hintergründe für Styles und Hauptmenü: live berechnete Szenen ({@link SceneShader}), mitgelieferte Videos und eigene Bilder.
 */
public final class Backgrounds {
	/** Live berechnete Szenen; die Stelle in der Liste ist SCENE in scenes.fsh. */
	private static final String[] SCENES = {
		"Sonnenuntergang am Meer", "Mondnacht am Meer", "Polarlicht am Bergsee", "Über den Wolken", "Spiralgalaxie", "Schwarzes Loch", "Erde aus dem All",
		"Ringplanet", "Die Sonne", "Hyperraum", "Synthwave", "Neonstadt", "Regen am Fenster", "Verschneiter Wald", "Wüstendünen", "Bergsee am Morgen",
		"Grünes Tal", "Quallen in der Tiefe", "Koi-Teich", "Glühwürmchen-Wiese", "Lavalampe", "Flüssiges Chrom", "Marmor-Tinte", "Feuerwerk",
		"Digitaler Regen", "Kristallhöhle", "Vulkanausbruch", "Herbstwald", "Himmelslaternen", "Wasserfall", "Heißluftballons", "Weltraumnebel",
		"Neon-Tunnel", "Seifenblasen", "Goldene Lichter", "Plasmakugel", "Leuchtturm im Sturm", "DNA", "Sechseck-Wellen", "Goldenes Uhrwerk",
		"Tropenstrand", "Nachtfahrt", "Riesenrad", "Milchstraße", "Weizenfeld",
		"Blockwelt am Tag", "Blockwelt bei Nacht", "Kometenregen", "Auf dem Mond", "Bambuswald", "Feuerwand", "Kaleidoskop", "Regen am Seerosenteich",
		"Sternspuren", "Papierberge", "Leuchtpilz-Wald", "Regenbogen-Wiese"};
	/** Aufwendige Szenen laufen mit etwas weniger Auflösung. */
	private static final java.util.Set<Integer> HEAVY = java.util.Set.of(3, 15, 16, 31, 45, 46);
	public static final String DEFAULT = SCENES[0];

	private record Tex(Identifier id, int w, int h) {}

	private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "HENRIIZZ-Backgrounds");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static final Map<String, Boolean> PENDING = new ConcurrentHashMap<>();
	private static int counter;
	/** Beim Starten gibt es noch keine Schrift: dann keine Hinweistexte. */
	static boolean quiet;

	private Backgrounds() {
	}

	static List<String> scenes() {
		return List.of(SCENES);
	}

	static int index(String name) {
		for (int i = 0; i < SCENES.length; i++) if (SCENES[i].equals(name)) return i;
		return 0;
	}

	/** Alle mitgelieferten Hintergründe und danach die eigenen. */
	public static List<String> all() {
		List<String> out = new ArrayList<>(List.of(SCENES));
		for (String[] l : LIVES) out.add(LIVE + l[0]);
		out.addAll(customs());
		return out;
	}

	/** Gespeicherte Namen von Hintergründen, die es nicht mehr gibt, auf einen passenden neuen umstellen. */
	public static String known(String name) {
		if (name == null) return DEFAULT;
		if (name.isEmpty() || name.startsWith(CUSTOM)) return name;
		if (name.startsWith(LIVE)) {
			for (String[] l : LIVES) if (name.equals(LIVE + l[0])) return name;
			return switch (name.substring(LIVE.length())) {
				case "fenster", "strasse" -> "Regen am Fenster";
				case "wolken" -> "Über den Wolken";
				case "polar" -> "Polarlicht am Bergsee";
				case "schnee" -> "Verschneiter Wald";
				case "nebel" -> "Weltraumnebel";
				case "lava" -> "Vulkanausbruch";
				default -> DEFAULT;
			};
		}
		return SCENES[index(name)];
	}

	// ---------- Texturen ----------

	static NativeImage toNative(BufferedImage img) {
		int w = img.getWidth(), h = img.getHeight();
		int[] px = img.getRGB(0, 0, w, h, null, 0, w);
		NativeImage ni = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) ni.setColorArgb(x, y, px[y * w + x]);
		return ni;
	}

	private static float guiScale() {
		var win = MinecraftClient.getInstance().getWindow();
		return Math.max(1f, win.getFramebufferWidth() / (float) Math.max(1, win.getScaledWidth()));
	}

	private static void blit(DrawContext c, Tex t, int x, int y, int w, int h, int color) {
		c.drawTexture(RenderPipelines.GUI_TEXTURED, t.id(), x, y, 0, 0, w, h, t.w(), t.h(), t.w(), t.h(), color);
	}

	// ---------- Zeichnen ----------

	/** Szene zeichnen. Kleine Rechtecke zeigen ein Standbild und laufen erst los, wenn die Maus darauf steht. */
	private static void scene(DrawContext c, int i, int x, int y, int w, int h) {
		boolean small = w < 220;
		if (small && !hovered(x, y, w, h)) {
			still(c, i, x, y, w, h);
			return;
		}
		float s = guiScale();
		if (!SceneShader.draw(c, i, HEAVY.contains(i), x, y, w, h, Math.round(w * s), Math.round(h * s), small)) still(c, i, x, y, w, h);
	}

	/** Standbild, auf das Rechteck zugeschnitten. */
	static void still(DrawContext c, int i, int x, int y, int w, int h) {
		float cw = Math.min(1f, w / (float) h * 9f / 16f), ch = Math.min(1f, h / (float) w * 16f / 9f);
		int tw = 3200, th = 1800;
		c.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("henrysmod", "textures/gui/scene/" + i + ".png"), x, y,
			(1 - cw) / 2 * tw, (1 - ch) / 2 * th, w, h, Math.round(cw * tw), Math.round(ch * th), tw, th);
	}

	private static boolean hovered(int x, int y, int w, int h) {
		var mc = MinecraftClient.getInstance();
		double mx = mc.mouse.getScaledX(mc.getWindow()), my = mc.mouse.getScaledY(mc.getWindow());
		return mx >= x && my >= y && mx < x + w && my < y + h;
	}

	// ================= Eigene Hintergründe (Bild oder animiertes GIF) =================

	public static final String CUSTOM = "custom:";
	private static final long BUDGET = 200_000_000L;

	private record Frames(List<NativeImage> imgs, int[] delays) {}

	private record Anim(Tex[] frames, int[] delays, int total) {}

	private static final Map<String, Frames> READY_ANIM = new ConcurrentHashMap<>();
	private static final Map<String, Boolean> FAILED = new ConcurrentHashMap<>();
	private static final Map<String, Anim> ANIM = new HashMap<>();
	private static String bigAnimKey;
	private static List<String> customCache;
	private static long customTime;

	public static Path customDir() {
		return net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("backgrounds");
	}

	public static boolean supported(Path f) {
		String n = f.getFileName().toString().toLowerCase(Locale.ROOT);
		return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp")
			|| n.endsWith(".hvid") || n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov");
	}

	private static boolean isVideoSrc(String n) {
		n = n.toLowerCase(Locale.ROOT);
		return n.endsWith(".mp4") || n.endsWith(".m4v") || n.endsWith(".mov");
	}

	/** Videos, die gerade umgewandelt werden (Name → Fortschritt 0..1). */
	public static final Map<String, Double> CONVERTING = new ConcurrentHashMap<>();

	/** Alle eigenen Hintergründe ("custom:datei.gif"). */
	public static List<String> customs() {
		long now = System.currentTimeMillis();
		if (customCache == null || now - customTime > 2000) {
			List<String> out = new ArrayList<>();
			try (var st = Files.list(customDir())) {
				st.filter(f -> Files.isRegularFile(f) && supported(f) && !isVideoSrc(f.getFileName().toString())).sorted().forEach(f -> out.add(CUSTOM + f.getFileName()));
			} catch (Exception ignored) {
			}
			for (String k : CONVERTING.keySet()) if (!out.contains(k)) out.add(k);
			customCache = out;
			customTime = now;
		}
		return customCache;
	}

	/** Datei in den Hintergrund-Ordner kopieren; gibt den Namen zurück (oder null, wenn das Format nicht geht). */
	public static String importFile(Path src) throws IOException {
		if (!supported(src)) return null;
		Files.createDirectories(customDir());
		String name = src.getFileName().toString().replaceAll("[^A-Za-z0-9._-]", "_");
		if (isVideoSrc(name)) {
			// MP4 → .hvid im Hintergrund umwandeln (dauert ein paar Sekunden)
			String vid = name.substring(0, name.lastIndexOf('.')) + ".hvid";
			Path out = customDir().resolve(vid);
			CONVERTING.put(CUSTOM + vid, 0.0);
			Thread t = new Thread(() -> {
				try {
					VideoConvert.convert(src, out, part -> CONVERTING.put(CUSTOM + vid, part));
				} catch (Throwable e) {
					FAILED.put(CUSTOM + vid + "#convert", true);
				} finally {
					CONVERTING.remove(CUSTOM + vid);
					customCache = null;
				}
			}, "HenriizzMod-VideoConvert");
			t.setDaemon(true);
			t.start();
			VideoBg.forget(out);
			customCache = null;
			return CUSTOM + vid;
		}
		Files.copy(src, customDir().resolve(name), StandardCopyOption.REPLACE_EXISTING);
		forget(CUSTOM + name);
		customCache = null;
		return CUSTOM + name;
	}

	public static void delete(String name) {
		if (!name.startsWith(CUSTOM)) return;
		forget(name);
		VideoBg.forget(customDir().resolve(name.substring(CUSTOM.length())));
		try {
			Files.deleteIfExists(customDir().resolve(name.substring(CUSTOM.length())));
		} catch (IOException ignored) {
		}
		customCache = null;
	}

	private static void forget(String name) {
		for (String k : new ArrayList<>(ANIM.keySet()))
			if (k.startsWith(name + "#")) {
				Anim a = ANIM.remove(k);
				for (Tex t : a.frames()) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
				if (k.equals(bigAnimKey)) bigAnimKey = null;
			}
		FAILED.keySet().removeIf(k -> k.startsWith(name + "#"));
	}

	// ---------- Bewegte Hintergründe aus der Mod ----------
	/** Mitgelieferte, nahtlos laufende Videos: "live:datei" → Name. */
	public static final String LIVE = "live:";
	private static final String[][] LIVES = {{"kamin", "Kaminfeuer"}, {"unterwasser", "Korallenriff"}, {"gewitter", "Gewitter auf dem Meer"},
		{"sakura", "Kirschblüten im Wind"}, {"berge", "Berge im Morgennebel"}};
	/** Bei neuen Videos erhöhen, damit alte Kopien ersetzt werden. */
	private static final String LIVE_VERSION = "1";

	/** Datei des Videos; beim ersten Mal wird sie im Hintergrund aus der Mod kopiert (solange null). */
	private static Path liveFile(String name) {
		String id = name.substring(LIVE.length());
		Path dir = customDir().resolveSibling("live"), f = dir.resolve(id + "-" + LIVE_VERSION + ".hvid");
		String key = name + "#ready";
		if (TRUE.containsKey(key)) return f;
		if (FAILED.containsKey(key) || PENDING.putIfAbsent(key, true) != null) return null;
		WORKER.submit(() -> {
			try {
				if (!Files.exists(f)) {
					Files.createDirectories(dir);
					Path tmp = dir.resolve(id + ".tmp");
					try (var in = Backgrounds.class.getResourceAsStream("/assets/henrysmod/live/" + id + ".hvid")) {
						if (in == null) throw new IOException("fehlt: " + id);
						Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
					}
					Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
				}
				TRUE.put(key, true);
			} catch (Throwable e) {
				FAILED.put(key, true);
			} finally {
				PENDING.remove(key);
			}
		});
		return null;
	}

	private static final Map<String, Boolean> TRUE = new ConcurrentHashMap<>();

	/** Anzeigename eines Hintergrunds. */
	public static String label(String name) {
		if (name != null && name.startsWith(LIVE)) {
			for (String[] l : LIVES) if (name.equals(LIVE + l[0])) return l[1];
		}
		if (name != null && name.startsWith(CUSTOM)) {
			String f = name.substring(CUSTOM.length());
			int dot = f.lastIndexOf('.');
			return "Eigenes: " + (dot > 0 ? f.substring(0, dot) : f);
		}
		return SCENES[index(name)];
	}

	/** Hintergrund nach Namen zeichnen (Szene oder eigene Datei). */
	public static void drawBg(DrawContext c, String name, int x, int y, int w, int h, double t) {
		if (name != null && name.startsWith(LIVE)) {
			Path f = liveFile(name);
			if (f == null || !VideoBg.draw(c, f, x, y, w, h, t, w < 220, false)) c.fillGradient(x, y, x + w, y + h, 0xFF1A2233, 0xFF07080C);
		} else if (name != null && name.startsWith(CUSTOM)) drawCustom(c, name, x, y, w, h, t);
		else scene(c, index(name), x, y, w, h);
	}

	private static void drawCustom(DrawContext c, String name, int x, int y, int w, int h, double t) {
		float s = guiScale();
		int rw = Math.max(16, Math.round(w * s)), rh = Math.max(16, Math.round(h * s));
		boolean small = w < 220;
		int mode = Math.floorMod(net.henrysmod.Config.get().bgMode, 3);
		boolean fit = mode != 1;
		String key = name + (small ? "#thumb@" : "#m" + mode + "@") + rw + "x" + rh;
		Path file = customDir().resolve(name.substring(CUSTOM.length()));
		if (name.toLowerCase(Locale.ROOT).endsWith(".hvid")) {
			boolean ok = !CONVERTING.containsKey(name) && Files.exists(file) && VideoBg.draw(c, file, x, y, w, h, t, small, fit && !small);
			if (!ok) {
				c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
				if (quiet) return;
				var tr = MinecraftClient.getInstance().textRenderer;
				Double part = CONVERTING.get(name);
				String msg = part != null ? "Video wird umgewandelt ... " + Math.round(part * 100) + "%"
					: FAILED.containsKey(name + "#convert") ? "Video konnte nicht gelesen werden" : "Video lädt ...";
				if (small) msg = part != null ? Math.round(part * 100) + "%" : "...";
				c.drawCenteredTextWithShadow(tr, msg, x + w / 2, y + h / 2 - 4, 0xFFAAAABB);
			}
			return;
		}
		Anim a = anim(key, () -> load(file, rw, rh, small, small ? 1 : mode));
		if (!small) {
			if (a != null && !key.equals(bigAnimKey)) {
				if (bigAnimKey != null && !bigAnimKey.startsWith(name + "#")) dropAnim(bigAnimKey);
				bigAnimKey = key;
			} else if (a == null && bigAnimKey != null) a = ANIM.get(bigAnimKey);
		}
		if (a == null) {
			c.fillGradient(x, y, x + w, y + h, 0xFF1A1C28, 0xFF07080C);
			if (!small && !quiet) {
				var tr = MinecraftClient.getInstance().textRenderer;
				String msg = FAILED.containsKey(key) ? "Datei konnte nicht gelesen werden" : "Lädt " + label(name) + " ...";
				c.drawCenteredTextWithShadow(tr, msg, x + w / 2, y + h / 2, 0xFFAAAABB);
			}
			return;
		}
		int f = 0;
		if (a.frames().length > 1 && a.total() > 0) {
			long ms = (long) (t * 1000) % a.total();
			while (f < a.frames().length - 1 && ms >= a.delays()[f]) ms -= a.delays()[f++];
		}
		blit(c, a.frames()[f], x, y, w, h, 0xFFFFFFFF);
	}

	private static void dropAnim(String key) {
		Anim a = ANIM.remove(key);
		if (a != null) for (Tex t : a.frames()) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
	}

	private interface FrameMaker {
		Frames make() throws Exception;
	}

	private static Anim anim(String key, FrameMaker maker) {
		Anim a = ANIM.get(key);
		if (a != null) return a;
		Frames fr = READY_ANIM.remove(key);
		if (fr != null) {
			Tex[] tex = new Tex[fr.imgs().size()];
			int total = 0;
			for (int i = 0; i < tex.length; i++) {
				NativeImage ni = fr.imgs().get(i);
				Identifier id = Identifier.of("henrysmod", "styles_bg/c" + (counter++));
				int w = ni.getWidth(), h = ni.getHeight();
				MinecraftClient.getInstance().getTextureManager().registerTexture(id, new SmoothTexture("henrysmod_custom_bg", ni));
				tex[i] = new Tex(id, w, h);
				total += fr.delays()[i];
			}
			a = new Anim(tex, fr.delays(), total);
			ANIM.put(key, a);
			PENDING.remove(key);
			return a;
		}
		if (FAILED.containsKey(key)) return null;
		if (PENDING.putIfAbsent(key, Boolean.TRUE) == null) {
			WORKER.submit(() -> {
				try {
					READY_ANIM.put(key, maker.make());
				} catch (Throwable e) {
					FAILED.put(key, Boolean.TRUE);
					PENDING.remove(key);
				}
			});
		}
		return null;
	}

	/** Bild/GIF laden, auf Bildschirmgröße zuschneiden (wie "cover") und in Texturen umwandeln. */
	private static Frames load(Path file, int rw, int rh, boolean thumb, int mode) throws Exception {
		List<BufferedImage> frames = new ArrayList<>();
		List<Integer> delays = new ArrayList<>();
		if (file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".gif")) readGif(file, frames, delays, thumb);
		if (frames.isEmpty()) {
			BufferedImage b = ImageIO.read(file.toFile());
			if (b == null) throw new IOException("unbekanntes Format");
			frames.add(net.henrysmod.SkyPhoto.trim(b));
			delays.add(100);
		}
		int n = frames.size();
		// passt das Bild fast, füllt es den Bildschirm; sonst bleibt es ganz und läuft an den Rändern weich aus
		double shape = frames.get(0).getWidth() / (double) frames.get(0).getHeight() * rh / rw;
		boolean fit = mode == 2 || mode == 0 && Math.min(shape, 1 / shape) < 0.68;
		double sc = 1;
		if (n > 1) sc = Math.max(0.5, Math.min(1, Math.sqrt(BUDGET / (n * (double) rw * rh * 4))));
		int tw = Math.max(16, (int) Math.round(rw * sc)), th = Math.max(16, (int) Math.round(rh * sc));
		int maxFrames = (int) Math.max(1, BUDGET / ((double) tw * th * 4));
		int step = Math.max(1, (n + maxFrames - 1) / maxFrames);
		List<NativeImage> out = new ArrayList<>();
		List<Integer> d = new ArrayList<>();
		for (int i = 0; i < n; i += step) {
			int sum = 0;
			for (int k = i; k < Math.min(n, i + step); k++) sum += delays.get(k);
			out.add(toNative(fit ? fit(frames.get(i), tw, th) : cover(frames.get(i), tw, th)));
			d.add(sum);
			frames.set(i, null);
		}
		int[] da = new int[d.size()];
		for (int i = 0; i < da.length; i++) da[i] = d.get(i);
		return new Frames(out, da);
	}

	/** Ganzes Bild zeigen: es läuft an den Rändern weich in eine große, unscharfe Fassung von sich selbst aus. */
	private static BufferedImage fit(BufferedImage src, int tw, int th) {
		BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		g.drawImage(cover(cover(src, Math.max(4, tw / 8), Math.max(4, th / 8)), Math.max(4, tw / 80), Math.max(4, th / 80)), 0, 0, tw, th, null);
		g.setColor(new java.awt.Color(0, 0, 0, 60));
		g.fillRect(0, 0, tw, th);
		double s = Math.min(tw / (double) src.getWidth(), th / (double) src.getHeight());
		int dw = Math.max(1, (int) Math.round(src.getWidth() * s)), dh = Math.max(1, (int) Math.round(src.getHeight() * s));
		BufferedImage pic = cover(src, dw, dh);
		int soft = Math.max(6, Math.min(dw, dh) / 7);
		boolean sides = dw < tw - 2, ends = dh < th - 2;
		for (int y = 0; y < dh; y++) for (int x = 0; x < dw; x++) {
			int d = Math.min(sides ? Math.min(x, dw - 1 - x) : soft, ends ? Math.min(y, dh - 1 - y) : soft);
			if (d >= soft) continue;
			float k = d / (float) soft;
			k = k * k * (3 - 2 * k);
			int c = pic.getRGB(x, y);
			pic.setRGB(x, y, Math.round((c >>> 24) * k) << 24 | c & 0xFFFFFF);
		}
		g.drawImage(pic, (tw - dw) / 2, (th - dh) / 2, null);
		g.dispose();
		return out;
	}

	static BufferedImage cover(BufferedImage src, int tw, int th) {
		BufferedImage out = new BufferedImage(tw, th, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
		double s = Math.max(tw / (double) src.getWidth(), th / (double) src.getHeight());
		int dw = (int) Math.ceil(src.getWidth() * s), dh = (int) Math.ceil(src.getHeight() * s);
		g.drawImage(src, (tw - dw) / 2, (th - dh) / 2, dw, dh, null);
		g.dispose();
		return out;
	}

	/** GIF Bild für Bild lesen, Teilbilder richtig übereinanderlegen. */
	private static void readGif(Path file, List<BufferedImage> frames, List<Integer> delays, boolean firstOnly) throws IOException {
		var readers = ImageIO.getImageReadersByFormatName("gif");
		if (!readers.hasNext()) return;
		javax.imageio.ImageReader r = readers.next();
		try (var in = ImageIO.createImageInputStream(file.toFile())) {
			r.setInput(in, false);
			int sw = -1, sh = -1;
			try {
				var sm = r.getStreamMetadata();
				if (sm != null) {
					var root = (javax.imageio.metadata.IIOMetadataNode) sm.getAsTree("javax_imageio_gif_stream_1.0");
					var lsd = root.getElementsByTagName("LogicalScreenDescriptor");
					if (lsd.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) lsd.item(0);
						sw = Integer.parseInt(e.getAttribute("logicalScreenWidth"));
						sh = Integer.parseInt(e.getAttribute("logicalScreenHeight"));
					}
				}
			} catch (Exception ignored) {
			}
			BufferedImage canvas = null;
			for (int i = 0; ; i++) {
				BufferedImage fr;
				try {
					fr = r.read(i);
				} catch (IndexOutOfBoundsException e) {
					break;
				}
				int left = 0, top = 0, delay = 10;
				String disposal = "none";
				try {
					var root = (javax.imageio.metadata.IIOMetadataNode) r.getImageMetadata(i).getAsTree("javax_imageio_gif_image_1.0");
					var id = root.getElementsByTagName("ImageDescriptor");
					if (id.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) id.item(0);
						left = Integer.parseInt(e.getAttribute("imageLeftPosition"));
						top = Integer.parseInt(e.getAttribute("imageTopPosition"));
					}
					var gce = root.getElementsByTagName("GraphicControlExtension");
					if (gce.getLength() > 0) {
						var e = (javax.imageio.metadata.IIOMetadataNode) gce.item(0);
						delay = Integer.parseInt(e.getAttribute("delayTime"));
						disposal = e.getAttribute("disposalMethod");
					}
				} catch (Exception ignored) {
				}
				if (canvas == null) {
					if (sw <= 0 || sh <= 0) {
						sw = fr.getWidth() + left;
						sh = fr.getHeight() + top;
					}
					canvas = new BufferedImage(sw, sh, BufferedImage.TYPE_INT_ARGB);
				}
				BufferedImage before = "restoreToPrevious".equals(disposal) ? copy(canvas) : null;
				Graphics2D g = canvas.createGraphics();
				g.drawImage(fr, left, top, null);
				g.dispose();
				frames.add(copy(canvas));
				delays.add(Math.max(20, (delay <= 1 ? 10 : delay) * 10));
				if ("restoreToBackgroundColor".equals(disposal)) {
					Graphics2D g2 = canvas.createGraphics();
					g2.setComposite(java.awt.AlphaComposite.Clear);
					g2.fillRect(left, top, fr.getWidth(), fr.getHeight());
					g2.dispose();
				} else if (before != null) canvas = before;
				if (firstOnly || frames.size() >= 600) break;
			}
		} finally {
			r.dispose();
		}
	}

	private static BufferedImage copy(BufferedImage src) {
		BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = out.createGraphics();
		g.drawImage(src, 0, 0, null);
		g.dispose();
		return out;
	}
}
