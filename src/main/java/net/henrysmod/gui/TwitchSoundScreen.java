package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Soundboard;
import net.henrysmod.Twitch;
import net.henrysmod.TwitchSounds;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Twitch-Sounds: links Kanal, Lautstärke und wer darf, rechts die Wörter mit ihren Sounds. */
public class TwitchSoundScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, RED = 0xFFFF6A6A, ROW = 20;
	private TextFieldWidget channel, word, search;
	private TwitchSounds.Entry sel;
	/** Sound aussuchen: für sel, oder für einen neuen Eintrag, wenn sel null ist. */
	private boolean pick;
	private int scroll;
	private List<Soundboard.Snd> all = List.of();

	public TwitchSoundScreen(Screen parent) {
		super("Twitch-Sounds", parent);
		pw = 560;
		ph = 342;
		if (!cfg.sbTwList.isEmpty()) sel = cfg.sbTwList.get(0);
	}

	private int rx() {
		return px + 262;
	}

	private int rw() {
		return pw - 276;
	}

	@Override
	protected void setup() {
		word = search = null;
		channel = makeField(px + 26, py + 62, 216, 18, "Dein Twitch-Name");
		channel.setMaxLength(80);
		channel.setText(cfg.gaTwitch);
		channel.setChangedListener(t -> cfg.gaTwitch = t);
		channel.setFocused(false);
		if (pick) {
			search = makeField(rx() + 12, py + 68, rw() - 24, 18, Lang.t("Sound suchen …"));
			search.setChangedListener(t -> {
				scroll = 0;
				load();
			});
			load();
			return;
		}
		if (sel != null) {
			word = makeField(rx() + 12, py + ph - 99, 120, 18, "!wort");
			word.setMaxLength(25);
			word.setText(sel.word);
			word.setChangedListener(t -> sel.word = t);
			word.setFocused(false);
		}
		setFocused(null);
	}

	/** Alle Sounds vom Soundboard und eigene Dateien, passend zur Suche. */
	private void load() {
		String q = search == null ? "" : search.getText().strip().toLowerCase(Locale.ROOT);
		List<Soundboard.Snd> l = new ArrayList<>(Soundboard.files());
		for (var b : Soundboard.BOARDS) l.addAll(b.sounds());
		if (!q.isEmpty()) l.removeIf(s -> !(s.name() + " " + Lang.t(s.name())).toLowerCase(Locale.ROOT).contains(q));
		all = l;
	}

	private void choose(boolean p) {
		pick = p;
		scroll = 0;
		Config.save();
		clearAndInit();
	}

	private void select(TwitchSounds.Entry e) {
		sel = e;
		Config.save();
		clearAndInit();
	}

	@Override
	protected void onScroll(double v) {
		if (mx >= rx()) scroll = Math.max(0, scroll - (int) Math.signum(v) * (pick ? 3 : 1));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Twitch-Sounds");
		int y0 = py + 40, h = ph - 54;
		left(c, px + 26, y0, 216, h, delta);
		Ui.card(c, rx(), y0, rw(), h, 10, 0f);
		if (pick) picker(c, rx() + 12, y0, rw() - 24, h, delta);
		else list(c, rx() + 12, y0, rw() - 24, h, delta);
	}

	private void left(DrawContext c, int x, int y0, int w, int h, float delta) {
		Ui.card(c, px + 14, y0, 240, h, 10, 0f);
		text(c, "Dein Twitch-Kanal", x, y0 + 9, 0xFFDDDDEE);
		channel.render(c, mx, my, delta);
		TwitchScreen.status(this, c, x, y0 + 46, w, cfg.sbTwitch);
		toggle(c, x, y0 + 61, w, 20, "Sounds aus dem Chat", cfg.sbTwitch, () -> {
			cfg.sbTwitch = !cfg.sbTwitch;
			if (cfg.sbTwitch) cfg.modules.put("board", true);
			Config.save();
		});
		slider(c, "twv", x, y0 + 91, w, "Lautstärke aller Twitch-Sounds", 0f, Soundboard.LOUD, cfg.sbTwVol, v -> cfg.sbTwVol = near(v), BaseScreen::pct);
		slider(c, "tww", x, y0 + 121, w, "Pause zwischen zwei Sounds", 0f, 120f, cfg.sbTwWait, v -> cfg.sbTwWait = Math.round(v), v -> Math.round(v) == 0 ? "keine" : Math.round(v) + " s");
		text(c, "Wer darf Sounds abspielen?", x, y0 + 151, 0xFFDDDDEE);
		int bw = (w - 12) / 3;
		for (int i = 0; i < 6; i++) {
			int bit = i == 0 ? TwitchSounds.ALL : 1 << i - 1, bx = x + i % 3 * (bw + 6), by = y0 + 164 + i / 3 * 23;
			boolean all = (cfg.sbTwRoles & TwitchSounds.ALL) != 0, on = (cfg.sbTwRoles & bit) != 0;
			int col = i == 0 ? cfg.accent() : Twitch.COLORS[i - 1];
			Ui.card(c, bx, by, bw, 19, 8, Math.max(on ? 0.35f : 0, hover(bx, by, bw, 19) * 0.6f));
			if (on) Ui.softOutline(c, bx, by, bw, 19, Ui.alpha(col, 0xE0));
			centeredFit(c, i == 0 ? "Alle" : Twitch.ROLES[i - 1], bx + bw / 2, by + 6, bw - 6, on ? 0xFFFFFFFF : all ? 0xFFC4C4D2 : 0xFF8888A0);
			addSelf(bx, by, bw, 19, () -> {
				cfg.sbTwRoles ^= bit;
				Config.save();
			});
		}
		toggle(c, x, y0 + 214, w, 20, "Zeigen, wer den Sound spielt", cfg.sbTwShow, () -> {
			cfg.sbTwShow = !cfg.sbTwShow;
			Config.save();
		});
		int ly = y0 + 242;
		for (var line : textRenderer.wrapLines(tx(Lang.t((cfg.sbTwRoles & TwitchSounds.ALL) != 0 ? "Jeder im Chat darf. Du selbst darfst immer." : cfg.sbTwRoles == 0 ? "Gerade darfst nur du selbst." : "Nur die markierten Rollen dürfen. Du selbst darfst immer. Follower gehen nur, wenn dein Chat auf \"Nur Follower\" steht.")), w))
			if (ly < y0 + h - 8) {
				c.drawTextWithShadow(textRenderer, line, x, ly, GREY);
				ly += 10;
			}
	}

	/** Rastet bei 100 % ein. */
	private static float near(float v) {
		return Math.abs(v - 1) < 0.05f ? 1f : v;
	}

	private void list(DrawContext c, int x, int y0, int w, int h, float delta) {
		text(c, "Wort im Chat", x, y0 + 9, 0xFFDDDDEE);
		text(c, "Sound", x + 98, y0 + 9, 0xFFDDDDEE);
		List<TwitchSounds.Entry> l = cfg.sbTwList;
		int top = y0 + 21, rows = 7;
		scroll = Math.max(0, Math.min(scroll, l.size() - rows));
		for (int i = 0; i < rows && i + scroll < l.size(); i++) {
			TwitchSounds.Entry e = l.get(i + scroll);
			int y = top + i * ROW;
			boolean bad = e.word.isBlank() || TwitchSounds.taken(e.word, e);
			Ui.card(c, x, y, w - 8, ROW - 3, 6, e == sel ? 0.8f : hover(x, y, w - 8, ROW - 3) * 0.5f);
			addSelf(x, y, w - 8, ROW - 3, () -> select(e));
			textFit(c, e.word.isBlank() ? "kein Wort" : e.word, x + 7, y + 5, 86, bad ? RED : 0xFFFFFFFF);
			textFit(c, Soundboard.name(e.key), x + 98, y + 5, w - 8 - 98 - 64, 0xFFD6D6E2);
			String v = pct(e.vol);
			text(c, v, x + w - 46 - textRenderer.getWidth(v), y + 5, GREY);
			mini(c, x + w - 42, y + 1, "▶", 0xFF7CF08C, () -> Soundboard.twitch(e.key, TwitchSounds.volume(e)));
			mini(c, x + w - 25, y + 1, "✕", RED, () -> {
				l.remove(e);
				select(e != sel ? sel : l.isEmpty() ? null : l.get(0));
			});
		}
		if (l.isEmpty()) centeredFit(c, "Noch keine Sounds", x + w / 2, top + 40, w, GREY);
		scrollbar(c, x + w - 4, top, rows * ROW - 3, scroll, Math.max(0, l.size() - rows));

		int ey = py + ph - 116;
		Ui.hline(c, x, ey - 6, w, cfg.accent(), cfg.accent(), 0x70);
		if (sel != null && word != null) {
			boolean dup = TwitchSounds.taken(sel.word, sel);
			textFit(c, sel.word.isBlank() ? "Trag ein Wort ein" : dup ? "Das Wort gibt es schon" : "Wort ändern", x, ey + 4, 122, sel.word.isBlank() || dup ? RED : 0xFFDDDDEE);
			word.render(c, mx, my, delta);
			text(c, "Sound ändern", x + 130, ey + 4, 0xFFDDDDEE);
			btn(c, x + 130, ey + 17, w - 130, 18, Lang.t(Soundboard.name(sel.key)) + " ✎", () -> choose(true));
			slider(c, "twe", x, ey + 44, w, "Lautstärke von diesem Sound", 0f, Soundboard.LOUD, sel.vol, v -> sel.vol = near(v), BaseScreen::pct);
		}
		primary(c, x, py + ph - 42, w - 86, 20, "+ Neuer Sound", () -> {
			sel = null;
			choose(true);
		});
		btn(c, x + w - 80, py + ph - 42, 80, 20, "Stopp", Soundboard::stop);
	}

	private void mini(DrawContext c, int x, int y, String s, int col, Runnable r) {
		float k = hover(x, y, 15, 15);
		Ui.rrad(c, x, y, 15, 15, 4, Ui.lerpA(0x20FFFFFF, Ui.alpha(col, 0x70), k));
		c.drawTextWithShadow(textRenderer, s, x + 8 - textRenderer.getWidth(s) / 2, y + 4, Ui.lerp(col, 0xFFFFFFFF, k));
		addQuiet(x, y, 15, 15, r);
	}

	private void picker(DrawContext c, int x, int y0, int w, int h, float delta) {
		text(c, sel == null ? "Welcher Sound soll dazu?" : "Anderen Sound wählen", x, y0 + 10, 0xFFDDDDEE);
		btn(c, x + w - 62, y0 + 5, 62, 17, "‹ Zurück", () -> {
			if (sel == null && !cfg.sbTwList.isEmpty()) sel = cfg.sbTwList.get(0);
			choose(false);
		});
		search.render(c, mx, my, delta);
		int top = y0 + 53, rows = (h - 53 - 22) / 17;
		scroll = Math.max(0, Math.min(scroll, all.size() - rows));
		for (int i = 0; i < rows && i + scroll < all.size(); i++) {
			Soundboard.Snd s = all.get(i + scroll);
			int y = top + i * 17;
			boolean on = sel != null && sel.key.equals(s.key());
			Ui.rrad(c, x, y, w - 8, 15, 5, Ui.lerpA(on ? Ui.alpha(cfg.accent(), 0x90) : 0x16FFFFFF, Ui.alpha(cfg.accent(), 0x70), hover(x, y, w - 8, 15)));
			textFit(c, s.name(), x + 7, y + 4, w - 40, 0xFFFFFFFF);
			addSelf(x, y, w - 8, 15, () -> {
				if (sel == null) {
					sel = new TwitchSounds.Entry(TwitchSounds.fresh(Lang.t(s.name())), s.key());
					cfg.sbTwList.add(sel);
				} else sel.key = s.key();
				choose(false);
				scroll = Math.max(0, cfg.sbTwList.indexOf(sel) - 6);
				Soundboard.twitch(s.key(), TwitchSounds.volume(sel));
			});
			mini(c, x + w - 24, y, "▶", 0xFF7CF08C, () -> Soundboard.twitch(s.key(), sel == null ? cfg.sbTwVol : TwitchSounds.volume(sel)));
		}
		if (all.isEmpty()) centeredFit(c, "Kein Sound gefunden", x + w / 2, top + 40, w, GREY);
		scrollbar(c, x + w - 4, top, rows * 17 - 2, scroll, Math.max(0, all.size() - rows));
		centeredFit(c, "Eigene Sounds: MP3, WAV oder OGG hier reinziehen", x + w / 2, y0 + h - 14, w, GREY);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		if (Soundboard.importFiles(paths) == 0) return;
		// gleich zur Auswahl, eigene Dateien stehen dort oben
		if (pick) {
			search.setText("");
			load();
		} else {
			sel = null;
			choose(true);
		}
	}
}
