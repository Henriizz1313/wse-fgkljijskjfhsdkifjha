package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Roulette-Fenster, in dem der Gewinner ausgelost wird. */
public class WinnerScreen extends BaseScreen {
	private static final int N = 70, CW = 70, STEP = 74, DURATION = 7000;
	private final List<String> cards = new ArrayList<>();
	private final String winner;
	private final int winIdx = N - 8;
	private long start;
	private int lastIdx = -1;
	private boolean finished;

	public WinnerScreen(List<String> names, net.minecraft.client.gui.screen.Screen parent) {
		super("Giveaway", parent);
		ph = 250;
		Random r = new Random();
		winner = names.get(r.nextInt(names.size()));
		for (int i = 0; i < N; i++) cards.add(names.get(r.nextInt(names.size())));
		cards.set(winIdx, winner);
	}

	@Override
	protected void setup() {
		if (start == 0) start = Util.getMeasuringTimeMs();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Themes.Theme th = Themes.get(cfg.theme);
		bigCentered(c, "Giveaway – Gewinner wird ausgelost", px + pw / 2, py + 14, 1.4f, 0xFFFFFFFF);
		int sx = px + 20, sw = pw - 40, sy = py + 56, sh = 92;
		Ui.rr(c, sx - 2, sy - 8, sw + 4, sh + 16, Ui.alpha(th.accent(), 0x33));

		float t = Math.min(1f, (Util.getMeasuringTimeMs() - start) / (float) DURATION);
		float ease = 1f - (float) Math.pow(1f - t, 4);
		float target = winIdx * STEP + CW / 2f - sw / 2f;
		float offset = target * ease;

		int curIdx = (int) ((offset + sw / 2f) / STEP);
		if (curIdx != lastIdx) {
			lastIdx = curIdx;
			if (t < 1f) SoundMixer.playVanilla("block.note_block.hat", 0.8f + ease * 1.1f, 0.7f);
		}
		if (t >= 1f && !finished) {
			finished = true;
			// kleiner, leiser "Blub" beim Aufploppen des Gewinners
			SoundMixer.playVanilla("block.bubble_column.bubble_pop", 1.15f, 0.6f);
			SoundMixer.playVanilla("entity.item.pickup", 1.7f, 0.2f);
		}

		int first = Math.max(0, (int) (offset / STEP) - 1);
		int last = Math.min(N - 1, (int) ((offset + sw) / STEP) + 1);
		for (int i = first; i <= last; i++) {
			int cx = Math.round(sx + i * STEP - offset);
			if (cx < sx || cx + CW > sx + sw) continue;
			boolean win = finished && i == winIdx;
			if (win) Ui.rr(c, cx - 2, sy - 2, CW + 4, sh + 4, th.accent());
			Ui.rr(c, cx, sy, CW, sh, 0xEE16161F);
			head(c, cards.get(i), cx + 19, sy + 8);
			String nm = cards.get(i);
			int tw = textRenderer.getWidth(nm);
			float ts = tw > CW - 6 ? (CW - 6) / (float) tw : 1f;
			c.getMatrices().pushMatrix();
			c.getMatrices().translate(cx + CW / 2f, sy + 62);
			c.getMatrices().scale(ts, ts);
			c.drawCenteredTextWithShadow(textRenderer, nm, 0, 0, 0xFFFFFFFF);
			c.getMatrices().popMatrix();
		}
		// Markierung in der Mitte
		int mid = sx + sw / 2;
		c.fill(mid - 1, sy - 8, mid + 1, sy + sh + 8, th.accent());
		c.fill(mid - 4, sy - 8, mid + 4, sy - 5, th.accent());
		c.fill(mid - 4, sy + sh + 5, mid + 4, sy + sh + 8, th.accent());

		if (finished) {
			bigCentered(c, "Gewinner: " + winner, px + pw / 2, py + 170, 1.6f, th.accent());
			btn(c, px + pw / 2 - 130, py + 206, 120, 22, "Name kopieren", () -> client.keyboard.setClipboard(winner));
			btn(c, px + pw / 2 + 10, py + 206, 120, 22, "Schließen", this::close);
		}
	}

	/** Skin-Kopf: echter Skin, wenn der Spieler online ist, sonst der Standard-Skin passend zum Namen. */
	private void head(DrawContext c, String name, int x, int y) {
		PlayerListEntry e = client.getNetworkHandler() != null ? client.getNetworkHandler().getPlayerListEntry(name) : null;
		net.minecraft.entity.player.SkinTextures tex = e != null ? e.getSkinTextures()
			: net.minecraft.client.util.DefaultSkinHelper.getSkinTextures(net.minecraft.util.Uuids.getOfflinePlayerUuid(name));
		PlayerSkinDrawer.draw(c, tex, x, y, 32);
	}

	@Override
	public void close() {
		client.setScreen(parent);
	}
}
