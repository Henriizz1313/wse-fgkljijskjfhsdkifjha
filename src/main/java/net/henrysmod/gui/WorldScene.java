package net.henrysmod.gui;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;

/** Kleine Minecraft-Szene für Vorschauen: Himmel und schräg liegender Grasboden mit echten Texturen. */
final class WorldScene {
	private static final Identifier GRASS = Identifier.ofVanilla("textures/block/grass_block_top.png");
	/** Stauchung des Bodens durch die Perspektive. */
	static final float TILT = 0.42f;

	private WorldScene() {
	}

	/** Hintergrund zeichnen; horizon = Bildschirm-Höhe, ab der der Boden beginnt. */
	static void draw(DrawContext c, int x, int y, int w, int h, int horizon) {
		c.enableScissor(x, y, x + w, y + h);
		c.fillGradient(x, y, x + w, horizon, 0xFF4E8FE0, 0xFFB5D8F8);
		int tile = 40, th = Math.round(tile * TILT);
		for (int row = 0; horizon + row * th < y + h; row++) {
			for (int xx = x - tile / 2; xx < x + w; xx += tile) {
				c.drawTexture(RenderPipelines.GUI_TEXTURED, GRASS, xx, horizon + row * th, 0f, 0f, tile, th, 16, 16, 16, 16, 0xFF7DBB55);
			}
		}
		// nach hinten heller (Dunst), vorne dunkler
		c.fillGradient(x, horizon, x + w, horizon + 26, 0x90B5D8F8, 0x00B5D8F8);
		c.fillGradient(x, y + h - 30, x + w, y + h, 0x00000000, 0x50000000);
		c.disableScissor();
	}

	/** Weicher Schatten am Boden. */
	static void shadow(DrawContext c, float x, float y, float size, float a) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(1f, TILT);
		int s = Math.max(2, Math.round(size));
		Ui.glowDot(c, 0, 0, s, Ui.alpha(0, (int) (a * 200)));
		c.getMatrices().popMatrix();
	}

	/** Item mit Mitte (x,y); tilt = Höhen-Stauchung nach der Drehung (liegend = TILT). */
	static void item(DrawContext c, ItemStack st, float x, float y, float sx, float sy, float tilt, float rot) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(1f, tilt);
		c.getMatrices().rotate(rot);
		c.getMatrices().scale(sx, sy);
		c.drawItem(st, -8, -8);
		c.getMatrices().popMatrix();
	}
}
