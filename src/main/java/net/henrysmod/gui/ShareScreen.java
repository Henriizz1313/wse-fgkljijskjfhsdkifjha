package net.henrysmod.gui;

import net.henrysmod.Shot;
import net.henrysmod.Tel;
import net.henrysmod.TelShare;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Aussuchen, was geteilt wird: ein einzelnes Fenster oder ein ganzer Monitor, mit Vorschau. Die Vorschau bleibt auf dem eigenen PC. */
public class ShareScreen extends BaseScreen {
	private record Item(Shot.Source src, Shot.Img img) {}

	private static int tab;
	private static final String[] NAMES = {"HD", "1K", "2K", "4K"};
	private static final int[] LINES = {720, 1080, 1440, 2160};
	private List<Item> items;
	private final List<Identifier> tex = new ArrayList<>();
	private Shot.Source sure;
	private boolean busy, gone;
	private long next;
	private int scroll, asked;

	public ShareScreen(Screen parent) {
		super("Bildschirm teilen", parent);
		pw = 224;
		ph = 404;
	}

	private static int level() {
		int q = net.henrysmod.Config.get().telQuality;
		return q >= 2160 ? 3 : q >= 1440 ? 2 : q >= 1080 ? 1 : 0;
	}

	static String sharpness() {
		return NAMES[level()];
	}

	static void next() {
		TelShare.quality(LINES[(level() + 1) % 4]);
	}

	private void load() {
		busy = true;
		boolean mon = tab == 1;
		int no = asked;
		CompletableFuture.supplyAsync(() -> {
			List<Item> l = new ArrayList<>();
			for (Shot.Source s : mon ? Shot.monitors() : Shot.windows()) if (l.size() < 40 && !gone) l.add(new Item(s, Shot.take(s, 192, 108)));
			return l;
		}).exceptionally(e -> List.of()).thenAccept(l -> client.execute(() -> {
			busy = false;
			next = Util.getMeasuringTimeMs() + 3000;
			if (gone) return;
			if (no != asked) {
				next = 0;
				return;
			}
			drop();
			items = l;
			for (int i = 0; i < l.size(); i++) tex.add(upload(i, l.get(i).img));
		}));
	}

	private Identifier upload(int i, Shot.Img m) {
		if (m == null) return null;
		NativeImage n = new NativeImage(m.w(), m.h(), false);
		for (int y = 0; y < m.h(); y++) for (int x = 0; x < m.w(); x++) n.setColorArgb(x, y, 0xFF000000 | m.rgb()[y * m.w() + x]);
		Identifier id = Identifier.of("henrysmod", "tel_wahl_" + i);
		client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "henrysmod auswahl", n));
		return id;
	}

	private void drop() {
		for (Identifier t : tex) if (t != null) client.getTextureManager().destroyTexture(t);
		tex.clear();
	}

	@Override
	protected void onScroll(double amount) {
		scroll -= (int) Math.signum(amount);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		if (Tel.state != Tel.State.TALK) {
			close();
			return;
		}
		if (!busy && Util.getMeasuringTimeMs() >= next && sure == null) load();
		header(c, "Bildschirm teilen");
		int cx = px + pw / 2;
		if (sure != null) {
			String[] t = {"Den ganzen Monitor teilen?", "Die anderen sehen dann wirklich alles:", "auch Nachrichten, E-Mails und", "Passwörter, die gerade offen sind."};
			for (int i = 0; i < t.length; i++) centeredFit(c, t[i], cx, py + 110 + i * 14 + (i > 0 ? 6 : 0), pw - 24, i == 0 ? 0xFFFFC04A : 0xFFFFFFFF);
			primary(c, px + 18, py + 200, pw - 36, 24, "Monitor teilen", 0xFFFF3B30, () -> go(sure));
			btn(c, px + 18, py + 230, pw - 36, 20, "Lieber nur ein Fenster", () -> {
				sure = null;
				pick(0);
			});
			return;
		}
		tabPad = 16;
		String[] names = {"Fenster", "Ganzer Monitor"};
		int tw = 0;
		for (String n : names) tw += textRenderer.getWidth(tx(n)) + tabPad;
		tabs(c, cx - tw / 2, py + 40, 17, names, tab, this::pick);
		centeredFit(c, tab == 0 ? "Die anderen sehen nur dieses eine Fenster" : "Die anderen sehen alles auf dem Monitor", cx, py + 64, pw - 20, tab == 0 ? 0xFFA0A0B4 : 0xFFFFC04A);
		if (items == null) {
			centeredFit(c, "Sucht offene Fenster", cx, py + 180, pw - 24, 0xFFFFFFFF);
			return;
		}
		if (items.isEmpty()) centeredFit(c, "Nichts zum Teilen gefunden", cx, py + 180, pw - 24, 0xFFFFFFFF);
		int cols = tab == 0 ? 2 : 1, gap = 8, w = (pw - 28 - (cols - 1) * gap) / cols, ih = w * 9 / 16, h = ih + 16, rows = (ph - 118) / (h + gap);
		int max = Math.max(0, (items.size() + cols - 1) / cols - rows);
		scroll = Math.max(0, Math.min(max, scroll));
		for (int i = 0; i < rows * cols && i + scroll * cols < items.size(); i++) {
			int n = i + scroll * cols, x = px + 14 + i % cols * (w + gap), y = py + 80 + i / cols * (h + gap);
			Item it = items.get(n);
			Ui.card(c, x - 2, y - 2, w + 4, h + 2, 7, hover(x, y, w, h));
			c.fill(x, y, x + w, y + ih, 0xFF08080C);
			Identifier t = tex.get(n);
			if (t != null) {
				float r = it.img.w() / (float) it.img.h();
				int iw = Math.min(w, Math.round(ih * r)), hh = Math.min(ih, Math.round(iw / r));
				c.drawTexture(net.minecraft.client.gl.RenderPipelines.GUI_TEXTURED, t, x + (w - iw) / 2, y + (ih - hh) / 2, 0f, 0f, iw, hh, iw, hh);
			}
			textFit(c, it.src.title(), x + 2, y + ih + 4, w - 4, 0xFFFFFFFF);
			addSelf(x, y, w, h, () -> {
				if (it.src.monitor()) sure = it.src;
				else go(it.src);
			});
		}
		if (max > 0) scrollbar(c, px + pw - 9, py + 80, ph - 140, scroll, max);
		int q = level(), bw = (pw - 28 - 12) / 4;
		for (int i = 0; i < 4; i++) {
			int n = LINES[i], x = px + 14 + i * (bw + 4);
			if (i == q) primary(c, x, py + 350, bw, 16, NAMES[i], 0xFF34C759, () -> TelShare.quality(n));
			else btn(c, x, py + 350, bw, 16, NAMES[i], () -> TelShare.quality(n));
		}
		toggle(c, px + 14, py + 369, pw - 28, 16, "Ton mitschicken", cfg.telShareSound, TelShare::sound);
	}

	private void pick(int i) {
		tab = i;
		items = null;
		drop();
		scroll = 0;
		asked++;
		next = 0;
	}

	private void go(Shot.Source s) {
		TelShare.start(s);
		close();
	}

	@Override
	public void removed() {
		gone = true;
		drop();
		super.removed();
	}
}
