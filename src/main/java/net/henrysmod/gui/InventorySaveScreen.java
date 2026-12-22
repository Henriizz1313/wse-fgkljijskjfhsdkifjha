package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.InvPreview;
import net.henrysmod.Snap;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.item.ItemStack;

import java.text.SimpleDateFormat;
import java.util.Date;

/** Inventory Save: links alle gespeicherten Inventare, rechts die große Vorschau mit Vergleich. */
public class InventorySaveScreen extends BaseScreen {
	private static final int LW = 246, CARD = 48, STEP = 53;
	private static final float BIG = 1.8f;
	private TextFieldWidget name;
	private float scroll, anim;
	/** Zweiter Klick löscht wirklich. */
	private int sure = -1;

	public InventorySaveScreen(Screen parent) {
		super("Inventory Save", parent);
		pw = 14 + LW + 14 + 342 + 14;
		ph = 378;
	}

	@Override
	protected void setup() {
		String old = name != null ? name.getText() : "";
		name = makeField(px + 14, py + 45, LW - 88, 19, "Name");
		name.setText(old);
	}

	private int listH() {
		return ph - 72 - 14;
	}

	private float maxScroll() {
		return Math.max(0, cfg.snaps.size() * STEP - 5 - listH());
	}

	@Override
	protected void onScroll(double v) {
		if (mx < px + 14 + LW + 8) scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) v * STEP));
	}

	private Snap active() {
		return cfg.activeSnap >= 0 && cfg.activeSnap < cfg.snaps.size() ? cfg.snaps.get(cfg.activeSnap) : null;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Inventory Save");
		name.render(c, mx, my, delta);
		primary(c, px + 14 + LW - 80, py + 44, 80, 21, "+ Speichern", () -> {
			if (client.player == null) return;
			String n = name.getText().trim();
			if (n.isEmpty()) n = "Inventar " + (cfg.snaps.size() + 1);
			cfg.snaps.add(Snap.fromPlayer(client.player.getInventory(), n));
			cfg.activeSnap = cfg.snaps.size() - 1;
			name.setText("");
			scroll = maxScroll();
			Config.save();
		});
		list(c, px + 14, py + 72);
		detail(c, px + 14 + LW + 14, py + 44, pw - LW - 42);
	}

	private void list(DrawContext c, int x, int y0) {
		int h = listH();
		scroll = Math.max(0, Math.min(maxScroll(), scroll));
		anim = glide(anim, scroll);
		if (cfg.snaps.isEmpty()) {
			Ui.card(c, x, y0, LW, 70, 10, 0f);
			centered(c, "Noch nichts gespeichert", x + LW / 2, y0 + 22, 0xFFFFFFFF);
			centeredFit(c, "Name eintippen und Speichern drücken", x + LW / 2, y0 + 38, LW - 16, 0xFF8888A0);
			return;
		}
		boolean inside = hit(x, y0, LW, h);
		c.enableScissor(x - 3, y0 - 2, x + LW + 3, y0 + h + 2);
		for (int i = 0; i < cfg.snaps.size(); i++) {
			int y = y0 + i * STEP - Math.round(anim);
			if (y + CARD < y0 || y > y0 + h) continue;
			Snap sn = cfg.snaps.get(i);
			boolean sel = i == cfg.activeSnap;
			if (sel) Ui.shadow(c, x, y, LW, CARD, 6, Ui.alpha(cfg.accent(), 0x90));
			Ui.card(c, x, y, LW, CARD, 10, sel ? 1f : inside ? hover(x, y, LW, CARD) : 0f);
			if (sel) Ui.rgrad(c, x + 5, y + 10, 3, CARD - 20, 1, cfg.accent(), Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.5f));
			String when = sn.layout.equals("grid") ? "InvSee" : sn.time > 0 ? new SimpleDateFormat("dd.MM. HH:mm").format(new Date(sn.time)) : "";
			int ww = textRenderer.getWidth(tx(when));
			text(c, when, x + LW - 9 - ww, y + 8, 0xFF8080A0);
			textFit(c, sn.name, x + 14, y + 8, LW - 34 - ww, 0xFFFFFFFF);
			// die ersten Items als kleine Reihe (Hotbar zuerst)
			int shown = 0, total = 0;
			for (int k = 0; k < sn.ids.size(); k++) {
				if (sn.ids.get(k) == null || sn.ids.get(k).isEmpty()) continue;
				total++;
				if (shown >= 10) continue;
				ItemStack st = sn.stack(k);
				int ix = x + 13 + shown * 19;
				Ui.rrad(c, ix, y + 23, 18, 18, 4, 0x70000000);
				c.drawItem(st, ix + 1, y + 24);
				shown++;
			}
			if (total > shown) text(c, "+" + (total - shown), x + 13 + shown * 19 + 4, y + 28, 0xFF9A9AAE);
			if (inside) {
				final int f = i;
				addSelf(x, Math.max(y, y0), LW, CARD, () -> {
					cfg.activeSnap = f;
					sure = -1;
					Config.save();
				});
			}
		}
		c.disableScissor();
		scrollbar(c, x + LW + 4, y0, h, anim, maxScroll());
	}

	private void detail(DrawContext c, int x, int y, int w) {
		Snap sn = active();
		int ph0 = 242;
		Ui.card(c, x, y, w, ph0, 12, 0f);
		Ui.glowDot(c, x + w / 2, y + ph0 / 2, 420, Ui.alpha(cfg.accent(), 0x26));
		if (sn == null) {
			centered(c, "Wähle links ein Inventar aus", x + w / 2, y + ph0 / 2 - 4, 0xFF9A9AAE);
		} else {
			int[] full = InvPreview.size(sn, 1f);
			float k = Math.min(BIG, Math.min((w - 14f) / full[0], (ph0 - 14f) / full[1]));
			int[] sz = InvPreview.size(sn, k);
			int ix = x + (w - sz[0]) / 2, iy = y + (ph0 - sz[1]) / 2;
			InvPreview.draw(c, textRenderer, sn, ix, iy, k, own());
			ItemStack st = InvPreview.at(sn, (mx - ix) / k, (my - iy) / k);
			if (!st.isEmpty()) tooltipStack = st;
		}
		int b = (w - 12) / 3, y1 = y + ph0 + 8;
		btn(c, x, y1, b, 20, "Umbenennen", () -> {
			String n = name.getText().trim();
			if (sn == null || n.isEmpty()) return;
			sn.name = n;
			name.setText("");
			Config.save();
		});
		btn(c, x + b + 6, y1, b, 20, "Überschreiben", () -> {
			if (sn == null || client.player == null || sn.layout.equals("grid")) return;
			cfg.snaps.set(cfg.activeSnap, Snap.fromPlayer(client.player.getInventory(), sn.name));
			Config.save();
		});
		final int act = cfg.activeSnap;
		if (sn != null && sure == act) primary(c, x + 2 * b + 12, y1, b, 20, "Wirklich löschen?", 0xFFE0364A, () -> {
			cfg.snaps.remove(act);
			cfg.activeSnap = Math.min(act, cfg.snaps.size() - 1);
			sure = -1;
			Config.save();
		});
		else btn(c, x + 2 * b + 12, y1, b, 20, "Löschen", () -> sure = act);
		int hw = (w - 6) / 2;
		toggle(c, x, y1 + 26, hw, 20, "Neben dem Inventar zeigen", cfg.showPreview, () -> cfg.showPreview = !cfg.showPreview);
		toggle(c, x + hw + 6, y1 + 26, hw, 20, "Fehlende Items markieren", cfg.pvCompare, () -> cfg.pvCompare = !cfg.pvCompare);
		slider(c, "pv", x + 4, y1 + 53, w - 8, "Größe neben dem Inventar", 0.4f, 2.5f, cfg.previewScale, v -> cfg.previewScale = v, Screens::pctF);
	}

	private net.minecraft.entity.player.PlayerInventory own() {
		return cfg.pvCompare && client.player != null ? client.player.getInventory() : null;
	}
}
