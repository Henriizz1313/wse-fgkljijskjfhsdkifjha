package net.henrysmod.gui;

import net.henrysmod.LootRender;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.function.IntConsumer;

/** Dropped Loot: links die Bewegung, rechts Vorschau und darunter Boden-Licht, Strahl, Teilchen und Farbe. */
public class DroppedLootScreen extends BaseScreen {
	private static final ItemStack[] ITEMS = {new ItemStack(Items.BREAD), new ItemStack(Items.DIAMOND), new ItemStack(Items.NETHERITE_SWORD), new ItemStack(Items.ELYTRA)};
	private static final int[] RANK = {0, 1, 2, 3};
	private static final String[] WHICH = {"Aus", "Besondere", "Alle"}, NAME = {"Aus", "Beim Hinsehen", "Immer"}, TABS = {"Boden-Licht", "Strahl", "Teilchen", "Farbe"};
	private static int tab;

	public DroppedLootScreen(Screen parent) {
		super("Dropped Loot", parent);
		pw = 590;
		ph = 346;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Dropped Loot");
		int hover = -1, x0 = px + 14, y0 = py + 44, w = 246, cw = (w - 6) / 2, h = 24;
		for (int i = 0; i < LootRender.STYLES.length; i++) {
			int x = x0 + i % 2 * (cw + 6), y = y0 + i / 2 * (h + 5);
			final int m = i;
			boolean sel = cfg.lootStyle == i;
			if (hit(x, y, cw, h)) hover = i;
			if (sel) primary(c, x, y, cw, h, LootRender.STYLES[i], () -> cfg.lootStyle = m);
			else btn(c, x, y, cw, h, LootRender.STYLES[i], () -> cfg.lootStyle = m);
		}
		int style = Math.max(0, Math.min(LootRender.STYLES.length - 1, hover >= 0 ? hover : cfg.lootStyle)), y = y0 + 6 * (h + 5) + 2;
		centeredFit(c, LootRender.INFO[style], x0 + w / 2, y, w, 0xFFB8B8CC);
		slider(c, "speed", x0, y + 14, w, "Tempo der Bewegung", 0.2f, 2.5f, cfg.lootSpeed, v -> cfg.lootSpeed = v, BaseScreen::pct);
		btn(c, x0, y + 46, w, 19, "Name und Anzahl: " + NAME[cfg.lootName], () -> cfg.lootName = (cfg.lootName + 1) % 3);
		toggle(c, x0, y + 69, w, 19, "Aufploppen beim Fallenlassen", cfg.lootPop, () -> cfg.lootPop = !cfg.lootPop);
		btn(c, x0, y + 92, w, 19, "Größe der Items ändern", () -> client.setScreen(new ItemScaleScreen(this)));

		int bx = x0 + w + 14, by = y0, vw = px + pw - 14 - bx, vh = 138, hz = by + 62;
		Ui.rrad(c, bx - 2, by - 2, vw + 4, vh + 4, 6, Ui.alpha(cfg.accent(), 0x88));
		WorldScene.draw(c, bx, by, vw, vh, hz);
		double t = Util.getMeasuringTimeMs() / 1000.0;
		int look = -1, gap = (vw - 60) / 3;
		c.enableScissor(bx, by, bx + vw, by + vh);
		// Abenddämmerung, damit man das Licht gut sieht
		c.fill(bx, by, bx + vw, by + vh, 0x700A0A28);
		for (int i = 0; i < 4; i++) {
			int x = bx + 30 + i * gap, yy = by + (i % 2 == 0 ? 90 : 118);
			if (hit(x - 16, yy - 26, 32, 38)) look = i;
			preview(c, i, style, x, yy, t);
		}
		c.disableScissor();
		for (int i = 0; i < 4; i++) {
			if (cfg.lootName == 0 || cfg.lootName == 1 && look != i) continue;
			int x = bx + 30 + i * gap, yy = by + (i % 2 == 0 ? 90 : 118) - 42;
			String n = ITEMS[i].getName().getString();
			int tw = textRenderer.getWidth(n), xx = Math.max(bx + 3, Math.min(bx + vw - tw - 5, x - tw / 2));
			c.fill(xx - 2, yy - 2, xx + tw + 2, yy + 9, 0x70000000);
			c.drawTextWithShadow(textRenderer, n, xx, yy, cfg.lootColorMode == 0 ? LootRender.COLORS[RANK[i]] : LootRender.color(RANK[i], (float) t + i));
		}

		int ty = by + vh + 9, tw = (vw - 9) / 4;
		for (int i = 0; i < 4; i++) {
			final int f = i;
			if (tab == i) primary(c, bx + i * (tw + 3), ty, tw, 18, TABS[i], () -> tab = f);
			else btn(c, bx + i * (tw + 3), ty, tw, 18, TABS[i], () -> tab = f);
		}
		ty += 25;
		switch (tab) {
			case 0 -> {
				chips(c, bx, ty, vw, 16, WHICH, cfg.lootGlow, v -> cfg.lootGlow = v);
				chips(c, bx, ty + 23, vw, 19, LootRender.RINGS, cfg.lootRing, v -> cfg.lootRing = v);
				slider(c, "light", bx, ty + 69, vw, "Helligkeit", 0.3f, 1.6f, cfg.lootLight, v -> cfg.lootLight = v, BaseScreen::pct);
			}
			case 1 -> {
				chips(c, bx, ty, vw, 16, WHICH, cfg.lootBeam, v -> cfg.lootBeam = v);
				chips(c, bx, ty + 23, vw, 19, LootRender.BEAMS, cfg.lootBeamShape, v -> cfg.lootBeamShape = v);
				slider(c, "beamh", bx, ty + 69, vw, "Höhe", 0.4f, 3f, cfg.lootBeamHeight, v -> cfg.lootBeamHeight = v, BaseScreen::pct);
			}
			case 2 -> {
				chips(c, bx, ty, vw, 16, WHICH, cfg.lootParts, v -> cfg.lootParts = v);
				chips(c, bx, ty + 23, vw, 19, LootRender.PARTS, cfg.lootPartShape, v -> cfg.lootPartShape = v);
				centeredFit(c, "„Besondere“ sind seltene Items wie Diamanten, Netherite oder Elytra.", bx + vw / 2, ty + 78, vw, 0xFF9090A6);
			}
			default -> {
				for (int i = 0; i < 4; i++) {
					final int f = i;
					int cx = bx + i % 2 * (vw / 2 + 2), cy = ty + i / 2 * 22;
					if (cfg.lootColorMode == i) primary(c, cx, cy, vw / 2 - 2, 18, LootRender.COLOR_MODES[i], () -> cfg.lootColorMode = f);
					else btn(c, cx, cy, vw / 2 - 2, 18, LootRender.COLOR_MODES[i], () -> cfg.lootColorMode = f);
				}
				if (cfg.lootColorMode == 3) colorPick(c, bx, ty + 50, vw, cfg.lootColor, v -> cfg.lootColor = 0xFF000000 | v);
				else centeredFit(c, "Gilt für Boden-Licht, Strahl, Teilchen und Namen.", bx + vw / 2, ty + 60, vw, 0xFF9090A6);
			}
		}
	}

