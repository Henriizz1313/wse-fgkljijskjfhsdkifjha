package net.henrysmod.gui;

import net.henrysmod.SlotGlide;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Wechsel-Animation: große Hotbar zum Ausprobieren (Mausrad oder 1 bis 9), darunter alle Bewegungen und Formen. */
public class SwapScreen extends StudioScreen {
	private static final Identifier BAR = Identifier.ofVanilla("hud/hotbar"), SEL = Identifier.ofVanilla("hud/hotbar_selection");
	private static final Item[] ITEMS = {Items.NETHERITE_SWORD, Items.END_CRYSTAL, Items.OBSIDIAN, Items.TOTEM_OF_UNDYING, Items.GOLDEN_APPLE, Items.ENDER_PEARL, Items.COBWEB, Items.EXPERIENCE_BOTTLE, Items.SHIELD};
	private final SlotGlide.State bar = new SlotGlide.State();
	private final SlotGlide.State[] small = new SlotGlide.State[SlotGlide.MOVES.length + SlotGlide.FORMS.length];
	private int slot;
	private long auto = Util.getMeasuringTimeMs() + 700, touched;

	public SwapScreen(Screen parent) {
		super("Wechsel-Animation", parent);
		pw = 640;
		ph = 366;
		for (int i = 0; i < small.length; i++) small[i] = new SlotGlide.State();
	}

	private void go(int to) {
		slot = Math.floorMod(to, 9);
		touched = Util.getMeasuringTimeMs();
	}

	@Override
	protected void onScroll(double v) {
		go(slot - (int) Math.signum(v));
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (in.key() >= 49 && in.key() <= 57) {
			go(in.key() - 49);
			return true;
		}
		return super.keyPressed(in);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Wechsel-Animation");
		long now = Util.getMeasuringTimeMs();
		if (now > auto && now - touched > 2600) {
			auto = now + 900;
			slot = (slot + 1) % 9;
		}
		int x = px + 14, y = py + 42, w = pw - 28;
		stage(c, x, y, w, 74, "Sonnenuntergang am Meer", 0x40000010);
		float k = 2.1f;
		Sprite sp = client.getAtlasManager().getAtlasTexture(net.minecraft.util.Atlases.GUI).getSprite(SEL);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + w / 2f - 91 * k, y + 14);
		c.getMatrices().scale(k, k);
		c.drawGuiTexture(RenderPipelines.GUI_TEXTURED, BAR, 0, 0, 182, 22);
		bar.aim(slot * 20, cfg.swMove, cfg.swTime, cfg.swWrap);
		SlotGlide.draw(c, SEL, sp, bar, cfg.swMove, cfg.swForm, -1, -1, 24, 23, -1);
		for (int i = 0; i < 9; i++) c.drawItem(new ItemStack(ITEMS[i]), 3 + i * 20, 3);
		c.getMatrices().popMatrix();
		c.disableScissor();
		centeredFit(c, "Zum Testen am Mausrad drehen oder 1 bis 9 drücken", x + w / 2, y + 63, w - 20, 0xFFE4E4F0);

		int n = SlotGlide.MOVES.length, cols = 7, tw = (w - (cols - 1) * 6) / cols, ty = y + 84;
		int beat = (int) (now / 1100 % 2);
		for (int i = 0; i < n; i++) {
			final int f = i;
			int bx = x + i % cols * (tw + 6), by = ty + i / cols * 46;
			tile(c, bx, by, tw, 41, SlotGlide.MOVES[i].name(), cfg.swMove == i, () -> cfg.swMove = f);
			track(c, small[i], i, 0, bx + 9, by + 6, tw - 18, beat, sp);
		}
		int fy = ty + 2 * 46 + 4, fw = (w - 7 * 6) / 8;
		for (int i = 0; i < SlotGlide.FORMS.length; i++) {
			final int f = i;
			int bx = x + i * (fw + 6);
			tile(c, bx, fy, fw, 41, SlotGlide.FORMS[i], cfg.swForm == i, () -> cfg.swForm = f);
			track(c, small[n + i], cfg.swMove, i, bx + 7, fy + 6, fw - 14, beat, sp);
		}
		int oy = fy + 50, half = (w - 12) / 2, third = (w - 12) / 3;
		textFit(c, SlotGlide.MOVES[cfg.swMove].name() + ": " + net.henrysmod.Lang.t(SlotGlide.MOVES[cfg.swMove].info()), x + 4, oy + 5, half - 10, 0xFFC8C8DC);
		slider(c, "swt", x + half + 12, oy, half, "Dauer", 0.05f, 0.8f, cfg.swTime, v -> cfg.swTime = v, v -> Math.round(v * 1000) + " ms");
		toggle(c, x, oy + 27, third, 20, "Hotbar", cfg.swHotbar, () -> cfg.swHotbar = !cfg.swHotbar);
		toggle(c, x + third + 6, oy + 27, third, 20, "Chat weich scrollen", cfg.swChat, () -> cfg.swChat = !cfg.swChat);
		toggle(c, x + 2 * (third + 6), oy + 27, third, 20, "Listen weich scrollen", cfg.swLists, () -> cfg.swLists = !cfg.swLists);
		toggle(c, x, oy + 51, half, 20, "Von Slot 9 auf 1 über den Rand gleiten", cfg.swWrap, () -> cfg.swWrap = !cfg.swWrap);
		btn(c, x + half + 12, oy + 51, half, 20, "Zurücksetzen", () -> {
			cfg.swMove = cfg.swForm = 0;
			cfg.swTime = 0.22f;
			cfg.swWrap = cfg.swHotbar = cfg.swChat = cfg.swLists = true;
			net.henrysmod.Config.save();
		});
	}

	/** Kleine Schiene: der Rahmen pendelt zwischen dem ersten und dem letzten Kästchen. */
	private void track(DrawContext c, SlotGlide.State st, int move, int form, int x, int y, int w, int beat, Sprite sp) {
		float k = 0.82f;
		int slots = Math.max(2, (int) (w / (20 * k)));
		st.aim(beat * (slots - 1) * 20, move, Math.max(0.22f, cfg.swTime), false);
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x + (w - slots * 20 * k) / 2f, y + 1);
		c.getMatrices().scale(k, k);
		for (int i = 0; i < slots; i++) Ui.rrad(c, i * 20 + 2, 2, 17, 17, 3, 0x60000000);
		SlotGlide.draw(c, SEL, sp, st, move, form, -1, -1, 24, 23, -1);
		c.getMatrices().popMatrix();
	}
}
