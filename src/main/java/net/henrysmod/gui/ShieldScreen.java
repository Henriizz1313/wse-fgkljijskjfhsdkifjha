package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Shields;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.entity.model.BipedEntityModel;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.List;

/** Schild-Designs: links die Auswahl nach Gruppen, rechts das Schild groß und dein Spieler, wie er damit blockt. */
public class ShieldScreen extends StudioScreen {
	private static final int COLS = 6, TW = 58, TH = 104, GAP = 5, GH = 266;
	private static int cat;
	private String status = "";
	private float scroll, anim, yaw = 24, grab;
	private int grabX;

	public ShieldScreen(Screen parent) {
		super("Schild-Designs", parent);
		pw = 662;
		ph = 376;
		tabPad = 14;
	}

	private float maxScroll(int n) {
		return Math.max(0, (n + COLS - 1) / COLS * (TH + GAP) - GAP - GH);
	}

	private List<String> shown = List.of();

	@Override
	protected void onScroll(double v) {
		scroll = Math.max(0, Math.min(maxScroll(shown.size()), scroll - (float) v * 55));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Schild-Designs");
		int x = px + 14, y = py + 42, gw = COLS * (TW + GAP) - GAP;
		tabs(c, x + 2, y, 18, Shields.CATS, cat, i -> {
			cat = i;
			scroll = anim = 0;
		});
		int gy = y + 27;
		shown = Shields.list(cat);
		anim = glide(anim, Math.min(scroll, maxScroll(shown.size())));
		boolean in = hit(x - 2, gy, gw + 4, GH);
		c.enableScissor(x - 4, gy - 3, x + gw + 4, gy + GH + 2);
		for (int i = 0; i < shown.size(); i++) {
			int bx = x + i % COLS * (TW + GAP), by = gy + i / COLS * (TH + GAP) - Math.round(anim);
			if (by + TH < gy || by > gy + GH) continue;
			card(c, shown.get(i), bx, by, in);
		}
		c.disableScissor();
		scrollbar(c, x + gw + 4, gy, GH, anim, maxScroll(shown.size()));
		if (cat == Shields.CATS.length - 1 && shown.size() <= COLS) {
			int dy = shown.isEmpty() ? gy : gy + TH + 10;
			Ui.softOutline(c, x, dy, gw, 62, Ui.alpha(cfg.accent(), 0x90));
			centeredFit(c, "Bilder einfach ins Fenster ziehen", x + gw / 2, dy + 14, gw - 20, 0xFFFFFFFF);
			centeredFit(c, "PNG oder JPG, am besten hochkant (12 zu 22)", x + gw / 2, dy + 28, gw - 20, 0xFF9C9CB0);
			centeredFit(c, status.isEmpty() ? "Rechtsklick auf ein eigenes Bild löscht es" : status, x + gw / 2, dy + 42, gw - 20, status.isEmpty() ? 0xFF9C9CB0 : 0xFF9CFFB0);
		}

		int rx = x + gw + 16, rw = px + pw - 14 - rx, sh = 154;
		stage(c, rx, y, rw, sh, "Sonnenuntergang am Meer", 0x50000010);
		int bw = 72, bh = 132, bx = rx + 14, by = y + 11;
		if (cfg.shStyle.isEmpty()) {
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(bx + bw / 2f - 40, by + bh / 2f - 40);
			c.getMatrices().scale(5, 5);
			c.drawItem(new ItemStack(Items.SHIELD), 0, 0);
			c.getMatrices().popMatrix();
		} else {
			Ui.shadow(c, bx, by + 2, bw, bh, 10, 0xB0000000);
			if (cfg.shGlow) Ui.shadow(c, bx, by, bw, bh, 16, Ui.alpha(cfg.accent(), 0xC0));
			face(c, cfg.shStyle, bx, by, bw, bh, true);
		}
		c.disableScissor();
		addQuiet(rx + 104, y, rw - 104, sh, () -> {
			dragId = "turn";
			grabX = mx;
			grab = yaw;
		});
		if ("turn".equals(dragId)) yaw = grab + (mx - grabX) * 1.4f;
		if (client.player == null) centeredFit(c, "In einer Welt siehst du hier deinen Spieler", rx + 104 + (rw - 112) / 2, y + sh / 2, rw - 116, 0xFFC8C8DC);

		int oy = y + sh + 9, half = (rw - 6) / 2;
		slider(c, "shrim", rx + 2, oy, rw - 4, "Metallrand", 0f, 1.5f, cfg.shRim, v -> cfg.shRim = Math.round(v * 10) / 10f, BaseScreen::pct);
		toggle(c, rx, oy + 25, half, 19, "Leuchtet im Dunkeln", cfg.shGlow, () -> cfg.shGlow = !cfg.shGlow);
		toggle(c, rx + half + 6, oy + 25, half, 19, "Ohne Glitzern", cfg.shNoGlint, () -> cfg.shNoGlint = !cfg.shNoGlint);
		toggle(c, rx, oy + 47, half, 19, "Auch innen", cfg.shInside, () -> cfg.shInside = !cfg.shInside);
		toggle(c, rx + half + 6, oy + 47, half, 19, "Andere Spieler auch", cfg.shOthers, () -> cfg.shOthers = !cfg.shOthers);
		int cy = oy + 69;
		if (Shields.hasStatus()) {
			toggle(c, rx, cy, rw, 19, "Rand in den Farben von Shield Status", cfg.shStatus, () -> cfg.shStatus = !cfg.shStatus);
			cy += 22;
		}
		ownColor(c, rx, cy, rw, cfg.shColor, v -> cfg.shColor = v);
		if (cfg.shColor == 0) btn(c, rx + rw - 118, cy + 23, 118, 18, cfg.shStyle.isEmpty() ? "Minecraft-Schild ist an" : "Minecraft-Schild", () -> {
			cfg.shStyle = "";
			Config.save();
		});
	}

