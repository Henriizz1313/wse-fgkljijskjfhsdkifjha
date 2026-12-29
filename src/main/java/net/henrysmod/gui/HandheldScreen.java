package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;

/** Größe der Items in der Hand: zwei Hände mit deinem Skin zeigen sofort, wie groß die Items sind. */
public class HandheldScreen extends BaseScreen {
	private static final Item[] MAIN = {Items.DIAMOND_SWORD, Items.MACE, Items.NETHERITE_AXE, Items.BOW, Items.OBSIDIAN};
	private static final Item[] OFF = {Items.TOTEM_OF_UNDYING, Items.SHIELD, Items.GOLDEN_APPLE, Items.END_CRYSTAL, Items.ENDER_PEARL};
	/** -1 = das, was du gerade in der Hand hältst. */
	private static int main = -1, off = -1;
	private float kMain, kOff;

	public HandheldScreen(Screen parent) {
		super("Handheld Items Size", parent);
		pw = 540;
		ph = 356;
		kMain = cfg.handMain;
		kOff = cfg.handOff;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Handheld Items Size");
		kMain = glide(kMain, cfg.handMain);
		kOff = glide(kOff, cfg.handOff);
		// Linkshänder halten das Hauptitem links
		boolean lefty = client.options.getMainArm().getValue() == Arm.LEFT;
		stage(c, px + 14, py + 44, pw - 28, 186, lefty);
		int w = (pw - 40) / 2, y = py + 240;
		side(c, px + 14, y, w, lefty);
		side(c, px + 26 + w, y, w, !lefty);
		int bw = 84, n = 5, bx = px + (pw - n * (bw + 5) + 5) / 2;
		String[] names = {"Klein", "Mittel", "Normal", "Groß", "Riesig"};
		float[] ks = {0.4f, 0.7f, 1f, 1.25f, 1.5f};
		for (int i = 0; i < n; i++) {
			final float k = ks[i];
			Runnable r = () -> {
				cfg.handMain = k;
				cfg.handOff = k;
			};
			if (Math.abs(cfg.handMain - k) < 0.01f && Math.abs(cfg.handOff - k) < 0.01f) primary(c, bx + i * (bw + 5), py + ph - 28, bw, 18, names[i], r);
			else btn(c, bx + i * (bw + 5), py + ph - 28, bw, 18, names[i], r);
		}
	}

	/** Regler und Item-Auswahl für eine Hand. */
	private void side(DrawContext c, int x, int y, int w, boolean mainHand) {
		panel(c, x, y, w, 80, mainHand ? "Haupthand" : "Zweithand");
		if (mainHand) slider(c, "main", x + 14, y + 26, w - 28, "Größe", 0.1f, 1.5f, cfg.handMain, v -> cfg.handMain = v, Screens::pctF);
		else slider(c, "off", x + 14, y + 26, w - 28, "Größe", 0.1f, 1.5f, cfg.handOff, v -> cfg.handOff = v, Screens::pctF);
		Item[] items = mainHand ? MAIN : OFF;
		int sel = mainHand ? main : off, bx = x + 14;
		for (int i = -1; i < items.length; i++) {
			final int f = i;
			int bw = i < 0 ? 74 : 20;
			float hk = hover(bx, y + 53, bw, 20);
			Ui.card(c, bx, y + 53, bw, 20, 6, sel == i ? 1f : hk);
			if (i < 0) centeredFit(c, "Mein Item", bx + bw / 2, y + 59, bw - 8, sel == i ? 0xFFFFFFFF : 0xFFB4B4C2);
			else c.drawItem(new ItemStack(items[i]), bx + 2, y + 55);
			addSelf(bx, y + 53, bw, 20, () -> {
				if (mainHand) main = f;
				else off = f;
			});
			bx += bw + 5;
		}
	}

	private ItemStack stack(boolean mainHand) {
		int i = mainHand ? main : off;
		if (i >= 0) return new ItemStack((mainHand ? MAIN : OFF)[i]);
		ItemStack st = client.player == null ? ItemStack.EMPTY : mainHand ? client.player.getMainHandStack() : client.player.getOffHandStack();
		return st.isEmpty() ? new ItemStack((mainHand ? MAIN : OFF)[0]) : st;
	}

	private void stage(DrawContext c, int x, int y, int w, int h, boolean lefty) {
		lens = new int[]{x, y, w, h};
		Ui.shadow(c, x, y, w, h, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 11, Ui.alpha(cfg.accent(), 0x90));
		c.enableScissor(x, y, x + w, y + h);
		Backgrounds.drawBg(c, "Sonnenuntergang am Meer", x, y, w, h, Util.getMeasuringTimeMs() / 1000.0);
		Ui.rgrad(c, x, y + h - 80, w, 80, 0, 0x00000000, 0x70000000);
		// Fadenkreuz
		Ui.rrad(c, x + w / 2 - 6, y + h / 2 - 8, 13, 1, 0, 0xE0FFFFFF);
		Ui.rrad(c, x + w / 2, y + h / 2 - 14, 1, 13, 0, 0xE0FFFFFF);
		SkinTextures skin = client.player != null ? client.player.getSkin() : DefaultSkinHelper.getSkinTextures(client.getSession().getUuidOrNull());
		boolean slim = skin.model() == PlayerSkinType.SLIM;
		double t = Util.getMeasuringTimeMs() / 1000.0;
		for (int side = -1; side <= 1; side += 2) {
			boolean mainHand = side > 0 != lefty;
			float bx = side * (float) Math.sin(t * 1.4) * 1.5f, by = (float) Math.sin(t * 2.1 + side) * 2f;
			// Faust
			float hx = x + w / 2f + side * 138 + bx, hy = y + h - 58 + by, k = mainHand ? kMain : kOff;
			item(c, stack(mainHand), hx - side * 3, hy + 2, k, side);
			arm(c, skin.body().texturePath(), slim, side, hx, hy);
		}
		c.disableScissor();
		label(c, lefty ? "Haupthand" : "Zweithand", lefty ? kMain : kOff, x + 10, y + 9);
		String r = lefty ? "Zweithand" : "Haupthand";
		label(c, r, lefty ? kOff : kMain, x + w - 10 - 12 - textRenderer.getWidth(tx(r + "  " + pct(1.25f))), y + 9);
	}

