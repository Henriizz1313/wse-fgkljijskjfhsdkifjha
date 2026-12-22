package net.henrysmod.gui;

import net.henrysmod.BlockBreak;
import net.henrysmod.BreakArt;
import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.HashMap;
import java.util.Map;

/** Block Break Animation: links alle Brucharten als kleine Würfel, rechts die große Vorschau, die wirklich zerbricht. */
public class BlockBreakScreen extends BaseScreen {
	private static final int COLS = 4, CW = 84, CH = 88, GAP = 6, LW = COLS * (CW + GAP) - GAP, LH = 310;
	private static int block;
	private float scroll, anim;

	/** Eine Textur, die bei Bedarf neu gefüllt wird. */
	private static final class Live {
		final Identifier id;
		final NativeImageBackedTexture tex;
		String now = "";

		Live(String name) {
			id = Identifier.of("henrysmod", "breakpreview/" + name);
			tex = new NativeImageBackedTexture(() -> "henrysmod_breakpreview", new NativeImage(BreakArt.SIZE, BreakArt.SIZE, true));
			net.minecraft.client.MinecraftClient.getInstance().getTextureManager().registerTexture(id, tex);
		}

		/** false = Bild wird noch gemalt und es gibt noch keins. */
		boolean show(int style, int step, int blk, float pulse) {
			int[] f = step == 0 ? null : BlockBreak.frame(style, step);
			if (f == null && step > 0) return !now.isEmpty();
			String key = style + "|" + step + "|" + blk + "|" + Math.round(pulse * 50);
			if (!key.equals(now)) {
				BlockBreak.compose(tex.getImage(), f, blk, pulse);
				tex.upload();
				now = key;
			}
			return true;
		}
	}

	private final Map<Integer, Live> small = new HashMap<>();
	private Live big;

	public BlockBreakScreen(Screen parent) {
		super("Block Break Animation", parent);
		pw = 14 + LW + 16 + 214 + 14;
		ph = 44 + LH + 14;
	}

