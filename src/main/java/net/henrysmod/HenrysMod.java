package net.henrysmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.henrysmod.gui.MenuScreen;
import net.henrysmod.gui.TotemScreen;
import net.henrysmod.gui.Ui;
import net.henrysmod.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

public class HenrysMod implements ClientModInitializer {
	public static KeyBinding openKey;
	private static LivingEntity lastTarget;
	private static long lastHitMs;

	@Override
	public void onInitializeClient() {
		Config.get();

		openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
			"key.henrysmod.open", GLFW.GLFW_KEY_RIGHT_SHIFT,
			KeyBinding.Category.create(Identifier.of("henrysmod", "main"))));

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.wasPressed()) {
				if (mc.currentScreen == null) mc.setScreen(new MenuScreen());
			}
			killCheck();
		});

		// Hit- / Mace-Effekte
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			Config cfg = Config.get();
			if (world.isClient() && cfg.enabled && player == mc.player && entity instanceof LivingEntity le) {
				boolean mace = player.getMainHandStack().isOf(Items.MACE);
				int idx = mace ? cfg.fxMace : cfg.fxHit;
				if (idx > 0 && idx <= Fx.DEFS.length) Fx.spawnWorld(Fx.DEFS[idx - 1], le, 1f);
				lastTarget = le;
				lastHitMs = Util.getMeasuringTimeMs();
			}
			return ActionResult.PASS;
		});

		// Totem-Pop-Animation (eigene Größe)
		HudElementRegistry.addLast(Identifier.of("henrysmod", "totem"), (ctx, tick) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.currentScreen instanceof TotemScreen) return;
			TotemAnim.render(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
		});

		// Schloss-Symbol auf gesperrten Items im Inventar
		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			if (screen instanceof HandledScreen<?> hs) {
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> {
					Config cfg = Config.get();
					if (!cfg.enabled || cfg.lockedItems.isEmpty() || client.player == null) return;
					HandledScreenAccessor acc = (HandledScreenAccessor) hs;
					PlayerInventory inv = client.player.getInventory();
					for (Slot s : hs.getScreenHandler().slots) {
						if (s.inventory == inv && Config.isLocked(s.getStack())) {
							Ui.lock(ctx, acc.henrys$getX() + s.x + 9, acc.henrys$getY() + s.y - 1);
						}
					}
				});
			}
		});
	}

	private static void killCheck() {
		if (lastTarget == null) return;
		long now = Util.getMeasuringTimeMs();
		if (now - lastHitMs > 4000) {
			lastTarget = null;
			return;
		}
		if (lastTarget.isDead() || lastTarget.getHealth() <= 0f) {
			int idx = Config.get().fxKill;
			if (Config.get().enabled && idx > 0 && idx <= Fx.DEFS.length) {
				Fx.spawnWorld(Fx.DEFS[idx - 1], lastTarget, 1.6f);
			}
			lastTarget = null;
		}
	}
}
