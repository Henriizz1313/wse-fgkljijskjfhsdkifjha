package net.henrysmod.gui;

import com.google.gson.JsonObject;
import net.henrysmod.Bot;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;

/** Start- und Pausen-Bild für OBS aussuchen. Gibt es nur für den Besitzer, gezeigt wird alles vom Henriizz-Bot. */
public class StreamScreen extends BaseScreen {
	private static final int GREY = 0xFFA6A6B8, COLS = 3, GAP = 5, TH = 62;
	/** Kennung im Bot, Name, helle und kräftige Farbe der Schrift. */
	private record Bild(String id, String name, int light, int strong) {
	}

	private static final Bild[] ALL = {
		new Bild("eis", "Eis", 0xFF9BE6FF, 0xFF1B8FE0), new Bild("nordlicht", "Polarlicht", 0xFF9DFFD6, 0xFF1AA87C), new Bild("galaxie", "Galaxie", 0xFFFFC6F4, 0xFFA24BE0),
		new Bild("lava", "Lava", 0xFFFFB347, 0xFFD93A0A), new Bild("neon", "Neon-Gitter", 0xFFFF8BE8, 0xFFC81FD0), new Bild("seide", "Lila Wellen", 0xFFDCB8FF, 0xFF7A35E0),
		new Bild("blueten", "Kirschblüten", 0xFFFFC4DE, 0xFFD6447F), new Bild("welt", "Block-Welt", 0xFFFFE3A8, 0xFFE0782A), new Bild("tiefsee", "Tiefsee", 0xFF8FF4FF, 0xFF0A86B8),
		new Bild("gold", "Goldstaub", 0xFFFFE08A, 0xFFC98A1A), new Bild("schnee", "Winternacht", 0xFFCFE2FF, 0xFF4B74C9), new Bild("portal", "Portal", 0xFFE3B0FF, 0xFF8A1FE0)
	};
	private static final String[] WAS = {"clips", "youtube", "eigene", "bild"}, WAS_NAME = {"Alle meine Twitch-Clips", "Ein YouTube-Video", "Meine eigenen Bilder und Videos", "Nur das bewegte Bild"};
	private static final String[] FOLGE = {"zufall", "beliebt", "neu"}, FOLGE_NAME = {"Gemischt", "Beliebteste", "Neueste"};
	private TextFieldWidget title, link;
	private int tab;
	private float scroll, glide;
	private boolean filled;

	public StreamScreen(Screen parent) {
		super("Stream", parent);
		pw = 600;
		ph = 356;
	}

	private String part() {
		return tab == 0 ? "start" : "pause";
	}

	private static JsonObject part(String p) {
		JsonObject s = Bot.stream();
		return s == null || !s.has(p) ? null : s.getAsJsonObject(p);
	}

	@Override
	protected void setup() {
		link = null;
		if (tab == 1) {
			link = makeField(px + 24, py + 206, 126, 17, "YouTube-Link");
			link.setMaxLength(300);
			JsonObject p = part("pause");
			link.setText(p == null || !p.has("yt") ? "" : p.get("yt").getAsString());
			link.setCursorToStart(false);
			link.setChangedListener(t -> Bot.set("pause.yt", t.trim()));
			link.setFocused(false);
		}
		title = makeField(px + 24, py + 92, 190, 18, "Überschrift");
		title.setMaxLength(40);
		JsonObject o = part(part());
		filled = o != null;
		title.setText(filled ? o.get("titel").getAsString() : "");
		title.setChangedListener(t -> Bot.set(part() + ".titel", t));
		title.setFocused(false);
		setFocused(null);
	}

	@Override
	protected void onScroll(double v) {
		if (mx >= px + 232) scroll = Math.max(0, scroll - (float) Math.signum(v) * (TH + GAP));
	}

	private static Identifier tex(String id) {
		return Identifier.of("henrysmod", "textures/gui/stream/" + id + ".png");
	}

