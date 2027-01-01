package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Emotes;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Emotes aussuchen: je acht kommen auf eine Seite vom Rad. */
public class EmoteScreen extends BaseScreen {
	private static final int CW = 74, CH = 88, GAP = 6, SIDE = 178, GREEN = 0xFF5EE6B4;
	/** Gewählte Gruppe, -1 = alle. */
	private static int cat = -1;

	private record Live(Emotes.Emote e, int x, int y, int w, int h, float yaw, boolean card) {}

	private final List<Live> live = new ArrayList<>();
	private float scroll, anim;
	private int clipY0, clipY1;
	/** 1 = Taste fürs Rad, 2 = Taste zum Mitmachen wird gerade neu gewählt. */
	private int listen;
	private String big = "";
	private final long born = Util.getMeasuringTimeMs();
	private long fullMs = -10_000, delMs = -10_000;

	public EmoteScreen(Screen parent) {
		super("Emotes", parent);
		pw = 640;
		ph = 370;
		glass = true;
	}

	@Override
	protected void onScroll(double v) {
		// rechts über dem Rad blättert das Mausrad die Seiten
		if (mx >= px + pw - SIDE - 12) go(EmoteWheel.page + (v < 0 ? 1 : -1));
		else scroll -= (float) v * (CH + GAP) * .7f;
	}

	private void go(int page) {
		EmoteWheel.page = Math.floorMod(page, EmoteWheel.pages().size());
		delMs = fullMs = -10_000;
	}

	private void addPage() {
		var l = EmoteWheel.pages();
		if (l.size() >= Emotes.PAGES) return;
		l.add(new ArrayList<>());
		go(l.size() - 1);
		Config.save();
	}

	/** Seite löschen; liegt etwas darauf, erst beim zweiten Klick. */
	private void delPage() {
		var l = EmoteWheel.pages();
		long now = Util.getMeasuringTimeMs();
		if (!l.get(EmoteWheel.page).isEmpty() && now - delMs > 3000) {
			delMs = now;
			return;
		}
		l.remove(EmoteWheel.page);
		if (l.isEmpty()) l.add(new ArrayList<>());
		go(Math.min(EmoteWheel.page, l.size() - 1));
		Config.save();
	}

	private void flip(Emotes.Emote e) {
		List<String> ids = EmoteWheel.pages().get(EmoteWheel.page);
		if (!ids.remove(e.id())) {
			if (EmoteWheel.chosen(EmoteWheel.page).size() >= Emotes.MAX) {
				fullMs = Util.getMeasuringTimeMs();
				return;
			}
			ids.add(e.id());
		}
		cfg.modules.put("emotes", true);
		Config.save();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (EmoteWheel.page >= EmoteWheel.pages().size()) EmoteWheel.page = 0;
		live.clear();
		Ui.rrad(c, px, py, pw, ph, 10, 0x9A0A0A12);
		header(c, "Emotes");
		String[] names = new String[Emotes.CATS.length + 1];
		names[0] = "Alle";
		System.arraycopy(Emotes.CATS, 0, names, 1, Emotes.CATS.length);
		tabs(c, px + 14, py + 38, 18, names, cat + 1, i -> {
			cat = i - 1;
			scroll = anim = 0;
		});
		int gx = px + 14, gy = py + 64, gw = pw - SIDE - 40, gh = ph - 64 - 26, cols = (gw + GAP) / (CW + GAP);
		List<Emotes.Emote> l = Emotes.all().stream().filter(e -> cat < 0 || e.cat() == cat).toList(), sel = EmoteWheel.chosen(EmoteWheel.page);
		float max = Math.max(0, (l.size() + cols - 1) / cols * (CH + GAP) - GAP - gh);
		scroll = Math.max(0, Math.min(max, scroll));
		anim = glide(anim, scroll);
		clipY0 = gy;
		clipY1 = gy + gh;
		c.enableScissor(gx - 3, gy, gx + gw + 3, gy + gh);
		for (int i = 0; i < l.size(); i++) {
			int x = gx + i % cols * (CW + GAP), y = gy + 2 + Math.round(i / cols * (CH + GAP) - anim);
			if (y + CH >= gy && y <= gy + gh) card(c, l.get(i), x, y, gy, gy + gh, sel);
		}
		c.disableScissor();
		if (max > 0) scrollbar(c, gx + gw + 6, gy, gh, anim, max);
		side(c, px + pw - SIDE - 12, py + 38, SIDE, ph - 50, sel);
		boolean full = Util.getMeasuringTimeMs() - fullMs < 3000, del = Util.getMeasuringTimeMs() - delMs < 3000;
		textFit(c, del ? "Nochmal auf × klicken löscht die ganze Seite" : full ? "Die Seite ist voll (8). Mit + machst du eine neue." : sel.isEmpty() ? "Klick die Emotes an, die auf diese Seite sollen (bis zu 8)" : cat == 5 ? "Anmachen, warten, ein anderer mit der Mod drückt die Mitmach-Taste" : "Klick = ins Rad oder wieder raus", gx, py + ph - 17, gw, full || del ? 0xFFFF7A8A : 0xFF9999AA);
	}

