package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

public class InvSeeScreen extends BaseScreen {
	private TextFieldWidget name;

	public InvSeeScreen(Screen parent) {
		super("InvSee Summary", parent);
		ph = 250;
	}

	@Override
	protected void setup() {
		String old = name != null ? name.getText() : cfg.lastInvSee;
		name = makeField(px + 30, py + 66, pw - 60, 20, "Spielername");
		name.setText(old == null ? "" : old);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "InvSee Summary");
		text(c, "Name eingeben, dann wird /invsee <Name> gesendet", px + 20, py + 38, 0xFFAAAAB8);
		name.render(c, mx, my, delta);
		btn(c, px + pw / 2 - 70, py + 94, 140, 22, "Inventar öffnen", this::send);

		text(c, "Das Inventar wird als Vorschau gespeichert und erscheint neben deinem eigenen Inventar.", px + 20, py + 128, 0xFF9999AA);
		String active = cfg.activeSnap >= 0 && cfg.activeSnap < cfg.snaps.size() ? cfg.snaps.get(cfg.activeSnap).name : "keine";
		text(c, "Aktive Vorschau: " + active, px + 20, py + 144, cfg.accent());
		toggle(c, px + 20, py + 164, 200, 20, "Vorschau anzeigen", cfg.showPreview, () -> cfg.showPreview = !cfg.showPreview);
		slider(c, "pv", px + 240, py + 162, 200, "Vorschau-Größe", 0.4f, 2.5f, cfg.previewScale, v -> cfg.previewScale = v, Screens::pctF);
		text(c, "Tipp: Im Inventar die Größe mit dem Mausrad über der Vorschau ändern.", px + 20, py + 200, 0xFF777788);
	}

	private void send() {
		String n = name.getText().trim();
		if (n.isEmpty() || client.player == null) return;
		cfg.lastInvSee = n;
		Config.save();
		HenrysMod.pendingInvSee = n;
		HenrysMod.pendingMs = Util.getMeasuringTimeMs();
		client.setScreen(null);
		client.player.networkHandler.sendChatCommand("invsee " + n);
	}
}
