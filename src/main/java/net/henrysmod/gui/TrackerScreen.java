package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.henrysmod.InvPreview;
import net.henrysmod.Tracker;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

public class TrackerScreen extends BaseScreen {
	private TextFieldWidget name;

	public TrackerScreen(Screen parent) {
		super("Player Tracker", parent);
		ph = 330;
	}

	@Override
	protected void setup() {
		String old = name != null ? name.getText() : cfg.trackerName;
		name = makeField(px + 20, py + 40, 220, 20, "Spielername");
		name.setText(old == null ? "" : old);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Player Tracker");
		name.render(c, mx, my, delta);
		btn(c, px + 250, py + 40, 90, 20, "Stats laden", () -> {
			String n = name.getText().trim();
			if (n.isEmpty() || client.player == null) return;
			cfg.trackerName = n;
			Config.save();
			Tracker.startStats();
			client.player.networkHandler.sendChatCommand("stats " + n);
		});
		btn(c, px + 346, py + 40, 94, 20, "EC ansehen", () -> {
			String n = name.getText().trim();
			if (n.isEmpty() || client.player == null) return;
			cfg.trackerName = n;
			Config.save();
			HenrysMod.pendingKind = "ec";
			HenrysMod.pendingInvSee = n;
			HenrysMod.pendingMs = Util.getMeasuringTimeMs();
			client.setScreen(null);
			client.player.networkHandler.sendChatCommand("ecsee " + n);
		});

		Ui.rr(c, px + 14, py + 72, 232, 244, 0xAA10101A);
		text(c, "Stats (Antwort von /stats)", px + 20, py + 78, 0xFFAAAAB8);
		int y = py + 94;
		if (Tracker.lines.isEmpty()) text(c, "Noch keine Stats geladen.", px + 20, y, 0xFF777788);
		for (int i = 0; i < Tracker.lines.size() && i < 19; i++) {
			String l = Tracker.lines.get(i);
			while (textRenderer.getWidth(l) > 216 && l.length() > 3) l = l.substring(0, l.length() - 2);
			text(c, l, px + 20, y, 0xFFFFFFFF);
			y += 11;
		}

		text(c, Tracker.ec != null ? "Enderchest von " + Tracker.ecName : "Enderchest-Vorschau", px + 256, py + 78, 0xFFAAAAB8);
		if (Tracker.ec != null) InvPreview.draw(c, textRenderer, Tracker.ec, px + 256, py + 96, 1.0f);
		else text(c, "Klicke 'EC ansehen' (/ecsee Name).", px + 256, py + 96, 0xFF777788);
	}
}
