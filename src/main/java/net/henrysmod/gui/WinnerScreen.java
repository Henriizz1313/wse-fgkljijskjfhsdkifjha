package net.henrysmod.gui;

import net.henrysmod.Giveaway;
import net.henrysmod.Skins;
import net.henrysmod.SoundMixer;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Auslosung: Die Köpfe rollen durch, danach steht der Gewinner als 3D-Figur im Scheinwerferlicht. */
public class WinnerScreen extends BaseScreen {
	private static final int N = 70, CW = 76, STEP = 82, DURATION = 7000, WAIT = 650, GOLD = 0xFFFFD24A;
	private final List<String> cards = new ArrayList<>();
	private final String winner;
	private final int winIdx = N - 8, total;
	/** Chance des Gewinners in Prozent. */
	private final double chance;
	/** Warum die Chance anders ist, schon beim Auslosen festgehalten. */
	private final String why;
	private final float stop;
	private long start, copied;
	private int lastIdx = -1;
	private boolean finished;

	public WinnerScreen(List<String> names, Screen parent) {
		super("Giveaway", parent);
		pw = 520;
		ph = 306;
		Random r = new Random();
		// Twitch-Glück: wer 3x Glück hat, liegt dreimal im Topf
		double sum = 0;
		for (String n : names) sum += Giveaway.luck(n);
		pot = sum;
		winner = draw(names, r);
		int role = net.henrysmod.Twitch.role(winner);
		boolean again = Giveaway.recent(winner);
		why = role < 0 && !again ? "" : " (" + (role < 0 ? "" : net.henrysmod.Twitch.ROLES[role] + " ") + (again ? "schon gewonnen " : "") + net.henrysmod.Twitch.times(Giveaway.luck(winner)) + ")";
		chance = Giveaway.luck(winner) / sum * 100;
		total = names.size();
		stop = (r.nextFloat() - 0.5f) * CW * 0.6f;
		for (int i = 0; i < N; i++) cards.add(draw(names, r));
		cards.set(winIdx, winner);
	}

	private final double pot;

	public String winner() {
		return winner;
	}

	private String draw(List<String> names, Random r) {
		double t = r.nextDouble() * pot;
		for (String n : names) if ((t -= Giveaway.luck(n)) < 0) return n;
		return names.get(names.size() - 1);
	}

	@Override
	protected void setup() {
		if (start == 0) start = Util.getMeasuringTimeMs();
	}

	/** Sekunden, seit die Gewinner-Bühne zu sehen ist (negativ = es rollt noch). */
	private float age() {
		return (Util.getMeasuringTimeMs() - start - DURATION - WAIT) / 1000f;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Themes.Theme th = Themes.get(cfg.theme);
		header(c, age() > 0 ? "Gewinner" : "Wer gewinnt?");
		if (age() > 0) won(c, th, age());
		else roll(c, th);
	}

