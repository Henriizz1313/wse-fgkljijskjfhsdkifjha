package net.henrysmod;

import net.henrysmod.gui.Ui;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.HashSet;
import java.util.Set;

/** Zeichnet ein gespeichertes Inventar als Karte; auf Wunsch mit Vergleich zu dem, was du gerade dabei hast. */
public final class InvPreview {
	public static final int W = 9 * 18 + 15;
	private static final int P = 18, X = 7, HEAD = 23;
	private static final int[] ARMOR = {39, 38, 37, 36, 40};
	private static final int OK = 0xFF4ADE80, MISS = 0xFFFF5A5A;

	private InvPreview() {
	}

	private static boolean grid(Snap s) {
		return s.layout.equals("grid");
	}

	private static int height(Snap s) {
		if (grid(s)) return HEAD + Math.max(1, (s.ids.size() + s.cols - 1) / s.cols) * P + 7;
		return HEAD + P + 5 + 3 * P + 5 + P + 7;
	}

	public static int[] size(Snap s, float scale) {
		return new int[]{Math.round(W * scale), Math.round(height(s) * scale)};
	}

	/** Lage des Feldes Nummer slot (im Snap); null = wird nicht gezeigt. */
	private static int[] pos(Snap s, int slot) {
		if (grid(s)) return new int[]{X + slot % s.cols * P, HEAD + slot / s.cols * P};
		if (slot < 9) return new int[]{X + slot * P, HEAD + 4 * P + 10};
		if (slot < 36) return new int[]{X + (slot - 9) % 9 * P, HEAD + P + 5 + (slot - 9) / 9 * P};
		for (int i = 0; i < 5; i++) if (ARMOR[i] == slot) return new int[]{X + i * P + (i == 4 ? 8 : 0), HEAD};
		return null;
	}

	private static int slots(Snap s) {
		return grid(s) ? s.ids.size() : 41;
	}

	/** Item an einer Stelle der Karte (unskaliert gemessen), für den Tooltip. */
	public static ItemStack at(Snap s, double lx, double ly) {
		for (int i = 0; i < slots(s); i++) {
			int[] p = pos(s, i);
			if (p != null && lx >= p[0] && lx < p[0] + 17 && ly >= p[1] && ly < p[1] + 17) return s.stack(i);
		}
		return ItemStack.EMPTY;
	}

	/** own = eigenes Inventar zum Vergleichen (null = ohne Vergleich). */
	public static void draw(DrawContext c, TextRenderer tr, Snap s, int x, int y, float scale, PlayerInventory own) {
		int accent = Config.get().accent(), h = height(s), n = slots(s);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(scale, scale);
		Ui.shadow(c, 0, 2, W, h, 9, 0x90000000);
		Ui.rgrad(c, -1, -1, W + 2, h + 2, 9, Ui.alpha(accent, 0xE0), Ui.alpha(accent, 0x50));
		Ui.rgrad(c, 0, 0, W, h, 8, 0xFF1C1C29, 0xFF0D0D15);
		Ui.rgrad(c, 2, 2, W - 4, 17, 7, Ui.alpha(accent, 0x60), Ui.alpha(accent, 0x14));
		Set<Object> have = null;
		if (own != null && !grid(s)) {
			have = new HashSet<>();
			for (int i = 0; i < own.size(); i++) if (!own.getStack(i).isEmpty()) have.add(Snap.fix(own.getStack(i)).getItem());
		}
		int miss = 0, good = 0, all = 0;
		for (int i = 0; i < n; i++) {
			int[] p = pos(s, i);
			if (p == null) continue;
			ItemStack st = s.stack(i);
			int state = 0;
			if (have != null && !st.isEmpty()) {
				all++;
				if (!have.contains(st.getItem())) {
					state = 2;
					miss++;
				} else if (i < own.size() && Snap.fix(own.getStack(i)).isOf(st.getItem())) {
					state = 1;
					good++;
				}
			}
			slot(c, tr, st, p[0], p[1], state, !grid(s) && i < 9);
		}
		String right = have == null ? null : miss > 0 ? miss + " fehlt" : good + "/" + all;
		int rw = right == null ? 0 : tr.getWidth(right) + 8;
		if (right != null) {
			int col = miss > 0 ? MISS : good == all ? OK : 0xFFFFC84A;
			Ui.rrad(c, W - 6 - rw, 4, rw, 13, 6, Ui.alpha(col, 0x40));
			c.drawTextWithShadow(tr, right, W - 2 - rw, 7, col);
		}
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(7, 5);
		c.getMatrices().scale(0.72f, 0.72f);
		c.drawItem(new ItemStack(grid(s) ? Items.SPYGLASS : Items.CHEST), 0, 0);
		c.getMatrices().popMatrix();
		String t = s.name;
		int max = W - 30 - rw;
		if (tr.getWidth(t) > max) t = tr.trimToWidth(t, max - 6) + "…";
		c.drawTextWithShadow(tr, t, 21, 7, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
	}

	/** state: 0 = normal, 1 = liegt schon richtig, 2 = fehlt dir ganz. */
	private static void slot(DrawContext c, TextRenderer tr, ItemStack st, int x, int y, int state, boolean hotbar) {
		int top = hotbar ? 0xFF34344A : 0xFF282838, bottom = hotbar ? 0xFF212132 : 0xFF181824;
		if (state > 0) {
			int col = state == 1 ? OK : MISS;
			top = 0xFF000000 | Ui.lerp(top, col, 0.36f);
			bottom = 0xFF000000 | Ui.lerp(bottom, col, 0.2f);
		}
		Ui.rgrad(c, x, y, 17, 17, 4, top, bottom);
		if (st.isEmpty()) return;
		c.drawItem(st, x, y);
		c.drawStackOverlay(tr, st, x, y);
	}
}