	private float maxScroll() {
		return Math.max(0, (BreakArt.STYLES.length + COLS - 1) / COLS * (CH + GAP) - GAP - LH);
	}

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * (CH + GAP) / 2));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Block Break Animation");
		int x0 = px + 14, y0 = py + 44;
		anim = glide(anim, scroll);
		boolean inside = hit(x0, y0, LW, LH);
		long now = Util.getMeasuringTimeMs();
		c.enableScissor(x0 - 3, y0 - 3, x0 + LW + 3, y0 + LH + 3);
		for (int i = 0; i < BreakArt.STYLES.length; i++) {
			int x = x0 + i % COLS * (CW + GAP), y = y0 + i / COLS * (CH + GAP) - Math.round(anim);
			if (y + CH < y0 || y > y0 + LH) continue;
			boolean sel = cfg.bbStyle == i;
			float k = inside ? hover(x, y, CW, CH) : 0;
			if (sel) Ui.shadow(c, x, y, CW, CH, 6, Ui.alpha(cfg.accent(), 0x90));
			Ui.card(c, x, y, CW, CH, 10, sel ? 1f : k);
			// unter der Maus läuft die Animation, sonst steht sie kurz vor dem Zerbrechen
			int step = k > 0.3f ? (int) (now / 55 % (BreakArt.STEPS + 6)) : 22;
			Live l = small.computeIfAbsent(i, q -> new Live("s" + q));
			if (l.show(i, Math.min(step, BreakArt.STEPS), block, 1f)) cube(c, l.id, x + CW / 2f, y + 38, 23 + 2 * k, 0.75);
			centeredFit(c, BreakArt.STYLES[i].name(), x + CW / 2, y + CH - 14, CW - 8, sel ? 0xFFFFFFFF : 0xFFC8C8D6);
			final int idx = i;
			if (inside) addSelf(x, Math.max(y, y0), CW, CH, () -> {
				cfg.bbStyle = idx;
				Config.save();
			});
		}
		c.disableScissor();
		scrollbar(c, x0 + LW + 5, y0, LH, anim, maxScroll());
		stage(c, x0 + LW + 16, y0, 214, now);
	}

	private void stage(DrawContext c, int x, int y, int w, long now) {
		int h = 210, style = Math.max(0, Math.min(BreakArt.STYLES.length - 1, cfg.bbStyle));
		Ui.card(c, x, y, w, h, 12, 0f);
		Ui.glowDot(c, x + w / 2, y + 100, 300, Ui.alpha(cfg.accent(), 0x40));
		double cycle = 3.0, t = now / 1000.0 % cycle, breakT = 2.2, yaw = 0.75 + now / 4200.0;
		if (big == null) big = new Live("big");
		float cx = x + w / 2f, cy = y + 92, size = 50;
		c.enableScissor(x + 3, y + 3, x + w - 3, y + h - 3);
		Ui.glowDot(c, Math.round(cx), Math.round(cy + 68), 130, 0x70000000);
		if (t < breakT) {
			int step = (int) (t / breakT * (BreakArt.STEPS + 1));
			boolean ok = big.show(style, step, block, BreakArt.STYLES[style].glow() ? BlockBreak.wave() : 1f);
			// jeder Schlag drückt den Block kurz zusammen
			float hitK = 1 - 0.03f * (float) Math.pow(Math.max(0, Math.cos(t * Math.PI * 2 / 0.27)), 6);
			if (ok) cube(c, big.id, cx, cy, size * hitK, yaw);
			Ui.rrad(c, x + 24, y + 164, w - 48, 4, 2, 0x50FFFFFF);
			Ui.rgrad(c, x + 24, y + 164, Math.max(4, (int) ((w - 48) * t / breakT)), 4, 2, Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.4f), cfg.accent());
		} else {
			big.show(style, BreakArt.STEPS, block, 1f);
			pieces(c, cx, cy, size, (float) ((t - breakT) / (cycle - breakT)), (int) (now / 3000));
		}
		c.disableScissor();
		centered(c, BreakArt.STYLES[style].name(), x + w / 2, y + 177, 0xFFFFFFFF);
		centeredFit(c, BreakArt.STYLES[style].info(), x + w / 2, y + 191, w - 14, 0xFF9999AA);
		panel(c, x, y + h + 8, w, LH - h - 8, "Block für die Vorschau");
		int bw = (w - 32) / 2;
		for (int i = 0; i < BlockBreak.BLOCKS.length; i++) {
			final int b = i;
			int bx = x + 12 + i % 2 * (bw + 8), by = y + h + 31 + i / 2 * 20;
			if (i == block) primary(c, bx, by, bw, 17, BlockBreak.BLOCK_NAMES[i], () -> block = b);
			else btn(c, bx, by, bw, 17, BlockBreak.BLOCK_NAMES[i], () -> block = b);
		}
	}

	/** Würfel in Schrägansicht, gedreht um yaw; r = halbe Kantenlänge. */
	static void cube(DrawContext c, Identifier tex, float cx, float cy, float r, double yaw) {
		Quads q = new Quads(c, tex);
		double pit = 0.52, cp = Math.cos(pit), sp = Math.sin(pit);
		double[][] p = new double[4][];
		for (int i = 0; i < 4; i++) {
			double a = yaw + Math.PI / 4 + i * Math.PI / 2;
			p[i] = new double[]{Math.cos(a) * 1.414 * r, Math.sin(a) * 1.414 * r};
		}
		for (int i = 0; i < 4; i++) {
			double[] a = p[i], b = p[(i + 1) % 4];
			double na = yaw + Math.PI / 2 + i * Math.PI / 2;
			if (Math.sin(na) <= 0.001) continue;
			int s = (int) (255 * (0.55 + 0.32 * (0.5 - 0.5 * Math.cos(na)))), col = 0xFF000000 | s << 16 | s << 8 | s;
			float ax = cx + (float) a[0], ay = cy + (float) (a[1] * sp), bx = cx + (float) b[0], by = cy + (float) (b[1] * sp), hh = (float) (r * cp);
			q.free(bx, by - hh, 0, 0, col, bx, by + hh, 0, 1, col, ax, ay + hh, 1, 1, col, ax, ay - hh, 1, 0, col);
		}
		float hh = (float) (r * cp);
		q.free(cx + (float) p[0][0], cy + (float) (p[0][1] * sp) - hh, 0, 0, -1, cx + (float) p[1][0], cy + (float) (p[1][1] * sp) - hh, 1, 0, -1,
			cx + (float) p[2][0], cy + (float) (p[2][1] * sp) - hh, 1, 1, -1, cx + (float) p[3][0], cy + (float) (p[3][1] * sp) - hh, 0, 1, -1);
		q.draw();
	}

	/** Der Block zerspringt in kleine Würfel. */
	private void pieces(DrawContext c, float cx, float cy, float size, float k, int seed) {
		java.util.Random r = new java.util.Random(seed);
		Quads q = new Quads(c, big.id);
		for (int i = 0; i < 46; i++) {
			double a = r.nextDouble() * Math.PI * 2, sp = 25 + r.nextDouble() * 75, rot = r.nextDouble() * 6 + k * (r.nextDouble() - 0.5) * 12;
			float x = cx + (r.nextFloat() - 0.5f) * size * 1.5f + (float) Math.cos(a) * (float) sp * k, y = cy + (r.nextFloat() - 0.5f) * size * 1.5f + (float) Math.sin(a) * (float) sp * k * 0.7f - 45 * k + 190 * k * k;
			float s = (4 + r.nextFloat() * 6) * (1 - 0.6f * k), u = r.nextInt(7) / 8f, v = r.nextInt(7) / 8f, cs = (float) Math.cos(rot) * s, sn = (float) Math.sin(rot) * s;
			int g = 150 + r.nextInt(105), col = Math.round(255 * Math.min(1, (1 - k) * 2.5f)) << 24 | g << 16 | g << 8 | g;
			q.free(x - cs + sn, y - sn - cs, u, v, col, x - cs - sn, y - sn + cs, u, v + .125f, col, x + cs - sn, y + sn + cs, u + .125f, v + .125f, col, x + cs + sn, y + sn - cs, u + .125f, v, col);
		}
		q.draw();
	}

	@Override
	public void removed() {
		var tm = client.getTextureManager();
		for (Live l : small.values()) tm.destroyTexture(l.id);
		small.clear();
		if (big != null) tm.destroyTexture(big.id);
		big = null;
		super.removed();
	}
}
