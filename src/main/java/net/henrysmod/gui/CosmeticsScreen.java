package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Cosmetics;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;

/**
 * HENRIIZZ Cosmetics im Styles-Look: Kategorien links, Suche oben, große Karten in der Mitte,
 * rechts dein Skin in 3D mit allem, was du trägst, plus die Einstellungen der Kategorie.
 */
public class CosmeticsScreen extends BaseScreen {
	private static final String[] TABS = {"Capes", "Flügel", "Kopf", "Auren", "Pets", "Overlays", "Accessoires", "Avatare"};
	private static final ItemStack[] TAB_ICONS = {new ItemStack(Items.RED_BANNER), new ItemStack(Items.ELYTRA), new ItemStack(Items.GOLDEN_HELMET),
		new ItemStack(Items.NETHER_STAR), new ItemStack(Items.BONE), new ItemStack(Items.AMETHYST_SHARD), new ItemStack(Items.DIAMOND_SWORD),
		new ItemStack(Items.ARMOR_STAND)};
	private static final int SIDE = 138, RW = 196, CW = 92, CH = 104, GAP = 7, ROW = 22;
	private static final int[] PALETTE = {0, 0xFF3B3B, 0xFF8A1A, 0xFFD21A, 0x7CFF4A, 0x1ED27A, 0x1AD6C8, 0x3DB7FF, 0x2F5BFF, 0x9B4DFF, 0xFF3DD2, 0xFF8AB8, 0xFFFFFF, 0x2A2A30};
	private static int tab;
	private static String query = "";
	private float rot = 150f; // leicht von hinten, damit Cape und Flügel sofort sichtbar sind
	private int lastMx;
	private int bx, by, bw, bh;
	private int scroll, maxScroll;
	private float scrollAnim;
	private TextFieldWidget search;
	/** Avatar-Karten, die nach dem Zeichnen eine 3D-Figur bekommen: {x, y, w, h, index}. */
	private final java.util.List<int[]> avatarSlots = new java.util.ArrayList<>();

	public CosmeticsScreen(Screen parent) {
		super("Cosmetics", parent);
		pw = 600;
		ph = 352;
		glass = true;
	}

	@Override
	protected void init() {
		pw = 600;
		ph = 352;
		super.init();
		px = 6;
		py = 6;
		pw = vw - 12;
		ph = vh - 12;
		search = makeField(px + pw - 190, py + 9, 150, 16, "Suchen ... (z.B. Drache)");
		search.setText(query);
		search.setChangedListener(t -> {
			query = t;
			scroll = 0;
		});
	}

	@Override
	protected void onScroll(double amount) {
		scroll = Math.max(0, Math.min(maxScroll, scroll - (int) Math.round(amount * 40)));
	}

	private static Cosmetics.Item[] listOf(int t) {
		return switch (t) {
			case 0 -> Cosmetics.CAPES;
			case 1 -> Cosmetics.WINGS;
			case 2 -> Cosmetics.HEAD;
			case 3 -> Cosmetics.AURA;
			case 4 -> Cosmetics.PETS;
			case 5 -> Cosmetics.OVERLAYS;
			case 6 -> Cosmetics.ACCESSORIES;
			default -> new Cosmetics.Item[0];
		};
	}

	private java.util.List<Cosmetics.Item> list() {
		java.util.List<Cosmetics.Item> out = new java.util.ArrayList<>();
		String q = query.trim().toLowerCase();
		for (Cosmetics.Item it : listOf(tab))
			if (q.isEmpty() || net.henrysmod.Lang.t(it.name()).toLowerCase().contains(q) || it.name().toLowerCase().contains(q)) out.add(it);
		return out;
	}

	private String currentOf(int t) {
		return switch (t) {
			case 0 -> cfg.cosCape;
			case 1 -> cfg.cosWings;
			case 2 -> cfg.cosHead;
			case 3 -> cfg.cosAura;
			case 4 -> cfg.cosPet;
			case 5 -> cfg.cosOverlay;
			case 6 -> cfg.cosAcc;
			default -> "";
		};
	}

