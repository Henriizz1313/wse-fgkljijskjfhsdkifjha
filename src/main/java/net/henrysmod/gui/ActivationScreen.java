package net.henrysmod.gui;

import net.henrysmod.Backup;
import net.henrysmod.Lang;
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
		if (msg.isEmpty() && License.blocked()) {
			msg = "Dein Key wurde deaktiviert.";
			msgCol = 0xFFFF7070;
		}
	}

	private void tryActivate() {
		if (Backup.busy()) return;
		boolean fresh = License.fresh();
		String k = input.getText().trim();
		if (k.isEmpty()) {
			msg = "Bitte zuerst einen Key einfügen.";
			msgCol = 0xFFFF7070;
		} else if (License.activate(k)) {
			// erster Key in diesem Launcher: den letzten Stand aus dem alten Launcher holen
			var saved = fresh ? Backup.list() : java.util.List.<Backup.Saved>of();
			if (saved.isEmpty()) {
				client.setScreen(MenuScreen.root());
				return;
			}
			msg = Lang.t("Aktiviert! Deine Einstellungen werden geholt von:") + " " + Backup.launcher(saved.get(0).from());
			msgCol = 0xFF9CFFB0;
			Backup.restore(saved.get(0), true, true, ok -> {
				if (client.currentScreen == this) client.setScreen(MenuScreen.root());
			});
		} else if (License.blocked(k)) {
			msg = "Dieser Key wurde deaktiviert.";
			msgCol = 0xFFFF7070;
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
		if (!msg.isEmpty()) textFit(c, msg, px + 20, py + 156, pw - 40, msgCol);
		if (Backup.busy()) textFit(c, Backup.progress(), px + 20, py + 172, pw - 40, 0xFF9C9CB0);
	}
}
