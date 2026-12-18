package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Cosmetics;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.util.Identifier;

/** Cosmetics: Capes, Flügel, Kopf und Auren auswählen; rechts dein Skin mit allem, was du trägst. */
public class CosmeticsScreen extends BaseScreen {
	private static final String[] TABS = {"Capes", "Flügel", "Kopf", "Augen", "Auren", "Pets", "Overlays", "Accessoires", "Avatare"};
	private int tab;
	private float rot = 150f; // leicht von hinten, damit Cape und Flügel sofort sichtbar sind
	private int lastMx;
	private int bx, by, bw, bh;
	private int scroll, maxScroll, sideScroll, sideMax;

	@Override
	protected void onScroll(double amount) {
		if (mx < px + 108) {
			sideScroll = Math.max(0, Math.min(sideMax, sideScroll - (int) Math.round(amount * 26)));
			return;
		}
		scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(amount * 40)));
	}

	public CosmeticsScreen(Screen parent) {
		super("Cosmetics", parent);
		pw = 600;
		ph = 330;
	}

	private Cosmetics.Item[] list() {
		return switch (tab) {
			case 0 -> Cosmetics.CAPES;
			case 1 -> Cosmetics.WINGS;
			case 2 -> Cosmetics.HEAD;
			case 3 -> Cosmetics.EYES;
			case 4 -> Cosmetics.AURA;
			case 5 -> Cosmetics.PETS;
			case 6 -> Cosmetics.OVERLAYS;
			case 8 -> new Cosmetics.Item[0];
			default -> Cosmetics.ACCESSORIES;
		};
	}

	private String current() {
		return switch (tab) {
			case 0 -> cfg.cosCape;
			case 1 -> cfg.cosWings;
			case 2 -> cfg.cosHead;
			case 3 -> cfg.cosEyes;
			case 4 -> cfg.cosAura;
			case 5 -> cfg.cosPet;
			case 6 -> cfg.cosOverlay;
			default -> cfg.cosAcc;
		};
	}

	private void set(String id) {
		switch (tab) {
			case 0 -> cfg.cosCape = id;
			case 1 -> cfg.cosWings = id;
			case 2 -> cfg.cosHead = id;
			case 3 -> cfg.cosEyes = id;
			case 4 -> cfg.cosAura = id;
			case 5 -> cfg.cosPet = id;
			case 6 -> cfg.cosOverlay = id;
			default -> cfg.cosAcc = id;
		}
		Config.save();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Cosmetics");
		int top = py + 38, bottom = py + ph - 40;
		// Kategorien links, scrollbar
		int sx = px + 12, sw = 90, rowH = 26;
		sideMax = Math.max(0, TABS.length * rowH - (bottom - top));
		sideScroll = Math.max(0, Math.min(sideMax, sideScroll));
		Ui.rrad(c, sx - 4, top - 4, sw + 8, bottom - top + 8, 9, 0x40000000);
		c.enableScissor(sx - 2, top, sx + sw + 2, bottom);
		for (int i = 0; i < TABS.length; i++) {
			final int t = i;
			int y = top + i * rowH - sideScroll;
			if (y + 22 < top || y > bottom) continue;
			if (tab == i) Ui.rrad(c, sx - 1, y - 1, sw + 2, 24, 8, cfg.accent());
			int ay = Math.max(y, top), ah = Math.min(y + 22, bottom) - ay;
			btn(c, sx, y, sw, 22, TABS[i], () -> { if (my >= top && my < bottom) { tab = t; scroll = 0; } });
		}
		c.disableScissor();
		if (sideMax > 0) {
			int trackH = bottom - top, barH = Math.max(16, trackH * trackH / (trackH + sideMax));
			int barY = top + (trackH - barH) * sideScroll / sideMax;
			c.fill(sx + sw + 3, barY, sx + sw + 5, barY + barH, Ui.alpha(cfg.accent(), 0xCC));
		}

		Cosmetics.Item[] items = list();
		String cur = current();
		int gx = px + 112, cw = 100, ch = 108, gap = 6;
		int rows = (items.length + 2) / 3;
		maxScroll = Math.max(0, rows * (ch + gap) - gap - (bottom - top - 2));
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		c.enableScissor(gx - 2, top, gx + 3 * (cw + gap), bottom);
		for (int i = 0; i < items.length; i++) {
			Cosmetics.Item it = items[i];
			int x = gx + (i % 3) * (cw + gap), y = top + 2 + (i / 3) * (ch + gap) - scroll;
			if (y + ch < top || y > bottom) continue;
			boolean sel = it.id().equals(cur);
			boolean hv = hit(x, y, cw, ch) && my >= top && my < bottom;
			Ui.rrad(c, x - 1, y - 1, cw + 2, ch + 2, 9, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
			Ui.rrad(c, x, y, cw, ch, 8, 0xFF1C1C22);
			c.fillGradient(x + 3, y + 3, x + cw - 3, y + ch - 28, 0xFF2E2E36, 0xFF1E1C22);
			icon(c, it, x + cw / 2, y + 38);
			c.drawTextWithShadow(textRenderer, fit(it.name(), cw - 12), x + 6, y + ch - 23, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, tx(sel ? "Angelegt" : "Klick = anlegen"), x + 6, y + ch - 12, sel ? 0xFF5EE6B4 : 0xFF9999AA);
			int ay = Math.max(y, top), ah = Math.min(y + ch, bottom) - ay;
			if (ah > 0) add(x, ay, cw, ah, () -> set(sel ? "" : it.id()));
		}
		c.disableScissor();
		if (tab == 8) avatars(c, gx, top, bottom, cw, ch, gap);
		if (maxScroll > 0) {
			int trackH = bottom - top, barH = Math.max(20, trackH * trackH / (trackH + maxScroll));
			int barY = top + (trackH - barH) * scroll / maxScroll;
			c.fill(px + 431, top, px + 434, bottom, 0x30FFFFFF);
			c.fill(px + 431, barY, px + 434, barY + barH, Ui.alpha(cfg.accent(), 0xCC));
		}
		btn(c, px + 14, py + ph - 34, 160, 22, "Alles ausziehen", () -> {
			cfg.cosCape = "";
			cfg.cosWings = "";
			cfg.cosHead = "";
			cfg.cosAura = "";
			cfg.cosPet = "";
			cfg.cosOverlay = "";
			cfg.cosAcc = "";
			cfg.cosEyes = "";
			Config.save();
		});
		if (tab == 2) {
			toggle(c, px + 180, py + ph - 34, 120, 22, "Drehen", cfg.cosHeadSpin, () -> {
				cfg.cosHeadSpin = !cfg.cosHeadSpin;
				Config.save();
			});
			text(c, "Nur für dich sichtbar", px + 308, py + ph - 27, 0xFF777788);
		} else if (tab == 7) {
			btn(c, px + 180, py + ph - 34, 150, 22, "Schwert: " + (cfg.cosSwordSide ? "Seite" : "Rücken"), () -> {
				cfg.cosSwordSide = !cfg.cosSwordSide;
				Config.save();
			});
			text(c, "Nur für dich sichtbar", px + 338, py + ph - 27, 0xFF777788);
		} else {
			text(c, "Nur für dich sichtbar (andere sehen deine Cosmetics nicht)", px + 184, py + ph - 27, 0xFF777788);
		}

		// Skin-Vorschau rechts
		bx = px + 442;
		by = py + 38;
		bw = pw - 454;
		bh = 250;
		Ui.rrad(c, bx, by, bw, bh, 9, 0xFF1C1C22);
		c.fillGradient(bx + 3, by + 3, bx + bw - 3, by + bh - 3, 0xFF30303A, 0xFF18161C);
		text(c, "Ziehen = drehen", bx + 8, by + bh - 14, 0xFF777788);
		if (hit(bx, by, bw, bh) && HenrysMod.leftDown(client)) rot = (rot + (mx - lastMx) * 1.5f) % 360f;		lastMx = mx;
	}

	/** Name kürzen, damit er auf die Karte passt. */
	private net.minecraft.text.Text fit(String name, int w) {
		String n = net.henrysmod.Lang.t(name);
		if (textRenderer.getWidth(tx(n)) <= w) return tx(n);
		while (n.length() > 1 && textRenderer.getWidth(tx(n + "…")) > w) n = n.substring(0, n.length() - 1);
		return tx(n + "…");
	}

	private static Identifier ctex(String name) {
		return Identifier.of("henrysmod", "textures/cosmetic/" + name + ".png");
	}

	/** Animierte Vorschau auf der Karte. */
	private void icon(DrawContext c, Cosmetics.Item it, int cx, int cy) {
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.4);
		int col = it.color();
		switch (tab) {
			case 0 -> { // Cape als kleine 3D-Karte mit Leuchtrand und laufender Animation
				int w = 40, h = 64, x = cx - 20, y = cy - 36;
				Ui.rrad(c, x - 5, y - 5, w + 10, h + 10, 8, Ui.alpha(col, 0x18 + Math.round(0x38 * pulse)));
				Ui.rrad(c, x - 2, y - 2, w + 4, h + 4, 4, Ui.alpha(col, 0x30 + Math.round(0x50 * pulse)));
				c.fill(x + w, y + 3, x + w + 4, y + h + 3, 0xFF0E0E12);
				c.fill(x + 3, y + h, x + w + 4, y + h + 3, 0xFF0E0E12);
				int frame = Cosmetics.capeFrame(t);
				c.drawTexture(RenderPipelines.GUI_TEXTURED, ctex(it.tex()), x, y, 0f, (float) (frame * Cosmetics.CAPE_H), w, h,
					Cosmetics.CAPE_W, Cosmetics.CAPE_H, Cosmetics.CAPE_W, Cosmetics.CAPE_H * Cosmetics.CAPE_FRAMES, 0xFFFFFFFF);
			}
			case 1 -> { // beide Flügel, die leicht schlagen und leuchten
				Identifier id = ctex(it.tex());
				float sx = 0.8f + 0.2f * (float) Math.cos(t * 3.2);
				Ui.rrad(c, cx - 46, cy - 30, 92, 60, 30, Ui.alpha(col, 0x10 + Math.round(0x28 * pulse)));
				for (int side = -1; side <= 1; side += 2) {
					c.getMatrices().pushMatrix();
					c.getMatrices().translate(cx + side * 3, cy - 4);
					c.getMatrices().rotate((float) Math.toRadians(-side * 10 * Math.sin(t * 3.2)));
					c.getMatrices().scale(side * sx, 1f);
					c.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, -30, 0f, 0f, 48, 48, 128, 128, 128, 128, 0xFFFFFFFF);
					c.drawTexture(RenderPipelines.GUI_TEXTURED, ctex(it.tex() + "_glow"), 0, -30, 0f, 0f, 48, 48, 128, 128, 128, 128,
						((0x70 + Math.round(0x8F * pulse)) << 24) | 0xFFFFFF);
					c.getMatrices().popMatrix();
				}
				c.fill(cx - 2, cy - 12, cx + 2, cy + 8, 0x66000000);
			}
			case 2 -> {
				net.henrysmod.Models.Model hm = net.henrysmod.Models.head(it.id());
				if (hm != null) IsoIcon.draw(c, "h:" + it.id(), hm.boxes(), cx - 33, cy - 34, 66);
				else if (it.id().startsWith("bandana_")) bandanaIcon(c, it, cx, cy, t, pulse);
				else headIcon(c, it, cx, cy, t, pulse);
			}
			case 3 -> eyeIcon(c, it, cx, cy, t);
			case 4 -> {
				for (int k = 0; k < 10; k++) {
					double a = k * Math.PI / 5 + t * 1.1;
					int x = cx + (int) (Math.cos(a) * 28), y = cy + (int) (Math.sin(a) * 14) - (int) (Math.sin(t * 2 + k) * 4);
					int s = 4 + (int) Math.round(2 * (1 + Math.sin(a)));
					Ui.rrad(c, x - s / 2, y - s / 2, s, s, s / 2, Ui.alpha(col, 0x90 + (int) (0x60 * pulse)));
				}
			}
			case 5 -> {
				java.util.List<net.henrysmod.Models.Box> bx = new java.util.ArrayList<>();
				for (net.henrysmod.PetModels.Box b : net.henrysmod.PetModels.get(it.id()).boxes())
					bx.add(new net.henrysmod.Models.Box(b.group(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), b.color(), 0));
				IsoIcon.draw(c, "p:" + it.id(), bx, cx - 33, cy - 34, 66);
			}
			case 6 -> GlintPreview.drawOverlay(c, ctex(it.tex() + "_gui"), cx - 30, cy - 38, 60, 76);
			default -> {
				if (it.id().startsWith("minime_")) {
					GlintPreview.drawSkin(c, cx - 20, cy - 26, 40, 54);
					Ui.rrad(c, cx - 34, cy + 22, 68, 10, 5, Ui.alpha(col, 0x40));
				} else {
					net.henrysmod.Models.Sword sw = net.henrysmod.Models.sword(it.id());
					if (sw != null) IsoIcon.draw(c, "s:" + it.id(), sw.model().boxes(), cx - 33, cy - 34, 66);
				}
			}
		}
	}

	/** Gesicht von vorne mit den animierten Augen. */
	private void eyeIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, double t) {
		int k = 7, x0 = cx - 4 * k, y0 = cy - 4 * k - 4;
		Ui.rrad(c, x0 - 2, y0 - 2, 8 * k + 4, 8 * k + 4, 6, 0xFF3A2C22);
		Ui.rrad(c, x0, y0, 8 * k, 8 * k, 5, 0xFFC99A74);
		c.fill(x0, y0, x0 + 8 * k, y0 + 2 * k, 0xFF4A3426);
		c.fill(cx - k, cy + 2 * k - 4, cx + k, cy + 2 * k + 3, 0xFF8A5A44);
		for (net.henrysmod.Models.Box b : net.henrysmod.Models.playerEyes(it.id(), t, it.color())) {
			if (b.z1() - b.z0() > 1.5f) { // Laserstrahl
				c.fill(Math.round(cx + b.x0() * k), Math.round(y0 + (b.y0() + 8) * k), Math.round(cx + b.x1() * k) + 1, Math.round(y0 + (b.y1() + 8) * k),
					Ui.alpha(b.color(), 0x70));
				continue;
			}
			int bx0 = Math.round(cx + b.x0() * k), by0 = Math.round(y0 + (b.y0() + 8) * k);
			int bx1 = Math.max(bx0 + 1, Math.round(cx + b.x1() * k)), by1 = Math.max(by0 + 1, Math.round(y0 + (b.y1() + 8) * k));
			if (b.glow()) Ui.glowDot(c, (bx0 + bx1) / 2, (by0 + by1) / 2, (bx1 - bx0) * 4, Ui.alpha(b.color(), 0x50));
			c.fill(bx0, by0, bx1, by1, b.color());
		}
	}

	// ------------------------------------------------------------ Avatare
	/** Avatare: gespeicherte Zusammenstellungen. Klick = anlegen, × = löschen. */
	private void avatars(DrawContext c, int gx, int top, int bottom, int cw, int ch, int gap) {
		java.util.List<Cosmetics.Profile> av = cfg.avatars;
		Cosmetics.Profile now = Cosmetics.Profile.of(cfg);
		int n = av.size() + 2;
		int rows = (n + 2) / 3;
		maxScroll = Math.max(0, rows * (ch + gap) - gap - (bottom - top - 2));
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		c.enableScissor(gx - 2, top, gx + 3 * (cw + gap), bottom);
		for (int i = 0; i < n; i++) {
			int x = gx + (i % 3) * (cw + gap), y = top + 2 + (i / 3) * (ch + gap) - scroll;
			if (y + ch < top || y > bottom) continue;
			int ay = Math.max(y, top), ah = Math.min(y + ch, bottom) - ay;
			boolean hv = hit(x, y, cw, ch) && my >= top && my < bottom;
			if (i < 2) {
				// Aktions-Karten: aktuelles speichern / neuer leerer Avatar
				boolean save = i == 0;
				Ui.rrad(c, x - 1, y - 1, cw + 2, ch + 2, 9, hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
				Ui.rrad(c, x, y, cw, ch, 8, 0xFF1C1C22);
				bigCentered(c, save ? "+" : "○", x + cw / 2, y + 26, 2.6f, save ? 0xFF5EE6B4 : 0xFFDDDDEE);
				c.drawCenteredTextWithShadow(textRenderer, tx(save ? "Speichern" : "Neuer Avatar"), x + cw / 2, y + ch - 30, 0xFFFFFFFF);
				c.drawCenteredTextWithShadow(textRenderer, tx(save ? "aktuelle Cosmetics" : "startet leer"), x + cw / 2, y + ch - 17, 0xFF9999AA);
				if (ah > 0) add(x, ay, cw, ah, save ? () -> saveAvatar(now) : () -> {
					// aktuelle Zusammenstellung nicht verlieren: vorher automatisch speichern, falls noch nicht gespeichert
					if (now.any() && av.stream().noneMatch(a -> a.same(now))) saveAvatar(now);
					new Cosmetics.Profile().apply(cfg);
					Config.save();
				});
				continue;
			}
			final int idx = i - 2;
			Cosmetics.Profile a = av.get(idx);
			boolean on = a.same(now);
			Ui.rrad(c, x - 1, y - 1, cw + 2, ch + 2, 9, on ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
			Ui.rrad(c, x, y, cw, ch, 8, 0xFF1C1C22);
			c.fillGradient(x + 3, y + 3, x + cw - 3, y + ch - 28, 0xFF2E2E36, 0xFF1E1C22);
			// Inhalt: farbige Punkte und Namen der angelegten Sachen
			java.util.List<Cosmetics.Item> parts = new java.util.ArrayList<>();
			Cosmetics.Item[][] lists = {Cosmetics.CAPES, Cosmetics.WINGS, Cosmetics.HEAD, Cosmetics.EYES, Cosmetics.AURA, Cosmetics.PETS, Cosmetics.OVERLAYS, Cosmetics.ACCESSORIES};
			String[] ids = {a.cosCape, a.cosWings, a.cosHead, a.cosEyes, a.cosAura, a.cosPet, a.cosOverlay, a.cosAcc};
			for (int k = 0; k < lists.length; k++) {
				Cosmetics.Item f = Cosmetics.find(lists[k], ids[k]);
				if (f != null) parts.add(f);
			}
			int ly = y + 8;
			for (int k = 0; k < Math.min(5, parts.size()); k++) {
				Ui.rrad(c, x + 7, ly + 2, 5, 5, 2, parts.get(k).color() | 0xFF000000);
				c.drawTextWithShadow(textRenderer, fit(parts.get(k).name(), cw - 22), x + 16, ly, 0xFFCCCCD6);
				ly += 11;
			}
			if (parts.size() > 5) c.drawTextWithShadow(textRenderer, tx("+" + (parts.size() - 5) + " weitere"), x + 16, ly, 0xFF777788);
			if (parts.isEmpty()) c.drawTextWithShadow(textRenderer, tx("leer"), x + 8, y + 10, 0xFF777788);
			c.drawTextWithShadow(textRenderer, fit(a.name, cw - 12), x + 6, y + ch - 23, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, tx(on ? "Angelegt" : "Klick = anlegen"), x + 6, y + ch - 12, on ? 0xFF5EE6B4 : 0xFF9999AA);
			if (ah > 0) add(x, ay, cw, ah, () -> {
				a.apply(cfg);
				Config.save();
			});
			// Löschen
			int dx = x + cw - 16, dy = y + 3;
			if (dy >= top && dy + 13 <= bottom) {
				boolean dh = hit(dx, dy, 13, 13);
				Ui.rrad(c, dx, dy, 13, 13, 4, dh ? 0xFFE0464E : 0x60000000);
				c.drawCenteredTextWithShadow(textRenderer, "×", dx + 7, dy + 3, 0xFFFFFFFF);
				add(dx, dy, 13, 13, () -> {
					av.remove(idx);
					Config.save();
				});
			}
		}
		c.disableScissor();
	}

	private void saveAvatar(Cosmetics.Profile p) {
		int k = 1;
		java.util.Set<String> names = new java.util.HashSet<>();
		for (Cosmetics.Profile a : cfg.avatars) names.add(a.name);
		while (names.contains("Avatar " + k)) k++;
		p.name = "Avatar " + k;
		cfg.avatars.add(p);
		Config.save();
	}

	private void bandanaIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, double t, float pulse) {
		Ui.rrad(c, cx - 18, cy - 20, 36, 36, 5, 0xFF3A2C22);
		Ui.rrad(c, cx - 16, cy - 18, 32, 34, 4, 0xFFC99A74);
		c.fill(cx - 10, cy - 2, cx - 6, cy + 2, 0xFF2A1E18);
		c.fill(cx + 6, cy - 2, cx + 10, cy + 2, 0xFF2A1E18);
		float u = (float) ((t * 0.06 % 1.0) * 128);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, ctex(it.tex()), cx - 19, cy - 14, u, 0f, 38, 10, 64, 16, 128, 16, 0xFFFFFFFF);
		c.drawTexture(RenderPipelines.GUI_TEXTURED, ctex(it.tex() + "_glow"), cx - 19, cy - 14, u, 0f, 38, 10, 64, 16, 128, 16,
			(Math.round((0.5f + 0.5f * pulse) * 255) << 24) | 0xFFFFFF);
		// flatternde Enden
		for (int k = 0; k < 2; k++) {
			int sw = (int) Math.round(Math.sin(t * 6 + k) * 3);
			c.fill(cx + 18, cy - 12 + k * 5, cx + 30 + sw, cy - 9 + k * 5, Ui.alpha(it.color(), 0xFF));
		}
	}

	private static void diamond(DrawContext c, int cx, int cy, int w, int h, int col, int col2) {
		for (int r = -h; r <= h; r++) {
			int hw = Math.round(w * (1f - Math.abs(r) / (float) h));
			if (hw <= 0) continue;
			c.fill(cx - hw, cy + r, cx, cy + r + 1, r < 0 ? col : Ui.lerp(col, 0xFF000000, 0.25f));
			c.fill(cx, cy + r, cx + hw, cy + r + 1, r < 0 ? col2 : Ui.lerp(col2, 0xFF000000, 0.25f));
		}
	}

	private void headIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, double t, float pulse) {
		int col = it.color();
		// angedeuteter Kopf
		Ui.rrad(c, cx - 16, cy - 2, 32, 30, 4, 0xFF3A2C22);
		Ui.rrad(c, cx - 14, cy, 28, 26, 3, 0xFFC99A74);
		switch (it.id()) {
			case "halo" -> {
				int y = cy - 14 + (int) Math.round(Math.sin(t * 2) * 2);
				for (int k = 0; k < 36; k++) {
					double a = k * Math.PI / 18 + t * 1.4;
					int x = cx + (int) Math.round(Math.cos(a) * 24), yy = y + (int) Math.round(Math.sin(a) * 6);
					boolean front = Math.sin(a) > 0;
					Ui.rrad(c, x - 2, yy - 2, 4, 4, 2, Ui.alpha(col, front ? 0xFF : 0x99));
				}
				Ui.rrad(c, cx - 30, y - 10, 60, 20, 10, Ui.alpha(col, Math.round(0x30 * pulse)));
			}
			case "crown" -> {
				int y = cy - 4;
				c.fill(cx - 18, y - 8, cx + 18, y, col);
				for (int k = 0; k < 5; k++) {
					int sx = cx - 18 + k * 9;
					for (int r = 0; r < 10; r++) c.fill(sx + r / 3, y - 8 - r, sx + 9 - r / 3, y - 7 - r, Ui.lerp(col, 0xFFFFFFFF, 0.2f));
				}
				int[] gems = {0xFFFF3B3B, 0xFF3DB7FF, 0xFF4ADE80, 0xFFB055FF};
				for (int k = 0; k < 4; k++) {
					float b = 0.5f + 0.5f * (float) Math.sin(t * 3 + k);
					Ui.rrad(c, cx - 14 + k * 9, y - 6, 5, 5, 2, Ui.lerp(gems[k], 0xFFFFFFFF, b * 0.4f));
				}
			}
			case "crystal" -> {
				int y = cy - 26 + (int) Math.round(Math.sin(t * 2) * 3);
				int w = 4 + (int) Math.round(5 * Math.abs(Math.cos(t * 1.6)));
				Ui.rrad(c, cx - 16, y - 16, 32, 32, 16, Ui.alpha(col, Math.round(0x40 * pulse)));
				diamond(c, cx, y, w, 12, col, Ui.lerp(col, 0xFFFFFFFF, 0.4f));
				for (int k = 0; k < 3; k++) {
					double a = t * 2.5 + k * Math.PI * 2 / 3;
					Ui.rrad(c, cx + (int) (Math.cos(a) * 16) - 2, y + (int) (Math.sin(a) * 5) - 2, 4, 4, 2, col);
				}
			}
			case "horns" -> {
				for (int side = -1; side <= 1; side += 2) {
					for (int k = 0; k < 7; k++) {
						int s = 5 - k * 2 / 3;
						int x = cx + side * (10 + k * 2), y = cy - 2 - k * 3;
						c.fill(x - s, y - 3, x + s, y, k < 5 ? Ui.lerp(0xFF5A0F14, 0xFFB02020, k / 5f) : 0xFF1A0A0A);
					}
					Ui.rrad(c, cx + side * 24 - 3, cy - 26, 6, 6, 3, Ui.alpha(0xFFFF5A1A, 0x60 + Math.round(0x9F * pulse)));
				}
			}
			case "orbit" -> {
				for (int k = 0; k < 5; k++) {
					double a = t * 1.8 + k * Math.PI * 2 / 5;
					int x = cx + (int) (Math.cos(a) * 28), y = cy + 8 + (int) (Math.sin(a) * 8);
					boolean front = Math.sin(a) > 0;
					diamond(c, x, y, front ? 4 : 3, front ? 6 : 4, col, 0xFFFFFFFF);
				}
			}
			default -> {
				for (int k = 0; k < 7; k++) {
					float fl = 0.7f + 0.3f * (float) Math.sin(t * 9 + k * 1.7);
					int x = cx - 18 + k * 6, h = Math.round(14 * fl);
					for (int r = 0; r < h; r++) {
						int hw = Math.max(1, Math.round(3 * (1 - r / (float) h)));
						c.fill(x - hw, cy - 2 - r, x + hw, cy - 1 - r, Ui.lerp(0xFFFF5A1A, 0xFFFFE066, r / (float) h));
					}
				}
			}
		}
	}

	/** Seitenansicht des Pets aus seinen Boxen (Pixel-Art), mit Kopf- und Schwanzbewegung. */
	private static void petIcon(DrawContext c, net.henrysmod.PetModels.Pet pet, int cx, int footY, double t) {
		final float k = 3.6f;
		java.util.List<net.henrysmod.PetModels.Box> boxes = new java.util.ArrayList<>(pet.boxes());
		boxes.sort((a, b) -> Float.compare(a.x0() + a.x1(), b.x0() + b.x1()));
		float bob = (float) Math.sin(t * 2.5) * 0.4f;
		for (net.henrysmod.PetModels.Box b : boxes) {
			float ang = 0;
			float[] pv = pet.pivots().get(b.group());
			if (pv != null) {
				float[] pose = net.henrysmod.PetModels.pose(b.group(), pet, t);
				ang = (float) Math.toRadians(b.group().equals("tail") ? pose[0] * 0.6f : b.group().startsWith("wing") ? pose[2] * 0.5f : pose[1] + pose[0] * 0.15f);
			}
			float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f;
			for (float z : new float[]{b.z0(), b.z1()}) {
				for (float y : new float[]{b.y0(), b.y1()}) {
					float zz = z, yy = y;
					if (pv != null) {
						float dz = z - pv[2], dy = y - pv[1];
						zz = pv[2] + dz * (float) Math.cos(ang) - dy * (float) Math.sin(ang);
						yy = pv[1] + dz * (float) Math.sin(ang) + dy * (float) Math.cos(ang);
					}
					minX = Math.min(minX, zz);
					maxX = Math.max(maxX, zz);
					minY = Math.min(minY, yy);
					maxY = Math.max(maxY, yy);
				}
			}
			int x0 = cx + Math.round(minX * k), x1 = cx + Math.round(maxX * k);
			int y0 = footY + Math.round((minY + bob) * k), y1 = footY + Math.round((maxY + bob) * k);
			if (x1 <= x0) x1 = x0 + 1;
			if (y1 <= y0) y1 = y0 + 1;
			int shade = b.x0() + b.x1() > 0 ? b.color() : Ui.lerp(b.color(), 0xFF000000, 0.2f);
			c.fill(x0, y0, x1, y1, shade);
			c.fill(x0, y0, x1, y0 + 1, Ui.lerp(shade, 0xFFFFFFFF, 0.25f));
		}
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		int x1 = real(bx), y1 = real(by + 10), x2 = real(bx + bw), y2 = real(by + bh - 20);
		Cosmetics.Item aura = Config.on("cosmetics") ? Cosmetics.find(Cosmetics.AURA, cfg.cosAura) : null;
		// Figur steht unten in der Box: Füße etwa bei y2, Höhe etwa 2 * size
		int size = Math.round(70 * s);
		float cx = (x1 + x2) / 2f, feet = (y1 + y2) / 2f + size * 0.9f, height = size * 1.9f, radius = size * 0.6f;
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, false);
		drawSpinning(c, x1, y1, x2, y2, size, rot, client.player);
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, true);
	}

	/**
	 * Aura in der Vorschau: berechnete Partikel um die Figur (hinten vor der Figur gezeichnet, vorne danach).
	 * Fallende Arten (Schnee, Blüten, Blätter) kommen von oben, die anderen steigen auf.
	 */
	private void auraPreview(DrawContext c, Cosmetics.Item it, float cx, float feet, float height, float radius, boolean front) {
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		String id = it.id();
		boolean falling = id.equals("snow") || id.equals("blizzard") || id.equals("sakura") || id.equals("leaves");
		boolean orbit = id.equals("magic") || id.equals("galaxy") || id.equals("rainbow") || id.equals("blizzard") || id.equals("void");
		int n = 26;
		float k = s;
		for (int i = 0; i < n; i++) {
			double seed = i * 2.399;
			double speed = id.equals("embers") ? 0.55 : id.equals("fireflies") ? 0.12 : 0.28;
			double ph = (t * speed + i / (double) n) % 1.0;
			double ang = seed + (orbit ? t * 1.6 : Math.sin(t * 0.5 + i) * 0.3) + Math.toRadians(rot);
			float depth = (float) Math.sin(ang);
			if ((depth > 0) != front) continue;
			float r = radius * (0.75f + 0.35f * (float) ((i * 0.618) % 1.0));
			float px = cx + (float) Math.cos(ang) * r;
			float py = falling ? feet - height * 1.05f + (float) ph * height * 1.05f : feet - (float) ph * height;
			if (id.equals("fireflies")) {
				px += (float) Math.sin(t * 1.3 + i) * radius * 0.3f;
				py = feet - height * (0.2f + 0.6f * (float) ((i * 0.37) % 1.0)) + (float) Math.sin(t * 0.9 + i) * 10 * k;
			}
			if (id.equals("sakura") || id.equals("leaves") || id.equals("snow")) px += (float) Math.sin(t * 2 + i) * 6 * k;
			float life = (float) Math.sin(ph * Math.PI);
			int alpha = Math.round(255 * life * (0.65f + 0.35f * (depth + 1) / 2));
			int col = it.color();
			if (id.equals("rainbow")) col = 0xFF000000 | java.awt.Color.HSBtoRGB((float) ((t * 0.15 + i / (double) n) % 1.0), 0.75f, 1f);
			if (id.equals("leaves")) col = new int[]{0xFFFF8A1A, 0xFFE0401A, 0xFFFFC21A}[i % 3];
			if (id.equals("notes")) col = new int[]{0xFF5CE1FF, 0xFFFF7AC8, 0xFFFFE066}[i % 3];
			if (id.equals("fire") && i % 3 == 0) col = 0xFFFFE066;
			int cc = Ui.alpha(col, Math.max(0, Math.min(255, alpha)));
			int sz = Math.max(2, Math.round((3 + (depth + 1) * 1.2f) * k));
			int x = Math.round(px), y = Math.round(py);
			switch (id) {
				case "snow", "blizzard" -> {
					c.fill(x - sz, y, x + sz + 1, y + 1, cc);
					c.fill(x, y - sz, x + 1, y + sz + 1, cc);
					c.fill(x - sz / 2, y - sz / 2, x - sz / 2 + 1, y - sz / 2 + 1, cc);
					c.fill(x + sz / 2, y + sz / 2, x + sz / 2 + 1, y + sz / 2 + 1, cc);
					c.fill(x - sz / 2, y + sz / 2, x - sz / 2 + 1, y + sz / 2 + 1, cc);
					c.fill(x + sz / 2, y - sz / 2, x + sz / 2 + 1, y - sz / 2 + 1, cc);
				}
				case "hearts" -> Ui.tex(c, Ui.HEART, x - sz, y - sz, sz * 2, sz * 2, 64, 64, cc);
				case "notes" -> {
					Ui.dot(c, x - sz / 2, y + sz, Math.max(3, sz), cc);
					c.fill(x, y - sz * 2, x + Math.max(1, sz / 3), y + sz, cc);
					c.fill(x, y - sz * 2, x + sz + 1, y - sz * 2 + Math.max(1, sz / 2), cc);
				}
				case "bubbles", "toxic" -> {
					for (int q = 0; q < 8; q++) {
						double a = q * Math.PI / 4;
						Ui.dot(c, x + (int) Math.round(Math.cos(a) * sz), y + (int) Math.round(Math.sin(a) * sz), Math.max(2, sz / 2), cc);
					}
				}
				case "sakura", "leaves" -> {
					int w = Math.max(2, Math.round(sz * (0.5f + Math.abs((float) Math.sin(t * 3 + i)))));
					Ui.rrad(c, x - w, y - sz / 2, w * 2, sz, Math.max(1, sz / 2), cc);
				}
				case "star", "glitter", "galaxy", "electric" -> {
					float tw = 0.5f + 0.5f * (float) Math.sin(t * 6 + i);
					int r2 = Math.max(2, Math.round(sz * (0.6f + tw)));
					c.fill(x - r2, y, x + r2 + 1, y + 1, cc);
					c.fill(x, y - r2, x + 1, y + r2 + 1, cc);
					Ui.glowDot(c, x, y, r2 * 4, Ui.alpha(col, alpha / 3));
				}
				default -> {
					Ui.glowDot(c, x, y, sz * 4, Ui.alpha(col, alpha / 4));
					Ui.dot(c, x, y, sz, cc);
				}
			}
		}
	}

	/** Spieler frei um 360° gedreht zeichnen (yaw in Grad, 0 = Blick zu dir). */
	static void drawSpinning(DrawContext c, int x1, int y1, int x2, int y2, int size, float yaw, net.minecraft.entity.LivingEntity e) {
		float body = e.bodyYaw, y = e.getYaw(), pitch = e.getPitch(), lastHead = e.lastHeadYaw, head = e.headYaw;
		float a = 180f + yaw;
		e.bodyYaw = a;
		e.setYaw(a);
		e.setPitch(0f);
		e.headYaw = a;
		e.lastHeadYaw = a;
		float sc = e.getScale();
		org.joml.Vector3f off = new org.joml.Vector3f(0f, e.getHeight() / 2f + 0.0625f * sc, 0f);
		org.joml.Quaternionf q = new org.joml.Quaternionf().rotateZ((float) Math.PI);
		org.joml.Quaternionf cam = new org.joml.Quaternionf().rotateX((float) Math.toRadians(-8));
		q.mul(cam);
		@SuppressWarnings({"rawtypes", "unchecked"})
		net.minecraft.client.render.entity.EntityRenderer r = net.minecraft.client.MinecraftClient.getInstance().getEntityRenderDispatcher().getRenderer(e);
		@SuppressWarnings("unchecked")
		net.minecraft.client.render.entity.state.EntityRenderState st = r.getAndUpdateRenderState(e, 1.0f);
		st.light = 0xF000F0;
		c.addEntity(st, size / sc, off, q, cam, x1, y1, x2, y2);
		e.bodyYaw = body;
		e.setYaw(y);
		e.setPitch(pitch);
		e.lastHeadYaw = lastHead;
		e.headYaw = head;
	}
}