	private void setOf(int t, String id) {
		switch (t) {
			case 0 -> cfg.cosCape = id;
			case 1 -> cfg.cosWings = id;
			case 2 -> cfg.cosHead = id;
			case 3 -> cfg.cosAura = id;
			case 4 -> cfg.cosPet = id;
			case 5 -> cfg.cosOverlay = id;
			case 6 -> cfg.cosAcc = id;
			default -> {
			}
		}
		Config.save();
	}

	private void small(DrawContext c, String s, int cx, int y, int maxW, int color) {
		net.minecraft.text.Text t = fit(s, maxW);
		c.drawCenteredTextWithShadow(textRenderer, t, cx, y, color);
	}

	private int gridX() {
		return px + SIDE + 16;
	}

	private int gridW() {
		return pw - SIDE - RW - 34;
	}

	private int cols() {
		return Math.max(1, (gridW() + GAP) / (CW + GAP));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		int acc = cfg.accent();
		avatarSlots.clear();
		// ---- Kopfzeile ----
		btn(c, px + 10, py + 8, 54, 18, "‹ Zurück", this::close);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 74, py + 10);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawTextWithShadow(textRenderer, "HENRIIZZ", 0, 0, acc);
		c.drawTextWithShadow(textRenderer, " Cosmetics", textRenderer.getWidth("HENRIIZZ"), 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		search.render(c, mx, my, delta);
		btn(c, px + pw - 28, py + 8, 18, 18, "×", () -> client.setScreen(null));
		c.fill(px + 10, py + 31, px + pw - 10, py + 32, Ui.alpha(acc, 0x50));

		// ---- Kategorien links ----
		int sx = px + 8, sy = py + 38, sh = ph - 38 - 40;
		Ui.rrad(c, sx, sy, SIDE, sh, 8, 0x660C0C12);
		c.drawCenteredTextWithShadow(textRenderer, tx("KATEGORIEN"), sx + SIDE / 2, sy + 6, Ui.alpha(acc, 0xEE));
		for (int i = 0; i < TABS.length; i++) {
			final int ti = i;
			int y = sy + 20 + i * (ROW + 3);
			boolean sel = tab == i, hv = hit(sx + 4, y, SIDE - 8, ROW);
			if (sel || hv) Ui.rrad(c, sx + 4, y, SIDE - 8, ROW, 6, sel ? Ui.alpha(acc, 0x88) : 0x40FFFFFF);
			if (sel) c.fill(sx + 4, y + 4, sx + 6, y + ROW - 4, 0xFFFFFFFF);
			c.drawItem(TAB_ICONS[i], sx + 10, y + 3);
			c.drawTextWithShadow(textRenderer, tx(TABS[i]), sx + 30, y + 7, 0xFFFFFFFF);
			int n = i == 7 ? cfg.avatars.size() : listOf(i).length;
			String cnt = String.valueOf(n);
			c.drawTextWithShadow(textRenderer, cnt, sx + SIDE - 12 - textRenderer.getWidth(cnt), y + 7, 0xFF9999AA);
			if (i < 7 && !currentOf(i).isEmpty()) Ui.rrad(c, sx + SIDE - 30 - textRenderer.getWidth(cnt), y + 9, 5, 5, 2, 0xFF5EE6B4);
			add(sx + 4, y, SIDE - 8, ROW, () -> {
				tab = ti;
				scroll = 0;
			});
		}
		int total = 0;
		for (int i = 0; i < 7; i++) total += listOf(i).length;
		c.drawCenteredTextWithShadow(textRenderer, tx(total + " Cosmetics"), sx + SIDE / 2, sy + sh - 14, 0xFF777788);

		// ---- Karten in der Mitte ----
		int gx = gridX(), gy = py + 58, gw = gridW(), gh = ph - 58 - 40;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(gx, py + 38);
		c.getMatrices().scale(1.3f, 1.3f);
		c.drawTextWithShadow(textRenderer, tx(TABS[tab]), 0, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();
		java.util.List<Cosmetics.Item> items = list();
		String badge = tab == 7 ? cfg.avatars.size() + " gespeichert" : items.size() + " Stück";
		int bdx = gx + (int) (textRenderer.getWidth(tx(TABS[tab])) * 1.3f) + 8;
		Ui.rrad(c, bdx, py + 37, textRenderer.getWidth(badge) + 10, 13, 6, Ui.alpha(acc, 0x66));
		c.drawTextWithShadow(textRenderer, badge, bdx + 5, py + 40, 0xFFFFFFFF);
		String hint = tab == 7 ? "Klick = anlegen  ·  × = löschen" : "Klick = anlegen  ·  nochmal = ablegen";
		if (bdx + textRenderer.getWidth(badge) + 20 + textRenderer.getWidth(tx(hint)) < gx + gw) c.drawTextWithShadow(textRenderer, tx(hint), gx + gw - textRenderer.getWidth(tx(hint)), py + 40, 0xFF9999AA);
		if (tab == 7) avatars(c, gx, gy, gw, gh);
		else {
			String cur = currentOf(tab);
			int cols = cols(), cw = Math.min(CW + 34, (gw - (cols - 1) * GAP) / cols);
			int rows = (items.size() + cols - 1) / cols;
			maxScroll = Math.max(0, rows * (CH + GAP) - GAP - gh);
			scroll = Math.max(0, Math.min(maxScroll, scroll));
			scrollAnim = glide(scrollAnim, scroll);
			int off = Math.round(scrollAnim);
			if (items.isEmpty()) text(c, "Nichts gefunden für \"" + query + "\".", gx, gy + 6, 0xFFAAAABB);
			c.enableScissor(gx - 2, gy - 2, gx + gw + 2, gy + gh);
			for (int i = 0; i < items.size(); i++) {
				Cosmetics.Item it = items.get(i);
				int x = gx + (i % cols) * (cw + GAP), y = gy + (i / cols) * (CH + GAP) - off;
				if (y + CH < gy || y > gy + gh) continue;
				boolean sel = it.id().equals(cur);
				boolean hv = hit(x, y, cw, CH) && my >= gy && my < gy + gh;
				int col = it.color() | 0xFF000000;
				Ui.rrad(c, x - 1, y - 1, cw + 2, CH + 2, 8, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(acc, 0xEE) : 0x30FFFFFF);
				Ui.rrad(c, x, y, cw, CH, 7, hv ? 0xC0222230 : 0x90101016);
				c.fillGradient(x + 3, y + 3, x + cw - 3, y + CH - 22, Ui.alpha(col, hv ? 0x30 : 0x1C), 0x04FFFFFF);
				icon(c, it, x + cw / 2, y + 40);
				c.fill(x + 6, y + CH - 21, x + cw - 6, y + CH - 20, 0x20FFFFFF);
				small(c, it.name(), x + cw / 2, y + CH - 16, cw - 8, sel ? 0xFF5EE6B4 : 0xFFFFFFFF);
				if (tab == 3 && "3d".equals(it.tex())) {
					Ui.rrad(c, x + 4, y + 4, 18, 10, 4, Ui.alpha(acc, 0xAA));
					c.drawTextWithShadow(textRenderer, "3D", x + 7, y + 5, 0xFFFFFFFF);
				}
				if (sel) {
					Ui.rrad(c, x + cw - 14, y + 4, 10, 10, 5, 0xFF5EE6B4);
					c.drawCenteredTextWithShadow(textRenderer, "✔", x + cw - 9, y + 5, 0xFF103020);
				}
				int ay = Math.max(y, gy), ah = Math.min(y + CH, gy + gh) - ay;
				if (ah > 0) add(x, ay, cw, ah, () -> setOf(tab, sel ? "" : it.id()));
			}
			c.disableScissor();
		}
		if (maxScroll > 0) {
			int tx0 = gx + gw + 4, kh = Math.max(20, gh * gh / (gh + maxScroll)), ky = gy + Math.round((gh - kh) * Math.min(1f, scrollAnim / maxScroll));
			c.fill(tx0, gy, tx0 + 3, gy + gh, 0x30FFFFFF);
			c.fill(tx0, ky, tx0 + 3, ky + kh, Ui.alpha(acc, 0xDD));
		}

		// ---- Fußzeile ----
		int fy = py + ph - 30;
		btn(c, px + 10, fy, 130, 20, "Alles ausziehen", () -> {
			Cosmetics.Profile keep = Cosmetics.Profile.of(cfg);
			new Cosmetics.Profile().apply(cfg);
			cfg.cosAuraColor = keep.cosAuraColor;
			cfg.cosAuraSize = keep.cosAuraSize;
			cfg.cosPetColor = keep.cosPetColor;
			cfg.cosPetSize = keep.cosPetSize;
			cfg.cosOvSpeed = keep.cosOvSpeed;
			cfg.cosOvStrength = keep.cosOvStrength;
			Config.save();
		});
		btn(c, px + 146, fy, 130, 20, "Als Avatar speichern", () -> saveAvatar(Cosmetics.Profile.of(cfg)));
		text(c, "Andere Spieler mit der Mod sehen deine Cosmetics, wenn Online an ist.", px + 286, fy + 6, 0xFF777788);

		// ---- Avatar rechts ----
		bx = px + pw - RW - 10;
		by = py + 38;
		bw = RW;
		bh = ph - 38 - 40;
		Ui.rrad(c, bx - 1, by - 1, bw + 2, bh + 2, 9, Ui.alpha(acc, 0x60));
		Ui.rrad(c, bx, by, bw, bh, 8, 0xB0101016);
		int stageH = Math.min(200, bh - 120);
		c.fillGradient(bx + 3, by + 3, bx + bw - 3, by + stageH, Ui.alpha(acc, 0x26), 0x10000000);
		Ui.rrad(c, bx + bw / 2 - 40, by + stageH - 12, 80, 8, 4, 0x50000000);
		if (client.player == null) {
			GlintPreview.drawSkin(c, bx + bw / 2 - 30, by + 30, 60, 120);
			centered(c, "3D-Vorschau im Spiel", bx + bw / 2, by + stageH - 30, 0xFF9999AA);
		} else text(c, "Ziehen = drehen", bx + 8, by + stageH - 12, 0xFF777788);
		if (hit(bx, by, bw, stageH) && HenrysMod.leftDown(client)) rot = (rot + (mx - lastMx) * 1.5f) % 360f;
		lastMx = mx;
		settings(c, bx + 8, by + stageH + 6, bw - 16, by + bh - 6);
	}

	/** Einstellungen der aktuellen Kategorie und Liste der angelegten Sachen (rechts unter der Figur). */
	private void settings(DrawContext c, int x, int y, int w, int bottom) {
		int acc = cfg.accent();
		switch (tab) {
			case 2 -> {
				toggle(c, x, y, w, 18, "Kopf-Sachen drehen", cfg.cosHeadSpin, () -> {
					cfg.cosHeadSpin = !cfg.cosHeadSpin;
					Config.save();
				});
				y += 24;
			}
			case 3, 4 -> {
				boolean aura = tab == 3;
				text(c, aura ? "Aura-Farbe" : "Pet-Farbe", x, y, 0xFFDDDDEE);
				y += 11;
				int cur = aura ? cfg.cosAuraColor : cfg.cosPetColor;
				int sw = (w - 6 * 2) / 7;
				for (int i = 0; i < PALETTE.length; i++) {
					int cx = x + (i % 7) * (sw + 2), cy = y + (i / 7) * (sw + 2);
					int pc = PALETTE[i];
					boolean sel = pc == cur;
					Ui.rrad(c, cx - 1, cy - 1, sw + 2, sw + 2, 4, sel ? 0xFFFFFFFF : 0x40FFFFFF);
					if (pc == 0) {
						Ui.rrad(c, cx, cy, sw, sw, 3, 0xFF2A2A34);
						c.drawCenteredTextWithShadow(textRenderer, "A", cx + sw / 2, cy + sw / 2 - 4, 0xFFDDDDEE);
					} else Ui.rrad(c, cx, cy, sw, sw, 3, 0xFF000000 | pc);
					add(cx, cy, sw, sw, () -> {
						if (aura) cfg.cosAuraColor = pc;
						else cfg.cosPetColor = pc;
						Config.save();
					});
				}
				y += 2 * (sw + 2) + 4;
				text(c, aura ? "A = Originalfarbe · Farbe gilt für 3D-Auren" : "A = Originalfarbe", x, y, 0xFF777788);
				y += 12;
				slider(c, aura ? "auraSize" : "petSize", x, y, w, "Größe", 0.5f, aura ? 2f : 1.8f, aura ? cfg.cosAuraSize : cfg.cosPetSize, v -> {
					if (aura) cfg.cosAuraSize = v;
					else cfg.cosPetSize = v;
				}, BaseScreen::pct);
				y += 26;
				if (aura) {
					int hw = (w - 4) / 2;
					toggle(c, x, y, hw, 18, "In F5", cfg.cosAuraF5, () -> {
						cfg.cosAuraF5 = !cfg.cosAuraF5;
						Config.save();
					});
					toggle(c, x + hw + 4, y, hw, 18, "Ich-Ansicht", cfg.cosAuraFP, () -> {
						cfg.cosAuraFP = !cfg.cosAuraFP;
						Config.save();
					});
					y += 24;
				}
			}
			case 5 -> {
				slider(c, "ovSpeed", x, y, w, "Schimmer-Tempo", 0.1f, 3f, cfg.cosOvSpeed, v -> {
					cfg.cosOvSpeed = v;
				}, BaseScreen::pct);
				y += 26;
				slider(c, "ovStrength", x, y, w, "Schimmer-Stärke", 0.1f, 2f, cfg.cosOvStrength, v -> {
					cfg.cosOvStrength = v;
				}, BaseScreen::pct);
				y += 26;
			}
			case 6 -> {
				btn(c, x, y, w, 18, "Schwert: " + (cfg.cosSwordSide ? "an der Seite (kurz)" : "auf dem Rücken"), () -> {
					cfg.cosSwordSide = !cfg.cosSwordSide;
					Config.save();
				});
				y += 24;
			}
			default -> {
			}
		}
		// angelegte Sachen als Chips (× = ablegen)
		if (y + 14 > bottom) return;
		text(c, "Angelegt", x, y, Ui.alpha(acc, 0xEE));
		y += 12;
		boolean any = false;
		for (int t = 0; t < 7; t++) {
			Cosmetics.Item it = Cosmetics.find(listOf(t), currentOf(t));
			if (it == null) continue;
			if (y + 13 > bottom) break;
			any = true;
			final int ft = t;
			Ui.rrad(c, x, y, w, 13, 5, 0x40000000);
			Ui.rrad(c, x + 3, y + 4, 5, 5, 2, it.color() | 0xFF000000);
			c.drawTextWithShadow(textRenderer, fit(TABS[t] + ": " + net.henrysmod.Lang.t(it.name()), w - 26), x + 11, y + 3, 0xFFDDDDEE);
			boolean dh = hit(x + w - 13, y, 13, 13);
			c.drawTextWithShadow(textRenderer, "×", x + w - 9, y + 3, dh ? 0xFFFF6A6A : 0xFF9999AA);
			add(x + w - 13, y, 13, 13, () -> setOf(ft, ""));
			y += 15;
		}
		if (!any) text(c, "noch nichts", x, y, 0xFF777788);
	}

	/** Auren-Symbol: 3D-Auren als kleine Animation ihrer Form, Partikel-Auren als kreisende Punkte. */
	private void auraIcon(DrawContext c, Cosmetics.Item it, int cx, int cy, double t, float pulse) {
		int col = cfg.cosAuraColor != 0 && "3d".equals(it.tex()) ? 0xFF000000 | cfg.cosAuraColor : it.color() | 0xFF000000;
		int light = Ui.lerp(col, 0xFFFFFFFF, 0.5f);
		// kleine Figur in der Mitte
		c.fill(cx - 3, cy - 18, cx + 3, cy - 12, 0x90C99A74);
		c.fill(cx - 4, cy - 12, cx + 4, cy + 2, 0x904A6AB0);
		c.fill(cx - 4, cy + 2, cx + 4, cy + 14, 0x90303A6A);
		switch (it.id()) {
			case "helix" -> {
				for (int k = 0; k < 30; k++) {
					double f = k / 30.0, a = f * Math.PI * 4 + t * 2.2;
					for (int s = 0; s < 2; s++) {
						double aa = a + s * Math.PI;
						boolean front = Math.sin(aa) > 0;
						int x = cx + (int) (Math.cos(aa) * 22), y = cy + 16 - (int) (f * 40);
						Ui.glowDot(c, x, y, 7, Ui.alpha(s == 0 ? col : light, front ? 0xA0 : 0x50));
					}
				}
			}
			case "magic_circle", "ripples" -> {
				for (int r = 0; r < 3; r++) {
					double rr = it.id().equals("ripples") ? ((t * 0.45 + r / 3.0) % 1.0) * 34 : 34 - r * 8;
					for (int k = 0; k < 40; k++) {
						double a = k * Math.PI / 20 + t * (r % 2 == 0 ? 0.6 : -0.9);
						Ui.dot(c, cx + (int) (Math.cos(a) * rr), cy + 16 + (int) (Math.sin(a) * rr * 0.3), 2, Ui.alpha(col, 0xC0));
					}
				}
			}
			case "flame_ring" -> {
				for (int k = 0; k < 12; k++) {
					double a = k * Math.PI / 6 + t * 0.4;
					int x = cx + (int) (Math.cos(a) * 26), y = cy + 16 + (int) (Math.sin(a) * 7);
					int h = (int) (10 + 5 * Math.sin(t * 9 + k));
					for (int r = 0; r < h; r++) c.fill(x - Math.max(1, 3 - r / 4), y - r, x + Math.max(1, 3 - r / 4), y - r + 1, Ui.lerp(col, 0xFFFFE08A, r / (float) h));
				}
			}
			case "pillar" -> {
				for (int r = 0; r < 44; r++) {
					int a = (int) (0x60 * (1 - r / 44f) * (0.6 + 0.4 * Math.sin(r * 0.3 - t * 4)));
					c.fill(cx - 24, cy + 16 - r, cx - 21, cy + 17 - r, Ui.alpha(col, a));
					c.fill(cx + 21, cy + 16 - r, cx + 24, cy + 17 - r, Ui.alpha(col, a));
				}
			}
			case "lightning" -> {
				java.util.Random r = new java.util.Random((long) Math.floor(t * 7));
				for (int b = 0; b < 2; b++) {
					int x = cx + (b == 0 ? -22 : 22), y = cy - 26;
					for (int s = 0; s < 6; s++) {
						int nx = x + r.nextInt(9) - 4, ny = y + 8;
						for (int k = 0; k < 8; k++) c.fill(x + (nx - x) * k / 8, y + k, x + (nx - x) * k / 8 + 2, y + k + 1, light);
						x = nx;
						y = ny;
					}
				}
			}
			default -> {
				boolean is3d = "3d".equals(it.tex());
				int n = is3d ? 14 : 10;
				for (int k = 0; k < n; k++) {
					double a = k * Math.PI * 2 / n + t * 1.1;
					int x = cx + (int) (Math.cos(a) * 28), y = cy + (is3d ? -2 : 0) + (int) (Math.sin(a) * 9) - (int) (Math.sin(t * 2 + k) * 4);
					boolean front = Math.sin(a) > 0;
					Ui.glowDot(c, x, y, is3d ? 10 : 7, Ui.alpha(k % 3 == 0 ? light : col, front ? 0xB0 : 0x60));
				}
			}
		}
	}

	// ------------------------------------------------------------ Avatare
	/** Avatare: gespeicherte Zusammenstellungen mit deinem Skin in 3D. Klick = anlegen, × = löschen. */
	private void avatars(DrawContext c, int gx, int gy, int gw, int gh) {
		java.util.List<Cosmetics.Profile> av = cfg.avatars;
		Cosmetics.Profile now = Cosmetics.Profile.of(cfg);
		int aw = 110, ah = 150;
		int cols = Math.max(1, (gw + GAP) / (aw + GAP));
		int n = av.size() + 1;
		int rows = (n + cols - 1) / cols;
		maxScroll = Math.max(0, rows * (ah + GAP) - GAP - gh);
		scroll = Math.max(0, Math.min(maxScroll, scroll));
		scrollAnim = glide(scrollAnim, scroll);
		int off = Math.round(scrollAnim);
		c.enableScissor(gx - 2, gy - 2, gx + gw + 2, gy + gh);
		for (int i = 0; i < n; i++) {
			int x = gx + (i % cols) * (aw + GAP), y = gy + (i / cols) * (ah + GAP) - off;
			if (y + ah < gy || y > gy + gh) continue;
			int vy = Math.max(y, gy), vh = Math.min(y + ah, gy + gh) - vy;
			boolean hv = hit(x, y, aw, ah) && my >= gy && my < gy + gh;
			if (i == 0) {
				Ui.rrad(c, x - 1, y - 1, aw + 2, ah + 2, 9, hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
				Ui.rrad(c, x, y, aw, ah, 8, 0x90101016);
				bigCentered(c, "+", x + aw / 2, y + 44, 3f, 0xFF5EE6B4);
				centered(c, "Speichern", x + aw / 2, y + ah - 34, 0xFFFFFFFF);
				centered(c, "aktuelle Cosmetics", x + aw / 2, y + ah - 21, 0xFF9999AA);
				if (vh > 0) add(x, vy, aw, vh, () -> saveAvatar(now));
				continue;
			}
			final int idx = i - 1;
			Cosmetics.Profile a = av.get(idx);
			boolean on = a.same(now);
			Ui.rrad(c, x - 1, y - 1, aw + 2, ah + 2, 9, on ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
			Ui.rrad(c, x, y, aw, ah, 8, 0x90101016);
			c.fillGradient(x + 3, y + 3, x + aw - 3, y + ah - 30, Ui.alpha(cfg.accent(), 0x22), 0x04FFFFFF);
			if (client.player != null) {
				if (y >= gy && y + ah - 30 <= gy + gh) avatarSlots.add(new int[]{x + 3, y + 3, aw - 6, ah - 34, idx});
			} else GlintPreview.drawSkin(c, x + aw / 2 - 22, y + 14, 44, 88);
			small(c, a.name, x + aw / 2, y + ah - 25, aw - 10, 0xFFFFFFFF);
			int cnt = 0;
			Cosmetics.Item[][] lists = {Cosmetics.CAPES, Cosmetics.WINGS, Cosmetics.HEAD, Cosmetics.AURA, Cosmetics.PETS, Cosmetics.OVERLAYS, Cosmetics.ACCESSORIES};
			String[] ids = {a.cosCape, a.cosWings, a.cosHead, a.cosAura, a.cosPet, a.cosOverlay, a.cosAcc};
			for (int k = 0; k < lists.length; k++) if (Cosmetics.find(lists[k], ids[k]) != null) cnt++;
			small(c, on ? "Angelegt" : cnt + " Teile · Klick = anlegen", x + aw / 2, y + ah - 13, aw - 10, on ? 0xFF5EE6B4 : 0xFF9999AA);
			if (vh > 0) add(x, vy, aw, vh, () -> {
				a.apply(cfg);
				Config.save();
			});
			int dx = x + aw - 16, dy = y + 3;
			if (dy >= gy && dy + 13 <= gy + gh) {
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

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		// Avatar-Karten: dein Skin mit den Cosmetics des Avatars
		double t = net.minecraft.util.Util.getMeasuringTimeMs() / 1000.0;
		for (int[] sl : avatarSlots) {
			if (sl[4] >= cfg.avatars.size()) continue;
			int x1 = real(sl[0]), y1 = real(sl[1]), x2 = real(sl[0] + sl[2]), y2 = real(sl[1] + sl[3]);
			int size = Math.round(sl[3] * 0.4f * s);
			drawSpinning(c, x1, y1, x2, y2, size, (float) (160 + Math.sin(t * 0.6 + sl[4]) * 35), client.player, cfg.avatars.get(sl[4]));
		}
		int stageH = Math.min(200, bh - 120);
		int x1 = real(bx), y1 = real(by + 6), x2 = real(bx + bw), y2 = real(by + stageH - 4);
		Cosmetics.Item aura = Config.on("cosmetics") ? Cosmetics.find(Cosmetics.AURA, cfg.cosAura) : null;
		if (aura != null && "3d".equals(aura.tex())) aura = null; // 3D-Auren zeichnet die Figur selbst
		int size = Math.round(Math.min(70, stageH * 0.36f) * s);
		float cx = (x1 + x2) / 2f, feet = (y1 + y2) / 2f + size * 0.9f, height = size * 1.9f, radius = size * 0.6f * Math.max(0.5f, cfg.cosAuraSize);
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, false);
		drawSpinning(c, x1, y1, x2, y2, size, rot, client.player);
		if (aura != null) auraPreview(c, aura, cx, feet, height, radius, true);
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
			case 3 -> auraIcon(c, it, cx, cy, t, pulse);
			case 4 -> {
				java.util.List<net.henrysmod.Models.Box> bx = new java.util.ArrayList<>();
				for (net.henrysmod.PetModels.Box b : net.henrysmod.PetModels.get(it.id()).boxes())
					bx.add(new net.henrysmod.Models.Box(b.group(), b.x0(), b.y0(), b.z0(), b.x1(), b.y1(), b.z1(), net.henrysmod.CosmeticFeature.recolor(b.color(), cfg.cosPetColor), 0));
				IsoIcon.draw(c, "p:" + it.id() + ":" + cfg.cosPetColor, bx, cx - 33, cy - 34, 66);
			}
			case 5 -> GlintPreview.drawOverlay(c, ctex(it.tex() + "_gui"), cx - 30, cy - 38, 60, 76);
			default -> {
				net.henrysmod.Models.Acc ac = net.henrysmod.Models.acc(it.id());
				if (ac != null) IsoIcon.draw(c, "a:" + it.id(), ac.model().boxes(), cx - 33, cy - 34, 66);
				else if (it.id().startsWith("minime_")) {
					GlintPreview.drawSkin(c, cx - 20, cy - 26, 40, 54);
					Ui.rrad(c, cx - 34, cy + 22, 68, 10, 5, Ui.alpha(col, 0x40));
				} else {
					net.henrysmod.Models.Sword sw = net.henrysmod.Models.sword(it.id());
					if (sw != null) IsoIcon.draw(c, "s:" + it.id(), sw.model().boxes(), cx - 33, cy - 34, 66);
				}
			}
		}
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
			int col = cfg.cosAuraColor != 0 ? 0xFF000000 | cfg.cosAuraColor : it.color();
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
		drawSpinning(c, x1, y1, x2, y2, size, yaw, e, null);
	}

	/** Wie oben, aber mit eigenen Cosmetics (für Avatar-Karten). */
	static void drawSpinning(DrawContext c, int x1, int y1, int x2, int y2, int size, float yaw, net.minecraft.entity.LivingEntity e, Cosmetics.Profile prof) {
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
		if (prof != null) net.henrysmod.CosmeticFeature.PREVIEW.put(st, prof);
		c.addEntity(st, size / sc, off, q, cam, x1, y1, x2, y2);
		e.bodyYaw = body;
		e.setYaw(y);
		e.setPitch(pitch);
		e.lastHeadYaw = lastHead;
		e.headYaw = head;
	}
}
