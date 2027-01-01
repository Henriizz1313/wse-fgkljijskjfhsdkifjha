package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Figures;
import net.henrysmod.OwnModels;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.Util;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** 3D-Modelle: Figuren zum Anklicken, die den Skin ersetzen; eigene Modelle lassen sich reinziehen. */
public class FiguresScreen extends BaseScreen {
	private static final int CW = 78, CH = 92, GAP = 7, SIDE = 158, GREEN = 0xFF5EE6B4;
	/** Gewähltes Thema: "" = alle, "own" = eigene. */
	private static String theme = "";

	private float scroll, anim, chipX = -1, chipW, turn = 20;
	private long statusAt;
	private String status = "";
	private boolean bad, busy;

	private record Live(String id, int x, int y, int w, int h, float yaw) {}

	private final List<Live> live = new ArrayList<>();
	private int clipY0, clipY1;

	public FiguresScreen(Screen parent) {
		super("3D-Modelle", parent);
		pw = 640;
		ph = 370;
		glass = true;
	}

	private void say(String s, boolean error) {
		status = s;
		bad = error;
		statusAt = Util.getMeasuringTimeMs();
	}

	private static String label(String id) {
		if (id == null || id.isEmpty()) return "Mein Skin";
		if (id.startsWith(OwnModels.OWN)) return OwnModels.label(id);
		Figures.Figure f = Figures.find(id);
		return f == null ? "Mein Skin" : f.name;
	}

	private List<String> ids() {
		List<String> l = new ArrayList<>();
		if (theme.isEmpty()) l.add("");
		if (theme.isEmpty() || theme.equals("own")) l.addAll(OwnModels.all());
		for (Figures.Theme t : Figures.THEMES) if (theme.isEmpty() || theme.equals(t.id())) for (Figures.Figure f : Figures.all()) if (f.theme.equals(t.id())) l.add(f.id);
		if (theme.isEmpty() || theme.equals("own")) l.add("+");
		return l;
	}

	private void pick(String id) {
		cfg.figure = id;
		cfg.modules.put("figures", true);
		Config.save();
		say(id.isEmpty() ? "Du trägst wieder deinen normalen Skin" : "Du bist jetzt: " + label(id), false);
	}

	@Override
	protected void onScroll(double v) {
		scroll -= (float) v * (CH + GAP) * .7f;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		live.clear();
		Ui.rrad(c, px, py, pw, ph, 10, 0x9A0A0A12);
		header(c, "3D-Modelle");
		chips(c);
		int gx = px + 14, gy = py + 64, gw = pw - SIDE - 40, gh = ph - 64 - 26, cols = (gw + GAP) / (CW + GAP);
		List<String> ids = ids();
		int rows = (ids.size() + cols - 1) / cols;
		float max = Math.max(0, rows * (CH + GAP) - GAP - gh);
		scroll = Math.max(0, Math.min(max, scroll));
		anim = glide(anim, scroll);
		clipY0 = gy;
		clipY1 = gy + gh;
		c.enableScissor(gx - 3, gy, gx + gw + 3, gy + gh);
		for (int i = 0; i < ids.size(); i++) {
			int x = gx + i % cols * (CW + GAP), y = gy + 2 + Math.round(i / cols * (CH + GAP) - anim);
			if (y + CH < gy || y > gy + gh) continue;
			card(c, ids.get(i), x, y, gy, gy + gh);
		}
		c.disableScissor();
		if (max > 0) scrollbar(c, gx + gw + 6, gy, gh, anim, max);
		side(c, px + pw - SIDE - 12, py + 38, SIDE, ph - 50);
		boolean fresh = !status.isEmpty() && Util.getMeasuringTimeMs() - statusAt < 7000;
		textFit(c, busy ? "Modell wird gelesen …" : fresh ? status : "Klick = anziehen · eigenes Modell oder Skin-Bild einfach reinziehen", gx, py + ph - 17, gw, busy ? 0xFFFFFFFF : !fresh ? 0xFF9999AA : bad ? 0xFFFF7A8A : 0xFF9CFFB0);
	}

