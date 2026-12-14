package net.henrysmod.gui;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

public class InvSeeScreen extends BaseScreen {
	private TextFieldWidget name;

	public InvSeeScreen(Screen parent) {
		super("InvSee Summary", parent);
		ph = 170;
	}

	@Override
	protected void setup() {
		String old = name != null ? name.getText() : cfg.lastInvSee;
		name = makeField(px + 30, py + 70, pw - 60, 20, "Spielername");
		name.setText(old == null ? "" : old);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "InvSee Summary");
		text(c, "Gib einen Namen ein, dann wird /invsee <Name> gesendet", px + 20, py + 38, 0xFFAAAAB8);
		name.render(c, mx, my, delta);
		btn(c, px + pw / 2 - 70, py + 112, 140, 22, "Inventar öffnen", this::send);
	}

	private void send() {
		String n = name.getText().trim();
		if (n.isEmpty() || client.player == null) return;
		cfg.lastInvSee = n;
		net.henrysmod.Config.save();
		client.setScreen(null);
		client.player.networkHandler.sendChatCommand("invsee " + n);
	}
}
