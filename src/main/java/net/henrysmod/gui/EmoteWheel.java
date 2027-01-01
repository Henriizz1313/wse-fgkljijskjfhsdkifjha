package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.CosmeticFeature;
import net.henrysmod.Cosmetics;
import net.henrysmod.Emotes;
import net.henrysmod.HenrysMod;
import net.henrysmod.Lang;
import net.henrysmod.License;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.InputUtil;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Das runde Emote-Menü: offen, solange die Taste gedrückt ist. Mit dem Mausrad blättert man durch die Seiten. */
public class EmoteWheel extends Screen {
	/** Nach dem Loslassen wieder bereit (Tasten-Wiederholung soll das Rad nicht neu öffnen). */
	private static boolean armed = true;
	static java.util.function.BooleanSupplier held = EmoteWheel::down;

	private final Config cfg = Config.get();
	/** Zuletzt offene Seite (Nummer in Config.emoPages), bleibt bis zum nächsten Öffnen. */
	static int page;

	/** Die Seiten, auf denen etwas liegt. */
	private final List<Integer> full = filled();
	private List<Emotes.Emote> list;
	private long turned = -10_000;
	private int dir;
	private double wheel;
	private final float[] big = new float[Emotes.MAX];
	private final long born = Util.getMeasuringTimeMs();
	private long last = born;
	private float mid;
	private int over = -1;

	public EmoteWheel() {
		super(Text.literal("Emotes"));
		if (!full.contains(page)) page = full.isEmpty() ? 0 : full.get(0);
		list = chosen(page);
	}

	/** Alle Seiten, mindestens eine; die alte Auswahl ohne Seiten wird dabei übernommen. */
	static List<List<String>> pages() {
		Config cfg = Config.get();
		if (cfg.emoPages == null) cfg.emoPages = new ArrayList<>();
		List<List<String>> l = cfg.emoPages;
		l.removeIf(java.util.Objects::isNull);
		if (l.isEmpty() && cfg.emoSel != null) {
			for (int i = 0; i < cfg.emoSel.size(); i += Emotes.MAX) l.add(new ArrayList<>(cfg.emoSel.subList(i, Math.min(cfg.emoSel.size(), i + Emotes.MAX))));
			cfg.emoSel.clear();
		}
		if (l.isEmpty()) l.add(new ArrayList<>());
		return l;
	}

	private static List<Integer> filled() {
		List<Integer> l = new ArrayList<>();
		for (int i = 0; i < pages().size(); i++) if (!chosen(i).isEmpty()) l.add(i);
		return l;
	}

	static List<Emotes.Emote> chosen(int page) {
		List<Emotes.Emote> l = new ArrayList<>();
		if (page < 0 || page >= pages().size()) return l;
		for (String id : pages().get(page)) {
			Emotes.Emote e = Emotes.find(id);
			if (e != null && l.size() < Emotes.MAX && !l.contains(e)) l.add(e);
		}
		return l;
	}

	/** Ist die eingestellte Taste gerade wirklich unten? */
	private static boolean down() {
		MinecraftClient mc = MinecraftClient.getInstance();
		InputUtil.Key k = net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper.getBoundKeyOf(HenrysMod.emoteKey);
		long h = mc.getWindow().getHandle();
		if (k.getCategory() == InputUtil.Type.MOUSE) return GLFW.glfwGetMouseButton(h, k.getCode()) == GLFW.GLFW_PRESS;
		return k.getCategory() == InputUtil.Type.KEYSYM && k.getCode() > 0 && GLFW.glfwGetKey(h, k.getCode()) == GLFW.GLFW_PRESS;
	}

	public static void tick(MinecraftClient mc) {
		boolean open = false;
		while (HenrysMod.emoteKey.wasPressed()) open = true;
		if (open && armed && mc.currentScreen == null && mc.player != null && License.ok() && Config.on("emotes")) {
			armed = false;
			// beim ersten Mal erst aussuchen, was ins Rad soll
			mc.setScreen(filled().isEmpty() ? new EmoteScreen(null) : new EmoteWheel());
		} else if (!held.getAsBoolean()) armed = true;
	}

	@Override
	public boolean shouldPause() {
		return false;
	}

