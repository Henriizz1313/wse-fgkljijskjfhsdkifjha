package net.henrysmod.gui;

import net.henrysmod.CleanHit;
import net.henrysmod.Config;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;

/** Clean Hit: zwei echte Hände, die auf Klick einmal normal oder einmal mit Effekt schlagen, dazu fertige Schläge und Regler. */
public class CleanHitScreen extends BaseScreen {
	private static final Item[] SHOW = {Items.DIAMOND_SWORD, Items.NETHERITE_SWORD, Items.NETHERITE_AXE, Items.MACE, Items.TRIDENT, Items.STICK, Items.OBSIDIAN, Items.END_CRYSTAL};
	/** null = das, was du gerade in der Hand hältst. */
	private static Item item = Items.DIAMOND_SWORD;
	private static boolean slow;
	private boolean clean;
	/** Vergangene Zeit des Schlags in ms (mit Zeitlupe langsamer), unter 0 = noch keiner. */
	private float at = -1;
	private long last;

	public CleanHitScreen(Screen parent) {
		super("Clean Hit", parent);
		pw = 540;
		ph = 376;
	}

	private static boolean near(float a, float b) {
		return Math.abs(a - b) < 0.011f;
	}

	private void hitOnce(boolean effect) {
		clean = effect;
		at = 0;
		last = Util.getMeasuringTimeMs();
	}

	private ItemStack stack() {
		if (item != null) return new ItemStack(item);
		return client.player == null ? ItemStack.EMPTY : client.player.getMainHandStack();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Clean Hit");
		int x = px + 14, w = pw - 28;
		stage(c, x, py + 44, w, 146);

		int y = py + 196, bw = (w - 12 - 96) / 2;
		boolean run = at >= 0 && at < 900;
		if (run && !clean) primary(c, x, y, bw, 22, "Ohne Effekt simulieren", () -> hitOnce(false));
		else btn(c, x, y, bw, 22, "Ohne Effekt simulieren", () -> hitOnce(false));
		if (run && clean) primary(c, x + bw + 6, y, bw, 22, "Mit Effekt simulieren", () -> hitOnce(true));
		else btn(c, x + bw + 6, y, bw, 22, "Mit Effekt simulieren", () -> hitOnce(true));
		toggle(c, x + w - 96, y, 96, 22, "Zeitlupe", slow, () -> slow = !slow);

		items(c, x, py + 224, w);

		// fertige Schläge
		int n = CleanHit.PRESETS.length, pbw = (w - (n - 1) * 5) / n;
		for (int i = 0; i < n; i++) {
			CleanHit.Preset p = CleanHit.PRESETS[i];
			int bx = x + i * (pbw + 5);
			Runnable r = () -> {
				cfg.chPush = p.push();
				cfg.chSwing = p.swing();
				cfg.chDip = p.dip();
				cfg.chMs = p.ms();
				Config.save();
				hitOnce(true);
			};
			if (near(cfg.chPush, p.push()) && near(cfg.chSwing, p.swing()) && near(cfg.chDip, p.dip()) && cfg.chMs == p.ms()) primary(c, bx, py + 252, pbw, 20, p.name(), r);
			else btn(c, bx, py + 252, pbw, 20, p.name(), r);
		}
		Ui.card(c, x, py + 278, w, 64, 10, 0f);
		int sw = (w - 42) / 2, s1 = x + 14, s2 = x + 28 + sw;
		slider(c, "push", s1, py + 285, sw, "Nach vorne stoßen", 0f, 2f, cfg.chPush, v -> cfg.chPush = v, BaseScreen::pct);
		slider(c, "swing", s2, py + 285, sw, "Nach vorne schwingen", 0f, 2f, cfg.chSwing, v -> cfg.chSwing = v, BaseScreen::pct);
		slider(c, "dip", s1, py + 315, sw, "Kurz nach unten", 0f, 2f, cfg.chDip, v -> cfg.chDip = v, BaseScreen::pct);
		slider(c, "ms", s2, py + 315, sw, "Dauer", 100f, 450f, cfg.chMs, v -> cfg.chMs = Math.round(v / 10f) * 10, v -> Math.round(v) + " ms");

		int tw = (w - 12) / 3;
		y = py + 348;
		toggle(c, x, y, tw, 20, "Ohne Nachsinken", cfg.chNoSink, () -> cfg.chNoSink = !cfg.chNoSink);
		toggle(c, x + tw + 6, y, tw, 20, "Für alle Items", cfg.cleanAll, () -> cfg.cleanAll = !cfg.cleanAll);
		if (cfg.cleanAll) centeredFit(c, "Gilt für alles in der Hand", x + 2 * tw + 12 + tw / 2, y + 6, tw - 6, 0xFF9090A6);
		else btn(c, x + 2 * tw + 12, y, tw, 20, "Items auswählen (" + cfg.cleanHit.size() + ")", () -> client.setScreen(new ItemPickerScreen(this, ItemPickerScreen.Mode.CLEAN)));
	}

