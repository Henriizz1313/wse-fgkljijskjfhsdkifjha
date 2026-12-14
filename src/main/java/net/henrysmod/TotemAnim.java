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
		float t = (float) el / DURATION_MS;
		float s;
		if (t < 0.15f) s = easeOutBack(t / 0.15f);
		else if (t > 0.78f) {
			float u = (t - 0.78f) / 0.22f;
			s = 1f - u * u;
		} else s = 1f + 0.04f * (float) Math.sin(t * 40f);
		float px = Math.min(w, h) * 0.55f * size * Math.max(0f, s);
		float k = px / 16f;
		float cy = h / 2f - 12f * (float) Math.sin(Math.min(1f, t * 2f) * Math.PI / 2);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(w / 2f, cy);
		c.getMatrices().scale(k, k);
		c.drawItem(stack, -8, -8);
		c.getMatrices().popMatrix();
	}
}
