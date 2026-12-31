package net.henrysmod;

import net.fabricmc.loader.api.FabricLoader;
import net.henrysmod.gui.Previews;
import net.henrysmod.gui.SmoothTexture;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.ComponentMap;
import net.minecraft.component.ComponentType;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Schild-Designs: eigene Bilder auf dem Schild, auch bewegt oder aus einer eigenen Bilddatei. Andere mit der Mod sehen die mitgelieferten Designs (Online). */
public final class Shields {
	public static final String[] CATS = {"Elemente", "Symbole", "Natur", "Muster", "Edel", "Flaggen", "Eigene"};
	/** Bilder je Umlauf und Dauer eines Umlaufs bei bewegten Designs. */
	private static final int FRAMES = 20;
	private static final float LOOP = 2.4f;

	private static final Map<String, Identifier[]> TEX = new HashMap<>();
	private static final Map<String, NativeImage[]> READY = new ConcurrentHashMap<>();
	private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();
	private static int counter;
	private static Identifier rim;
	/** Wessen Item gerade vorbereitet wird (null = Inventar, Boden, Ich-Ansicht). */
	public static Entity holder;

	private Shields() {
	}

	/** Markierung für Schilde anderer Spieler: gleiche Eigenschaften, aber ohne Design. */
	public record Foreign(ComponentMap map) implements ComponentMap {
		@Override
		public <T> T get(ComponentType<? extends T> type) {
			return map.get(type);
		}

		@Override
		public Set<ComponentType<?>> getTypes() {
			return map.getTypes();
		}
	}

	/** Schild von einem anderen Spieler mit der Mod: sein eigenes Design. */
	public record Theirs(ComponentMap map, Look look) implements ComponentMap {
		@Override
		public <T> T get(ComponentType<? extends T> type) {
			return map.get(type);
		}

		@Override
		public Set<ComponentType<?>> getTypes() {
			return map.getTypes();
		}
	}

	public static ComponentMap mark(ComponentMap data) {
		if (data != null && holder instanceof net.minecraft.client.network.AbstractClientPlayerEntity p && p != MinecraftClient.getInstance().player) {
			Look l = Online.look(p);
			if (l != null && !l.shield().isEmpty()) return new Theirs(data, l);
		}
		if (data == null || !Config.on("shield") || Config.get().shOthers) return data;
		return holder != null && holder != MinecraftClient.getInstance().player ? new Foreign(data) : data;
	}

	// ------------------------------------------------------------ Liste

	/** Namen aller Designs einer Gruppe: "d:id" gezeichnet, "f:datei" eigenes Bild. */
	public static List<String> list(int cat) {
		List<String> out = new ArrayList<>();
		if (cat == CATS.length - 1) {
			try (var st = Files.list(dir())) {
				st.map(p -> p.getFileName().toString()).filter(Shields::image).sorted(String::compareToIgnoreCase).forEach(n -> out.add("f:" + n));
			} catch (Exception ignored) {
			}
		} else for (ShieldArt.Design d : ShieldArt.ALL) if (d.cat() == cat) out.add("d:" + d.id());
		return out;
	}

	public static int count() {
		return ShieldArt.ALL.length;
	}

	private static ShieldArt.Design design(String key) {
		if (key.startsWith("d:")) for (ShieldArt.Design d : ShieldArt.ALL) if (d.id().equals(key.substring(2))) return d;
		return null;
	}

	static boolean known(String key) {
		return design(key) != null;
	}

	public static String label(String key) {
		ShieldArt.Design d = design(key);
		return d != null ? d.name() : key.startsWith("f:") ? key.substring(2).replaceAll("\\.[^.]+$", "") : "Minecraft";
	}

	public static boolean moving(String key) {
		ShieldArt.Design d = design(key);
		return d != null && d.move();
	}

	public static Path dir() {
		return FabricLoader.getInstance().getConfigDir().resolve("henrysmod").resolve("shields");
	}

	private static boolean image(String n) {
		n = n.toLowerCase(Locale.ROOT);
		return n.endsWith(".png") || n.endsWith(".jpg") || n.endsWith(".jpeg") || n.endsWith(".gif") || n.endsWith(".bmp");
	}