	private void roll(DrawContext c, Themes.Theme th) {
		int sx = px + 14, sw = pw - 28, sy = py + 86, sh = 116, mid = sx + sw / 2;
		float t = Math.min(1f, (Util.getMeasuringTimeMs() - start) / (float) DURATION);
		float ease = 1f - (float) Math.pow(1f - t, 4);
		float offset = (winIdx * STEP + CW / 2f + stop - sw / 2f) * ease;
		int curIdx = (int) ((offset + sw / 2f) / STEP);
		if (curIdx != lastIdx) {
			lastIdx = curIdx;
			if (t < 1f) SoundMixer.playVanilla("block.note_block.hat", 0.8f + ease * 1.1f, 0.7f);
		}
		if (t >= 1f && !finished) {
			finished = true;
			SoundMixer.playVanilla("entity.chicken.egg", 1.35f, 0.75f);
			SoundMixer.playVanilla("ui.toast.challenge_complete", 1.15f, 0.45f);
		}
		ItemStack prize = Giveaway.prize();
		String line = total + (total == 1 ? " Teilnehmer" : " Teilnehmer") + (prize.isEmpty() ? "" : "  ·  Preis: " + prize.getName().getString());
		centeredFit(c, line, px + pw / 2, py + 52, pw - 40, 0xFFBFC0D0);
		Ui.glowDot(c, mid, sy + sh / 2, 280, Ui.alpha(th.accent(), 0x60));
		Ui.card(c, sx, sy - 10, sw, sh + 20, 12, 0f);
		int first = Math.max(0, (int) (offset / STEP) - 1), last = Math.min(N - 1, (int) ((offset + sw) / STEP) + 1);
		c.enableScissor(sx + 2, sy - 8, sx + sw - 2, sy + sh + 8);
		for (int i = first; i <= last; i++) {
			float x = sx + i * STEP - offset, d = Math.abs(x + CW / 2f - mid) / (sw / 2f);
			boolean win = finished && i == winIdx;
			// zur Mitte hin größer und heller
			float k = Math.max(0.72f, 1.06f - 0.34f * d) * (win ? 1.05f + 0.03f * (float) Math.sin(Util.getMeasuringTimeMs() / 90.0) : 1f);
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + CW / 2f, sy + sh / 2f);
			c.getMatrices().scale(k, k);
			if (win) Ui.shadow(c, -CW / 2, -48, CW, 96, 14, Ui.alpha(GOLD, 0xC0));
			Ui.card(c, -CW / 2, -48, CW, 96, 11, Math.max(0f, 1 - d * 5));
			Skins.head(c, cards.get(i), -23, -37, 46);
			String nm = cards.get(i);
			float ts = Math.min(1f, (CW - 10f) / textRenderer.getWidth(nm));
			c.getMatrices().translate(0, 24);
			c.getMatrices().scale(ts, ts);
			c.drawCenteredTextWithShadow(textRenderer, nm, 0, 0, win ? GOLD : 0xFFFFFFFF);
			c.getMatrices().popMatrix();
			if (d > 0.45f) {
				int a = Math.round(0xC0 * Math.min(1f, (d - 0.45f) / 0.55f));
				c.fill(Math.round(x) - 3, sy - 8, Math.round(x) + STEP - 3, sy + sh + 8, Ui.alpha(0xFF101018, a));
			}
		}
		c.disableScissor();
		// Zeiger in der Mitte
		Ui.shadow(c, mid - 1, sy - 8, 2, sh + 16, 6, Ui.alpha(th.accent(), 0xA0));
		Ui.rgrad(c, mid - 1, sy - 12, 2, sh + 24, 1, th.accent(), th.accent2());
		for (int k = 0; k < 6; k++) {
			c.fill(mid - 6 + k, sy - 14 + k, mid + 6 - k, sy - 13 + k, th.accent());
			c.fill(mid - 6 + k, sy + sh + 13 - k, mid + 6 - k, sy + sh + 14 - k, th.accent2());
		}
		if (curIdx >= 0 && curIdx < N) bigCentered(c, cards.get(curIdx), px + pw / 2, py + 232, 1.8f, finished ? GOLD : 0xFFFFFFFF);
		if (t < 0.9f) btn(c, px + pw / 2 - 60, py + ph - 32, 120, 20, "Überspringen", () -> start = Util.getMeasuringTimeMs() - (long) (DURATION * 0.97f));
	}

	private int feet() {
		return py + ph - 46;
	}

	private void won(DrawContext c, Themes.Theme th, float age) {
		int sx = px + 14, sy = py + 44, sw = 220, sh = ph - 58;
		Ui.card(c, sx, sy, sw, sh, 12, 0f);
		WinScene.back(c, sx + 2, sy + 2, sw - 4, sh - 4, feet(), th.accent(), th.accent2());
		int x = px + 250, w = pw - 264, cx = x + w / 2;
		float q = Math.min(1f, age / 0.45f) - 1, k = 1 + 2.7f * q * q * q + 1.7f * q * q;
		Ui.glowDot(c, cx, py + 66, 200, Ui.alpha(GOLD, 0x40));
		bigCentered(c, "GEWINNER", cx, py + 52, 2.5f * Math.max(0.01f, k), Ui.lerp(GOLD, 0xFFFFFFFF, 0.35f + 0.35f * (float) Math.sin(age * 3)));
		Ui.hline(c, x, py + 78, w, GOLD, th.accent(), 0xE0);
		bigCentered(c, winner, cx, py + 90, Math.min(1.9f, (w - 10f) / textRenderer.getWidth(winner)), 0xFFFFFFFF);
		ItemStack prize = Giveaway.prize();
		panel(c, x, py + 118, w, 62, null);
		if (prize.isEmpty()) centered(c, "Probe-Auslosung", cx, py + 145, 0xFFA6A6B8);
		else {
			Ui.glowDot(c, x + 34, py + 149, 64, Ui.alpha(th.accent(), 0x80));
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(x + 34, py + 149 + (float) Math.sin(age * 2.4) * 2);
			c.getMatrices().scale(2.5f, 2.5f);
			c.drawItem(prize, -8, -8);
			c.drawStackOverlay(textRenderer, prize, -8, -8);
			c.getMatrices().popMatrix();
			if (hit(x + 14, py + 129, 40, 40)) tooltipStack = prize;
			text(c, "gewinnt", x + 66, py + 133, 0xFFA6A6B8);
			textFit(c, (prize.getCount() > 1 ? prize.getCount() + "x " : "") + prize.getName().getString(), x + 66, py + 146, w - 76, 0xFFFFFFFF);
			textFit(c, "Chance: " + String.format(java.util.Locale.GERMANY, "%.1f", chance) + " %" + why, x + 66, py + 159, w - 76, 0xFF8C8CA0);
		}
		boolean ok = Util.getMeasuringTimeMs() - copied < 1800;
		primary(c, x, py + 194, w, 26, ok ? "Kopiert: /tpa " + winner : "Spielername kopieren", ok ? 0xFF2FA85A : Ui.lerp(cfg.accent(), 0xFF000000, 0.12f), () -> {
			client.keyboard.setClipboard("/tpa " + winner);
			copied = Util.getMeasuringTimeMs();
		});
		btn(c, x, py + 230, w, 22, "Schließen", this::close);
		centeredFit(c, "Kopiert \"/tpa " + winner + "\" – im Chat mit Strg+V einfügen.", cx, py + 264, w, 0xFF8C8CA0);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		float age = age();
		if (age <= 0) return;
		int sx = px + 16, sw = 216, size = Math.round(84 * s), half = Math.round(size * 1.45f), mid = real(feet()) - Math.round(size * 0.93f);
		WinScene.figure(c, winner, real(sx), mid - half, real(sx + sw), mid + half, size, age * 48f + 20, -9);
		c.getMatrices().pushMatrix();
		c.getMatrices().scale(s, s);
		WinScene.front(c, sx, py + 46, sw, ph - 62, age);
		c.getMatrices().popMatrix();
	}
}
