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
			for (int i = 0; i < s.ids.size(); i++) if (id.equals(s.ids.get(i))) n += Math.max(0, s.counts.get(i));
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

	public static void render(DrawContext c) {
		if (!visible()) return;
		MinecraftClient mc = MinecraftClient.getInstance();
		TextRenderer tr = mc.textRenderer;
		Config cfg = Config.get();
		int accent = cfg.accent();
		int rowH = 18;
		ww = 150;
		wh = 16 + ROWS.size() * rowH + 40;
		wx = Math.max(0, Math.min(cfg.ipX, c.getScaledWindowWidth() - ww));
		wy = Math.max(0, Math.min(cfg.ipY, c.getScaledWindowHeight() - wh));
		Ui.rr(c, wx - 1, wy - 1, ww + 2, wh + 2, Ui.alpha(accent, 0x99));
		Ui.rr(c, wx, wy, ww, wh, 0xE60E0E16);
		c.drawTextWithShadow(tr, "INVSEE+  " + who, wx + 5, wy + 4, accent);
		c.drawTextWithShadow(tr, "×", wx + ww - 10, wy + 4, 0xFFFF6B6B);
		int y = wy + 16;
		for (Row r : ROWS) {
			c.drawItem(r.icon(), wx + 4, y);
			String n = r.name().length() > 14 ? r.name().substring(0, 14) + "…" : r.name();
			c.drawTextWithShadow(tr, n, wx + 24, y + 4, r.count() > 0 ? 0xFFFFFFFF : 0xFF777788);
			String cnt = "x" + r.count();
			c.drawTextWithShadow(tr, cnt, wx + ww - 6 - tr.getWidth(cnt), y + 4, r.count() > 0 ? 0xFFFFD84A : 0xFF55555F);
			y += rowH;
		}
		for (int k = 0; k < 4; k++) {
			int ax = wx + 8 + k * 35;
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
	}

	public static boolean overClose(double mx, double my) {
		return visible() && mx >= wx + ww - 14 && mx < wx + ww && my >= wy && my < wy + 14;
	}

	public static boolean overTitle(double mx, double my) {
		return visible() && mx >= wx && mx < wx + ww - 14 && my >= wy && my < wy + 14;
	}
}