	@Override
	public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		float a = Math.min(1, (Util.getMeasuringTimeMs() - born) / 180f);
		c.fill(0, 0, width, height, Ui.alpha(0x05050A, Math.round(0x70 * a)));
	}

	private float radius() {
		return Math.min(width, height) * 0.40f;
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		long now = Util.getMeasuringTimeMs();
		float dt = Math.min(0.1f, (now - last) / 1000f), ease = 1 - (float) Math.exp(-dt * 16);
		last = now;
		if (now - born > 60 && !held.getAsBoolean()) {
			if (cfg.emoRelease && over >= 0 && over < list.size()) pick(over);
			else close();
			return;
		}
		renderBackground(c, mouseX, mouseY, delta);
		float in = Math.min(1, (now - born) / 220f), grow = 1 - (1 - in) * (1 - in) * (1 - in), cx = width / 2f, cy = height / 2f;
		float r1 = radius() * (0.55f + 0.45f * grow), r0 = r1 * 0.36f;
		int n = Emotes.MAX, acc = cfg.accent(), alpha = Math.round(255 * grow);
		double slice = Math.PI * 2 / n, mx = mouseX - cx, my = mouseY - cy, dist = Math.hypot(mx, my);
		double ang = Math.atan2(mx, -my);
		int was = over;
		over = dist < r0 * 0.95 ? -1 : Math.floorMod((int) Math.round(ang / slice), n);
		if (over != was && over >= 0 && over < list.size()) net.minecraft.client.MinecraftClient.getInstance().getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.BLOCK_NOTE_BLOCK_HAT.value(), 1.8f, 0.12f));
		boolean centre = dist < r0 * 0.95;
		mid += ((centre ? 1 : 0) - mid) * ease;
		for (int i = 0; i < n; i++) {
			boolean free = i >= list.size();
			big[i] += ((i == over ? free ? 0.35f : 1 : 0) - big[i]) * ease;
			double a = i * slice, gap = 1.6 / r1;
			float out = r1 + big[i] * r1 * 0.11f;
			int hi = Ui.lerp(0x1A1A26, acc, 0.75f * big[i]), lo = Ui.lerp(0x0C0C14, acc, 0.35f * big[i]);
			int al = Math.round(((free ? 0x70 : 0xB8) + 0x30 * big[i]) * grow);
			if (big[i] > 0.02f) Ui.ring(c, cx, cy, out, out + 5, a - slice / 2 + gap, a + slice / 2 - gap, Ui.alpha(acc, Math.round(0x90 * big[i] * grow)), Ui.alpha(acc, 0));
			Ui.ring(c, cx, cy, r0 + 3, out, a - slice / 2 + gap, a + slice / 2 - gap, Ui.alpha(lo, al), Ui.alpha(hi, al));
			Ui.ring(c, cx, cy, out - 1.3f, out, a - slice / 2 + gap, a + slice / 2 - gap, Ui.alpha(Ui.lerp(0x5A5A70, acc, 0.4f + 0.6f * big[i]), alpha), Ui.alpha(Ui.lerp(0x5A5A70, acc, 0.4f + 0.6f * big[i]), alpha));
		}
		// Mitte: Name vom Emote unter der Maus, ohne eins der Knopf zum Ändern
		Ui.ring(c, cx, cy, 0, r0 - 1, 0, Math.PI * 2, Ui.alpha(Ui.lerp(0x12121C, acc, 0.35f * mid), Math.round(0xD0 * grow)), Ui.alpha(Ui.lerp(0x0A0A12, acc, 0.25f * mid), Math.round(0xD0 * grow)));
		Ui.ring(c, cx, cy, r0 - 2, r0 - 1, 0, Math.PI * 2, Ui.alpha(acc, Math.round(0xC0 * grow)), Ui.alpha(acc, Math.round(0xC0 * grow)));
		if (grow > 0.5f) {
			if (over >= list.size()) {
				fit(c, Lang.t("Freier Platz"), cx, cy - 7, r0 * 1.6f, 0xFFFFFFFF);
				fit(c, Lang.t("Klicken zum Füllen"), cx, cy + 5, r0 * 1.5f, 0xFF9C9CB0);
			} else if (over >= 0) {
				fit(c, Lang.t(list.get(over).name()), cx, cy - 7, r0 * 1.65f, 0xFFFFFFFF);
				fit(c, Lang.t(cfg.emoRelease ? "Loslassen" : "Klicken"), cx, cy + 5, r0 * 1.1f, 0xFF9C9CB0);
			} else {
				fit(c, Lang.t("Auswahl"), cx, cy - 7, r0 * 1.5f, 0xFFFFFFFF);
				fit(c, Lang.t("ändern"), cx, cy + 4, r0 * 1.1f, 0xFF9C9CB0);
			}
		}
		dots(c, cx, cy + radius() * 1.11f + 9, grow);
		// beim Blättern drehen sich die neuen Emotes in ihre Felder
		float in2 = Math.min(1, (now - turned) / 260f), turn = (1 - in2) * (1 - in2) * (1 - in2);
		double t = (now - born) / 1000.0;
		for (int i = 0; i < n; i++) {
			double a = i * slice + dir * turn * slice * 0.9;
			if (i >= list.size()) {
				float pr = (r0 + r1) / 2 + r1 * 0.04f;
				if (grow > 0.5f) fit(c, "+", cx + (float) Math.sin(i * slice) * pr, cy - (float) Math.cos(i * slice) * pr - 4, 20, Ui.lerp(0xFF55556A, 0xFFFFFFFF, big[i] * 2.5f));
				continue;
			}
			float k = 1 + 0.30f * big[i], r = (r0 + r1) / 2 + r1 * (0.04f + 0.05f * big[i]), box = Math.min((r1 - r0) * 0.56f, (float) Math.sin(slice / 2) * r * 1.02f) * k * (1 - 0.45f * turn);
			float x = cx + (float) Math.sin(a) * r, y = cy - (float) Math.cos(a) * r;
			Emotes.Emote e = list.get(i);
			if (grow > 0.35f) show(c, e, x, y, box * grow, box * 0.74f * grow, e.view(), t + i * 0.37);
		}
	}

	/** Dein Spieler macht das Emote an dieser Stelle vor. */
	static void show(DrawContext c, Emotes.Emote e, float x, float y, float half, float size, float yaw, double t) {
		if (Emotes.duo(e)) {
			// zwei Figuren nebeneinander, die sich anschauen; kleiner, wenn sie weit auseinander stehen
			float gap = Emotes.gap(e), k = Math.min(0.92f, 1.9f / (gap + 0.75f)), turn = (float) Math.toRadians(yaw), dx = gap / 2 * size * k * (float) Math.sin(turn);
			for (int i = 0; i < 2; i++) {
				boolean second = i == 1;
				float cx = x + (second ? -dx : dx);
				StudioScreen.player(c, Math.round(cx - half), Math.round(y - half), Math.round(cx + half), Math.round(y + half), size * k, second ? yaw - 180 : yaw, 9, 1, st -> {
					CosmeticFeature.PREVIEW.put(st, new Cosmetics.Profile());
					Emotes.preview(st, e, t, second);
				});
			}
			return;
		}
		float[] zoom = Emotes.zoom(e);
		StudioScreen.player(c, Math.round(x - half), Math.round(y - half), Math.round(x + half), Math.round(y + half), size * zoom[0], yaw, 9, zoom[1], st -> {
			CosmeticFeature.PREVIEW.put(st, new Cosmetics.Profile());
			Emotes.preview(st, e, t);
		});
	}

	/** Punkte für die Seiten und darunter, welche gerade offen ist. */
	private void dots(DrawContext c, float cx, float y, float grow) {
		int n = full.size(), at = full.indexOf(page);
		if (n < 2 || grow < 0.5f) return;
		y = Math.min(y, height - 18);
		String s = Lang.t("Seite") + " " + (at + 1) + "/" + n + " · " + Lang.t("Mausrad = blättern");
		int half = Math.max(textRenderer.getWidth(BaseScreen.styled(s, cfg.font)) / 2, n * 6) + 9, x = Math.round(cx) - (n - 1) * 5, yy = Math.round(y);
		Ui.rrad(c, Math.round(cx) - half, yy - 7, half * 2, 25, 8, 0xD0101018);
		for (int i = 0; i < n; i++) {
			int r = i == at ? 3 : 2;
			Ui.rrad(c, x + i * 10 - r, yy - r, r * 2, r * 2, r, i == at ? Ui.alpha(cfg.accent(), 255) : 0xB0A0A0B4);
		}
		fit(c, s, cx, yy + 6, width * 0.8f, 0xFFC8C8D6);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double h, double v) {
		// feine Räder und Touchpads schicken viele kleine Schritte
		if (v * wheel < 0) wheel = 0;
		wheel += v;
		if (Math.abs(wheel) < 0.99) return true;
		int step = wheel < 0 ? 1 : -1;
		wheel = 0;
		if (full.size() < 2) return true;
		page = full.get(Math.floorMod(full.indexOf(page) + step, full.size()));
		list = chosen(page);
		dir = step;
		turned = Util.getMeasuringTimeMs();
		client.getSoundManager().play(net.minecraft.client.sound.PositionedSoundInstance.ui(net.minecraft.sound.SoundEvents.ITEM_BOOK_PAGE_TURN, 1.3f, 0.35f));
		return true;
	}

	private void fit(DrawContext c, String s, float x, float y, float w, int col) {
		Text tx = BaseScreen.styled(s, cfg.font);
		float k = Math.min(1, w / Math.max(1, textRenderer.getWidth(tx)));
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y + 4 * (1 - k));
		c.getMatrices().scale(k, k);
		c.drawCenteredTextWithShadow(textRenderer, tx, 0, 0, col);
		c.getMatrices().popMatrix();
	}

	private void pick(int i) {
		Ui.click();
		close();
		Emotes.start(list.get(i));
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (click.button() != 0) return true;
		double mx = click.x() - width / 2.0, my = click.y() - height / 2.0, d = Math.hypot(mx, my);
		if (d < radius() * 0.36 * 0.95) {
			Ui.click();
			client.setScreen(new EmoteScreen(null));
			return true;
		}
		int i = Math.floorMod((int) Math.round(Math.atan2(mx, -my) / (Math.PI * 2 / Emotes.MAX)), Emotes.MAX);
		if (i < list.size()) pick(i);
		else {
			Ui.click();
			client.setScreen(new EmoteScreen(null));
		}
		return true;
	}
}
