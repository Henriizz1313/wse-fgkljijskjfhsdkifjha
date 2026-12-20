package net.henrysmod.gui;

import net.henrysmod.TotemAnim;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class TotemScreen extends BaseScreen {
	public TotemScreen(Screen parent) {
		super("Totem Pop Size", parent);
		ph = 180;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Totem Pop Size");
		text(c, "Größe der Totem-Animation auf dem Bildschirm (0% = aus)", px + 20, py + 38, 0xFFAAAAB8);
		slider(c, "totem", px + 30, py + 70, pw - 60, "Größe", 0.0f, 1.0f, cfg.totemSize, v -> cfg.totemSize = v, Screens::pctF);
		btn(c, px + pw / 2 - 80, py + 120, 160, 22, "Totem Pop zeigen", this::pop);
		if (client.player == null) centered(c, "Im Spiel wird ein echter Totem Pop gezeigt", px + pw / 2, py + 148, 0xFF777788);
	}

	/** Menü zu und ein echter Totem Pop draußen im Spiel (Animation, Partikel, Ton) – nur für dich sichtbar. */
	private void pop() {
		var mc = client;
		if (mc.player == null || mc.world == null) {
			TotemAnim.start(new ItemStack(Items.TOTEM_OF_UNDYING));
			return;
		}
		mc.setScreen(null);
		reopenParent = parent;
		reopenAt = System.currentTimeMillis() + 2600;
		mc.execute(() -> {
			ItemStack st = new ItemStack(Items.TOTEM_OF_UNDYING);
			mc.particleManager.addEmitter(mc.player, net.minecraft.particle.ParticleTypes.TOTEM_OF_UNDYING, 30);
			mc.world.playSoundClient(mc.player.getX(), mc.player.getY(), mc.player.getZ(), net.minecraft.sound.SoundEvents.ITEM_TOTEM_USE,
				net.minecraft.sound.SoundCategory.PLAYERS, 1f, 1f, false);
			mc.gameRenderer.showFloatingItem(st);
		});
	}

	private static long reopenAt;
	private static Screen reopenParent;

	/** Nach dem Totem Pop das Menü wieder öffnen (wird jeden Tick aufgerufen). */
	public static void tick(net.minecraft.client.MinecraftClient mc) {
		if (reopenAt == 0 || System.currentTimeMillis() < reopenAt) return;
		reopenAt = 0;
		if (mc.currentScreen == null && mc.player != null) mc.setScreen(new TotemScreen(reopenParent));
		reopenParent = null;
	}

	@Override
	public void render(DrawContext c, int mouseX, int mouseY, float delta) {
		super.render(c, mouseX, mouseY, delta);
		TotemAnim.render(c, width, height);
	}
}
