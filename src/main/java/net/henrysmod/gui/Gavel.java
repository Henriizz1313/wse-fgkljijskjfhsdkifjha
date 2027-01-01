package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.SoundMixer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;

/** Auktions-Hammer: schlägt dreimal auf, „Zum Ersten, zum Zweiten, zum Dritten“, danach ist verkauft. */
final class Gavel {
	private static final int GOLD = 0xFFFFD24A;
	/** So lange dauert alles zusammen, in Sekunden. */
	static final float TIME = 4.4f;
	/** Wann der Hammer aufschlägt. */
	private static final float[] HITS = {0.55f, 1.65f, 2.75f};
	private int hit = -1;

	void draw(DrawContext c, net.minecraft.client.font.TextRenderer tr, int px, int py, int pw, int ph, float age, String name, String sum, ItemStack item) {
		int n = -1;
		for (int i = 0; i < 3; i++) if (age >= HITS[i]) n = i;
		if (n != hit) {
			hit = n;
			if (n >= 0 && Config.get().auSound) SoundMixer.playVanilla("block.anvil.land", 0.55f + n * 0.1f, 0.5f);
		}
		float since = n < 0 ? 9 : age - HITS[n], shake = since < 0.25f ? (0.25f - since) * 14 * (float) Math.sin(since * 90) : 0;
		int cx = px + pw / 2, by = py + ph - 62, accent = Ui.accent();
		boolean sold = n == 2 && since > 0.35f;
		c.enableScissor(px + 3, py + 34, px + pw - 3, py + ph - 3);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, by - 40);
		c.getMatrices().rotate(age * 0.2f);
		Ui.tex(c, Ui.RAYS, -290, -290, 580, 580, 256, 256, Ui.alpha(sold ? GOLD : accent, sold ? 0xA0 : 0x50));
		c.getMatrices().popMatrix();
		Ui.glowDot(c, cx, by - 30, 380, Ui.alpha(sold ? GOLD : accent, 0x50));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(0, shake);
		// Pult
		Ui.glowDot(c, cx + 20, by + 26, 330, 0xA0000000);
		Ui.rgrad(c, cx - 150, by + 16, 300, 90, 8, 0xFF8A552A, 0xFF3A2110);
		Ui.rgrad(c, cx - 156, by + 10, 312, 12, 4, 0xFFC78649, 0xFF7A4822);
		Ui.rgrad(c, cx - 156, by + 21, 312, 2, 1, 0xFFFFDE86, 0xFFC08A2A);
		Ui.rgrad(c, cx - 2, by - 3, 84, 15, 5, 0xFFB9743A, 0xFF643616);
		Ui.rgrad(c, cx - 2, by + 2, 84, 4, 1, 0xFFFFE39A, 0xFFC08A2A);
		// Item links auf dem Pult
		Ui.glowDot(c, cx - 92, by - 22, 110, Ui.alpha(accent, 0x90));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx - 92, by - 22 + (float) Math.sin(age * 2.5) * 2);
		c.getMatrices().scale(3.4f, 3.4f);
		c.drawItem(item, -8, -8);
		c.getMatrices().popMatrix();
		// Druckwelle
		if (since < 0.6f) {
			float k = since / 0.6f;
			for (int i = 0; i < 2; i++) Ui.ring(c, cx + 40, by - 2, 20 + k * (70 + i * 34), 23 + k * (76 + i * 34), 0, Math.PI * 2, Ui.alpha(0xFFFFFF, (int) (200 * (1 - k))), Ui.alpha(GOLD, (int) (200 * (1 - k))));
			for (int i = 0; i < 26; i++) {
				double a = -Math.PI * r(i, n + 1);
				float d = 24 + k * (60 + 70 * r(i, 5));
				Ui.glowDot(c, cx + 40 + (int) (Math.cos(a) * d), by - 2 + (int) (Math.sin(a) * d + k * k * 30), 9, Ui.alpha(i % 3 == 0 ? 0xFFFFFF : GOLD, (int) (255 * (1 - k))));
			}
		}
		// Hammer: holt aus und schlägt
		float rot = -0.75f;
		for (float h : HITS) {
			float d = age - h;
			if (d > -0.16f && d <= 0) rot = -0.75f + 0.75f * (1 + d / 0.16f);
			else if (d > 0 && d < 0.18f) rot = 0;
			else if (d >= 0.18f && d < 0.6f) rot = -0.75f * (d - 0.18f) / 0.42f;
		}
		if (n == 2 && since >= 0.18f) rot = 0;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx + 190, by - 18);
		c.getMatrices().rotate(-rot);
		c.getMatrices().translate(-150, 0);
		Ui.rgrad(c, 8, -4, 134, 9, 4, 0xFFD09055, 0xFF7A431C);
		Ui.rgrad(c, 116, -6, 30, 13, 6, 0xFF9C5A2A, 0xFF512A10);
		Ui.rgrad(c, -19, -30, 38, 46, 5, 0xFFB56B33, 0xFF5E3013);
		Ui.rgrad(c, -23, -32, 46, 11, 4, 0xFFD58D50, 0xFF8A4D22);
		Ui.rgrad(c, -23, 5, 46, 12, 4, 0xFFC57D42, 0xFF6E3917);
		Ui.rgrad(c, -20, -20, 40, 4, 1, 0xFFFFEBA8, 0xFFC99530);
		Ui.rgrad(c, -20, 0, 40, 4, 1, 0xFFFFEBA8, 0xFFC99530);
		Ui.rgrad(c, -14, -15, 5, 14, 2, 0x70FFFFFF, 0x10FFFFFF);
		c.getMatrices().popMatrix();
		c.getMatrices().popMatrix();
		String[] w = {"Zum Ersten!", "Zum Zweiten!", "Zum Dritten!"};
		String txt = sold ? "VERKAUFT!" : n < 0 ? "Die Zeit ist um!" : w[n];
		float in = Math.min(1, (sold ? since - 0.35f : n < 0 ? age : since) / 0.22f), k = (sold ? 4f : 3.1f) * (1.7f - 0.7f * in);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, py + 66);
		c.getMatrices().scale(k, k);
		c.drawCenteredTextWithShadow(tr, Lang.t(txt), 0, -4, Ui.alpha(sold ? GOLD : 0xFFFFFF, Math.max(8, (int) (255 * in))));
		c.getMatrices().popMatrix();
		c.drawCenteredTextWithShadow(tr, tr.trimToWidth(name + "  ·  " + sum, pw - 40), cx, py + 94, 0xFFFFE9B0);
		if (sold) WinScene.front(c, px + 4, py + 36, pw - 8, ph - 42, since + 1);
		c.disableScissor();
	}

	private static float r(int i, int s) {
		int n = i * 374761393 + s * 668265263;
		n = (n ^ (n >>> 13)) * 1274126177;
		return ((n ^ (n >>> 16)) & 0xFFFF) / 65535f;
	}
}
