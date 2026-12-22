package net.henrysmod;

import net.henrysmod.gui.Ui;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** INVSEE+: Info-Fenster mit Kopf, den wichtigsten Items und der Rüstung eines Spielers. */
public final class InvSeePlus {
	public record Row(ItemStack icon, int count) {}

	/** Alles, was im Fenster steht. */
	public record View(String who, List<Row> rows, ItemStack[] armor) {}

	private static View view;
	private static Snap last;
	public static int wx, wy, ww, wh;

	public static final int W0 = 192;
	private static final int HEAD = 31, COLS = 3, TW = 56, TH = 22, GAP = 4, X = 8, AW = 41, AH = 38, BTN = 15;

	private InvSeePlus() {
	}

	private static List<Row> rows(Snap s) {
		List<Row> out = new ArrayList<>();
		for (String id : Config.get().ipItems) {
			Identifier ident = Identifier.tryParse(id);
			if (ident == null || !Registries.ITEM.containsId(ident)) continue;
			Item it = Registries.ITEM.get(ident);
			int n = 0;
			for (int i = 0; i < s.ids.size(); i++) {
				String sid = s.ids.get(i);
				if ("minecraft:heart_of_the_sea".equals(sid)) sid = "minecraft:totem_of_undying";
				if (id.equals(sid)) n += Math.max(0, s.counts.get(i));
			}
			out.add(new Row(new ItemStack(it), n));
		}
		return out;
	}

	public static void update(Snap s, String name) {
		if (!Config.on("invseeplus")) return;
		ItemStack[] armor = {ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY};
		String[] suffix = {"_helmet", "_chestplate", "_leggings", "_boots"};
		for (int i = 0; i < s.ids.size(); i++) {
			String id = s.ids.get(i);
			if (id == null || id.isEmpty()) continue;
			for (int k = 0; k < 4; k++) if (id.endsWith(suffix[k]) && armor[k].isEmpty()) armor[k] = s.stack(i);
		}
		last = s;
		view = new View(name, rows(s), armor);
		Config.get().ipOpen = true;
	}

	/** Nach dem Ändern der Item-Auswahl neu zählen. */
	public static void itemsChanged() {
		if (last != null && view != null) view = new View(view.who(), rows(last), view.armor());
	}

	/** Beispiel für die Vorschau im Menü (oder die echten Daten, wenn schon jemand geöffnet war). */
	public static View sample() {
		if (view != null) return view;
		List<Row> rows = new ArrayList<>();
		int[] n = {7, 128, 12, 64, 16, 0, 43, 192, 3, 64, 1};
		int i = 0;
		for (Row r : rows(new Snap())) rows.add(new Row(r.icon(), n[i++ % n.length]));
		ItemStack[] a = {new ItemStack(Items.NETHERITE_HELMET), new ItemStack(Items.NETHERITE_CHESTPLATE), new ItemStack(Items.NETHERITE_LEGGINGS), new ItemStack(Items.NETHERITE_BOOTS)};
		float[] left = {0.92f, 0.55f, 0.74f, 0.21f};
		for (int k = 0; k < 4; k++) a[k].setDamage(Math.round(a[k].getMaxDamage() * (1 - left[k])));
		return new View(MinecraftClient.getInstance().getSession().getUsername(), rows, a);
	}

	public static boolean visible() {
		return view != null && Config.get().ipOpen && Config.on("invseeplus");
	}