	/** Bewegtes Bild: 16 Bilder in einer Textur, vor und zurück, dazwischen weich überblendet. */
	private static void moving(DrawContext c, String id, int x, int y, int w, int h) {
		float f = Util.getMeasuringTimeMs() % 4800 / 160f;
		int a = (int) f, b = a + 1;
		frame(c, id, a > 15 ? 30 - a : a, x, y, w, h, 255);
		frame(c, id, b > 15 ? 30 - b : b, x, y, w, h, Math.round((f - a) * 255));
	}

	private static void frame(DrawContext c, String id, int i, int x, int y, int w, int h, int alpha) {
		if (alpha < 4) return;
		c.drawTexture(RenderPipelines.GUI_TEXTURED, tex(id), x, y, i % 4 * 240 + 1, i / 4 * 135 + 1, w, h, 238, 133, 960, 540, alpha << 24 | 0xFFFFFF);
	}

	private static Bild of(String id) {
		for (Bild b : ALL) if (b.id.equals(id)) return b;
		return ALL[0];
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Stream");
		int y0 = py + 40, h = ph - 54, x = px + 24, w = 190;
		Ui.card(c, px + 14, y0, 210, h, 10, 0f);
		tabPad = 16;
		String[] names = {"Start-Bild", "Pausen-Bild"};
		int tw = 2 * tabPad + textRenderer.getWidth(tx(names[0])) + textRenderer.getWidth(tx(names[1]));
		tabs(c, x + (w - tw) / 2, y0 + 10, 17, names, tab, t -> {
			tab = t;
			scroll = glide = 0;
			clearAndInit();
		});
		JsonObject s = Bot.stream(), o = part(part());
		if (o == null) {
			centeredFit(c, "Der Henriizz-Bot ist aus", x + w / 2, y0 + 120, w, 0xFFFFC46A);
			centeredFit(c, "Starte ihn mit Henriizz-Bot-starten,", x + w / 2, y0 + 138, w, GREY);
			centeredFit(c, "dann geht es hier von selbst weiter.", x + w / 2, y0 + 150, w, GREY);
			filled = false;
		} else {
			if (!filled) {
				title.setChangedListener(t -> {
				});
				title.setText(o.get("titel").getAsString());
				title.setChangedListener(t -> Bot.set(part() + ".titel", t));
				filled = true;
			}
			text(c, "Überschrift", x, y0 + 39, 0xFFDDDDEE);
			title.render(c, mx, my, delta);
			if (tab == 0) start(c, s, o, x, y0, w);
			else pause(c, s, o, x, y0, w, delta);
			btn(c, x, y0 + h - 25, w, 17, "Tafeln und eigene Bilder ↗", () -> Util.getOperatingSystem().open(Bot.site() + "#stream"));
		}
		picker(c, s, o, px + 232, y0, pw - 246, h);
	}

	private void flag(DrawContext c, JsonObject o, String k, String label, int x, int y, int w) {
		boolean v = o.get(k).getAsBoolean();
		toggle(c, x, y, w, 18, label, v, () -> Bot.set(part() + "." + k, !v));
	}

	private static String time(long ms) {
		long s = (ms + 999) / 1000;
		return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
	}

	private void start(DrawContext c, JsonObject s, JsonObject o, int x, int y0, int w) {
		slider(c, "stmin", x, y0 + 80, w, "Countdown", 1, 30, Math.min(30, o.get("min").getAsFloat()), v -> {
			if (Math.round(v) != o.get("min").getAsInt()) Bot.set("start.min", Math.round(v));
		}, v -> Math.round(v) + " min");
		flag(c, o, "auto", "Startet mit der Szene", x, y0 + 106, w);
		flag(c, o, "letzte", "Letzter Sub und Follower", x, y0 + 128, w);
		long left = Bot.left();
		centeredFit(c, left < 0 ? "Der Countdown steht" : left == 0 ? "Der Countdown ist fertig" : "Noch " + time(left), x + w / 2, y0 + 156, w, left > 0 ? 0xFF8DF5A6 : GREY);
		primary(c, x, y0 + 172, w, 19, "Countdown starten", () -> Bot.set("los", null));
		btn(c, x, y0 + 196, (w - 5) / 2, 17, "+1 Minute", () -> Bot.set("plus", null));
		btn(c, x + (w - 5) / 2 + 5, y0 + 196, (w - 5) / 2, 17, "Stopp", () -> Bot.set("stopp", null));
		latest(c, s, x, y0, w);
	}

