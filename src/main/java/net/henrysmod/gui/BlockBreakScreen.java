package net.henrysmod.gui;

import net.henrysmod.BlockBreak;
import net.henrysmod.BreakArt;
import net.henrysmod.Config;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

/** Block Break Animation: 20 Brucharten zum Anklicken, rechts eine kleine Video-Vorschau. */
public class BlockBreakScreen extends BaseScreen {
	private int block;

	public BlockBreakScreen(Screen parent) {
		super("Block Break Animation", parent);
		pw = 500;
		ph = 332;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Block Break Animation");
		text(c, "Wie Blöcke beim Abbauen kaputtgehen:", px + 16, py + 38, 0xFFAAAAB8);
		int bw = 110, bh = 18, cols = 2;
		for (int i = 0; i < BreakArt.NAMES.length; i++) {
			int x = px + 16 + (i % cols) * (bw + 6), y = py + 52 + (i / cols) * (bh + 4);
			final int idx = i;
			boolean sel = cfg.bbStyle == i;
			boolean hv = hit(x, y, bw, bh);
			Ui.rrad(c, x - 1, y - 1, bw + 2, bh + 2, 6, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
			Ui.rrad(c, x, y, bw, bh, 5, sel ? 0xE0183028 : hv ? 0xE0262636 : 0xD0141420);
			// kleines Bild: Stein mit dieser Bruchart (fast kaputt)
			c.drawTexture(RenderPipelines.GUI_TEXTURED, BlockBreak.preview(i, 0, 6), x + 2, y + 2, 0f, 0f, bh - 4, bh - 4, 32, 32, 32, 32);
			c.drawTextWithShadow(textRenderer, BreakArt.NAMES[i], x + bh + 3, y + 5, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
			add(x, y, bw, bh, () -> {
				cfg.bbStyle = idx;
				Config.save();
			});
		}

		// Vorschau: Block bricht Stufe für Stufe, dann fliegen Splitter weg
		int vx = px + 260, vy = py + 52, vw2 = pw - 276, vh2 = 206;
		Ui.rrad(c, vx - 1, vy - 1, vw2 + 2, vh2 + 2, 9, Ui.alpha(cfg.accent(), 0x70));
		Ui.rrad(c, vx, vy, vw2, vh2, 8, 0xE010101A);
		c.fillGradient(vx + 3, vy + 3, vx + vw2 - 3, vy + vh2 - 3, Ui.alpha(cfg.accent(), 0x22), 0x08000000);
		text(c, "Vorschau", vx + 8, vy + 6, 0xFF8888A0);
		double cycle = 2.6, t = (Util.getMeasuringTimeMs() / 1000.0) % cycle;
		int loop = (int) ((Util.getMeasuringTimeMs() / 1000.0) / cycle);
		int blk = Math.floorMod(block + loop, BlockBreak.BLOCKS.length);
		int size = 96, bx = vx + vw2 / 2 - size / 2, by = vy + 40;
		int style = cfg.bbStyle;
		double breakT = 1.7;
		Ui.rrad(c, bx + 8, by + size + 8, size - 16, 8, 4, 0x50000000);
		if (t < breakT) {
			int stage = Math.min(9, (int) (t / breakT * 10));
			// leichtes Wackeln wie beim Schlagen
			float wob = (float) Math.sin(t * 40) * 1.2f;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(bx + size / 2f, by + size / 2f);
			c.getMatrices().scale(1 + wob * 0.01f, 1 + wob * 0.01f);
			c.drawTexture(RenderPipelines.GUI_TEXTURED, BlockBreak.preview(style, blk, stage), -size / 2, -size / 2, 0f, 0f, size, size, 32, 32, 32, 32);
			c.getMatrices().popMatrix();
			// Fortschrittsbalken
			int pw2 = size;
			c.fill(bx, by + size + 22, bx + pw2, by + size + 25, 0x40FFFFFF);
			c.fill(bx, by + size + 22, bx + (int) (pw2 * (stage + 1) / 10f), by + size + 25, cfg.accent());
		} else {
			// Splitter fliegen weg
			double k = (t - breakT) / (cycle - breakT);
			java.util.Random r = new java.util.Random(blk * 31L + style);
			net.minecraft.util.Identifier img = BlockBreak.preview(style, blk, 9);
			for (int i = 0; i < 26; i++) {
				int sx = r.nextInt(28), sy = r.nextInt(28);
				double ang = r.nextDouble() * Math.PI * 2, sp = 30 + r.nextDouble() * 50;
				double px0 = bx + sx * 3 + Math.cos(ang) * sp * k, py0 = by + sy * 3 + Math.sin(ang) * sp * k * 0.6 + 140 * k * k;
				int ps = (int) Math.max(2, 10 * (1 - k));
				int a = (int) (255 * (1 - k));
				c.drawTexture(RenderPipelines.GUI_TEXTURED, img, (int) px0, (int) py0, sx, sy, ps, ps, 4, 4, 32, 32, (a << 24) | 0xFFFFFF);
			}
		}
		centered(c, BreakArt.NAMES[style], vx + vw2 / 2, vy + vh2 - 34, 0xFFFFFFFF);
		centered(c, BreakArt.INFO[style], vx + vw2 / 2, vy + vh2 - 20, 0xFF9999AA);
		btn(c, vx, vy + vh2 + 8, vw2, 18, "Anderer Block", () -> block++);
		centered(c, "Gilt für alle Blöcke, die du (oder andere) abbauen.", px + pw / 2, py + ph - 18, 0xFF77778C);
	}
}