	private void chips(DrawContext c) {
		List<String[]> l = new ArrayList<>();
		l.add(new String[]{"", "Alle"});
		for (Figures.Theme t : Figures.THEMES) l.add(new String[]{t.id(), t.name()});
		l.add(new String[]{"own", "Eigene"});
		int total = 0, w = pw - SIDE - 40, x = px + 14, y = py + 38;
		for (String[] t : l) total += textRenderer.getWidth(tx(t[1]));
		float pad = (w - total * .85f) / l.size();
		Ui.rrad(c, x, y, w, 18, 9, 0x70101018);
		for (int pass = 0; pass < 2; pass++) {
			float cx = x;
			for (String[] t : l) {
				float cw = textRenderer.getWidth(tx(t[1])) * .85f + pad;
				boolean on = t[0].equals(theme);
				if (pass == 0 && on) {
					chipX = chipX < 0 ? cx : glide(chipX, cx);
					chipW = chipW <= 0 ? cw : glide(chipW, cw);
					Ui.rrad(c, Math.round(chipX), y, Math.round(chipW), 18, 9, Ui.alpha(cfg.accent(), 0xC0));
				}
				if (pass == 1) {
					c.getMatrices().pushMatrix();
					c.getMatrices().translate(cx + pad / 2, y + 5.5f);
					c.getMatrices().scale(.85f, .85f);
					c.drawTextWithShadow(textRenderer, tx(t[1]), 0, 0, on ? 0xFFFFFFFF : hit(Math.round(cx), y, Math.round(cw), 18) ? 0xFFE0E0F0 : 0xFF9A9AAE);
					c.getMatrices().popMatrix();
					if (!on) addSelf(Math.round(cx), y, Math.round(cw), 18, () -> {
						theme = t[0];
						scroll = anim = 0;
					});
				}
				cx += cw;
			}
		}
	}

	private void card(DrawContext c, String id, int x, int y, int top, int bottom) {
		boolean in = my >= top && my < bottom, plus = id.equals("+"), sel = !plus && id.equals(cfg.figure == null ? "" : cfg.figure);
		float hv = in ? hover(x, y, CW, CH) : 0;
		if (sel) Ui.rrad(c, x - 2, y - 2, CW + 4, CH + 4, 9, GREEN);
		Ui.card(c, x, y, CW, CH, 8, hv);
		if (plus) {
			bigCentered(c, "+", x + CW / 2, y + 20, 2.4f, Ui.lerp(0xFF9A9AAE, 0xFFFFFFFF, hv));
			small(c, "Eigenes Modell", x + CW / 2, y + 52, 0xFFFFFFFF);
			small(c, "hier reinziehen", x + CW / 2, y + 62, 0xFF9A9AAE);
			small(c, "Ordner öffnen", x + CW / 2, y + CH - 12, Ui.lerp(0xFF7C7C8E, cfg.accent(), hv));
			if (in) addSelf(x, Math.max(y, top), CW, Math.min(y + CH, bottom) - Math.max(y, top), () -> {
				try {
					Files.createDirectories(OwnModels.dir());
					Util.getOperatingSystem().open(OwnModels.dir().toUri());
				} catch (Exception ignored) {
					// kein Dateimanager
				}
			});
			return;
		}
		boolean own = id.startsWith(OwnModels.OWN);
		String err = own ? OwnModels.error(id) : null;
		if (err != null) small(c, "Fehler", x + CW / 2, y + 40, 0xFFFF7A8A);
		else if (Figures.find(id) != null) picture(c, Figures.find(id), x + CW / 2f, y + 2 - 2 * hv, CH - 16 + 4 * hv);
		else if (client.player == null) GlintPreview.drawSkin(c, x + CW / 2 - 24, y + 4, 48, CH - 22);
		else live.add(new Live(id, x + 2, y + 3, CW - 4, CH - 18, (float) (Math.sin(Util.getMeasuringTimeMs() / 1300.0 + id.hashCode() % 11) * (22 + 14 * hv))));
		small(c, label(id), x + CW / 2, y + CH - 12, sel ? GREEN : Ui.lerp(0xFFCFCFDC, 0xFFFFFFFF, hv));
		if (in) {
			addSelf(x, Math.max(y, top), CW, Math.min(y + CH, bottom) - Math.max(y, top), () -> pick(id));
			if (own && hv > 0.1f && y + 4 >= top) btn(c, x + CW - 15, y + 4, 11, 11, "×", () -> {
				OwnModels.delete(id);
				cfg.figSet.remove(id);
				if (id.equals(cfg.figure)) cfg.figure = "";
				Config.save();
				say(OwnModels.label(id) + " gelöscht", false);
			});
		}
	}

