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
	private static final String[] TABS = {"Capes", "Flügel", "Kopf", "Auren"};
	private int tab;
	private float rot;
	private int lastMx;
	private int bx, by, bw, bh;

	public CosmeticsScreen(Screen parent) {
		super("Cosmetics", parent);
		pw = 560;
		ph = 330;
	}

	private Cosmetics.Item[] list() {
		return switch (tab) {
			case 0 -> Cosmetics.CAPES;
			case 1 -> Cosmetics.WINGS;
			case 2 -> Cosmetics.HEAD;
			default -> Cosmetics.AURA;
		};
	}

	private String current() {
		return switch (tab) {
			case 0 -> cfg.cosCape;
			case 1 -> cfg.cosWings;
			case 2 -> cfg.cosHead;
			default -> cfg.cosAura;
		};
	}

	private void set(String id) {
		switch (tab) {
			case 0 -> cfg.cosCape = id;
			case 1 -> cfg.cosWings = id;
			case 2 -> cfg.cosHead = id;
			default -> cfg.cosAura = id;
		}
		Config.save();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Cosmetics");
		for (int i = 0; i < TABS.length; i++) {
			final int t = i;
			int x = px + 14 + i * 88;
			if (tab == i) Ui.rrad(c, x - 1, py + 37, 84, 22, 8, cfg.accent());
			btn(c, x, py + 38, 82, 20, TABS[i], () -> tab = t);
		}
		Cosmetics.Item[] items = list();
		String cur = current();
		int cw = 112, ch = 112;
		for (int i = 0; i < items.length; i++) {
			Cosmetics.Item it = items[i];
			int x = px + 14 + (i % 3) * (cw + 8), y = py + 68 + (i / 3) * (ch + 8);
			boolean sel = it.id().equals(cur);
			boolean hv = hit(x, y, cw, ch);
			Ui.rrad(c, x - 1, y - 1, cw + 2, ch + 2, 9, sel ? 0xFF5EE6B4 : hv ? Ui.alpha(cfg.accent(), 0xCC) : 0x30FFFFFF);
			Ui.rrad(c, x, y, cw, ch, 8, 0xFF1C1C22);
			c.fillGradient(x + 3, y + 3, x + cw - 3, y + ch - 30, 0xFF2E2E36, 0xFF1E1C22);
			icon(c, it, x + cw / 2, y + 40);
			c.drawTextWithShadow(textRenderer, tx(it.name()), x + 8, y + ch - 24, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, tx(sel ? "Angelegt" : "Klick = anlegen"), x + 8, y + ch - 12, sel ? 0xFF5EE6B4 : 0xFF9999AA);
			add(x, y, cw, ch, () -> set(sel ? "" : it.id()));
		}
		btn(c, px + 14, py + ph - 34, 160, 22, "Alles ausziehen", () -> {
			cfg.cosCape = "";
			cfg.cosWings = "";
			cfg.cosHead = "";
			cfg.cosAura = "";
			Config.save();
		});
		text(c, "Nur für dich sichtbar (andere sehen deine Cosmetics nicht)", px + 184, py + ph - 27, 0xFF777788);

		// Skin-Vorschau rechts
		bx = px + 392;
		by = py + 38;
		bw = 156;
		bh = 250;
		Ui.rrad(c, bx, by, bw, bh, 9, 0xFF1C1C22);
		c.fillGradient(bx + 3, by + 3, bx + bw - 3, by + bh - 3, 0xFF30303A, 0xFF18161C);
		text(c, "Ziehen = drehen", bx + 8, by + bh - 14, 0xFF777788);
		if (hit(bx, by, bw, bh) && HenrysMod.leftDown(client)) rot += mx - lastMx;
		lastMx = mx;
	}

	private void icon(DrawContext c, Cosmetics.Item it, int cx, int cy) {
		if (tab == 0) {
			c.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("henrysmod", "textures/cosmetic/" + it.tex() + ".png"),
				cx - 20, cy - 32, 0f, 0f, 40, 64, 40, 64);
		} else if (tab == 1) {
			Identifier id = Identifier.of("henrysmod", "textures/cosmetic/" + it.tex() + ".png");
			c.drawTexture(RenderPipelines.GUI_TEXTURED, id, cx, cy - 30, 0f, 0f, 48, 48, 48, 48);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx, 0);
			c.getMatrices().scale(-1f, 1f);
			c.drawTexture(RenderPipelines.GUI_TEXTURED, id, 0, cy - 30, 0f, 0f, 48, 48, 48, 48);
			c.getMatrices().popMatrix();
		} else if (tab == 2) {
			if (it.id().equals("halo")) {
				Ui.rrad(c, cx - 30, cy - 10, 60, 20, 10, 0xFFFFE066);
				Ui.rrad(c, cx - 24, cy - 6, 48, 12, 6, 0xFF1E1C22);
			} else {
				Ui.rrad(c, cx - 26, cy, 52, 14, 3, 0xFFFFC21A);
				for (int k = 0; k < 5; k++) {
					int sx = cx - 24 + k * 12;
					for (int r = 0; r < 12; r++) c.fill(sx + r / 3, cy - r, sx + 8 - r / 3, cy - r + 1, 0xFFFFD84A);
				}
			}
		} else {
			int col = switch (it.id()) {
				case "fire" -> 0xFFFF9A2A;
				case "soul" -> 0xFF3FD8FF;
				case "magic" -> 0xFFB9A5FF;
				default -> 0xFFFFFFFF;
			};
			for (int k = 0; k < 10; k++) {
				double a = k * Math.PI / 5 + net.minecraft.util.Util.getMeasuringTimeMs() / 900.0;
				int x = cx + (int) (Math.cos(a) * 28), y = cy + (int) (Math.sin(a) * 14);
				Ui.rrad(c, x - 3, y - 3, 6, 6, 3, col);
			}
		}
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		int cxr = real(bx + bw / 2);
		float fake = cxr + Math.max(-160f, Math.min(160f, rot));
		InventoryScreen.drawEntity(c, real(bx), real(by + 10), real(bx + bw), real(by + bh - 20), Math.round(70 * s), 0.0625f,
			fake, (float) real(by + bh / 3), client.player);
	}
}
