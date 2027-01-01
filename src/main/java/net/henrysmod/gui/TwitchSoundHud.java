package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Twitch;
import net.henrysmod.TwitchSounds;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Util;

/** Kleine Karte oben in der Mitte: welcher Zuschauer gerade welchen Sound spielt. */
public final class TwitchSoundHud {
	private static final float TIME = 4.5f;

	private TwitchSoundHud() {
	}

	public static void render(DrawContext c) {
		float t = (Util.getMeasuringTimeMs() - TwitchSounds.at) / 1000f;
		if (t < 0 || t > TIME || !Config.get().sbTwShow || !TwitchSounds.on()) return;
		var tr = MinecraftClient.getInstance().textRenderer;
		String role = TwitchSounds.role < 0 ? "" : Twitch.ROLES[TwitchSounds.role], who = tr.trimToWidth(TwitchSounds.who, 130);
		String line = tr.trimToWidth(Lang.t("spielt") + " " + Lang.t(TwitchSounds.sound), 190);
		int rw = role.isEmpty() ? 0 : tr.getWidth(role) + 10, nw = tr.getWidth(who);
		int w = 50 + Math.max(Math.max(nw + (rw > 0 ? rw + 5 : 0), tr.getWidth(line)), 90) + 10, h = 40;
		float in = Math.min(1, t / 0.3f) * Math.min(1, (TIME - t) / 0.3f), e = 1 - (1 - in) * (1 - in);
		int x = (c.getScaledWindowWidth() - w) / 2, y = Math.round(-h - 12 + (h + 22) * e);
		Ui.shadow(c, x, y, w, h, 9, 0x907A4AE0);
		Ui.rgrad(c, x - 1, y - 1, w + 2, h + 2, 11, 0xFFB58CFF, 0xFF6A35D8);
		Ui.rgrad(c, x, y, w, h, 10, 0xF8302152, 0xF8170F2C);
		Ui.rgrad(c, x + 6, y + 6, 28, 28, 8, 0xFFA970FF, 0xFF6A35D8);
		for (int i = 0; i < 4; i++) {
			int b = 5 + (int) (14 * Math.abs(Math.sin(Util.getMeasuringTimeMs() / 130.0 + i * 1.3)));
			Ui.rrad(c, x + 11 + i * 5, y + 20 - b / 2, 3, b, 1, 0xFFFFFFFF);
		}
		c.drawTextWithShadow(tr, who, x + 42, y + 9, 0xFFFFFFFF);
		if (rw > 0) {
			int rx = x + 47 + nw;
			Ui.rrad(c, rx, y + 7, rw, 12, 6, Ui.alpha(Twitch.COLORS[TwitchSounds.role], 0x50));
			c.drawTextWithShadow(tr, role, rx + 5, y + 9, Twitch.COLORS[TwitchSounds.role]);
		}
		c.drawTextWithShadow(tr, line, x + 42, y + 23, 0xFFD9C8FF);
	}
}
