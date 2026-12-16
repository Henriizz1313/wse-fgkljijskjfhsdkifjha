package net.henrysmod;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

/** Eigene Totem-Pop-Animation, deren Größe einstellbar ist. */
public final class TotemAnim {
	private static final long DURATION_MS = 1800;
	private static ItemStack stack;
	private static long start;

	public static void start(ItemStack s) {
		stack = s.copy();
		start = Util.getMeasuringTimeMs();
	}

	private static float easeOutBack(float u) {
		float c1 = 1.70158f, c3 = c1 + 1f;
		float v = u - 1f;
		return 1f + c3 * v * v * v + c1 * v * v;
	}

	public static void render(DrawContext c, int w, int h) {
		if (stack == null) return;
		long el = Util.getMeasuringTimeMs() - start;
		if (el > DURATION_MS) {
			stack = null;
			return;
		}
		float size = Config.get().totemSize;
		if (size <= 0.01f) return;
		// gleiche Kurve wie das normale Totem-Pop
		float g = (float) el / DURATION_MS;
		float g2 = g * g, g3 = g2 * g;
		float j = 10.25f * g3 * g2 - 24.95f * g2 * g2 + 25.5f * g3 - 13.8f * g2 + 4.0f * g;
		float k = j * (float) Math.PI;
		float px = (50f + 175f * (float) Math.sin(k)) * size * Math.min(1f, Math.min(w, h) / 480f + 0.4f);
		float wobble = (float) Math.sin(g * 14f) * 4f * (1f - g) * size;
		float cy = h / 2f - 20f * size;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(w / 2f + wobble, cy);
		float sc = Math.max(0.01f, px / 16f);
		c.getMatrices().scale(sc, sc);
		c.drawItem(stack, -8, -8);
		c.getMatrices().popMatrix();
	}
}