	private void label(DrawContext c, String name, float k, int x, int y) {
		int w = textRenderer.getWidth(tx(name + "  " + pct(1.25f))) + 12;
		Ui.rrad(c, x, y, w, 16, 8, 0x90000000);
		text(c, name + "  " + pct(k), x + 7, y + 4, 0xFFFFFFFF);
	}

	/** Item in der Faust; der Griff liegt in der Hand, das Item wächst also von dort aus. */
	private void item(DrawContext c, ItemStack st, float hx, float hy, float k, int side) {
		boolean block = st.getItem() instanceof net.minecraft.item.BlockItem, tool = st.isDamageable() && !st.isOf(Items.SHIELD);
		float sc = 7.2f * k;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(hx, hy);
		c.getMatrices().rotate(side * (tool ? -0.30f : -0.06f));
		// Werkzeuge: Griff unten links im Bild; auf der linken Hand gespiegelt gehalten
		if (tool) {
			c.getMatrices().scale(sc, sc);
			if (side > 0) c.getMatrices().rotate(-0.95f);
			else c.getMatrices().rotate(-0.55f);
			c.getMatrices().translate(4.6f, -4.6f);
		} else {
			c.getMatrices().scale(sc * 0.82f, sc * 0.82f);
			c.getMatrices().translate(0, block ? -6.5f : -6f);
		}
		c.drawItem(st, -8, -8);
		c.getMatrices().popMatrix();
	}

	// ---------------------------------------------------------------- Arm aus dem Skin, echt in 3D gerechnet

	/** Arm vom Bildrand zur Faust (hx, hy). */
	private static void arm(DrawContext c, net.minecraft.util.Identifier skin, boolean slim, int side, float hx, float hy) {
		Quads q = new Quads(c, skin);
		box(q, slim, side, hx, hy, 0f, side > 0 ? 40 : 32, side > 0 ? 16 : 48);
		box(q, slim, side, hx, hy, 0.28f, side > 0 ? 40 : 48, side > 0 ? 32 : 48);
		q.draw();
	}

	private static void box(Quads q, boolean slim, int side, float hx, float hy, float grow, int u, int v) {
		float w = slim ? 3 : 4, hw = w / 2 + grow, hd = 2 + grow, y0 = -grow, y1 = 12 + grow;
		// Achsen: Arm zeigt von der Faust schräg nach unten außen und zum Betrachter
		org.joml.Quaternionf r = new org.joml.Quaternionf().rotateZ(side * -0.62f).rotateX(0.62f).rotateY(side * 0.55f);
		org.joml.Vector3f[] p = new org.joml.Vector3f[8];
		for (int i = 0; i < 8; i++) p[i] = new org.joml.Vector3f((i & 1) == 0 ? -hw : hw, (i & 2) == 0 ? y0 : y1, (i & 4) == 0 ? -hd : hd).rotate(r);
		// Skin: oben im Bild = Schulter (y1), unten = Faust (y0)
		int d = 4, iw = slim ? 3 : 4;
		face(q, p, new int[]{6, 2, 0, 4}, u, v + 4, d, 12, hx, hy, 0.70f);                 // Seite -x
		face(q, p, new int[]{2, 3, 1, 0}, u + d, v + 4, iw, 12, hx, hy, 1f);              // vorn
		face(q, p, new int[]{3, 7, 5, 1}, u + d + iw, v + 4, d, 12, hx, hy, 0.78f);        // Seite +x
		face(q, p, new int[]{7, 6, 4, 5}, u + 2 * d + iw, v + 4, iw, 12, hx, hy, 0.85f);   // hinten
		face(q, p, new int[]{0, 1, 5, 4}, u + d + iw, v, iw, 4, hx, hy, 0.92f);            // Faust
	}

	private static void face(Quads q, org.joml.Vector3f[] p, int[] i, int u, int v, int w, int h, float hx, float hy, float light) {
		float[] s = new float[8];
		for (int k = 0; k < 4; k++) {
			org.joml.Vector3f a = p[i[k]];
			float f = 34f / (34f - a.z) * 9.4f;
			s[k * 2] = hx + a.x * f;
			s[k * 2 + 1] = hy + a.y * f;
		}
		if ((s[4] - s[0]) * (s[7] - s[3]) - (s[5] - s[1]) * (s[6] - s[2]) <= 0) return; // Rückseite
		int g = Math.round(255 * light), col = 0xFF000000 | g << 16 | g << 8 | g;
		float u0 = u / 64f, v0 = v / 64f, u1 = (u + w) / 64f, v1 = (v + h) / 64f;
		q.free(s[0], s[1], u0, v0, col, s[2], s[3], u1, v0, col, s[4], s[5], u1, v1, col, s[6], s[7], u0, v1, col);
	}
}