	/** Womit geschlagen wird: dein Item, schnelle Auswahl oder jedes andere Item. */
	private void items(DrawContext c, int x, int y, int w) {
		boolean other = item != null && !java.util.Arrays.asList(SHOW).contains(item);
		int bs = 22, n = SHOW.length + (other ? 1 : 0), side = (w - n * (bs + 4) - 4) / 2;
		float hk = hover(x, y, side, bs);
		Ui.card(c, x, y, side, bs, 7, item == null ? 1f : hk);
		centeredFit(c, "Mein Item in der Hand", x + side / 2, y + 7, side - 10, item == null ? 0xFFFFFFFF : 0xFFB4B4C2);
		addSelf(x, y, side, bs, () -> item = null);
		int bx = x + side + 6;
		for (int i = 0; i < n; i++) {
			final Item it = i < SHOW.length ? SHOW[i] : item;
			Ui.card(c, bx, y, bs, bs, 7, it == item ? 1f : hover(bx, y, bs, bs));
			c.drawItem(new ItemStack(it), bx + 3, y + 3);
			addSelf(bx, y, bs, bs, () -> item = it);
			bx += bs + 4;
		}
		btn(c, x + w - side, y, side, bs, "Anderes Item wählen …", () -> client.setScreen(new ItemPickerScreen(this, it -> item = it)));
	}

	private void stage(DrawContext c, int x, int y, int w, int h) {
		lens = new int[]{x, y, w, h};
		Ui.shadow(c, x, y, w, h, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 11, Ui.alpha(cfg.accent(), 0x90));
		c.enableScissor(x, y, x + w, y + h);
		Backgrounds.drawBg(c, "Sonnenuntergang am Meer", x, y, w, h, Util.getMeasuringTimeMs() / 1000.0);
		Ui.rgrad(c, x, y + h - 60, w, 60, 0, 0x00000000, 0x60000000);
		int cx = x + w / 2, cy = y + h / 2;
		Ui.rrad(c, cx - 5, cy, 11, 1, 0, 0xE0FFFFFF);
		Ui.rrad(c, cx, cy - 5, 1, 11, 0, 0xE0FFFFFF);

		long now = Util.getMeasuringTimeMs();
		if (at >= 0) at += (now - last) * (slow ? 0.2f : 1f);
		last = now;
		impact(c, cx, cy);
		c.disableScissor();
		addSelf(x, y, w, h, () -> hitOnce(clean));

		String msg = at < 0 || at > 900 ? "Klicke unten zum Schlagen" : clean ? "Mit Effekt: Clean Hit" : "Ohne Effekt: normales Minecraft";
		int tw = textRenderer.getWidth(tx(net.henrysmod.Lang.t(msg))) + 16;
		Ui.rrad(c, cx - tw / 2, y + 8, tw, 16, 8, at >= 0 && at <= 900 && clean ? Ui.alpha(cfg.accent(), 0xD0) : 0x90000000);
		centered(c, msg, cx, y + 12, 0xFFFFFFFF);
	}

	/** Treffer-Funken am Fadenkreuz, bei beiden Arten gleich. */
	private void impact(DrawContext c, int cx, int cy) {
		float hitAt = clean ? cfg.chMs * 0.25f : 90f, q = (at - hitAt) / 380f;
		if (at < 0 || q < 0 || q > 1) return;
		for (int i = 0; i < 14; i++) {
			double a = i * 2.399, r = (10 + i * 37 % 30) * (1 - Math.pow(1 - q, 2.5));
			int al = Math.round(230 * (1 - q)), sz = 3 + i % 3;
			Ui.dot(c, cx + (int) (Math.cos(a) * r), cy + (int) (Math.sin(a) * r + 14 * q * q), sz, Ui.alpha(i % 2 == 0 ? 0xFFFFE9A0 : 0xFFFFFFFF, al));
		}
	}

	/** Wie weit das Item nach dem Schlag absinkt (Angriffs-Abklingzeit), gerechnet wie im Spiel in Schritten von 50 ms. */
	private static float sink(ItemStack st, float ms) {
		double[] speed = {4};
		var mods = st.get(DataComponentTypes.ATTRIBUTE_MODIFIERS);
		if (mods != null) mods.modifiers().forEach(e -> {
			if (e.attribute().equals(EntityAttributes.ATTACK_SPEED)) speed[0] += e.modifier().value();
		});
		float cd = (float) (20 / Math.max(0.1, speed[0])), cur = 1, prev = 1;
		int tick = (int) (ms / 50);
		for (int i = 0; i <= tick; i++) {
			prev = cur;
			float f = Math.min(1f, (i + 1) / cd);
			cur += Math.max(-0.4f, Math.min(0.4f, f * f * f - cur));
		}
		float k = ms / 50 - tick;
		return Math.max(0f, 1 - (prev + (cur - prev) * k));
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		SkinTextures skin = client.player != null ? client.player.getSkin() : DefaultSkinHelper.getSkinTextures(client.getSession().getUuidOrNull());
		ItemStack st = stack();
		float swing = 0, hit = -1, sink = 0;
		if (at >= 0) {
			if (clean) {
				float p = at / Math.max(60, cfg.chMs);
				if (p < 1) hit = p;
			} else if (at < 300) swing = at / 300f;
			if (!clean || !cfg.chNoSink) sink = sink(st, at);
		}
		int x1 = real(px + 14), y1 = real(py + 44), x2 = real(px + pw - 14), y2 = real(py + 190);
		HandsView.add(c, new HandsView.State(x1, y1, x2, y2, st, client.player == null ? ItemStack.EMPTY : client.player.getOffHandStack(), skin,
			skin.model() == PlayerSkinType.SLIM, client.options.getMainArm().getValue() == Arm.LEFT, swing, hit, sink,
			(Util.getMeasuringTimeMs() % 1000000L) / 1000f, c.scissorStack.peekLast()));
	}
}