	/** Auswahl-Knöpfe, drei nebeneinander. */
	private void chips(DrawContext c, int x, int y, int w, int h, String[] names, int sel, IntConsumer pick) {
		int cw = (w - 8) / 3;
		for (int i = 0; i < names.length; i++) {
			final int f = i;
			int cx = x + i % 3 * (cw + 4), cy = y + i / 3 * (h + 3);
			if (sel == i) primary(c, cx, cy, cw, h, names[i], () -> pick.accept(f));
			else btn(c, cx, cy, cw, h, names[i], () -> pick.accept(f));
		}
	}

	private static final int BLOCK = 46;

	/** Bild auf dem Boden, gedreht und perspektivisch gestaucht. */
	private static void floor(DrawContext c, Identifier tex, float x, float y, float r, float ang, int col) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(1f, WorldScene.TILT);
		c.getMatrices().rotate(ang);
		new Quads(c, tex).rect(-r, -r, 2 * r, 2 * r, 0, 0, 1, 1, col, col).draw();
		c.getMatrices().popMatrix();
	}

	private static void spark(DrawContext c, float x, float y, float r, int col) {
		new Quads(c, Ui.GLOW).rect(x - r, y - r, 2 * r, 2 * r, 0, 0, 1, 1, col, col).draw();
	}

	private static void beam(DrawContext c, float x, float y, float w, float h, int col) {
		new Quads(c, Ui.GLOW).rect(x - w, y - h, 2 * w, h, 0, 0, 1, 0.5f, col, col).draw();
	}

	private static int al(int col, float a) {
		return Ui.alpha(col, Math.max(0, Math.min(255, Math.round(a * 255))));
	}

	private void light(DrawContext c, int i, float x, float y, float t) {
		int col = LootRender.color(RANK[i], t + i), white = Ui.lerp(col, 0xFFFFFFFF, 0.5f);
		boolean rare = RANK[i] > 0;
		float a = (rare ? 0.9f : 0.5f) * cfg.lootLight, r = rare ? 28 : 21;
		if (cfg.lootGlow == 2 || cfg.lootGlow == 1 && rare) switch (cfg.lootRing) {
			case 1 -> {
				floor(c, Ui.GLOW, x, y, r, 0, al(col, a * 0.5f));
				floor(c, LootRender.RING, x, y, r, 0, al(col, a));
			}
			case 2 -> {
				floor(c, Ui.GLOW, x, y, r, 0, al(col, a * 0.5f));
				floor(c, LootRender.RUNE, x, y, r * 1.3f, t * 0.7f, al(col, a));
			}
			case 3 -> {
				floor(c, Ui.GLOW, x, y, r * 0.8f, 0, al(col, a * 0.6f));
				for (int k = 0; k < 3; k++) {
					float p = (t * 0.5f + k / 3f) % 1f;
					floor(c, LootRender.RING, x, y, r * (0.3f + 1.3f * p), 0, al(col, a * (1 - p)));
				}
			}
			case 4 -> {
				floor(c, Ui.GLOW, x, y, r * 0.9f, 0, al(col, a * 0.5f));
				floor(c, LootRender.RING, x, y, r * 1.2f, 0, al(col, a));
				floor(c, LootRender.RING, x, y, r * (0.72f + 0.08f * (float) Math.sin(t * 3)), 0, al(white, a));
			}
			case 5 -> {
				floor(c, Ui.GLOW, x, y, r * 0.9f, 0, al(col, a));
				floor(c, Ui.RAYS, x, y, r * 1.6f, t * 0.5f, al(col, a));
			}
			default -> floor(c, Ui.GLOW, x, y, r, 0, al(col, a));
		}
		if (cfg.lootBeam == 2 || cfg.lootBeam == 1 && rare) {
			float h = (rare ? 1.2f + 0.2f * RANK[i] : 0.9f) * BLOCK * cfg.lootBeamHeight, w = rare ? 7 : 5, b = Math.min(1.2f, cfg.lootLight);
			switch (cfg.lootBeamShape) {
				case 1 -> {
					beam(c, x, y, w * 0.9f, h * 1.15f, al(col, 0.5f * b));
					beam(c, x, y, 1.6f, h * 1.15f, al(white, b));
				}
				case 2 -> {
					beam(c, x, y, w * 3.4f, h * 0.8f, al(col, 0.5f * b));
					beam(c, x, y, w * 2f, h * 0.7f, al(white, 0.4f * b));
				}
				case 3 -> {
					for (int k = -1; k <= 1; k += 2) {
						float xx = x + k * 8 * (float) Math.cos(t * 1.8f + i);
						beam(c, xx, y, w * 0.8f, h, al(col, 0.6f * b));
						beam(c, xx, y, 1.8f, h * 0.94f, al(white, 0.95f * b));
					}
				}
				case 4 -> {
					beam(c, x, y, w * 1.2f, h, al(col, 0.25f * b));
					for (int k = 0; k < 26; k++) {
						float p = (k / 2 / 13f + t * 0.16f) % 1f, an = p * 9f + t * 1.4f + (k % 2) * (float) Math.PI;
						spark(c, x + (float) Math.cos(an) * 9 * (1 - 0.35f * p), y - p * h + (float) Math.sin(an) * 3, 3.4f * (1.1f - 0.5f * p), al(k % 2 == 0 ? col : white, b * Math.min(1, (1 - p) * 2.2f)));
					}
				}
				case 5 -> {
					for (int k = 0; k < 5; k++) {
						int y1 = Math.round(y - h * k / 5), y2 = Math.round(y - h * (k + 1) / 5);
						c.fill(Math.round(x) - 5, y2, Math.round(x) + 5, y1, al(col, 0.32f * b * (1 - k / 5f)));
						c.fill(Math.round(x) - 3, y2, Math.round(x) + 3, y1, al(white, 0.6f * b * (1 - k / 5f)));
					}
				}
				default -> {
					beam(c, x, y, w * 1.7f, h, al(col, 0.45f * b));
					beam(c, x, y, w * 0.55f, h * 0.92f, al(white, 0.85f * b));
				}
			}
		}
	}

	private void preview(DrawContext c, int i, int style, int x, int y, double t) {
		float yaw = i * 1.7f + 0.6f, bob = 0, sx = 1.7f, sy = 1.7f, tilt = 1f, rot = 0, up = 13, dx = 0;
		double sp = t * cfg.lootSpeed;
		switch (style) {
			case 1 -> {
				tilt = WorldScene.TILT + 0.08f;
				rot = yaw;
				up = 1;
			}
			case 4 -> {
				rot = -0.45f + (i % 2) * 0.8f;
				tilt = 0.8f;
				up = 8;
			}
			case 0, 2 -> {
				double a = style == 0 ? t + yaw : sp * 0.9 + yaw;
				sx *= Math.max(0.15f, Math.abs((float) Math.cos(a)));
				bob = (float) Math.sin((style == 0 ? t * 2 : sp * 1.7) + yaw) * (style == 0 ? 3.5f : 1.8f);
				up = 17;
			}
			case 3 -> {
				bob = (float) Math.sin(sp * 1.7 + yaw) * 1.8f;
				up = 16;
			}
			case 6 -> {
				sx *= Math.max(0.15f, Math.abs((float) Math.cos(sp * 7 + yaw)));
				rot = 0.24f * (float) Math.sin(sp * 2.2 + yaw);
			}
			case 7 -> {
				float p = (float) ((sp * 0.9 + yaw) % 1), h = 4 * p * (1 - p), sq = 1 - 0.3f * (float) Math.pow(1 - h, 6);
				bob = h * 17;
				sy *= sq;
				sx /= (float) Math.sqrt(sq);
				up = 13 * sq;
			}
			case 8 -> {
				rot = 0.6f * (float) Math.sin(sp * 2.2 + yaw);
				dx = -rot * 12;
				up = 18;
			}
			case 9 -> {
				dx = (float) Math.cos(sp * 1.5 + yaw) * 8;
				bob = (float) Math.sin(sp * 1.5 + yaw) * -3;
				sx *= 0.35f + 0.65f * Math.abs((float) Math.sin(sp * 1.5 + yaw));
				up = 17;
			}
			case 10 -> {
				rot = (float) (sp * 0.6 + yaw);
				sx *= 0.45f + 0.55f * Math.abs((float) Math.cos(sp * 0.45 + yaw));
				bob = (float) Math.sin(sp * 0.9 + yaw) * 3;
				up = 20;
			}
			case 11 -> {
				tilt = WorldScene.TILT + 0.05f;
				rot = (float) (sp * 1.6 + yaw);
				bob = (float) Math.sin(sp * 1.4 + yaw) * 2;
				up = 14;
			}
			default -> sx *= 0.6f + 0.4f * Math.abs((float) Math.cos(yaw));
		}
		WorldScene.shadow(c, x, y, 26, 0.9f);
		light(c, i, x, y, (float) t);
		boolean parts = cfg.lootParts == 2 || cfg.lootParts == 1 && RANK[i] > 0;
		if (parts) sparks(c, i, x, y, (float) t, false);
		WorldScene.item(c, ITEMS[i], x + dx, y - up - bob, sx, sy, tilt, rot);
		if (parts) sparks(c, i, x, y, (float) t, true);
	}

	/** Teilchen hinter (front = false) oder vor dem Item. */
	private void sparks(DrawContext c, int i, int x, int y, float t, boolean front) {
		int n = cfg.lootPartShape == 1 ? 6 : 10, col = LootRender.color(RANK[i], t + i);
		for (int k = 0; k < n; k++) {
			float[] p = LootRender.part(cfg.lootPartShape, k, n, t, i * 91 + 7);
			if (p[2] > 0 == front) spark(c, x + p[0] * BLOCK, y - p[1] * BLOCK + p[2] * BLOCK * WorldScene.TILT, p[3] * BLOCK * 1.1f, al(k % 3 == 0 ? Ui.lerp(col, 0xFFFFFFFF, 0.5f) : col, p[4]));
		}
	}
}