	/** Eigene Bilder übernehmen; gibt den Schlüssel des letzten zurück oder null. */
	public static String importFiles(List<Path> paths) {
		String last = null;
		for (Path p : paths) try {
			String n = p.getFileName().toString();
			if (!image(n) || ImageIO.read(p.toFile()) == null) continue;
			Files.createDirectories(dir());
			n = n.replaceAll("[^A-Za-z0-9ÄÖÜäöüß._ -]", "_");
			Files.copy(p, dir().resolve(n), StandardCopyOption.REPLACE_EXISTING);
			last = "f:" + n;
			forget(last);
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Schild-Bild {} lässt sich nicht laden", p.getFileName());
		}
		return last;
	}

	public static void delete(String key) {
		if (!key.startsWith("f:")) return;
		try {
			Files.deleteIfExists(dir().resolve(key.substring(2)));
		} catch (Exception ignored) {
		}
		forget(key);
		if (Config.get().shStyle.equals(key)) Config.get().shStyle = "";
	}

	private static void forget(String key) {
		for (String k : new ArrayList<>(TEX.keySet())) if (k.contains("|" + key + "|")) trash(TEX.remove(k));
		READY.keySet().removeIf(k -> k.contains("|" + key + "|"));
		FAILED.removeIf(k -> k.contains("|" + key + "|"));
	}

	// ------------------------------------------------------------ Bilder