	private void latest(DrawContext c, JsonObject s, int x, int y0, int w) {
		JsonObject l = s.getAsJsonObject("letzte");
		String a = l.get("sub").getAsString(), b = l.get("follower").getAsString();
		textFit(c, "Letzter Sub: " + (a.isEmpty() ? "noch keiner" : a), x, y0 + 228, w, GREY);
		textFit(c, "Letzter Follower: " + (b.isEmpty() ? "noch keiner" : b), x, y0 + 242, w, GREY);
	}

	private void choice(DrawContext c, int x, int y, int w, int h, String label, boolean sel, Runnable r) {
		Ui.card(c, x, y, w, h, 7, Math.max(sel ? 0.35f : 0, hover(x, y, w, h) * 0.6f));
		if (sel) Ui.softOutline(c, x, y, w, h, Ui.alpha(cfg.accent(), 0xE0));
		centeredFit(c, label, x + w / 2, y + (h - 8) / 2, w - 8, sel ? 0xFFFFFFFF : 0xFFA0A0B4);
		addSelf(x, y, w, h, r);
	}

	private void pause(DrawContext c, JsonObject s, JsonObject o, int x, int y0, int w, float delta) {
		text(c, "Was soll laufen?", x, y0 + 80, 0xFFDDDDEE);
		String was = o.get("was").getAsString(), folge = o.get("folge").getAsString();
		for (int i = 0; i < 4; i++) {
			String k = WAS[i];
			choice(c, x, y0 + 91 + i * 18, w, 16, WAS_NAME[i], k.equals(was), () -> Bot.set("pause.was", k));
		}
		if (was.equals("clips")) for (int i = 0; i < 3; i++) {
			String k = FOLGE[i];
			int bw = (w - 10) / 3;
			choice(c, x + i * (bw + 5), y0 + 166, bw, 17, FOLGE_NAME[i], k.equals(folge), () -> Bot.set("pause.folge", k));
		}
		if (was.equals("youtube") && link != null) {
			link.render(c, mx, my, delta);
			addSelf(x, y0 + 166, 126, 17, () -> {
				setFocused(link);
				link.setFocused(true);
			});
			btn(c, x + 131, y0 + 166, w - 131, 17, "Einfügen", () -> {
				link.setText(client.keyboard.getClipboard().trim());
				link.setCursorToStart(false);
			});
		}
		if (was.equals("eigene")) centeredFit(c, s.getAsJsonArray("dateien").isEmpty() ? "Leg unten zuerst Bilder oder Videos ab" : s.getAsJsonArray("dateien").size() + " Dateien", x + w / 2, y0 + 171, w, GREY);
		flag(c, o, "ton", "Mit Ton", x, y0 + 188, w);
		flag(c, o, "letzte", "Letzter Sub und Follower", x, y0 + 209, w);
		latest(c, s, x, y0 + 6, w);
	}

	private static String hint(JsonObject s, JsonObject o) {
		return switch (o.get("was").getAsString()) {
			case "clips" -> "Hier laufen deine Clips";
			case "youtube" -> !o.has("yt") || o.get("yt").getAsString().isEmpty() ? "Füg links einen YouTube-Link ein" : s.has("yt") && s.get("yt").isJsonNull() ? "Das ist kein YouTube-Link" : "Hier läuft dein YouTube-Video";
			default -> "Hier laufen deine Dateien";
		};
	}

