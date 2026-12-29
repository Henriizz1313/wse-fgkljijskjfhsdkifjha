package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.henrysmod.Messages;
import net.henrysmod.PhoneSound;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.util.ArrayList;
import java.util.List;

/** App „Nachrichten“: alle Gespräche und die Einstellungen für Ton und Platz der Benachrichtigung. */
public class MessagesScreen extends BaseScreen {
	private boolean set;
	private float scroll;
	private int target;

	public MessagesScreen(Screen parent) {
		super("Nachrichten", parent);
		pw = 224;
		ph = cfg.phone ? 404 : 330;
		set = Messages.CHATS.isEmpty();
	}

	@Override
	protected void onScroll(double v) {
		target -= (int) Math.round(v * 34);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Nachrichten");
		tabPad = 26;
		String[] n = {"Chats", "Einstellungen"};
		int tw = 0;
		for (String s : n) tw += textRenderer.getWidth(tx(s)) + tabPad;
		tabs(c, px + (pw - tw) / 2, py + 42, 18, n, set ? 1 : 0, i -> set = i == 1);
		if (set) settings(c, px + 14, py + 74, pw - 28);
		else chats(c, px + 12, py + 70, pw - 24, ph - 78);
	}

	private void chats(DrawContext c, int x, int y0, int w, int h) {
		List<String> names = new ArrayList<>(Messages.CHATS.keySet());
		java.util.Collections.reverse(names);
		if (names.isEmpty()) {
			centeredFit(c, "Noch keine Nachrichten.", px + pw / 2, y0 + 40, w, 0xFFD0D0DC);
			centeredFit(c, "Schreibt dir jemand mit /msg, steht es hier.", px + pw / 2, y0 + 54, w, 0xFF9C9CB0);
		}
		int max = Math.max(0, names.size() * 38 - h);
		target = Math.max(0, Math.min(max, target));
		scroll = glide(scroll, target);
		c.enableScissor(px + 2, y0 - 2, px + pw - 2, y0 + h);
		for (int i = 0; i < names.size(); i++) {
			String n = names.get(i);
			int y = y0 + i * 38 - Math.round(scroll);
			if (y + 38 < y0 || y > y0 + h) continue;
			List<Messages.Line> l = Messages.CHATS.get(n);
			Messages.Line last = l.get(l.size() - 1);
			Ui.card(c, x, y, w, 34, 10, hover(x, y, w, 34));
			Messages.head(c, n, x + 8, y + 7, 20);
			c.drawTextWithShadow(textRenderer, n, x + 35, y + 7, 0xFFFFFFFF);
			c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(last.text(), w - 70), x + 35, y + 19, 0xFFA8A8BC);
			c.drawTextWithShadow(textRenderer, last.time(), x + w - 8 - textRenderer.getWidth(last.time()), y + 7, 0xFF8C8CA0);
			int u = Messages.UNREAD.getOrDefault(n, 0);
			if (u > 0) {
				Ui.dot(c, x + w - 15, y + 23, 13, 0xFF34C759);
				c.drawCenteredTextWithShadow(textRenderer, String.valueOf(Math.min(9, u)), x + w - 15, y + 19, 0xFFFFFFFF);
			}
			int vy = Math.max(y, y0), vh = Math.min(y + 34, y0 + h) - vy;
			if (vh > 0) addSelf(x, vy, w, vh, () -> client.setScreen(new MsgChatScreen(this, n)));
		}
		c.disableScissor();
	}

	private void settings(DrawContext c, int x, int y, int w) {
		text(c, "Benachrichtigungston", x, y, 0xFFFFFFFF);
		int bw = (w - 8) / 3;
		for (int i = 0; i < PhoneSound.TONES.length; i++) {
			int k = i, bx = x + i % 3 * (bw + 4), by = y + 13 + i / 3 * 21;
			boolean sel = Math.floorMod(cfg.msgTone, PhoneSound.TONES.length) == i;
			Ui.card(c, bx, by, bw, 18, 8, sel ? 1 : hover(bx, by, bw, 18));
			centeredFit(c, PhoneSound.TONES[i][1], bx + bw / 2, by + 5, bw - 6, sel ? 0xFFFFFFFF : 0xFFC8C8D6);
			addQuiet(bx, by, bw, 18, () -> {
				cfg.msgTone = k;
				Config.save();
				PhoneSound.tone();
			});
		}
		y += 104;
		slider(c, "mv", x, y, w, "Lautstärke", 0, 1, cfg.msgVolume, v -> cfg.msgVolume = v, BaseScreen::pct);
		slider(c, "mt", x, y + 27, w, "Wie lange zu sehen", 2, 20, cfg.msgTime, v -> cfg.msgTime = v, v -> Math.round(v) + " s");
		text(c, "Wo aufploppen", x, y + 59, 0xFFFFFFFF);
		if (cfg.phone) textFit(c, "Im Handy-Modus immer oben, wie auf dem Handy.", x, y + 72, w, 0xFFA0A0B4);
		else {
			tabPad = 22;
			tabs(c, x + w - textRenderer.getWidth(tx("Links")) - textRenderer.getWidth(tx("Rechts")) - 44, y + 55, 17, new String[]{"Links", "Rechts"}, cfg.msgSide, i -> {
				cfg.msgSide = i;
				Config.save();
			});
		}
		btn(c, x, y + 88, w, 19, "Ausprobieren", () -> Messages.incoming("Henriizz", net.henrysmod.Lang.t("Hey, kommst du auf den Server?")));
		if (HenrysMod.msgKey.isUnbound()) textFit(c, "Antworten: auf die Nachricht klicken.", x, y + 114, w, 0xFFA0A0B4);
		else textFit(c, net.henrysmod.Lang.t("Antworten: anklicken oder Taste") + " " + HenrysMod.msgKey.getBoundKeyLocalizedText().getString(), x, y + 114, w, 0xFFA0A0B4);
	}
}