	private static BufferedImage front(String key, float t, int scale, float rimW, int own) throws Exception {
		BufferedImage im = new BufferedImage(12 * scale, 22 * scale, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = im.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.scale(scale / 10.0, scale / 10.0);
		g.clipRect(0, 0, ShieldArt.W, ShieldArt.H);
		ShieldArt.Design d = design(key);
		if (d != null) d.art().paint(g, t);
		else {
			BufferedImage src = ImageIO.read(dir().resolve(key.substring(2)).toFile());
			if (src == null) throw new java.io.IOException("kein Bild");
			g.setPaint(new Color(0x14141C));
			g.fillRect(0, 0, ShieldArt.W, ShieldArt.H);
			// füllt das ganze Schild, Überstand wird mittig abgeschnitten
			double k = Math.max(ShieldArt.W / (double) src.getWidth(), ShieldArt.H / (double) src.getHeight()), w = src.getWidth() * k, h = src.getHeight() * k;
			java.awt.geom.AffineTransform o = g.getTransform();
			g.translate((ShieldArt.W - w) / 2, (ShieldArt.H - h) / 2);
			g.scale(k, k);
			g.drawImage(src, 0, 0, null);
			g.setTransform(o);
		}
		if (own != 0) recolor(im, own);
		ShieldArt.finish(g, rimColor(key, own), rimW);
		g.dispose();
		return im;
	}

	private static int rimColor(String key, int own) {
		if (own != 0) return ShieldArt.mix(own, 0xFFFFFF, .25f);
		ShieldArt.Design d = design(key);
		return d == null ? 0xB8BCC8 : d.rim();
	}

	/** Alles in Tönen der eigenen Farbe, hell und dunkel bleibt. */
	private static void recolor(BufferedImage im, int col) {
		for (int y = 0; y < im.getHeight(); y++) for (int x = 0; x < im.getWidth(); x++) {
			int c = im.getRGB(x, y);
			float l = ((c >> 16 & 255) * .3f + (c >> 8 & 255) * .59f + (c & 255) * .11f) / 255f;
			im.setRGB(x, y, c & 0xFF000000 | (l < .5f ? ShieldArt.mix(ShieldArt.mix(col, 0, .92f), col, l * 2) : ShieldArt.mix(col, 0xFFFFFF, l * 2 - 1)));
		}
	}

	/** Ganze Schild-Textur (Aufteilung wie in Minecraft, 64 x 64 Einheiten): Vorderseite, Rückseite, Kanten und Griff. */
	private static NativeImage sheet(String key, float t, int s, float rimW, int own, boolean inside) throws Exception {
		BufferedImage im = new BufferedImage(64 * s, 64 * s, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = im.createGraphics();
		int rc = rimColor(key, own), dark = ShieldArt.mix(rc, 0, .45f);
		g.setPaint(new java.awt.GradientPaint(0, 0, new Color(ShieldArt.mix(rc, 0xFFFFFF, .2f)), 0, 23 * s, new Color(dark)));
		g.fillRect(0, 0, 26 * s, 23 * s);
		BufferedImage front = front(key, t, s, rimW, own);
		g.drawImage(front, s, s, null);
		// Innenseite: noch einmal das Motiv, denn in der Ich-Ansicht sieht man nur sie; sonst dunkles Holz mit Rahmen
		if (inside) g.drawImage(front, 14 * s, s, null);
		else for (int i = 0; i < 6; i++) {
			g.setPaint(new java.awt.GradientPaint(0, s, new Color(i % 2 == 0 ? 0x5A4030 : 0x4C3526), 0, 23 * s, new Color(0x2E1E14)));
			g.fillRect(14 * s + i * 2 * s, s, 2 * s, 22 * s);
			g.setPaint(new Color(0x1E120A));
			g.fillRect(14 * s + i * 2 * s, s, Math.max(1, s / 6), 22 * s);
		}
		g.setPaint(new Color(dark));
		int b = inside ? 0 : Math.max(1, Math.round(s * .7f));
		g.fillRect(14 * s, s, 12 * s, b);
		g.fillRect(14 * s, 23 * s - b, 12 * s, b);
		g.fillRect(14 * s, s, b, 22 * s);
		g.fillRect(26 * s - b, s, b, 22 * s);
		// Griff aus Leder
		g.setPaint(new java.awt.GradientPaint(0, 0, new Color(0x7A5234), 0, 12 * s, new Color(0x3E2616)));
		g.fillRect(26 * s, 0, 16 * s, 12 * s);
		g.dispose();
		return nat(im);
	}

	private static NativeImage nat(BufferedImage im) {
		int w = im.getWidth(), h = im.getHeight();
		NativeImage n = new NativeImage(w, h, false);
		int[] row = new int[w];
		for (int y = 0; y < h; y++) {
			im.getRGB(0, y, w, 1, row, 0, w);
			for (int x = 0; x < w; x++) n.setColorArgb(x, y, row[x]);
		}
		return n;
	}

	/** Textur holen; null, solange im Hintergrund noch gezeichnet wird. sheet = fürs Schild, sonst nur die Vorderseite. */
	private static Identifier tex(String key, boolean sheet, boolean anim) {
		Config cfg = Config.get();
		int own = cfg.shColor;
		float rw = cfg.shRim;
		boolean move = anim && moving(key);
		String k = (sheet ? "s" : move ? "m" : "p") + "|" + key + "|" + own + "|" + rw + (sheet && cfg.shInside ? "i" : "");
		Identifier[] ids = TEX.get(k);
		sweep();
		if (ids == null) {
			NativeImage[] im = READY.remove(k);
			if (im != null) {
				ids = new Identifier[im.length];
				for (int i = 0; i < im.length; i++) {
					ids[i] = Identifier.of("henrysmod", "shield/" + counter++);
					MinecraftClient.getInstance().getTextureManager().registerTexture(ids[i], new SmoothTexture("henrysmod shield", im[i]));
				}
				// alte Fassungen (andere Farbe, anderer Rand, anderes Design) wegräumen
				String head = k.substring(0, 2);
				for (String o : new ArrayList<>(TEX.keySet())) if (o.startsWith(head) && (sheet || move || !o.endsWith("|" + own + "|" + rw))) trash(TEX.remove(o));
				TEX.put(k, ids);
			} else {
				if (!FAILED.contains(k)) Previews.later("shield" + k, () -> paint(k, key, sheet, move, rw, own));
				// solange die alte Fassung zeigen
				String head = k.substring(0, 2) + key + "|";
				for (Map.Entry<String, Identifier[]> e : TEX.entrySet()) if (e.getKey().startsWith(head)) ids = e.getValue();
				if (ids == null) return null;
			}
		}
		return ids[ids.length == 1 ? 0 : (int) (Util.getMeasuringTimeMs() / 1000.0 / LOOP * ids.length) % ids.length];
	}

	/** Schilde von anderen: kleinere Bilder und höchstens so viele verschiedene gleichzeitig. */
	private static final int MAX_THEIRS = 10;

	private static final class Sheets {
		private Identifier[] ids;
		private long used;
	}

	private static final Map<String, Sheets> THEIRS = new HashMap<>();

	private static Identifier tex(Look l) {
		long now = Util.getMeasuringTimeMs();
		sweep();
		String k = "o|" + l.shield() + "|" + l.shColor() + "|" + l.shRim() + (l.shInside() ? "i" : "");
		Sheets s = THEIRS.get(k);
		if (s == null) {
			if (FAILED.contains(k)) return null;
			if (THEIRS.size() >= MAX_THEIRS) {
				var old = THEIRS.entrySet().stream().min(java.util.Comparator.comparingLong(e -> e.getValue().used)).orElseThrow();
				if (now - old.getValue().used < 5000) return null;
				if (old.getValue().ids != null) trash(old.getValue().ids);
				THEIRS.remove(old.getKey());
				NativeImage[] late = READY.remove(old.getKey());
				if (late != null) for (NativeImage i : late) i.close();
			}
			THEIRS.put(k, s = new Sheets());
		}
		s.used = now;
		if (s.ids == null) {
			NativeImage[] im = READY.remove(k);
			if (im == null) {
				if (!FAILED.contains(k)) Previews.later("shield" + k, () -> {
					if (READY.containsKey(k)) return;
					try {
						NativeImage[] n = new NativeImage[moving(l.shield()) ? FRAMES : 1];
						for (int i = 0; i < n.length; i++) n[i] = sheet(l.shield(), n.length > 1 ? i / (float) n.length : .3f, n.length > 1 ? 5 : 10, l.shRim(), l.shColor(), l.shInside());
						READY.put(k, n);
					} catch (Throwable e) {
						FAILED.add(k);
						org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Schild-Design {} geht nicht", l.shield(), e);
					}
				});
				return null;
			}
			s.ids = new Identifier[im.length];
			for (int i = 0; i < im.length; i++) {
				s.ids[i] = Identifier.of("henrysmod", "shield/" + counter++);
				MinecraftClient.getInstance().getTextureManager().registerTexture(s.ids[i], new SmoothTexture("henrysmod shield", im[i]));
			}
		}
		return s.ids[(int) (now / 1000.0 / LOOP * s.ids.length) % s.ids.length];
	}

	/** Texturen erst wegwerfen, wenn sie sicher in keinem Bild mehr stecken. */
	private record Old(Identifier id, long ms) {}

	private static final java.util.ArrayDeque<Old> TRASH = new java.util.ArrayDeque<>();

	private static void trash(Identifier[] ids) {
		for (Identifier id : ids) TRASH.add(new Old(id, Util.getMeasuringTimeMs()));
	}

	private static void sweep() {
		while (!TRASH.isEmpty() && Util.getMeasuringTimeMs() - TRASH.peek().ms() > 2000) MinecraftClient.getInstance().getTextureManager().destroyTexture(TRASH.poll().id());
	}

	private static boolean stale(String key, boolean sheet, float rw, int own, boolean in) {
		Config c = Config.get();
		return c.shRim != rw || c.shColor != own || sheet && (!c.shStyle.equals(key) || c.shInside != in);
	}

	private static void paint(String k, String key, boolean sheet, boolean move, float rw, int own) {
		// beim Ziehen an einem Regler: überholte Zwischenstände gar nicht erst zeichnen
		if (stale(key, sheet, rw, own, k.endsWith("i"))) return;
		try {
			int n = move ? FRAMES : 1;
			NativeImage[] im = new NativeImage[n];
			for (int i = 0; i < n; i++) im[i] = sheet ? sheet(key, i / (float) n, move ? 8 : 16, rw, own, k.endsWith("i")) : nat(front(key, move ? i / (float) n : .3f, move ? 14 : 7, rw, own));
			if (stale(key, sheet, rw, own, k.endsWith("i"))) for (NativeImage i : im) i.close();
			else READY.put(k, im);
		} catch (Throwable e) {
			FAILED.add(k);
			org.slf4j.LoggerFactory.getLogger("henrysmod").warn("Schild-Design {} geht nicht", key, e);
		}
	}

	/** Vorderseite fürs Menü; big = mit Bewegung. */
	public static Identifier preview(String key, boolean big) {
		return tex(key, false, big);
	}

	// ------------------------------------------------------------ Schild zeichnen

	public static boolean active(ComponentMap data) {
		return data instanceof Theirs || Config.on("shield") && !Config.get().shStyle.isEmpty() && !(data instanceof Foreign);
	}

	/** Ist die Mod ShieldStatus da? Dann gibt es im Menü einen Schalter für ihre Farben. */
	public static boolean hasStatus() {
		return FabricLoader.getInstance().isModLoaded("shieldstatus");
	}

	/** false = Textur noch nicht fertig, dann normal zeichnen. */
	public static boolean draw(ComponentMap data, ModelPart plate, ModelPart handle, ItemDisplayContext ctx, MatrixStack m, OrderedRenderCommandQueue q, int light, int overlay, boolean glint, int outline) {
		Config cfg = Config.get();
		Look their = data instanceof Theirs t ? t.look() : null;
		Identifier id = their != null ? tex(their) : tex(cfg.shStyle, true, true);
		if (id == null) return false;
		int status = cfg.shStatus ? Status.color(ctx) : 0xFFFFFF, tint = 0xFF000000 | ShieldArt.mix(0xFFFFFF, status, .12f), l = (their != null ? their.shGlow() : cfg.shGlow) ? 0xF000F0 : light;
		RenderLayer layer = RenderLayers.entitySolid(id);
		m.push();
		m.scale(1f, -1f, -1f);
		q.submitModelPart(handle, m, layer, light, overlay, null, false, false, tint, null, outline);
		q.submitModelPart(plate, m, layer, l, overlay, null, false, glint && !(their != null ? their.shNoGlint() : cfg.shNoGlint), tint, null, outline);
		if (status != 0xFFFFFF) {
			// Zustand von ShieldStatus (z. B. gebrochen): zusätzlich als kräftiger Rand
			m.translate(0, 0, -1.5f / 16);
			m.scale(1.004f, 1.004f, 1.06f);
			m.translate(0, 0, 1.5f / 16);
			q.submitModelPart(plate, m, RenderLayers.entityCutout(rim()), l, overlay, null, false, false, 0xFF000000 | status, null, 0);
		}
		m.pop();
		return true;
	}

	/** Weißer Rahmen, sonst durchsichtig. */
	private static Identifier rim() {
		if (rim != null) return rim;
		BufferedImage im = new BufferedImage(512, 512, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = im.createGraphics();
		g.setPaint(Color.WHITE);
		g.fillRect(0, 0, 26 * 8, 23 * 8);
		ShieldArt.clear(g, 8 + 4, 8 + 4, 11 * 8, 21 * 8);
		ShieldArt.clear(g, 14 * 8 + 4, 8 + 4, 11 * 8, 21 * 8);
		g.dispose();
		rim = Identifier.of("henrysmod", "shield/rim");
		MinecraftClient.getInstance().getTextureManager().registerTexture(rim, new SmoothTexture("henrysmod shield rim", nat(im)));
		return rim;
	}

	/** Die Mod ShieldStatus färbt Schilde nach ihrem Zustand; ihre Farbe wird übernommen, damit man den Zustand weiter sieht. */
	private static final class Status {
		private static boolean ready = FabricLoader.getInstance().isModLoaded("shieldstatus");
		private static java.lang.reflect.Method check, submitter, extract, rgb;
		private static java.lang.reflect.Field state, tint;

		static int color(ItemDisplayContext ctx) {
			if (!ready) return 0xFFFFFF;
			try {
				if (check == null) {
					Class<?> c = Class.forName("walksy.shieldstatus.ShieldStatus");
					for (var x : c.getMethods()) {
						if (x.getName().equals("checkDisplayContext")) check = x;
						if (x.getName().equals("getShieldSpecialSubmitter")) submitter = x;
					}
					state = submitter.getReturnType().getDeclaredField("state");
					state.setAccessible(true);
					extract = state.getType().getDeclaredMethod("extractConfigState");
					extract.setAccessible(true);
					tint = state.getType().getDeclaredField("tintedColor");
					tint.setAccessible(true);
					rgb = tint.getType().getMethod("getRGB");
				}
				check.invoke(null, ctx);
				Object st = state.get(submitter.invoke(null));
				extract.invoke(st);
				Object t = tint.get(st);
				return t == null ? 0xFFFFFF : (int) rgb.invoke(t) & 0xFFFFFF;
			} catch (Throwable e) {
				ready = false;
				org.slf4j.LoggerFactory.getLogger("henrysmod").warn("ShieldStatus-Farbe nicht lesbar", e);
				return 0xFFFFFF;
			}
		}
	}
}
