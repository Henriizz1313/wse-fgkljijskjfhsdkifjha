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

	private static float sc() {
		return Math.max(0.5f, Math.min(2.0f, Config.get().ipScale));
	}

	public static void render(DrawContext c) {
		if (!visible()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		TextRenderer tr = mc.textRenderer;
		Config cfg = Config.get();
		int accent = cfg.accent();
		float s = sc();
		int rowH = 20;
		int w0 = 176;
		int h0 = 16 + ROWS.size() * rowH + 40;
		ww = Math.round(w0 * s);
		wh = Math.round(h0 * s);
		wx = Math.max(0, Math.min(cfg.ipX, c.getScaledWindowWidth() - ww));
		wy = Math.max(0, Math.min(cfg.ipY, c.getScaledWindowHeight() - wh));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(wx, wy);
		c.getMatrices().scale(s, s);
		Ui.rr(c, -1, -1, w0 + 2, h0 + 2, Ui.alpha(accent, 0x99));
		Ui.rr(c, 0, 0, w0, h0, 0xE60E0E16);
		c.drawTextWithShadow(tr, "INVSEE+  " + who, 5, 4, accent);
		c.drawTextWithShadow(tr, "↻", w0 - 48, 4, 0xFF9CFFB0);
		c.drawTextWithShadow(tr, "−", w0 - 34, 4, 0xFFDDDDEE);
		c.drawTextWithShadow(tr, "+", w0 - 22, 4, 0xFFDDDDEE);
		c.drawTextWithShadow(tr, "×", w0 - 10, 4, 0xFFFF6B6B);
		int y = 16;
		for (Row r : ROWS) {
			c.drawItem(r.icon(), 4, y + 1);
			String n = r.name().length() > 14 ? r.name().substring(0, 14) + "…" : r.name();
			c.drawTextWithShadow(tr, n, 24, y + 5, r.count() > 0 ? 0xFFFFFFFF : 0xFF777788);
			String cnt = "x" + r.count();
			c.drawTextWithShadow(tr, cnt, w0 - 6 - tr.getWidth(cnt), y + 5, r.count() > 0 ? 0xFFFFD84A : 0xFF55555F);
			y += rowH;
		}
		for (int k = 0; k < 4; k++) {
			int ax = 12 + k * 40;
			ItemStack st = ARMOR[k];
			if (st.isEmpty()) {
				c.drawTextWithShadow(tr, "–", ax + 5, y + 8, 0xFF55555F);
				continue;
			}
			c.drawItem(st, ax, y + 2);
			int left = st.isDamageable() ? st.getMaxDamage() - st.getDamage() : 0;
			String d = String.valueOf(left);
			c.drawTextWithShadow(tr, d, ax + 8 - tr.getWidth(d) / 2, y + 22, 0xFF7CFF8C);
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
		return ly >= 0 && ly < 14 && lx >= right - fromRight && lx < right - fromRight + width;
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
		return ly >= 0 && ly < 14 && lx >= 0 && lx < ww / s - 52;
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
		int y = 16 + ROWS.size() * 20;
		for (int k = 0; k < 4; k++) {
			int ax = 12 + k * 40;
			if (lx >= ax && lx < ax + 16 && ly >= y + 2 && ly < y + 18) return ARMOR[k];
		}
		return ItemStack.EMPTY;
	}

	public static void scaleBy(float d) {
		Config cfg = Config.get();
		cfg.ipScale = Math.max(0.5f, Math.min(2.0f, Math.round((cfg.ipScale + d) * 20f) / 20f));
		Config.save();
	}
}
