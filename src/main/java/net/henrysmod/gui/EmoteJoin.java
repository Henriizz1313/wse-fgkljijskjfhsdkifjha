package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Emotes;
import net.henrysmod.HenrysMod;
import net.henrysmod.Lang;
import net.henrysmod.License;
import net.henrysmod.Online;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Unten in der Mitte: „Drücke N zum Mitmachen“, wenn jemand neben dir auf einen Partner fürs Emote wartet. */
public final class EmoteJoin {
	private static AbstractClientPlayerEntity who;
	private static String title = "", line = "";
	private static boolean key;
	private static float show;
	private static long last;

	private EmoteJoin() {
	}

	public static void tick(MinecraftClient mc) {
		boolean press = false;
		while (HenrysMod.joinKey.wasPressed()) press = true;
		who = mc.player == null || mc.world == null || !License.ok() ? null : Emotes.inviter();
		if (who != null && press && mc.currentScreen == null) {
			Emotes.join(who);
			who = null;
		}
	}

	private static Text tx(String s) {
		return BaseScreen.styled(s, Config.get().font);
	}

	public static void render(DrawContext c) {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (now - last) / 1000f);
		last = now;
		if (mc.player == null || mc.world == null) {
			show = 0;
			return;
		}
		Emotes.Emote wait = Emotes.waiting();
		Online.Emo o = who == null ? null : Online.emote(who);
		Emotes.Emote e = o == null ? null : Emotes.find(o.id());
		boolean on = mc.currentScreen == null && (wait != null || e != null);
		if (on) {
			key = wait == null;
			title = Lang.t(key ? "zum Mitmachen" : "Warte auf einen Partner");
			line = key ? Lang.t(e.name()) + " " + Lang.t("mit") + " " + who.getGameProfile().name() : Lang.t(wait.name()) + " · " + Lang.t("wer die Mod hat, kann mitmachen");
		}
		show += ((on ? 1 : 0) - show) * (1 - (float) Math.exp(-dt * 14));
		if (show < 0.03f) return;
		var f = mc.textRenderer;
		int acc = Config.get().accent(), al = Math.round(255 * show);
		Text a = tx(key ? Lang.t("Drücke") : title), k = tx(HenrysMod.joinKey.getBoundKeyLocalizedText().getString()), b = tx(title), l = tx(line);
		int kw = Math.max(16, f.getWidth(k) + 10), top = key ? f.getWidth(a) + 6 + kw + 6 + f.getWidth(b) : f.getWidth(a) + 14;
		int w = Math.round(Math.max(top, f.getWidth(l) * .8f)) + 24, h = 33, x = (c.getScaledWindowWidth() - w) / 2, y = c.getScaledWindowHeight() - 102 + Math.round(8 * (1 - show));
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 10, Ui.alpha(acc, Math.round(0xB0 * show)));
		Ui.rrad(c, x, y, w, h, 9, Ui.alpha(0x10101A, Math.round(0xE8 * show)));
		int tx = x + (w - top) / 2, white = Ui.alpha(0xFFFFFF, al);
		c.drawTextWithShadow(f, a, tx, y + 8, white);
		if (key) {
			tx += f.getWidth(a) + 6;
			// Taste, die leicht pulsiert
			float p = 0.5f + 0.5f * (float) Math.sin(now / 260.0);
			Ui.rrad(c, tx, y + 4, kw, 16, 4, Ui.alpha(Ui.lerp(acc, 0xFFFFFFFF, 0.25f * p), al));
			Ui.rrad(c, tx + 1, y + 5, kw - 2, 13, 3, Ui.alpha(Ui.lerp(0xFF1C1C28, acc, 0.35f + 0.25f * p), al));
			c.drawCenteredTextWithShadow(f, k, tx + kw / 2, y + 8, white);
			c.drawTextWithShadow(f, b, tx + kw + 6, y + 8, white);
		} else c.drawTextWithShadow(f, tx(".".repeat(1 + (int) (now / 450 % 3))), tx + f.getWidth(a) + 1, y + 8, white);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w / 2f, y + 22);
		c.getMatrices().scale(.8f, .8f);
		c.drawCenteredTextWithShadow(f, l, 0, 0, Ui.alpha(0xB9B9CC, al));
		c.getMatrices().popMatrix();
	}
}