	/** Bild einer Figur, oben in der Mitte bei cx, h hoch. */
	private void picture(DrawContext c, Figures.Figure f, float cx, float y, float h) {
		float w = h * .8f;
		new Quads(c, f.picture()).rect(cx - w / 2, y, w, h, 0, 0, 1, 1, 0xFFFFFFFF, 0xFFFFFFFF).draw();
	}

	private void small(DrawContext c, String t, int cx, int y, int color) {
		String s = net.henrysmod.Lang.t(t);
		float k = Math.min(.8f, (CW - 6) / (float) Math.max(1, textRenderer.getWidth(tx(s))));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(cx, y);
		c.getMatrices().scale(k, k);
		c.drawCenteredTextWithShadow(textRenderer, tx(s), 0, 0, color);
		c.getMatrices().popMatrix();
	}

	private void side(DrawContext c, int x, int y, int w, int h) {
		Ui.rrad(c, x, y, w, h, 9, 0x80101018);
		String id = cfg.figure == null ? "" : cfg.figure;
		boolean own = id.startsWith(OwnModels.OWN), en = Config.on("figures");
		int stage = h - (own ? 130 : 98);
		if (client.player != null) live.add(new Live(en ? id : "", x + 4, y + 4, w - 8, stage - 8, turn));
		else {
			Figures.Figure f = Figures.find(id);
			if (f != null) picture(c, f, x + w / 2f, y + 6, stage - 12);
		}
		centeredFit(c, label(id), x + w / 2, y + stage - 2, w - 12, 0xFFFFFFFF);
		int by = y + stage + 11;
		if (own) {
			float[] set = cfg.figSet(id);
			btn(c, x + 8, by, 44, 16, "Drehen", () -> {
				cfg.figSet.put(id, new float[]{(set[0] + 90) % 360, set[1]});
				Config.save();
			});
			slider(c, "figsize", x + 60, by + 8, w - 70, "Größe", 0.5f, 1.5f, set[1], v -> cfg.figSet.put(id, new float[]{set[0], v}), v -> pct(v));
			by += 32;
		}
		toggle(c, x + 8, by, w - 16, 16, "Rüstung zeigen", cfg.figArmor, () -> {
			cfg.figArmor = !cfg.figArmor;
			Config.save();
		});
		toggle(c, x + 8, by + 20, w - 16, 16, "Anderen zeigen", cfg.onlineCos, () -> {
			cfg.onlineCos = !cfg.onlineCos;
			Config.save();
		});
		toggle(c, x + 8, by + 40, w - 16, 16, "Andere sehen", cfg.onlineSee, () -> {
			cfg.onlineSee = !cfg.onlineSee;
			Config.save();
		});
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w / 2f, by + 62);
		c.getMatrices().scale(.7f, .7f);
		c.drawCenteredTextWithShadow(textRenderer, tx(own ? "Eigene Modelle siehst nur du" : "Freunde mit der Mod sehen dich so"), 0, 0, 0xFF9999AA);
		c.getMatrices().popMatrix();
		if (client.currentScreen == this && hit(x, y, w, stage - 6)) turn += (float) ((mx - x - w / 2.0) / w * 2.4);
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		for (Live l : live) {
			boolean card = l.w() < SIDE - 20;
			if (card) c.enableScissor(0, real(clipY0), width, real(clipY1));
			int size = Math.round(l.h() * (card ? .36f : .33f) * s);
			CosmeticsScreen.figure = l.id();
			try {
				CosmeticsScreen.drawSpinning(c, real(l.x()), real(l.y()), real(l.x() + l.w()), real(l.y() + l.h()), size, l.yaw(), client.player, card ? new net.henrysmod.Cosmetics.Profile() : null);
			} finally {
				CosmeticsScreen.figure = null;
			}
			if (card) c.disableScissor();
		}
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		busy = true;
		OwnModels.add(paths, (id, err) -> {
			busy = false;
			if (id != null) {
				theme = "own";
				pick(id);
				say(OwnModels.label(id) + " ist jetzt deine Figur" + (err == null ? "" : " · " + err), false);
			} else say(err == null ? "Das geht nicht als 3D-Modell." : err, true);
		});
	}
}