	private void picker(DrawContext c, JsonObject s, JsonObject o, int x, int y0, int w, int h) {
		Ui.card(c, x, y0, w, h, 10, 0f);
		x += 8;
		w -= 16;
		String cur = o == null ? "eis" : o.get("bild").getAsString();
		boolean own = cur.startsWith("eigen:");
		int vh = 112, vw = vh * 16 / 9, vx = x + (w - vw) / 2, vy = y0 + 8;
		// Vorschau: so sieht es in OBS aus
		Bild b = of(cur);
		if (own) Ui.rgrad(c, vx, vy, vw, vh, 4, 0xFF3A4668, 0xFF161C2C);
		else moving(c, cur, vx, vy, vw, vh);
		String t = o == null ? "GLEICH GEHT ES LOS" : o.get("titel").getAsString();
		float k = Math.min(1.5f, (vw - 20) / (float) Math.max(1, textRenderer.getWidth(t)));
		if (own) centeredFit(c, cur.substring(6), vx + vw / 2, vy + vh - 14, vw - 12, GREY);
		if (tab == 0) {
			bigCentered(c, t, vx + vw / 2, vy + 26, k, 0xFFFFFFFF);
			long left = Bot.left();
			bigCentered(c, time(left > 0 ? left : o == null ? 600000 : o.get("min").getAsLong() * 60000), vx + vw / 2, vy + 46, 4f, 0xFFFFFFFF);
		} else if (o != null && !o.get("was").getAsString().equals("bild")) {
			bigCentered(c, t, vx + vw / 2, vy + 7, Math.min(1.1f, k), 0xFFFFFFFF);
			Ui.rrad(c, vx + 39, vy + 21, vw - 78, 69, 4, b.light);
			Ui.rrad(c, vx + 40, vy + 22, vw - 80, 67, 3, 0xFF0A0E18);
			bigCentered(c, "▶", vx + vw / 2, vy + 45, 2.4f, b.light);
			centeredFit(c, hint(s, o), vx + vw / 2, vy + 96, vw - 20, 0xFFFFFFFF);
		} else bigCentered(c, t, vx + vw / 2, vy + 48, k, 0xFFFFFFFF);
		int top = vy + vh + 8, vis = y0 + h - 8 - top;
		List<String> ids = new ArrayList<>();
		for (Bild d : ALL) ids.add(d.id);
		if (s != null) for (var d : s.getAsJsonArray("dateien")) ids.add("eigen:" + d.getAsString());
		int cw = (w - 8 - GAP * (COLS - 1)) / COLS, max = Math.max(0, (ids.size() + COLS - 1) / COLS * (TH + GAP) - GAP - vis);
		scroll = Math.min(scroll, max);
		glide = glide(glide, scroll);
		c.enableScissor(x - 1, top, x + w, top + vis);
		for (int i = 0; i < ids.size(); i++) {
			int bx = x + i % COLS * (cw + GAP), by = top + i / COLS * (TH + GAP) - Math.round(glide);
			if (by + TH < top || by > top + vis) continue;
			String id = ids.get(i);
			boolean sel = id.equals(cur), in = my >= top && my < top + vis, file = id.startsWith("eigen:");
			float hk = in ? hover(bx, by, cw, TH) : 0;
			if (file) {
				Ui.rgrad(c, bx, by, cw, TH, 6, 0xFF3A4668, 0xFF161C2C);
				bigCentered(c, "▶", bx + cw / 2, by + 14, 2f, 0xFF9AB0E0);
			} else moving(c, id, bx, by, cw, TH);
			if (hk > 0) c.fill(bx, by, bx + cw, by + TH, Ui.alpha(0xFFFFFF, Math.round(0x28 * hk)));
			c.fillGradient(bx, by + TH - 18, bx + cw, by + TH, 0x00000000, 0xD0000000);
			centeredFit(c, file ? id.substring(6) : of(id).name, bx + cw / 2, by + TH - 10, cw - 8, 0xFFFFFFFF);
			if (sel) {
				Ui.outline(c, bx, by, cw, TH, cfg.accent());
				Ui.softOutline(c, bx, by, cw, TH, cfg.accent());
			}
			int cy = Math.max(top, by), ch = Math.min(top + vis, by + TH) - cy;
			if (ch > 0 && o != null) addSelf(bx, cy, cw, ch, () -> Bot.set(part() + ".bild", id));
		}
		c.disableScissor();
		scrollbar(c, x + w - 4, top, vis, glide, max);
	}
}
