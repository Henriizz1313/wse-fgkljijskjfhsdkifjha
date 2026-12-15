package net.henrysmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.henrysmod.gui.GiveawayHud;
import net.henrysmod.gui.MenuScreen;
import net.henrysmod.gui.PositionScreen;
import net.henrysmod.gui.RoundedUi;
import net.henrysmod.gui.TotemScreen;
import net.henrysmod.gui.Ui;
import net.henrysmod.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.Slot;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class HenrysMod implements ClientModInitializer {
	public static KeyBinding openKey;
	public static String pendingInvSee;
	public static long pendingMs;

	private static LivingEntity lastTarget;
	private static long lastHitMs;
	private static long lastSwingMs;

	private static int pvX, pvY, pvW, pvH;
	private static boolean pvShown;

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
			Giveaway.tick();
			Fx.tick();
			hitFallback(mc);
		});

		// Hit- / Mace-Effekte und Sounds
		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (world.isClient() && player == mc.player && entity instanceof LivingEntity le) onHit(le);
			return ActionResult.PASS;
		});

		// Totem-Animation, Giveaway-Fenster, Hotbar
		HudElementRegistry.addLast(Identifier.of("henrysmod", "totem"), (ctx, tick) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (mc.currentScreen instanceof TotemScreen) return;
			TotemAnim.render(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "giveaway"), (ctx, tick) -> {
			if (MinecraftClient.getInstance().currentScreen instanceof PositionScreen) return;
			GiveawayHud.render(ctx, false);
		});
		HudElementRegistry.replaceElement(VanillaHudElements.HOTBAR, original -> (ctx, tick) -> {
			Config cfg = Config.get();
			if (cfg.enabled && cfg.roundHotbar && cfg.roundRadius >= 0.5f) RoundedUi.hotbar(ctx);
			else original.render(ctx, tick);
		});

		// Zahlungen im Chat erkennen
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> Giveaway.onMessage(message.getString()));
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, ts) -> Giveaway.onMessage(message.getString()));

		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			// Name im Giveaway-Fenster per Klick kopieren (in jedem Bildschirm mit Mauszeiger)
			ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> {
				if (ev.button() != 0 || !Giveaway.active || !Config.get().gaCopy) return true;
				double mx = client.mouse.getScaledX(client.getWindow());
				double my = client.mouse.getScaledY(client.getWindow());
				String n = GiveawayHud.nameAt(mx, my);
				if (n == null) return true;
				client.keyboard.setClipboard(n);
				Ui.click();
				if (client.player != null) client.player.sendMessage(Text.literal("§a[Giveaway] §f" + n + " kopiert"), true);
				return false;
			});

			if (screen instanceof HandledScreen<?> hs) {
				// Schloss auf gesperrten Items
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
				ScreenEvents.remove(screen).register(s -> Config.save());
			}

			if (screen instanceof InventoryScreen inv) {
				// Inventar-Vorschau neben dem eigenen Inventar (Mausrad = Größe)
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> drawPreview(ctx, inv, client));
				ScreenMouseEvents.allowMouseScroll(screen).register((scr, x, y, hx, vy) -> {
					if (pvShown && x >= pvX && x < pvX + pvW && y >= pvY && y < pvY + pvH) {
						Config cfg = Config.get();
						cfg.previewScale = Math.max(0.4f, Math.min(2.5f, cfg.previewScale + (float) Math.signum(vy) * 0.1f));
						Config.save();
						return false;
					}
					return true;
				});
			} else if (screen instanceof HandledScreen<?> hs2 && pendingInvSee != null
				&& Util.getMeasuringTimeMs() - pendingMs < 8000) {
				// InvSee-Fenster: Inhalt als Vorschau speichern
				final String who = pendingInvSee;
				final int[] counter = {0};
				ScreenEvents.afterTick(screen).register(s -> {
					if (counter[0]++ % 10 == 1) captureInvSee(client, hs2, who);
				});
			}
		});
	}

	private static void drawPreview(DrawContext ctx, InventoryScreen inv, MinecraftClient mc) {
		Config cfg = Config.get();
		pvShown = false;
		if (!cfg.enabled || !cfg.showPreview || cfg.activeSnap < 0 || cfg.activeSnap >= cfg.snaps.size()) return;
		Snap s = cfg.snaps.get(cfg.activeSnap);
		int[] size = InvPreview.size(s, cfg.previewScale);
		HandledScreenAccessor acc = (HandledScreenAccessor) inv;
		int x = acc.henrys$getX() + 176 + 8;
		int y = acc.henrys$getY();
		if (x + size[0] > ctx.getScaledWindowWidth()) x = Math.max(2, acc.henrys$getX() - size[0] - 8);
		InvPreview.draw(ctx, mc.textRenderer, s, x, y, cfg.previewScale);
		ctx.drawTextWithShadow(mc.textRenderer, "Mausrad = Größe", x, y + size[1] + 3, 0xFF8888A0);
		pvX = x;
		pvY = y;
		pvW = size[0];
		pvH = size[1];
		pvShown = true;
	}

	private static void captureInvSee(MinecraftClient client, HandledScreen<?> hs, String who) {
		if (client.player == null) return;
		PlayerInventory own = client.player.getInventory();
		List<Slot> list = new ArrayList<>();
		for (Slot s : hs.getScreenHandler().slots) if (s.inventory != own) list.add(s);
		if (list.isEmpty()) return;
		Snap snap = Snap.fromSlots(list, "InvSee: " + who);
		Config cfg = Config.get();
		int idx = -1;
		for (int i = 0; i < cfg.snaps.size(); i++) if (cfg.snaps.get(i).name.equals(snap.name)) idx = i;
		if (idx >= 0) cfg.snaps.set(idx, snap);
		else {
			cfg.snaps.add(snap);
			idx = cfg.snaps.size() - 1;
		}
		cfg.activeSnap = idx;
	}

	/** Löst Effekt, Shockwave und Sound für einen eigenen Treffer aus. */
	private static void onHit(LivingEntity le) {
		MinecraftClient mc = MinecraftClient.getInstance();
		Config cfg = Config.get();
		long now = Util.getMeasuringTimeMs();
		if (!cfg.enabled || mc.player == null) return;
		if (le == lastTarget && now - lastHitMs < 250) return;
		boolean mace = mc.player.getMainHandStack().isOf(Items.MACE);
		int idx = mace ? cfg.fxMace : cfg.fxHit;
		if (idx > 0 && idx <= Fx.DEFS.length) Fx.spawnWorld(Fx.DEFS[idx - 1], le, 1f);
		if (mace && cfg.shockwave) Fx.shockwave(le);
		SoundMixer.playEvent(mace ? "mace" : "hit");
		lastTarget = le;
		lastHitMs = now;
	}

	/** Falls der Angriff-Hook nicht greift (z.B. durch den Client): Treffer am Verletzungs-Zustand des Ziels erkennen. */
	private static void hitFallback(MinecraftClient mc) {
		if (mc.player == null) return;
		long now = Util.getMeasuringTimeMs();
		if (mc.player.handSwinging && mc.player.handSwingTicks == 0) lastSwingMs = now;
		if (now - lastSwingMs > 500) return;
		if (mc.targetedEntity instanceof LivingEntity le && le != mc.player && le.maxHurtTime > 0
			&& le.hurtTime >= le.maxHurtTime - 1) {
			onHit(le);
		}
	}

	private static void killCheck() {
		if (lastTarget == null) return;
		long now = Util.getMeasuringTimeMs();
		if (now - lastHitMs > 4000) {
			lastTarget = null;
			return;
		}
		if (lastTarget.isDead() || lastTarget.getHealth() <= 0f) {
			Config cfg = Config.get();
			int idx = cfg.fxKill;
			if (cfg.enabled && idx > 0 && idx <= Fx.DEFS.length) Fx.spawnWorld(Fx.DEFS[idx - 1], lastTarget, 1.6f);
			if (cfg.enabled && cfg.killLightning) Fx.lightning(lastTarget);
			if (cfg.enabled) SoundMixer.playEvent("kill");
			lastTarget = null;
		}
	}
}