	private void card(DrawContext c, Emotes.Emote e, int x, int y, int top, int bottom, List<Emotes.Emote> sel) {
		boolean in = my >= top && my < bottom;
		int no = sel.indexOf(e);
		float hv = in ? hover(x, y, CW, CH) : 0;
		if (no >= 0) Ui.rrad(c, x - 2, y - 2, CW + 4, CH + 4, 9, GREEN);
		Ui.card(c, x, y, CW, CH, 8, hv);
		live.add(new Live(e, x + 2, y + 2, CW - 4, CH - 16, e.view(), true));
		centeredFit(c, e.name(), x + CW / 2, y + CH - 12, CW - 6, no >= 0 ? GREEN : Ui.lerp(0xFFCFCFDC, 0xFFFFFFFF, hv));
		if (!in) return;
		if (hit(x, y, CW, CH)) big = e.id();
		addSelf(x, Math.max(y, top), CW, Math.min(y + CH, bottom) - Math.max(y, top), () -> flip(e));
	}

	private void side(DrawContext c, int x, int y, int w, int h, List<Emotes.Emote> sel) {
		Ui.rrad(c, x, y, w, h, 9, 0x80101018);
		Emotes.Emote e = Emotes.find(big);
		if (e == null) e = sel.isEmpty() ? Emotes.all().get(0) : sel.get(0);
		live.add(new Live(e, x + 4, y + 2, w - 8, 120, (float) (e.view() + 20 * Math.sin(Util.getMeasuringTimeMs() / 1900.0)), false));
		centeredFit(c, e.name(), x + w / 2, y + 122, w - 12, 0xFFFFFFFF);
		// kleine Liste vom Rad: Klick nimmt das Emote wieder raus
		int ly = y + 138;
		int count = EmoteWheel.pages().size(), hy = ly - 3;
		btn(c, x + 8, hy, 16, 14, "<", () -> go(EmoteWheel.page - 1));
		centeredFit(c, net.henrysmod.Lang.t("Seite") + " " + (EmoteWheel.page + 1) + "/" + count, x + 58, ly, 62, 0xFFFFFFFF);
		btn(c, x + 92, hy, 16, 14, ">", () -> go(EmoteWheel.page + 1));
		if (count < Emotes.PAGES) btn(c, x + w - 46, hy, 18, 14, "+", this::addPage);
		btn(c, x + w - 26, hy, 18, 14, "×", this::delPage);
		int cw = (w - 20) / 2;
		for (int i = 0; i < Emotes.MAX; i++) {
			int bx = x + 8 + i % 2 * (cw + 4), by = ly + 16 + i / 2 * 15;
			if (i >= sel.size()) {
				Ui.rrad(c, bx, by, cw, 13, 5, 0x30FFFFFF);
				continue;
			}
			Emotes.Emote s = sel.get(i);
			float hv = hover(bx, by, cw, 13);
			Ui.rrad(c, bx, by, cw, 13, 5, Ui.lerpA(Ui.alpha(cfg.accent(), 0x70), 0xA0C04050, hv));
			textFit(c, s.name(), bx + 5, by + 3, cw - 16, 0xFFFFFFFF);
			text(c, "×", bx + cw - 9, by + 3, Ui.lerp(0xFFB0B0C0, 0xFFFFFFFF, hv));
			addSelf(bx, by, cw, 13, () -> flip(s));
		}
		int by = ly + 92;
		int hw = (w - 20) / 2;
		btn(c, x + 8, by, hw, 16, listen == 1 ? "Taste …" : net.henrysmod.Lang.t("Rad") + ": " + HenrysMod.emoteKey.getBoundKeyLocalizedText().getString(), () -> listen = 1);
		btn(c, x + 12 + hw, by, hw, 16, listen == 2 ? "Taste …" : net.henrysmod.Lang.t("Mitmachen") + ": " + HenrysMod.joinKey.getBoundKeyLocalizedText().getString(), () -> listen = 2);
		btn(c, x + 8, by + 19, w - 16, 16, new String[]{"Kamera: von vorne", "Kamera: von hinten", "Kamera: nicht ändern"}[Math.floorMod(cfg.emoCam, 3)], () -> {
			cfg.emoCam = (cfg.emoCam + 1) % 3;
			Config.save();
		});
		toggle(c, x + 8, by + 38, w - 16, 16, "Beim Loslassen abspielen", cfg.emoRelease, () -> {
			cfg.emoRelease = !cfg.emoRelease;
			Config.save();
		});
		toggle(c, x + 8, by + 57, w - 16, 16, "Rauch und Funken", cfg.emoFx, () -> {
			cfg.emoFx = !cfg.emoFx;
			Config.save();
		});
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (listen == 0) return super.keyPressed(in);
		KeyBinding k = listen == 1 ? HenrysMod.emoteKey : HenrysMod.joinKey;
		listen = 0;
		if (in.key() == GLFW.GLFW_KEY_ESCAPE) return true;
		k.setBoundKey(InputUtil.fromKeyCode(in));
		KeyBinding.updateKeysByCode();
		client.options.write();
		return true;
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		if (client.player == null) return;
		double t = (Util.getMeasuringTimeMs() - born) / 1000.0;
		for (Live l : live) {
			if (l.card()) c.enableScissor(0, real(clipY0), width, real(clipY1));
			float cx = (real(l.x()) + real(l.x() + l.w())) / 2f, cy = (real(l.y()) + real(l.y() + l.h())) / 2f;
			EmoteWheel.show(c, l.e(), cx, cy, l.card() ? l.w() * s / 2 : l.h() * s / 2, l.h() * (l.card() ? 0.37f : 0.35f) * s, l.yaw(), t);
			if (l.card()) c.disableScissor();
		}
	}
}
