package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/** App „Fotos“: alle Bilder aus dem Screenshot-Ordner, groß ansehen, öffnen oder löschen. */
public class PhotosScreen extends BaseScreen {
	/** Kleines Bild: Textur und Größe; id null = wird noch geladen oder kaputt. */
	private static final class Pic {
		Identifier id;
		int w = 16, h = 9;
	}

	private static final Map<String, Pic> PICS = new HashMap<>();
	private static int count;

	private List<Path> all = List.of();
	private Path view;
	private boolean sure;
	private Path used;
	private float scroll;
	private int target;

	public PhotosScreen(Screen parent) {
		super("Fotos", parent);
		pw = 224;
		ph = cfg.phone ? 404 : 330;
	}

	static Path dir() {
		return MinecraftClient.getInstance().runDirectory.toPath().resolve("screenshots");
	}

	/** Alle Bilder, das neueste zuerst. */
	static List<Path> files() {
		try (Stream<Path> s = Files.list(dir())) {
			return new ArrayList<>(s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).sorted(java.util.Comparator.comparingLong((Path p) -> -p.toFile().lastModified())).toList());
		} catch (Exception e) {
			return new ArrayList<>();
		}
	}

	private static Pic pic(Path f, int size) {
		String key = size + ":" + f;
		Pic p = PICS.get(key);
		if (p != null) return p;
		Pic n = new Pic();
		PICS.put(key, n);
		MinecraftClient mc = MinecraftClient.getInstance();
		// Laden und Verkleinern nebenher, damit das Spiel nicht hängt
		Util.getIoWorkerExecutor().execute(() -> {
			try (InputStream in = Files.newInputStream(f); NativeImage img = NativeImage.read(in)) {
				int w = Math.min(size, img.getWidth()), h = Math.max(1, Math.round(w * img.getHeight() / (float) img.getWidth()));
				NativeImage small = new NativeImage(w, h, false);
				img.resizeSubRectTo(0, 0, img.getWidth(), img.getHeight(), small);
				mc.execute(() -> {
					if (PICS.get(key) != n) {
						small.close();
						return;
					}
					n.w = w;
					n.h = h;
					n.id = Identifier.of("henrysmod", "photo/" + count++);
					mc.getTextureManager().registerTexture(n.id, new SmoothTexture("henrysmod photo", small));
				});
			} catch (Exception ignored) {
				// kein lesbares Bild: bleibt leer
			}
		});
		return n;
	}

	static Identifier thumb(Path f) {
		return pic(f, 256).id;
	}

	/** Bild füllt das Feld, was übersteht wird abgeschnitten. */
	static void cover(DrawContext c, Identifier id, Path f, int x, int y, int w, int h) {
		Pic p = pic(f, 256);
		float k = Math.min(p.w / (float) w, p.h / (float) h);
		int rw = Math.max(1, Math.round(w * k)), rh = Math.max(1, Math.round(h * k));
		c.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, (p.w - rw) / 2f, (p.h - rh) / 2f, w, h, rw, rh, p.w, p.h, 0xFFFFFFFF);
	}

	static void free() {
		var tm = MinecraftClient.getInstance().getTextureManager();
		for (Pic p : PICS.values()) if (p.id != null) tm.destroyTexture(p.id);
		PICS.clear();
	}

	@Override
	protected void setup() {
		all = files();
	}

	@Override
	public void removed() {
		super.removed();
		free();
	}

	@Override
	protected void onScroll(double v) {
		if (view == null) target -= (int) Math.round(v * 44);
		else step(v > 0 ? -1 : 1);
	}

	private void step(int d) {
		int i = all.indexOf(view) + d;
		if (i >= 0 && i < all.size()) view = all.get(i);
		sure = false;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Fotos");
		int x = px + 10, w = pw - 20, y0 = py + 40, h = ph - 40 - 34;
		if (view != null) {
			Pic p = pic(view, 1024);
			int iw = pw - 8, ih = Math.min(h - 62, Math.round(iw * p.h / (float) p.w)), iy = y0 + (h - 62 - ih) / 2;
			iw = Math.round(ih * p.w / (float) p.h);
			int ix = px + (pw - iw) / 2;
			c.fill(ix, iy, ix + iw, iy + ih, 0xFF101016);
			if (p.id != null) c.drawTexture(RenderPipelines.GUI_TEXTURED, p.id, ix, iy, 0, 0, iw, ih, p.w, p.h, p.w, p.h, 0xFFFFFFFF);
			else centered(c, "Lädt ...", px + pw / 2, iy + ih / 2 - 4, 0xFFB0B0C0);
			centeredFit(c, view.getFileName().toString(), px + pw / 2, iy + ih + 8, w, 0xFFB0B0C0);
			int by = y0 + h - 22, bw = (w - 8) / 3;
			btn(c, x, by - 22, w, 19, view.equals(used) ? "Ist jetzt dein Hintergrund" : "Als Handy-Hintergrund", () -> {
				if (PhoneWall.use(view)) used = view;
			});
			btn(c, x, by, bw, 19, "‹", () -> step(-1));
			btn(c, x + bw + 4, by, bw, 19, "Alle", () -> {
				view = null;
				sure = false;
			});
			btn(c, x + 2 * bw + 8, by, bw, 19, "›", () -> step(1));
			btn(c, x, py + ph - 27, w / 2 - 2, 19, "Öffnen", () -> Util.getOperatingSystem().open(view.toFile()));
			btn(c, x + w / 2 + 2, py + ph - 27, w / 2 - 2, 19, sure ? "Wirklich löschen?" : "Löschen", () -> {
				if (!sure) {
					sure = true;
					return;
				}
				try {
					Files.deleteIfExists(view);
				} catch (Exception ignored) {
				}
				all = files();
				view = null;
				sure = false;
			});
			return;
		}
		int cw = (w - 4) / 2, ch = cw * 9 / 16, max = Math.max(0, (all.size() + 1) / 2 * (ch + 4) - h);
		target = Math.max(0, Math.min(max, target));
		scroll = glide(scroll, target);
		if (all.isEmpty()) {
			centeredFit(c, "Noch keine Fotos.", px + pw / 2, y0 + 60, w, 0xFFD0D0DC);
			centeredFit(c, "Mach eins mit der Kamera-App oder F2.", px + pw / 2, y0 + 74, w, 0xFF9C9CB0);
		}
		c.enableScissor(px + 2, y0, px + pw - 2, y0 + h);
		for (int i = 0; i < all.size(); i++) {
			int ix = x + i % 2 * (cw + 4), iy = y0 + i / 2 * (ch + 4) - Math.round(scroll);
			if (iy + ch < y0 || iy > y0 + h) continue;
			Path f = all.get(i);
			c.fill(ix, iy, ix + cw, iy + ch, 0x60101016);
			Identifier id = thumb(f);
			if (id != null) cover(c, id, f, ix, iy, cw, ch);
			if (hit(ix, iy, cw, ch)) c.fill(ix, iy, ix + cw, iy + ch, 0x28FFFFFF);
			int vy = Math.max(iy, y0), vh = Math.min(iy + ch, y0 + h) - vy;
			if (vh > 0) addSelf(ix, vy, cw, vh, () -> view = f);
		}
		c.disableScissor();
		scrollbar(c, px + pw - 7, y0, h, scroll, max);
		btn(c, x, py + ph - 27, w, 19, "Ordner öffnen", () -> Util.getOperatingSystem().open(dir().toFile()));
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (view != null) {
			if (in.key() == 256) {
				view = null;
				sure = false;
				return true;
			}
			if (in.key() == 262 || in.key() == 263) {
				step(in.key() == 262 ? 1 : -1);
				return true;
			}
		}
		return super.keyPressed(in);
	}
}
