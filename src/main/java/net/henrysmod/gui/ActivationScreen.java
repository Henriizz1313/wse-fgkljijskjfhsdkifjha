package net.henrysmod.gui;

import net.henrysmod.License;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

/** Wird statt des Menüs gezeigt, solange die Mod nicht aktiviert ist. */
public class ActivationScreen extends BaseScreen {
	private TextFieldWidget input;
	private String msg = "";
	private int msgCol = 0xFFAAAAB8;

	public ActivationScreen(Screen parent) {
		super("Aktivierung", parent);
		pw = 420;
		ph = 200;
	}

	@Override
	protected void setup() {
		input = makeField(px + 20, py + 92, pw - 40, 20, "HZ-...");
		input.setMaxLength(200);
	}

	private void tryActivate() {
		String k = input.getText().trim();
		if (k.isEmpty()) {
			msg = "Bitte zuerst einen Key einfügen.";
			msgCol = 0xFFFF7070;
		} else if (License.activate(k)) {
			client.setScreen(new MenuScreen());
		} else {
			msg = "Ungültiger Key für den Account " + License.accountName() + ".";
			msgCol = 0xFFFF7070;
		}
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Henriizz Mod aktivieren");
		text(c, "Gib deinen Aktivierungs-Key ein, um die Mod zu benutzen.", px + 20, py + 44, 0xFFDDDDE6);
		text(c, "Der Key gilt nur für den Account: " + License.accountName(), px + 20, py + 60, 0xFFAAAAB8);
		text(c, "Pro Account nur einmal nötig – auch nach einem Account-Wechsel.", px + 20, py + 74, 0xFF777788);
		btn(c, px + 20, py + 122, 120, 22, "Einfügen", () -> input.setText(client.keyboard.getClipboard().trim()));
		btn(c, px + pw - 160, py + 122, 140, 22, "Aktivieren", this::tryActivate);
		if (!msg.isEmpty()) text(c, msg, px + 20, py + 156, msgCol);
	}
}