	private void card(DrawContext c, String key, int x, int y, boolean in) {
		boolean on = key.equals(cfg.shStyle);
		if (on) Ui.shadow(c, x, y, TW, TH, 7, Ui.alpha(cfg.accent(), 0xA0));
		Ui.card(c, x, y, TW, TH, 8, on ? 1f : in ? hover(x, y, TW, TH) : 0);
		face(c, key, x + 6, y + 5, 46, 84, false);
		centeredFit(c, Shields.label(key), x + TW / 2, y + TH - 12, TW - 6, on ? 0xFFFFFFFF : 0xFFB4B4C6);
		if (Shields.moving(key)) {
			// kleines Abspiel-Zeichen: dieses Design bewegt sich
			Ui.dot(c, x + TW - 11, y + 11, 13, 0xB0000000);
			for (int i = 0; i < 4; i++) c.fill(x + TW - 13 + i, y + 7 + i, x + TW - 12 + i, y + 15 - i, 0xFFFFFFFF);
		}
		if (!in) return;
		addSelf(x, y, TW, TH, () -> {
			cfg.shStyle = key;
			Config.save();
		});
		if (key.startsWith("f:")) addR(x, y, TW, TH, () -> {
			Shields.delete(key);
			Config.save();
		});
	}

	/** Vorderseite des Schildes, solange sie gezeichnet wird ein ruhiger Platzhalter. */
	private void face(DrawContext c, String key, int x, int y, int w, int h, boolean big) {
		var id = Shields.preview(key, big);
		if (id == null) {
			Ui.rrad(c, x, y, w, h, 4, Ui.lerp(0xFF20202C, 0xFF343444, 0.5f + 0.5f * (float) Math.sin(Util.getMeasuringTimeMs() / 250.0)));
			return;
		}
		new Quads(c, id).rect(x, y, w, h, 0, 0, 1, 1, -1, -1).draw();
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		int rx = px + 14 + COLS * (TW + GAP) - GAP + 16, y = py + 42, right = px + pw - 14;
		c.enableScissor(real(rx), real(y), real(right), real(y + 154));
		figure(c, real(rx + 98), real(y), real(right), real(y + 154), 62 * s, yaw, 6, 1.0f, st -> {
			ItemStack shield = new ItemStack(Items.SHIELD);
			client.getItemModelManager().updateForLivingEntity(st.leftHandItemState, shield, ItemDisplayContext.THIRD_PERSON_LEFT_HAND, client.player);
			st.leftHandItem = shield;
			st.leftArmPose = BipedEntityModel.ArmPose.BLOCK;
			st.rightArmPose = BipedEntityModel.ArmPose.EMPTY;
			st.rightHandItemState.clear();
			st.capeVisible = false;
		});
		c.disableScissor();
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		String last = Shields.importFiles(paths);
		cat = Shields.CATS.length - 1;
		scroll = 0;
		if (last == null) {
			status = "Dieses Bild geht nicht (nur PNG, JPG, GIF, BMP)";
			return;
		}
		status = Shields.label(last) + " hinzugefügt";
		cfg.shStyle = last;
		Config.save();
	}
}
