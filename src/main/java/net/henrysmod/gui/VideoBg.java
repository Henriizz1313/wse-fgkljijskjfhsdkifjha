package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Spielt Hintergrund-Videos (.hvid, aus MP4 umgewandelt) flüssig ab: immer nur ein Bild im Speicher, das nächste wird
 * im Hintergrund vorbereitet und dann in dieselbe Textur geladen.
 */
public final class VideoBg {
	private VideoBg() {
	}

	private static final ExecutorService POOL = Executors.newFixedThreadPool(2, r -> {
		Thread t = new Thread(r, "HenriizzMod-Video");
		t.setDaemon(true);
		t.setPriority(Thread.MIN_PRIORITY);
		return t;
	});
	private static final Map<String, Player> PLAYERS = new HashMap<>();
	private static int counter;

	private static final class Player {
		final Path file;
		final boolean thumb;
		ZipFile zip;
		int frames = 1, fps = 20;
		int cur = -1;
		volatile NativeImage ready;
		volatile int readyIdx = -1;
		volatile boolean busy, failed;
		SmoothTexture tex;
		Identifier id;
		int w, h;
		long lastUse;

		Player(Path file, boolean thumb) {
			this.file = file;
			this.thumb = thumb;
		}

		void open() throws Exception {
			zip = new ZipFile(file.toFile());
			ZipEntry m = zip.getEntry("meta.txt");
			if (m != null) try (InputStream in = zip.getInputStream(m)) {
				for (String line : new String(in.readAllBytes()).split("\n")) {
					String[] kv = line.trim().split("=");
					if (kv.length != 2) continue;
					if (kv[0].equals("fps")) fps = Math.max(1, Integer.parseInt(kv[1]));
					if (kv[0].equals("frames")) frames = Math.max(1, Integer.parseInt(kv[1]));
				}
			}
		}

		void request(int idx) {
			if (busy || failed) return;
			busy = true;
			POOL.submit(() -> {
				try {
					if (zip == null) open();
					ZipEntry e = zip.getEntry(String.format("f%05d.jpg", idx));
					if (e == null) e = zip.getEntry("f00000.jpg");
					BufferedImage b;
					try (InputStream in = zip.getInputStream(e)) {
						b = ImageIO.read(in);
					}
					if (b == null) throw new Exception("Bild fehlt");
					if (thumb && b.getWidth() > 320) b = shrink(b, 320);
					NativeImage ni = toNative(b);
					NativeImage old = ready;
					ready = ni;
					readyIdx = idx;
					if (old != null) old.close();
				} catch (Throwable t) {
					failed = true;
				} finally {
					busy = false;
				}
			});
		}

		void close() {
			try {
				if (zip != null) zip.close();
			} catch (Exception ignored) {
			}
			NativeImage r = ready;
			ready = null;
			if (r != null) r.close();
			if (id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
		}
	}

	private static BufferedImage shrink(BufferedImage b, int w) {
		int h = Math.max(1, b.getHeight() * w / b.getWidth());
		BufferedImage o = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
		var g = o.createGraphics();
		g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
		g.drawImage(b, 0, 0, w, h, null);
		g.dispose();
		return o;
	}

	private static NativeImage toNative(BufferedImage b) {
		int w = b.getWidth(), h = b.getHeight();
		int[] px = b.getRGB(0, 0, w, h, null, 0, w);
		NativeImage ni = new NativeImage(w, h, false);
		for (int y = 0; y < h; y++)
			for (int x = 0; x < w; x++) ni.setColorArgb(x, y, px[y * w + x] | 0xFF000000);
		return ni;
	}

	/** true, wenn gezeichnet wurde (sonst lädt es noch oder ist kaputt). */
	public static boolean draw(DrawContext c, Path file, int x, int y, int w, int h, double t, boolean small, boolean fit) {
		String key = file + (small ? "#t" : "#b");
		Player p = PLAYERS.get(key);
		long now = System.currentTimeMillis();
		if (p == null) {
			p = new Player(file, small);
			PLAYERS.put(key, p);
		}
		p.lastUse = now;
		cleanup(now);
		if (p.failed) return false;
		// fertiges Bild übernehmen
		NativeImage r = p.ready;
		if (r != null) {
			p.ready = null;
			if (p.tex == null || p.w != r.getWidth() || p.h != r.getHeight()) {
				if (p.id != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(p.id);
				p.id = Identifier.of("henrysmod", "styles_bg/v" + (counter++));
				p.tex = new SmoothTexture("henrysmod_video_bg", r);
				p.w = r.getWidth();
				p.h = r.getHeight();
				MinecraftClient.getInstance().getTextureManager().registerTexture(p.id, p.tex);
			} else {
				p.tex.getImage().copyFrom(r);
				p.tex.upload();
				r.close();
			}
			p.cur = p.readyIdx;
		}
		int want = small ? 0 : (int) ((long) (t * p.fps) % p.frames);
		if (small && p.cur >= 0) {
			// Vorschau: 5 Bilder pro Sekunde reichen
			want = (int) ((long) (t * 5) * Math.max(1, p.fps / 5) % p.frames);
		}
		if (want != p.cur) p.request(want);
		if (p.tex == null) return false;
		// Bild füllend (cover) oder ganz (fit) zeichnen
		float ar = p.w / (float) p.h, br = w / (float) h;
		if (fit) {
			c.fill(x, y, x + w, y + h, 0xFF000000);
			int dw = w, dh = h;
			if (ar > br) dh = Math.round(w / ar);
			else dw = Math.round(h * ar);
			c.drawTexture(RenderPipelines.GUI_TEXTURED, p.id, x + (w - dw) / 2, y + (h - dh) / 2, 0f, 0f, dw, dh, p.w, p.h, p.w, p.h);
		} else {
			int sw = p.w, sh = p.h, sx = 0, sy = 0;
			if (ar > br) {
				sw = Math.round(p.h * br);
				sx = (p.w - sw) / 2;
			} else {
				sh = Math.round(p.w / br);
				sy = (p.h - sh) / 2;
			}
			c.drawTexture(RenderPipelines.GUI_TEXTURED, p.id, x, y, (float) sx, (float) sy, w, h, sw, sh, p.w, p.h);
		}
		return true;
	}

	private static long lastClean;

	private static void cleanup(long now) {
		if (now - lastClean < 2000) return;
		lastClean = now;
		Iterator<Map.Entry<String, Player>> it = PLAYERS.entrySet().iterator();
		while (it.hasNext()) {
			Player p = it.next().getValue();
			if (now - p.lastUse > 4000 && !p.busy) {
				p.close();
				it.remove();
			}
		}
	}

	/** Datei wird gelöscht/ersetzt: Player schließen. */
	public static void forget(Path file) {
		Iterator<Map.Entry<String, Player>> it = PLAYERS.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<String, Player> e = it.next();
			if (e.getValue().file.equals(file)) {
				e.getValue().close();
				it.remove();
			}
		}
	}
}
