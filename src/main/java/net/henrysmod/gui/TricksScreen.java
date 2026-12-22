package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.henrysmod.WeaponTricks;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.DefaultSkinHelper;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerSkinType;
import net.minecraft.entity.player.SkinTextures;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Arm;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

/** Waffen-Tricks: echte Ich-Ansicht mit dem laufenden Trick, Auswahl, Tempo und Taste. */
public class TricksScreen extends StudioScreen {
	private static final Item[] SHOW = {Items.NETHERITE_SWORD, Items.DIAMOND_SWORD, Items.MACE, Items.NETHERITE_AXE, Items.TRIDENT};
	private static final int SW = 390, SH = 206;
	/** -1 = das, was du in der Hand hältst. */
	private static int item = 0;
	private boolean listen;
	private int trick;
	private long start = Util.getMeasuringTimeMs() + 350;

	public TricksScreen(Screen parent) {
		super("Waffen-Tricks", parent);
		pw = 620;
		ph = 346;
		trick = WeaponTricks.next(-1);
	}

	private void show(int t) {
		trick = t;
		start = Util.getMeasuringTimeMs();
	}

	private float progress() {
		float dur = WeaponTricks.ALL[trick].time() / Math.max(0.4f, cfg.wtSpeed) * 1000, p = (Util.getMeasuringTimeMs() - start) / dur;
		// kurze Pause, dann von vorn
		if (p > 1 + 650 / dur) {
			trick = WeaponTricks.next(trick);
			start = Util.getMeasuringTimeMs();
			p = 0;
		}
		return p;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Waffen-Tricks");
		int x = px + 14, y = py + 44;
		stage(c, x, y, SW, SH, "Sonnenuntergang am Meer", 0);
		Ui.rgrad(c, x, y + SH - 70, SW, 70, 0, 0x00000000, 0x60000000);
		c.disableScissor();
		int n = WeaponTricks.ALL.length + 1, tw = (SW - (n - 1) * 6) / n, ty = y + SH + 8;
		for (int i = 0; i < n; i++) {
			final int f = i;
			boolean rnd = i == n - 1, on = rnd ? cfg.wtRandom : !cfg.wtRandom && cfg.wtStyle == i;
			int bx = x + i * (tw + 6);
			tile(c, bx, ty, tw, 72, rnd ? "Zufall" : WeaponTricks.ALL[i].name(), on, () -> {
				cfg.wtRandom = rnd;
				if (!rnd) cfg.wtStyle = f;
				show(rnd ? WeaponTricks.next(trick) : f);
			});
			icon(c, i, bx + tw / 2f, ty + 30);
		}

		int rx = x + SW + 14, rw = pw - 28 - SW - 14;
		panel(c, rx, y, rw, 74, "Taste");
		String key = listen ? "Drück eine Taste …" : HenrysMod.trickKey.isUnbound() ? "Keine Taste" : HenrysMod.trickKey.getBoundKeyLocalizedText().getString();
		if (listen) primary(c, rx + 12, y + 24, rw - 24, 22, key, () -> listen = false);
		else btn(c, rx + 12, y + 24, rw - 24, 22, key, () -> listen = true);
		centeredFit(c, "Anklicken zum Ändern", rx + rw / 2, y + 54, rw - 12, 0xFF9C9CB0);
		slider(c, "wts", rx + 4, y + 86, rw - 8, "Tempo", 0.5f, 2f, cfg.wtSpeed, v -> cfg.wtSpeed = v, BaseScreen::pct);
		text(c, "Vorschau mit", rx + 4, y + 118, 0xFFDDDDEE);
		int bs = (rw - 5 * 4) / 6;
		for (int i = -1; i < SHOW.length; i++) {
			final int f = i;
			int bx = rx + (i + 1) * (bs + 4);
			Ui.card(c, bx, y + 130, bs, bs, 6, item == i ? 1f : hover(bx, y + 130, bs, bs));
			c.drawItem(i < 0 ? own() : new ItemStack(SHOW[i]), bx + (bs - 16) / 2, y + 130 + (bs - 16) / 2);
			addSelf(bx, y + 130, bs, bs, () -> item = f);
		}
		int ly = y + 164;
		for (String s : new String[]{WeaponTricks.ALL[trick].info() + ".", "Schlägst du zu, bricht der Trick sofort ab.", "Nur du siehst die Tricks."})
			for (var line : textRenderer.wrapLines(tx(net.henrysmod.Lang.t(s)), rw - 8)) {
				c.drawTextWithShadow(textRenderer, line, rx + 4, ly, 0xFFA6A6B8);
				ly += 10;
				if (ly > py + ph - 14) break;
			}
	}

	private ItemStack own() {
		ItemStack st = client.player == null ? ItemStack.EMPTY : client.player.getMainHandStack();
		return st.isEmpty() ? new ItemStack(Items.IRON_SWORD) : st;
	}

	/** Kleines bewegtes Bild vom Trick. */
	private void icon(DrawContext c, int i, float cx, float cy) {
		float p = (float) (time() / 1.6 % 1), e = p * p * (3 - 2 * p), rot = 0, ox = 0, oy = 0, k = 2.1f;
		switch (i) {
			case 0 -> rot = e * (float) Math.PI * 2;
			case 1 -> {
				rot = p * (float) Math.PI * 2;
				oy = 14 - 4 * p * (1 - p) * 26;
				k = 1.7f;
			}
			case 2 -> k = 1.7f + 0.9f * (float) Math.sin(Math.PI * p);
			case 3 -> {
				ox = p < 0.5f ? e * 90 : (e - 1) * 90;
				rot = e * (float) Math.PI * 2;
				k = 1.7f;
			}
			default -> {
			}
		}
		c.getMatrices().pushMatrix();
		c.enableScissor(Math.round(cx) - 34, Math.round(cy) - 28, Math.round(cx) + 34, Math.round(cy) + 28);
		c.getMatrices().translate(cx + ox, cy + oy);
		if (i == WeaponTricks.ALL.length) {
			c.getMatrices().scale(3.2f, 3.2f);
			c.drawTextWithShadow(textRenderer, "?", -textRenderer.getWidth("?") / 2, -4, 0xFFFFFFFF);
		} else {
			c.getMatrices().rotate(rot);
			c.getMatrices().scale(k, k);
			c.drawItem(item < 0 ? own() : new ItemStack(SHOW[item]), -8, -8);
		}
		c.disableScissor();
		c.getMatrices().popMatrix();
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (!listen) return super.keyPressed(in);
		listen = false;
		if (in.key() == GLFW.GLFW_KEY_ESCAPE) return true;
		HenrysMod.trickKey.setBoundKey(InputUtil.fromKeyCode(in));
		KeyBinding.updateKeysByCode();
		client.options.write();
		return true;
	}

	@Override
	protected void afterDraw(DrawContext c, int mouseX, int mouseY, float delta) {
		SkinTextures skin = client.player != null ? client.player.getSkin() : DefaultSkinHelper.getSkinTextures(client.getSession().getUuidOrNull());
		float p = progress();
		HandsView.add(c, new HandsView.State(real(px + 14), real(py + 44), real(px + 14 + SW), real(py + 44 + SH), item < 0 ? own() : new ItemStack(SHOW[item]), ItemStack.EMPTY, skin,
			skin.model() == PlayerSkinType.SLIM, client.options.getMainArm().getValue() == Arm.LEFT, 0, -1, 0, (Util.getMeasuringTimeMs() % 1000000L) / 1000f, trick, Math.min(1, Math.max(0, p)), c.scissorStack.peekLast()));
	}
}
