package net.henrysmod;

import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** INVSEE+: kleines Info-Fenster mit den wichtigsten Items und der Rüstung eines Spielers. */
public final class InvSeePlus {
	private record Row(ItemStack icon, String name, int count) {}

	private static final List<Row> ROWS = new ArrayList<>();
	private static final ItemStack[] ARMOR = new ItemStack[4];
	private static String who = "";
	private static boolean has;
	public static int wx, wy, ww, wh;

	public static void update(Snap s, String name) {
		if (!Config.on("invseeplus")) return;
		who = name;
		ROWS.clear();
		for (String id : Config.get().ipItems) {
			Item it = Registries.ITEM.get(Identifier.of(id));
			int n = 0;
			for (int i = 0; i < s.ids.size(); i++) {
				String sid = s.ids.get(i);
				if ("minecraft:heart_of_the_sea".equals(sid)) sid = "minecraft:totem_of_undying";
				if (id.equals(sid)) n += Math.max(0, s.counts.get(i));
			}
			ROWS.add(new Row(new ItemStack(it), it.getName().getString(), n));
		}
		for (int i = 0; i < 4; i++) ARMOR[i] = ItemStack.EMPTY;
		String[] suffix = {"_helmet", "_chestplate", "_leggings", "_boots"};
		for (int i = 0; i < s.ids.size(); i++) {
			String id = s.ids.get(i);
			if (id == null || id.isEmpty()) continue;
			for (int k = 0; k < 4; k++) if (id.endsWith(suffix[k]) && ARMOR[k].isEmpty()) ARMOR[k] = s.stack(i);
		}
		has = true;
		Config.get().ipOpen = true;
	}

	public static boolean visible() {
		return has && Config.get().ipOpen && Config.on("invseeplus");
	}

	public static void close() {
		Config.get().ipOpen = false;
		Config.save();
	}

	/** Größe so gerundet, dass jeder Pixel genau auf Bildschirmpixel fällt (scharf statt verschwommen). */
	private static float sc() {
		float s = Math.max(0.5f, Math.min(2.0f, Config.get().ipScale));
		float gs = (float) MinecraftClient.getInstance().getWindow().getScaleFactor();
		if (gs <= 0) return s;
		return Math.max(1f, Math.round(s * gs)) / gs;
	}

	private static final int W0 = 180, ROW = 20, HEAD = 18;

