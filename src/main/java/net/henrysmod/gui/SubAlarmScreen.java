package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Lang;
import net.henrysmod.Soundboard;
import net.henrysmod.SubAlarm;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Sub-Alarm: links Kanal und Einstellungen, rechts die große Vorschau und alle Designs zum Anklicken. */
public class SubAlarmScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, COLS = 3, TH = 54, GAP = 5;
	private static final String[] KINDS = {"Neuer Sub", "Wieder dabei", "Geschenkt", "5 Geschenke"}, GROUPS = {"Subs", "Raids", "Bits", "Follower"};
	private static final int[][] COUNTS = {{}, {42, 250, 5}, {1000, 100, 5000, 10000}, {1}};
	/** Der offene Reiter: 0 Subs, 1 Raids, 2 Bits, 3 Follower. */
	private static int group;
	private TextFieldWidget channel, title, search;
	private boolean pick, color;
	private float scroll, glide;
	private int kind;
	private long start = Util.getMeasuringTimeMs();
	private List<Soundboard.Snd> all = List.of();

	public SubAlarmScreen(Screen parent) {
		super("Alerts", parent);
		pw = 600;
		ph = 378;
	}

	private SubAlarm.Extra ex() {
		return SubAlarm.extra(group);
	}

	private String style() {
		return group == 0 ? cfg.saStyle : ex().style;
	}

	private String sound() {
		return group == 0 ? cfg.saSound : ex().sound;
	}

	private void group(int g) {
		group = g;
		kind = 0;
		start = Util.getMeasuringTimeMs();
		choose(false);
	}

	private int rx() {
		return px + 232;
	}

	private int rw() {
		return pw - 246;
	}

	@Override
	protected void setup() {
		search = null;
		channel = makeField(px + 24, py + 62, 190, 18, "Dein Twitch-Name");
		channel.setMaxLength(80);
		channel.setText(cfg.gaTwitch);
		channel.setChangedListener(t -> cfg.gaTwitch = t);
		channel.setFocused(false);
		title = makeField(px + 24, py + 147, 190, 18, Lang.t(group == 0 ? "NEUER SUB!" : group == 1 ? "RAID!" : group == 2 ? "BITS!" : "NEUER FOLLOWER!"));
		title.setMaxLength(24);
		title.setText(group == 0 ? cfg.saTitle : ex().title);
		title.setChangedListener(t -> {
			if (group == 0) cfg.saTitle = t;
			else ex().title = t;
		});
		title.setFocused(false);
		if (pick) {
			search = makeField(rx() + 12, py + 68, rw() - 24, 18, Lang.t("Sound suchen …"));
			search.setChangedListener(t -> {
				scroll = 0;
				load();
			});
			load();
		} else setFocused(null);
	}

	private void load() {
		String q = search == null ? "" : search.getText().strip().toLowerCase(Locale.ROOT);
		List<Soundboard.Snd> l = new ArrayList<>(Soundboard.files());
		for (var b : Soundboard.BOARDS) l.addAll(b.sounds());
		if (!q.isEmpty()) l.removeIf(s -> !(s.name() + " " + Lang.t(s.name())).toLowerCase(Locale.ROOT).contains(q));
		all = l;
	}

	private void choose(boolean p) {
		pick = p;
		scroll = glide = 0;
		Config.save();
		clearAndInit();
	}

	private SubAlarm.Alert sample() {
		SubAlarm.Alert s = SubAlarm.sample();
		if (group > 0) return new SubAlarm.Alert(SubAlarm.GIFTS + group, s.name(), s.mc(), COUNTS[group][kind], "", 1, false);
		return switch (kind) {
			case 1 -> new SubAlarm.Alert(SubAlarm.AGAIN, s.name(), s.mc(), 12, "", 1, false);
			case 2 -> new SubAlarm.Alert(SubAlarm.GIFT, s.name(), s.mc(), 1, "Luna", 1, false);
			case 3 -> new SubAlarm.Alert(SubAlarm.GIFTS, s.name(), s.mc(), 5, "", 1, false);
			default -> s;
		};
	}

	@Override
	protected void onScroll(double v) {
		if (mx >= rx()) scroll = Math.max(0, scroll - (float) Math.signum(v) * (pick ? 3 : TH + GAP));
	}

	@Override
	public void close() {
		Config.save();
		if (pick) choose(false);
		else super.close();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Alerts");
		int y0 = py + 40, h = ph - 54;
		settings(c, px + 24, y0, 190, h, delta);
		Ui.card(c, rx(), y0, rw(), h, 10, 0f);
		if (pick) sounds(c, rx() + 12, y0, rw() - 24, h, delta);
		else designs(c, rx() + 8, y0, rw() - 16, h);
	}

	private void settings(DrawContext c, int x, int y0, int w, int h, float delta) {
		Ui.card(c, px + 14, y0, 210, h, 10, 0f);
		text(c, "Dein Twitch-Kanal", x, y0 + 9, 0xFFDDDDEE);
		channel.render(c, mx, my, delta);
		TwitchScreen.status(this, c, x, y0 + 46, w, SubAlarm.on());
		toggle(c, x, y0 + 60, w, 18, "Alerts", SubAlarm.on(), () -> {
			cfg.modules.put("subalarm", !SubAlarm.on());
			Config.save();
		});
		text(c, "Überschrift", x, y0 + 94, 0xFFDDDDEE);
		title.render(c, mx, my, delta);
		String[] pos = {"Oben", "Mitte", "Unten"};
		int bw = (w - 10) / 3;
		for (int i = 0; i < 3; i++) {
			int n = i, bx = x + i * (bw + 5), by = y0 + 131;
			Ui.card(c, bx, by, bw, 17, 7, Math.max(cfg.saPos == i ? 0.35f : 0, hover(bx, by, bw, 17) * 0.6f));
			if (cfg.saPos == i) Ui.softOutline(c, bx, by, bw, 17, Ui.alpha(cfg.accent(), 0xE0));
			centeredFit(c, pos[i], bx + bw / 2, by + 5, bw - 6, cfg.saPos == i ? 0xFFFFFFFF : 0xFFA0A0B4);
			addSelf(bx, by, bw, 17, () -> {
				cfg.saPos = n;
				Config.save();
			});
		}
		slider(c, "sas", x, y0 + 154, w, "Größe", 0.5f, 2f, cfg.saSize, v -> cfg.saSize = v, BaseScreen::pct);
		slider(c, "sat", x, y0 + 176, w, "Wie lange", 3f, 15f, cfg.saTime, v -> cfg.saTime = Math.round(v * 2) / 2f, v -> String.valueOf(Math.round(v * 2) / 2f).replace(".0", "").replace('.', ',') + " s");
		slider(c, "sav", x, y0 + 198, w, "Lautstärke", 0f, Soundboard.LOUD, cfg.saVol, v -> cfg.saVol = Math.abs(v - 1) < 0.05f ? 1f : v, BaseScreen::pct);
		btn(c, x, y0 + 221, w, 17, "♪ " + Lang.t(Soundboard.name(sound())) + " ✎", () -> choose(true));
		int tw = (w - 5) / 2;
		if (group == 0) {
			toggle(c, x, y0 + 242, tw, 17, "Verlängerte", cfg.saAgain, () -> cfg.saAgain = !cfg.saAgain);
			toggle(c, x + tw + 5, y0 + 242, tw, 17, "Geschenkte", cfg.saGift, () -> cfg.saGift = !cfg.saGift);
		} else toggle(c, x, y0 + 242, w, 17, GROUPS[group] + " zeigen", ex().on, () -> ex().on = !ex().on);
		if (group == 1) slider(c, "sam1", x, y0 + 281, w, "Ab so vielen Leuten", 1f, 100f, ex().min, v -> ex().min = Math.round(v), v -> String.valueOf(Math.round(v)));
		if (group == 2) slider(c, "sam2", x, y0 + 281, w, "Ab so vielen Bits", 1f, 500f, ex().min, v -> ex().min = Math.round(v), v -> String.valueOf(Math.round(v)));
		toggle(c, x, y0 + 262, tw, 17, "Effekte", cfg.saFx, () -> cfg.saFx = !cfg.saFx);
		toggle(c, x + tw + 5, y0 + 262, tw, 17, "Eigene Farbe", cfg.saOwn, () -> {
			cfg.saOwn = !cfg.saOwn;
			color = cfg.saOwn;
		});
		boolean bot = net.henrysmod.Bot.on();
		centeredFit(c, group == 3 ? bot ? "Der Bot läuft, Follower kommen an." : "Follower brauchen den Henriizz-Bot, er ist gerade aus." : "Kommt alles nacheinander, nichts geht verloren.", x + w / 2, y0 + h - 17, w, group == 3 ? bot ? 0xFF7CE8A0 : 0xFFFFB070 : GREY);
	}

	private void choice(DrawContext c, int x, int y, int w, int h, String label, boolean sel, Runnable r) {
		Ui.card(c, x, y, w, h, 7, Math.max(sel ? 0.35f : 0, hover(x, y, w, h) * 0.6f));
		if (sel) Ui.softOutline(c, x, y, w, h, Ui.alpha(cfg.accent(), 0xE0));
		centeredFit(c, label, x + w / 2, y + (h - 8) / 2, w - 8, sel ? 0xFFFFFFFF : 0xFFA0A0B4);
		addSelf(x, y, w, h, r);
	}
	private void designs(DrawContext c, int x, int y0, int w, int h) {
		int gw = (w - 15) / 4;
		for (int i = 0; i < 4; i++) {
			int g = i, gx = x + i * (gw + 5);
			choice(c, gx, y0 + 6, gw, 17, GROUPS[i], group == i, () -> group(g));
		}
		y0 += 20;
		h -= 20;
		List<SubAlarmHud.Style> list = SubAlarmHud.list(group), mine = SubAlarmHud.own(group);
		boolean rnd = style().equals(SubAlarm.RANDOM);
		int ph0 = 116, py0 = y0 + 8;
		float age = (Util.getMeasuringTimeMs() - start) / 1000f, time = 5.5f;
		if (age > time + 0.5f) {
			start = Util.getMeasuringTimeMs();
			age = 0;
		}
		int turn = (int) (start / 1000 % mine.size());
		var style = rnd ? mine.get(turn) : SubAlarmHud.of(style());
		Ui.rgrad(c, x, py0, w, ph0, 8, 0xFF3A4668, 0xFF1C2436);
		c.enableScissor(x + 1, py0 + 1, x + w - 1, py0 + ph0 - 1);
		float k = 0.7f;
		SubAlarmHud.draw(c, style, sample(), x + w / 2f, py0 + ph0 / 2f, k, w / 2f / k, ph0 / 2f / k, age, time);
		c.disableScissor();
		// welche Art gerade zu sehen ist, und der echte Test im Spiel
		int by = py0 + ph0 + 5;
		btn(c, x, by, 96, 17, group == 0 ? KINDS[kind] : group == 3 ? "Follower" : Lang.t(group == 1 ? "%s Leute" : "%s Bits").formatted(SubAlarmHud.dots(COUNTS[group][kind])), () -> {
			kind = (kind + 1) % (group == 0 ? KINDS.length : COUNTS[group].length);
			start = Util.getMeasuringTimeMs();
		});
		centeredFit(c, rnd ? "Jedes Mal ein anderes Design" : style.name(), x + w / 2, by + 5, w - 204, 0xFFFFFFFF);
		primary(c, x + w - 96, by, 96, 17, "Im Spiel testen", () -> {
			Config.save();
			SubAlarm.test(sample());
			if (client.world != null) client.setScreen(null);
		});
		int top = by + 22, vh0 = y0 + h - 8 - top;
		if (cfg.saOwn && color) {
			text(c, "Farbe für alle Designs", x + 4, top + 6, 0xFFDDDDEE);
			colorPick(c, x + 4, top + 24, w - 8, cfg.saColor, v -> cfg.saColor = v);
			primary(c, x + w / 2 - 60, top + 84, 120, 18, "Zu den Designs", () -> color = false);
			return;
		}
		if (cfg.saOwn) {
			btn(c, x, top, w, 15, "Farbe ändern", () -> color = true);
			top += 19;
			vh0 -= 19;
		}
		int n = list.size() + 1, rows = (n + COLS - 1) / COLS, tw = (w - 8 - GAP * (COLS - 1)) / COLS, max = Math.max(0, rows * (TH + GAP) - GAP - vh0);
		scroll = Math.min(scroll, max);
		glide = glide(glide, scroll);
		SubAlarm.Alert s = group == 0 ? SubAlarm.sample() : sample();
		c.enableScissor(x, top, x + w, top + vh0);
		for (int i = 0; i < n; i++) {
			int tx = x + i % COLS * (tw + GAP), ty = top + i / COLS * (TH + GAP) - Math.round(glide);
			if (ty + TH < top || ty > top + vh0) continue;
			String name = i == 0 ? SubAlarm.RANDOM : list.get(i - 1).name();
			boolean sel = style().equals(name), in = my >= top && my < top + vh0;
			float hk = in ? hover(tx, ty, tw, TH) : 0;
			Ui.rgrad(c, tx, ty, tw, TH, 7, Ui.lerp(0xFF2C3550, 0xFF4A5A88, hk), 0xFF161C2C);
			if (i == 0) {
				for (int j = 0; j < 9; j++) Ui.dot(c, tx + tw / 2 - 40 + j * 10, ty + 20 + Math.round(6 * (float) Math.sin(Util.getMeasuringTimeMs() / 260.0 + j)), 8, java.awt.Color.HSBtoRGB(j / 9f, 0.6f, 1f));
			} else {
				c.enableScissor(tx + 1, Math.max(top, ty + 1), tx + tw - 1, Math.max(top, Math.min(top + vh0, ty + TH - 12)));
				float ms = 0.31f, mh = TH - 13;
				SubAlarmHud.draw(c, list.get(i - 1), s, tx + tw / 2f, ty + 1 + mh / 2f, ms, tw / 2f / ms, mh / 2f / ms, 2f + Util.getMeasuringTimeMs() % 600000 / 1000f, 1e9f);
				c.disableScissor();
			}
			Ui.rgrad(c, tx, ty + TH - 12, tw, 12, 5, 0xE0101420, 0xF0101420);
			centeredFit(c, name, tx + tw / 2, ty + TH - 10, tw - 8, sel ? Ui.lerp(cfg.accent(), 0xFFFFFFFF, 0.4f) : 0xFFE4E4EE);
			if (sel) Ui.softOutline(c, tx, ty, tw, TH, Ui.alpha(cfg.accent(), 0xFF));
			int cy = Math.max(top, ty), ch = Math.min(top + vh0, ty + TH) - cy;
			if (ch > 0) addSelf(tx, cy, tw, ch, () -> {
				if (group == 0) cfg.saStyle = name;
				else ex().style = name;
				start = Util.getMeasuringTimeMs();
				Config.save();
			});
		}
		c.disableScissor();
		scrollbar(c, x + w - 4, top, vh0, glide, max);
	}

	private void sounds(DrawContext c, int x, int y0, int w, int h, float delta) {
		text(c, "Welcher Sound soll dazu?", x, y0 + 10, 0xFFDDDDEE);
		btn(c, x + w - 62, y0 + 5, 62, 17, "Fertig", () -> choose(false));
		search.render(c, mx, my, delta);
		int top = y0 + 53, rows = (h - 53 - 22) / 17;
		int first = (int) (scroll = Math.max(0, Math.min(scroll, all.size() - rows)));
		for (int i = 0; i < rows && i + first < all.size(); i++) {
			Soundboard.Snd s = all.get(i + first);
			int y = top + i * 17;
			boolean on = sound().equals(s.key());
			Ui.rrad(c, x, y, w - 8, 15, 5, Ui.lerpA(on ? Ui.alpha(cfg.accent(), 0x90) : 0x16FFFFFF, Ui.alpha(cfg.accent(), 0x70), hover(x, y, w - 8, 15)));
			textFit(c, s.name(), x + 7, y + 4, w - 24, 0xFFFFFFFF);
			addQuiet(x, y, w - 8, 15, () -> {
				if (group == 0) cfg.saSound = s.key();
				else ex().sound = s.key();
				Soundboard.twitch(s.key(), cfg.saVol);
			});
		}
		if (all.isEmpty()) centeredFit(c, "Kein Sound gefunden", x + w / 2, top + 40, w, GREY);
		scrollbar(c, x + w - 4, top, rows * 17 - 2, scroll, Math.max(0, all.size() - rows));
		centeredFit(c, "Eigene Sounds: MP3, WAV oder OGG hier reinziehen", x + w / 2, y0 + h - 14, w, GREY);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		if (Soundboard.importFiles(paths) > 0) choose(true);
	}
}