	public static boolean hasData() {
		return view != null;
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

	private static int armorY(View v) {
		int r = (v.rows().size() + COLS - 1) / COLS;
		return HEAD + 6 + r * (TH + GAP) + (r > 0 ? 3 : 0);
	}

	public static int height(View v) {
		return armorY(v) + AH + 8;
	}

	public static void render(DrawContext c) {
		if (!visible()) return;
		Config cfg = Config.get();
		float s = sc();
		ww = Math.round(W0 * s);
		wh = Math.round(height(view) * s);
		wx = Math.max(0, Math.min(cfg.ipX, c.getScaledWindowWidth() - ww));
		wy = Math.max(0, Math.min(cfg.ipY, c.getScaledWindowHeight() - wh));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(wx, wy);
		c.getMatrices().scale(s, s);
		MinecraftClient mc = MinecraftClient.getInstance();
		double mx = -1, my = -1;
		if (mc.currentScreen != null) {
			mx = (mc.mouse.getScaledX(mc.getWindow()) - wx) / s;
			my = (mc.mouse.getScaledY(mc.getWindow()) - wy) / s;
		}
		paint(c, view, mx, my);
		c.getMatrices().popMatrix();
	}

	private static SkinTextures skin(String who) {
		SkinTextures t = who.isEmpty() ? null : Skins.get(who);
		return t != null ? t : DefaultSkinHelper.getSteve();
	}

	/** Zeichnet das Fenster ab (0, 0); mx/my = Maus im Fenster (für das Hervorheben). */
	public static void paint(DrawContext c, View v, double mx, double my) {
		TextRenderer tr = MinecraftClient.getInstance().textRenderer;
		int accent = Config.get().accent(), h = height(v);
		Ui.shadow(c, 0, 3, W0, h, 12, 0xA0000000);
		Ui.rgrad(c, -1, -1, W0 + 2, h + 2, 11, Ui.alpha(accent, 0xE8), Ui.alpha(accent, 0x48));
		Ui.rgrad(c, 0, 0, W0, h, 10, 0xFF1D1D2B, 0xFF0B0B13);
		Ui.rgrad(c, 2, 2, W0 - 4, HEAD - 4, 9, Ui.alpha(accent, 0x70), Ui.alpha(accent, 0x18));
		Ui.hline(c, 8, HEAD - 1, W0 - 16, accent, 0xFFFFFFFF, 0xB0);
		// Kopf und Name
		Ui.rrad(c, X - 1, 5, 20, 20, 4, Ui.alpha(accent, 0xE0));
		PlayerSkinDrawer.draw(c, skin(v.who()), X, 6, 18);
		String title = v.who().isEmpty() ? "INVSEE+" : v.who();
		int max = W0 - 34 - 4 * (BTN + 2) - 6;
		float k = Math.min(1f, max / (float) Math.max(1, tr.getWidth(title)));
		label(c, tr, title, 32, 7, k, 0xFFFFFFFF);
		label(c, tr, "INVSEE+", 32, 18, 0.7f, Ui.lerp(accent, 0xFFFFFFFF, 0.35f));
		String[] sym = {"×", "+", "−", "↻"};
		int[] cols = {0xFFFF7A86, 0xFFE4E4F0, 0xFFE4E4F0, 0xFF8CF0AC};
		for (int i = 0; i < 4; i++) {
			int bx = btnX(i);
			boolean hv = mx >= bx && mx < bx + BTN && my >= 8 && my < 8 + BTN;
			Ui.rgrad(c, bx, 8, BTN, BTN, 5, hv ? Ui.alpha(cols[i], 0x90) : 0x48FFFFFF, hv ? Ui.alpha(cols[i], 0x50) : 0x18FFFFFF);
			// das Kreis-Zeichen ist in der Minecraft-Schrift winzig
			float z = i == 3 ? 1.7f : 1f;
			label(c, tr, sym[i], bx + (BTN + 1 - tr.getWidth(sym[i]) * z) / 2f, i == 3 ? 7.5f : 12, z, hv ? 0xFFFFFFFF : cols[i]);
		}
		// Item-Kacheln
		int i = 0;
		for (Row r : v.rows()) {
			int x = tileX(i), y = tileY(i++);
			boolean has = r.count() > 0;
			Ui.rgrad(c, x, y, TW, TH, 6, has ? Ui.lerp(0xFF2C2C3E, 0xFF000000 | accent, 0.20f) : 0xFF1B1B26, has ? 0xFF1B1B28 : 0xFF14141C);
			c.drawItem(r.icon(), x + 4, y + 3);
			if (!has) Ui.rrad(c, x, y, TW, TH, 6, 0x9014141C);
			String n = r.count() > 9999 ? r.count() / 1000 + "k" : String.valueOf(r.count());
			c.drawTextWithShadow(tr, n, x + TW - 6 - tr.getWidth(n), y + 7, has ? 0xFFFFFFFF : 0xFF5E5E70);
		}
		// Rüstung mit Haltbarkeit
		int y = armorY(v);
		for (int a = 0; a < 4; a++) {
			int x = X + a * (AW + GAP);
			ItemStack st = v.armor()[a];
			Ui.rgrad(c, x, y, AW, AH, 7, 0xFF2C2C3E, 0xFF181823);
			if (st.isEmpty()) {
				c.drawTextWithShadow(tr, "–", x + AW / 2 - 2, y + 14, 0xFF5E5E70);
				continue;
			}
			c.drawItem(st, x + AW / 2 - 8, y + 3);
			if (!st.isDamageable()) continue;
			int m = st.getMaxDamage(), left = m - st.getDamage();
			float p = m > 0 ? left / (float) m : 1f;
			int col = p > 0.6f ? 0xFF4ADE80 : p > 0.3f ? 0xFFFFC84A : 0xFFFF5A5A;
			Ui.rrad(c, x + 5, y + 21, AW - 10, 4, 2, 0xFF0A0A10);
			Ui.rgrad(c, x + 5, y + 21, Math.max(3, Math.round((AW - 10) * p)), 4, 2, Ui.lerp(col, 0xFFFFFFFF, 0.3f), col);
			String d = String.valueOf(left);
			label(c, tr, d, x + AW / 2f - tr.getWidth(d) * 0.4f, y + 28, 0.8f, col);
		}
	}

	private static void label(DrawContext c, TextRenderer tr, String t, float x, float y, float k, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(k, k);
		c.drawTextWithShadow(tr, t, 0, 0, col);
		c.getMatrices().popMatrix();
	}

	private static int btnX(int i) {
		return W0 - 7 - BTN - i * (BTN + 2);
	}

	private static int tileX(int i) {
		return X + i % COLS * (TW + GAP);
	}

	private static int tileY(int i) {
		return HEAD + 6 + i / COLS * (TH + GAP);
	}

	public static boolean inside(double mx, double my) {
		return visible() && mx >= wx && mx < wx + ww && my >= wy && my < wy + wh;
	}

	private static boolean button(double mx, double my, int i) {
		if (!visible()) return false;
		double lx = (mx - wx) / sc(), ly = (my - wy) / sc();
		return ly >= 6 && ly < 10 + BTN && lx >= btnX(i) - 1 && lx < btnX(i) + BTN + 1;
	}

	public static boolean overClose(double mx, double my) {
		return button(mx, my, 0);
	}

	public static boolean overPlus(double mx, double my) {
		return button(mx, my, 1);
	}

	public static boolean overMinus(double mx, double my) {
		return button(mx, my, 2);
	}

	public static boolean overRefresh(double mx, double my) {
		return button(mx, my, 3);
	}

	/** Kopfzeile ohne die Knöpfe: dort lässt sich das Fenster ziehen. */
	public static boolean overTitle(double mx, double my) {
		if (!visible()) return false;
		double lx = (mx - wx) / sc(), ly = (my - wy) / sc();
		return ly >= 0 && ly < HEAD && lx >= 0 && lx < btnX(3) - 2;
	}

	public static String who() {
		return view == null ? "" : view.who();
	}

	/** Item unter der Maus (für den Tooltip): Kacheln und Rüstung. */
	public static ItemStack hoverStack(double mx, double my) {
		if (!visible()) return ItemStack.EMPTY;
		double lx = (mx - wx) / sc(), ly = (my - wy) / sc();
		for (int i = 0; i < view.rows().size(); i++)
			if (lx >= tileX(i) && lx < tileX(i) + TW && ly >= tileY(i) && ly < tileY(i) + TH) return view.rows().get(i).icon();
		int y = armorY(view);
		for (int k = 0; k < 4; k++) {
			int x = X + k * (AW + GAP);
			if (lx >= x && lx < x + AW && ly >= y && ly < y + AH) return view.armor()[k];
		}
		return ItemStack.EMPTY;
	}

	public static void scaleBy(float d) {
		Config cfg = Config.get();
		cfg.ipScale = Math.max(0.5f, Math.min(2.0f, Math.round((cfg.ipScale + d) * 20f) / 20f));
		Config.save();
	}
}