	public static void render(DrawContext c) {
		if (!visible()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		TextRenderer tr = mc.textRenderer;
		Config cfg = Config.get();
		int accent = cfg.accent();
		float s = sc();
		int h0 = HEAD + 4 + ROWS.size() * ROW + 44;
		ww = Math.round(W0 * s);
		wh = Math.round(h0 * s);
		wx = Math.max(0, Math.min(cfg.ipX, c.getScaledWindowWidth() - ww));
		wy = Math.max(0, Math.min(cfg.ipY, c.getScaledWindowHeight() - wh));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(wx, wy);
		c.getMatrices().scale(s, s);
		// Rahmen, Hintergrund, Kopfzeile mit Akzent-Verlauf
		Ui.rrad(c, -2, -2, W0 + 4, h0 + 4, 8, 0x40000000);
		Ui.rrad(c, -1, -1, W0 + 2, h0 + 2, 7, Ui.alpha(accent, 0xB0));
		Ui.rrad(c, 0, 0, W0, h0, 6, 0xF20C0C14);
		c.fillGradient(3, 2, W0 - 3, HEAD, Ui.alpha(accent, 0x70), Ui.alpha(accent, 0x18));
		c.fill(4, HEAD, W0 - 4, HEAD + 1, Ui.alpha(accent, 0x90));
		String title = who.isEmpty() ? "INVSEE+" : who;
		if (tr.getWidth(title) > W0 - 64) title = tr.trimToWidth(title, W0 - 70) + "…";
		c.drawTextWithShadow(tr, title, 7, 5, 0xFFFFFFFF);
		c.drawTextWithShadow(tr, "↻", W0 - 48, 5, 0xFF9CFFB0);
		c.drawTextWithShadow(tr, "−", W0 - 34, 5, 0xFFDDDDEE);
		c.drawTextWithShadow(tr, "+", W0 - 22, 5, 0xFFDDDDEE);
		c.drawTextWithShadow(tr, "×", W0 - 10, 5, 0xFFFF6B6B);
		int y = HEAD + 4;
		int idx = 0;
		for (Row r : ROWS) {
			boolean has = r.count() > 0;
			if (idx++ % 2 == 0) c.fill(4, y, W0 - 4, y + ROW, 0x14FFFFFF);
			c.drawItem(r.icon(), 6, y + 2);
			String n = r.name();
			if (tr.getWidth(n) > W0 - 72) n = tr.trimToWidth(n, W0 - 78) + "…";
			c.drawTextWithShadow(tr, n, 26, y + 6, has ? 0xFFF0F0F6 : 0xFF6A6A78);
			// Anzahl als Plakette rechts
			String cnt = String.valueOf(r.count());
			int bw = tr.getWidth(cnt) + 8, bx = W0 - 6 - bw;
			Ui.rrad(c, bx, y + 4, bw, 12, 4, has ? Ui.alpha(accent, 0x55) : 0x30FFFFFF);
			c.drawTextWithShadow(tr, cnt, bx + 4, y + 6, has ? 0xFFFFE27A : 0xFF6A6A78);
			y += ROW;
		}
		// Rüstung mit Haltbarkeitsbalken
		c.fill(4, y + 1, W0 - 4, y + 2, 0x30FFFFFF);
		for (int k = 0; k < 4; k++) {
			int ax = 14 + k * 42;
			ItemStack st = ARMOR[k];
			Ui.rrad(c, ax - 3, y + 5, 22, 22, 4, 0x30FFFFFF);
			if (st.isEmpty()) {
				c.drawTextWithShadow(tr, "–", ax + 5, y + 12, 0xFF55555F);
				continue;
			}
			c.drawItem(st, ax, y + 8);
			if (st.isDamageable()) {
				int max = st.getMaxDamage(), left = max - st.getDamage();
				float pct = max > 0 ? left / (float) max : 1f;
				int col = pct > 0.6f ? 0xFF5CE68A : pct > 0.3f ? 0xFFFFC84A : 0xFFFF5A5A;
				c.fill(ax - 2, y + 29, ax + 18, y + 31, 0x80000000);
				c.fill(ax - 2, y + 29, ax - 2 + Math.round(20 * pct), y + 31, col);
				String d = String.valueOf(left);
				c.drawTextWithShadow(tr, d, ax + 8 - tr.getWidth(d) / 2, y + 32 - 0, col);
			}
		}
		c.getMatrices().popMatrix();
	}

	public static boolean inside(double mx, double my) {
		return visible() && mx >= wx && mx < wx + ww && my >= wy && my < wy + wh;
	}

	private static boolean titleZone(double mx, double my, int fromRight, int width) {
		if (!visible()) return false;
		float s = sc();
		double lx = (mx - wx) / s, ly = (my - wy) / s;
		double right = ww / s;
		return ly >= 0 && ly < HEAD && lx >= right - fromRight && lx < right - fromRight + width;
	}

	public static boolean overClose(double mx, double my) {
		return titleZone(mx, my, 14, 14);
	}

	public static boolean overPlus(double mx, double my) {
		return titleZone(mx, my, 26, 12);
	}

	public static boolean overMinus(double mx, double my) {
		return titleZone(mx, my, 38, 12);
	}

	public static boolean overTitle(double mx, double my) {
		if (!visible()) return false;
		float s = sc();
		double lx = (mx - wx) / s, ly = (my - wy) / s;
		return ly >= 0 && ly < HEAD && lx >= 0 && lx < ww / s - 52;
	}

	public static boolean overRefresh(double mx, double my) {
		return titleZone(mx, my, 52, 14);
	}

	public static String who() {
		return who;
	}

	/** Rüstungsteil unter der Maus (für den Verzauberungs-Tooltip). */
	public static ItemStack hoverStack(double mx, double my) {
		if (!visible()) return ItemStack.EMPTY;
		float s = sc();
		double lx = (mx - wx) / s, ly = (my - wy) / s;
		int y = HEAD + 4 + ROWS.size() * ROW;
		for (int k = 0; k < 4; k++) {
			int ax = 14 + k * 42;
			if (lx >= ax && lx < ax + 16 && ly >= y + 8 && ly < y + 24) return ARMOR[k];
		}
		return ItemStack.EMPTY;
	}

	public static void scaleBy(float d) {
		Config cfg = Config.get();
		cfg.ipScale = Math.max(0.5f, Math.min(2.0f, Math.round((cfg.ipScale + d) * 20f) / 20f));
		Config.save();
	}
}
