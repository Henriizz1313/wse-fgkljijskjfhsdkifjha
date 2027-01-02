package net.henrysmod;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientSendMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.henrysmod.gui.BaseScreen;
import net.henrysmod.gui.GiveawayHud;
import net.henrysmod.gui.GiveawayRunScreen;
import net.henrysmod.gui.MenuScreen;
import net.henrysmod.gui.PositionScreen;
import net.henrysmod.gui.Ui;
import net.henrysmod.mixin.HandledScreenAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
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
	public static KeyBinding openKey, trickKey, filterUp, filterDown, calcKey, boardKey, tvKey, holoKey, holoShowKey, holoPauseKey, holoScrollKey, holoLikeKey, holoAutoKey, holoFullKey, msgKey, emoteKey, joinKey;

	/** Alle Tasten von Holo-TV, die beim Spielen wirken. */
	public static java.util.List<KeyBinding> holoKeys() {
		return java.util.List.of(holoScrollKey, holoLikeKey, holoAutoKey, holoPauseKey, holoFullKey, holoKey, holoShowKey);
	}
	public static String pendingInvSee;
	public static String pendingKind = "invsee";
	public static long pendingMs;

	private static LivingEntity lastTarget;
	private static long lastHitMs;
	private static long lastSwingMs;

	private static int pvX, pvY, pvW, pvH, pvGrabX, pvGrabY;
	private static boolean pvShown, pvDrag;
	private static boolean ipDrag;
	private static long lastAuto;
	private static int ipGrabX, ipGrabY;

	public static boolean leftDown(MinecraftClient mc) {
		return GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
	}

	public static boolean shiftDown(MinecraftClient mc) {
		long h = mc.getWindow().getHandle();
		return GLFW.glfwGetKey(h, GLFW.GLFW_KEY_LEFT_SHIFT) == GLFW.GLFW_PRESS || GLFW.glfwGetKey(h, GLFW.GLFW_KEY_RIGHT_SHIFT) == GLFW.GLFW_PRESS;
	}

	private static boolean isModScreen(Screen s) {
		return s instanceof BaseScreen || s instanceof PositionScreen;
	}

	@Override
	public void onInitializeClient() {
		Config.get();
		Fonts.migrate();
		Updater.start();
		Blocked.start();

		net.fabricmc.fabric.api.client.rendering.v1.SpecialGuiElementRegistry.register(ctx -> new net.henrysmod.gui.HandsView(ctx.vertexConsumers()));

		// Cosmetics am Spieler-Modell
		LivingEntityFeatureRendererRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof net.minecraft.client.render.entity.PlayerEntityRenderer) {
				helper.register(new FigureFeature((net.minecraft.client.render.entity.feature.FeatureRendererContext) renderer));
				helper.register(new HandyFeature((net.minecraft.client.render.entity.feature.FeatureRendererContext) renderer));
				helper.register(new EmoteFeature((net.minecraft.client.render.entity.feature.FeatureRendererContext) renderer));
				helper.register(new CosmeticFeature((net.minecraft.client.render.entity.feature.FeatureRendererContext) renderer));
			}
		});

		KeyBinding.Category cat = KeyBinding.Category.create(Identifier.of("henrysmod", "main"));
		openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.open", GLFW.GLFW_KEY_RIGHT_SHIFT, cat));
		trickKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.trick", GLFW.GLFW_KEY_R, cat));
		filterUp = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.filter_up", GLFW.GLFW_KEY_PAGE_UP, cat));
		filterDown = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.filter_down", GLFW.GLFW_KEY_PAGE_DOWN, cat));
		calcKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.calc", GLFW.GLFW_KEY_UNKNOWN, cat));
		boardKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.board", GLFW.GLFW_KEY_UNKNOWN, cat));
		tvKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.tv", GLFW.GLFW_KEY_UNKNOWN, cat));
		holoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo", GLFW.GLFW_KEY_H, cat));
		holoShowKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_show", GLFW.GLFW_KEY_UNKNOWN, cat));
		holoPauseKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_pause", GLFW.GLFW_KEY_UNKNOWN, cat));
		holoScrollKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_scroll", GLFW.GLFW_KEY_Z, cat));
		holoLikeKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_like", GLFW.GLFW_KEY_UNKNOWN, cat));
		holoAutoKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_auto", GLFW.GLFW_KEY_UNKNOWN, cat));
		holoFullKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.holo_full", GLFW.GLFW_KEY_UNKNOWN, cat));
		msgKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.msg", GLFW.GLFW_KEY_J, cat));
		emoteKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.emote", GLFW.GLFW_KEY_B, cat));
		joinKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.henrysmod.emote_join", GLFW.GLFW_KEY_N, cat));
		ClientTickEvents.START_CLIENT_TICK.register(mc -> Holo.claimKeys());
		net.fabricmc.fabric.api.resource.ResourceManagerHelper.get(net.minecraft.resource.ResourceType.CLIENT_RESOURCES).registerReloadListener(new net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener() {
			@Override
			public Identifier getFabricId() {
				return Identifier.of("henrysmod", "glow_armor");
			}

			@Override
			public void reload(net.minecraft.resource.ResourceManager manager) {
				GlowArmor.clear();
				Afterimage.clear();
				Backup.touchFiles();
			}
		});

		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
			Backup.stop();
			HoloWeb.shutdown();
			Tel.shutdown();
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (openKey.wasPressed()) {
				if (mc.currentScreen == null) mc.setScreen(License.ok() ? MenuScreen.root() : new net.henrysmod.gui.ActivationScreen(null));
			}
			while (calcKey.wasPressed()) if (mc.currentScreen == null && License.ok() && Config.on("calc")) mc.setScreen(new net.henrysmod.gui.CalcScreen(null));
			while (msgKey.wasPressed()) if (mc.currentScreen == null && Config.on("msg") && !Messages.latest().isEmpty()) Messages.openChat(Messages.latest());
			while (boardKey.wasPressed()) if (mc.currentScreen == null && License.ok() && Config.on("board")) mc.setScreen(new net.henrysmod.gui.BoardScreen(null));
			while (tvKey.wasPressed()) if (mc.currentScreen == null && License.ok() && Config.on("holo")) mc.setScreen(new net.henrysmod.gui.HoloBrowserScreen(null));
			// ohne Hologramm öffnet die Taste nichts, damit sie beim Spielen nie stört
			while (holoKey.wasPressed()) if (Holo.carry) Holo.put(true);
			else if (mc.currentScreen == null && Tel.state == Tel.State.INCOMING) Tel.accept();
			else if (mc.currentScreen == null && !Together.inviter().isEmpty()) Together.accept();
			else if (mc.currentScreen == null && Together.canSkip()) Together.skip();
			else if (mc.currentScreen == null && Holo.shown && (Holo.tel || Config.on("holo"))) mc.setScreen(new net.henrysmod.gui.HoloScreen());
			else if (mc.currentScreen == null && TelShare.live() && TelShare.view == TelShare.View.NONE) mc.setScreen(new net.henrysmod.gui.TelViewScreen(null));
			while (holoShowKey.wasPressed()) if (mc.currentScreen == null && Config.on("holo")) Holo.show(!Holo.shown);
			while (holoPauseKey.wasPressed()) if (mc.currentScreen == null && Config.on("holo")) HoloWeb.pause();
			while (holoFullKey.wasPressed()) if (mc.currentScreen == null && Holo.shown && !Holo.tel && Config.on("holo")) mc.setScreen(new net.henrysmod.gui.HoloFullScreen(null));
			Holo.tick();
			Together.tick();
			Tel.tick(mc);
			HoloWeb.tick();
			Prices.tick(mc);
			Backup.tick();
			WeaponTricks.tick(mc);
			ColorFilter.tick(mc);
			KillTracker.tick(mc);
			Cursors.tick(mc);
			Giveaway.tick();
			Auction.tick();
			Bot.tick();
			Fx.tick();
			BlockBreak.tick(mc);
			net.henrysmod.gui.TotemScreen.tick(mc);
			if (mc.player != null && mc.player.getMainHandStack().isOf(Items.MACE)) maceMs = Util.getMeasuringTimeMs();
			PopCause.tick(mc);
			hitFallback(mc);
			Config cfg = Config.get();
			if (Config.on("cosmetics") && !cfg.cosAura.isEmpty() && mc.player != null && mc.player.age % 2 == 0) {
				boolean fpv = mc.options.getPerspective().isFirstPerson();
				if (fpv ? cfg.cosAuraFP : cfg.cosAuraF5) Fx.aura(mc.player, cfg.cosAura, fpv, cfg.cosAuraSize);
			}
			net.henrysmod.gui.EmoteWheel.tick(mc);
			Emotes.tick(mc);
			net.henrysmod.gui.EmoteJoin.tick(mc);
			Online.tick();
			// Auren anderer Mod-Nutzer in der Nähe
			if (Config.on("cosmetics") && mc.player != null && mc.world != null && mc.player.age % 2 == 0)
				for (net.minecraft.client.network.AbstractClientPlayerEntity op : mc.world.getPlayers()) {
					if (op == mc.player || op.squaredDistanceTo(mc.player) > 48 * 48) continue;
					Cosmetics.Profile pr = Online.profile(op);
					if (pr != null && !pr.cosAura.isEmpty()) Fx.aura(op, pr.cosAura, false, pr.cosAuraSize);
				}
			long now = Util.getMeasuringTimeMs();
			silentTick(mc);
		});

		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_LOAD.register((e, w) -> PopCause.loaded(e));
		net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientEntityEvents.ENTITY_UNLOAD.register((e, w) -> PopCause.unloaded(e));

		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> Pay.forget());

		AttackEntityCallback.EVENT.register((player, world, hand, entity, hit) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			if (world.isClient() && player == mc.player) KillTracker.attacked(entity);
			if (world.isClient() && player == mc.player && entity instanceof LivingEntity le) onHit(le);
			return ActionResult.PASS;
		});

		// Anker und Betten explodieren beim Rechtsklick
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (world.isClient()) {
				net.minecraft.block.BlockState st = world.getBlockState(hit.getBlockPos());
				if (st.isOf(net.minecraft.block.Blocks.RESPAWN_ANCHOR) || st.getBlock() instanceof net.minecraft.block.BedBlock) KillTracker.exploded(hit.getBlockPos().toCenterPos());
			}
			return ActionResult.PASS;
		});

		net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents.BEFORE_ENTITIES.register(ctx -> {
			HitFx.render(ctx);
			ElytraTrail.render(ctx);
			ArenaWeather.render(ctx);
			GlowArmor.render(ctx);
			Afterimage.render(ctx);
			Holo.render(ctx);
		});
		HudElementRegistry.addFirst(Identifier.of("henrysmod", "speedlines"), (ctx, tick) -> ElytraTrail.hud(ctx));

		// HUD: Auren, Totem-Animation, Giveaway-Fenster, INVSEE+, runde Hotbar
		HudElementRegistry.addLast(Identifier.of("henrysmod", "fx"), (ctx, tick) -> Fx.render(ctx));
		HudElementRegistry.addFirst(Identifier.of("henrysmod", "skybirds"), (ctx, tick) -> SkyBirds.render(ctx, tick.getTickProgress(false)));
		HudElementRegistry.addLast(Identifier.of("henrysmod", "totem"), (ctx, tick) -> {
			TotemAnim.render(ctx, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight());
		});
		// Linksklick beendet das Emote, auch ein ganz kurzer
		net.fabricmc.fabric.api.event.client.player.ClientPreAttackCallback.EVENT.register((mc, p, clicks) -> {
			if (clicks > 0) Emotes.click();
			return false;
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "twitchsound"), (ctx, tick) -> net.henrysmod.gui.TwitchSoundHud.render(ctx));
		HudElementRegistry.addLast(Identifier.of("henrysmod", "subalarm"), (ctx, tick) -> net.henrysmod.gui.SubAlarmHud.render(ctx));
		HudElementRegistry.addLast(Identifier.of("henrysmod", "emotejoin"), (ctx, tick) -> net.henrysmod.gui.EmoteJoin.render(ctx));
		HudElementRegistry.addLast(Identifier.of("henrysmod", "giveaway"), (ctx, tick) -> {
			if (MinecraftClient.getInstance().currentScreen instanceof PositionScreen) return;
			GiveawayHud.render(ctx, false);
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "auction"), (ctx, tick) -> {
			Screen s = MinecraftClient.getInstance().currentScreen;
			if (s instanceof PositionScreen || s instanceof net.henrysmod.gui.AuctionScreen) return;
			net.henrysmod.gui.AuctionHud.render(ctx, false);
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "invseeplus"), (ctx, tick) -> InvSeePlus.render(ctx));
		HudElementRegistry.addLast(Identifier.of("henrysmod", "holo"), (ctx, tick) -> {
			Holo.hud(ctx);
			Together.card(ctx);
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "msg"), (ctx, tick) -> {
			if (MinecraftClient.getInstance().currentScreen == null) {
				Messages.render(ctx);
				TelShare.render(ctx);
				Tel.card(ctx);
			}
		});
		HudElementRegistry.addLast(Identifier.of("henrysmod", "locks"), (ctx, tick) -> {
			MinecraftClient mc = MinecraftClient.getInstance();
			Config cfg = Config.get();
			if (!Config.on("lock") || !cfg.lockHotbar || mc.player == null || cfg.lockedItems.isEmpty()) return;
			int w = ctx.getScaledWindowWidth(), h = ctx.getScaledWindowHeight();
			PlayerInventory inv = mc.player.getInventory();
			for (int i = 0; i < 9; i++) {
				if (Config.isLocked(inv.getStack(i))) Ui.lockScaled(ctx, w / 2 - 81 + i * 20, h - 20, cfg.lockScale * 0.8f);
			}
		});
		// /invsee Name direkt im Chat: Fenster und Vorschau automatisch öffnen
		ClientSendMessageEvents.COMMAND.register(command -> {
			String[] p = command.trim().split("\\s+");
			if (p.length < 2) return;
			String cmd = p[0].toLowerCase();
			if (cmd.equals("invsee") || cmd.equals("invsee+") || cmd.equals("invc")) {
				if (pendingKind.equals("refresh") && p[1].equalsIgnoreCase(pendingInvSee)) return;
				if (silentMs != 0 && p[1].equalsIgnoreCase(silentWho)) return;
				pendingKind = "invsee";
			} else if (cmd.equals("ecsee")) {
				// nur das Fenster vom Server, die Mod macht hier nichts; ein altes /invsee zählt nicht mehr
				pendingInvSee = null;
				return;
			} else return;
			pendingInvSee = p[1];
			pendingMs = Util.getMeasuringTimeMs();
		});

		// Nachrichten vom gemeinsamen Gucken: lesen und nicht im Chat zeigen
		ClientReceiveMessageEvents.ALLOW_GAME.register((message, overlay) -> overlay || !Together.chat(message.getString(), null));
		ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, ts) -> {
			boolean in = params.type().getKey().orElse(null) == net.minecraft.network.message.MessageType.MSG_COMMAND_INCOMING;
			return !Together.chat(message.getString(), in ? params.name().getString() : null);
		});
		ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
			KillTracker.message(message, overlay);
			String t = message.getString();
			if (!overlay) Messages.message(t);
			Pay.onMessage(t);
			Prices.message(t);
		});
		ClientReceiveMessageEvents.CHAT.register((message, signed, sender, params, ts) -> {
			String t = message.getString();
			if (!Messages.vanilla(signed, params)) Messages.message(t);
			Pay.onMessage(t);
			Prices.message(t);
		});

		ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
			// Nachrichten liegen über jedem Menü und lassen sich anklicken
			ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> {
				Messages.render(ctx);
				TelShare.render(ctx);
				Tel.card(ctx);
			});
			ScreenMouseEvents.allowMouseRelease(screen).register((scr, ev) -> !TelShare.release());
			ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> ev.button() != 0 || !Tel.click(client.mouse.getScaledX(client.getWindow()), client.mouse.getScaledY(client.getWindow())));
			ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> ev.button() != 0 || !Messages.click(client.mouse.getScaledX(client.getWindow()), client.mouse.getScaledY(client.getWindow())));
			// Chat offen und aufs Hologramm geklickt: Steuerung öffnen
			if (screen instanceof net.minecraft.client.gui.screen.ChatScreen) {
				ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> {
					if (ev.button() == 0 && Together.click(ev.x(), ev.y())) return false;
					if (ev.button() != 0 || !Holo.chatOver(ev.x(), ev.y())) return true;
					Ui.click();
					client.setScreen(new net.henrysmod.gui.HoloScreen());
					return false;
				});
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> {
					if (!Holo.chatOver(mx, my)) return;
					Text hint = net.henrysmod.gui.BaseScreen.styled(Lang.t("Klicken = Hologramm steuern"), Config.get().font);
					int hw = client.textRenderer.getWidth(hint) + 14, hx = Math.max(2, Math.min(mx + 10, ctx.getScaledWindowWidth() - hw - 2)), hy = Math.max(2, my - 20);
					Ui.rrad(ctx, hx - 1, hy - 1, hw + 2, 18, 8, Ui.alpha(Config.get().hoColor, 0xB0));
					Ui.rrad(ctx, hx, hy, hw, 16, 7, 0xF010121C);
					ctx.drawTextWithShadow(client.textRenderer, hint, hx + 7, hy + 4, 0xFFFFFFFF);
				});
			}
			// Custom Backgrounds: Knopf im Hauptmenü, um den Hintergrund direkt dort zu wechseln
			if (screen instanceof net.minecraft.client.gui.screen.TitleScreen && Config.on("menubg")) {
				net.fabricmc.fabric.api.client.screen.v1.Screens.getButtons(screen).add(new net.henrysmod.gui.MenuBgButton(screen, w / 2 - 88, 1));
			}
			if (!isModScreen(screen)) {
				// Klicks auf Giveaway-Fenster und INVSEE+-Fenster
				ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> {
					if (ev.button() != 0) return true;
					double mx = client.mouse.getScaledX(client.getWindow());
					double my = client.mouse.getScaledY(client.getWindow());
					if (InvSeePlus.overClose(mx, my)) {
						InvSeePlus.close();
						return false;
					}
					if (InvSeePlus.overRefresh(mx, my)) {
						refresh(client);
						return false;
					}
					if (InvSeePlus.overPlus(mx, my)) {
						InvSeePlus.scaleBy(0.1f);
						return false;
					}
					if (InvSeePlus.overMinus(mx, my)) {
						InvSeePlus.scaleBy(-0.1f);
						return false;
					}
					if (InvSeePlus.overTitle(mx, my)) {
						ipDrag = true;
						ipGrabX = (int) mx - InvSeePlus.wx;
						ipGrabY = (int) my - InvSeePlus.wy;
						return false;
					}
					if (net.henrysmod.gui.AuctionHud.inside(mx, my)) {
						Ui.click();
						client.setScreen(new net.henrysmod.gui.AuctionScreen(null));
						return false;
					}
					if (Giveaway.active && Config.get().gaHud && Config.on("giveaway") && GiveawayHud.inside(mx, my)) {
						String n = GiveawayHud.nameAt(mx, my);
						if (n != null && Config.get().gaCopy) {
							client.keyboard.setClipboard(n);
							Ui.click();
							if (client.player != null) client.player.sendMessage(Text.literal("§a[Giveaway] §f" + n + " kopiert"), true);
						} else client.setScreen(new GiveawayRunScreen());
						return false;
					}
					return true;
				});
				ScreenMouseEvents.allowMouseScroll(screen).register((scr, x, y, hx, vy) -> {
					if (!InvSeePlus.inside(x, y)) return true;
					InvSeePlus.scaleBy((float) Math.signum(vy) * 0.1f);
					return false;
				});
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> {
					if (ipDrag) {
						if (!leftDown(client)) {
							ipDrag = false;
							Config.save();
						} else {
							Config.get().ipX = mx - ipGrabX;
							Config.get().ipY = my - ipGrabY;
						}
					}
					net.minecraft.item.ItemStack armor = InvSeePlus.hoverStack(mx, my);
					if (!armor.isEmpty()) ctx.drawItemTooltip(client.textRenderer, armor, mx, my);
					if (Giveaway.active && Config.get().gaHud && GiveawayHud.overIcon(mx, my)) {
						ctx.drawItemTooltip(client.textRenderer, Giveaway.prize(), mx, my);
					}
				});
			}

			if (screen instanceof HandledScreen<?> hs) {
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> {
					Config cfg = Config.get();
					if (!Config.on("lock") || cfg.lockedItems.isEmpty() || client.player == null) return;
					HandledScreenAccessor acc = (HandledScreenAccessor) hs;
					PlayerInventory inv = client.player.getInventory();
					for (Slot s : hs.getScreenHandler().slots) {
						if (s.inventory == inv && Config.isLocked(s.getStack())) {
							Ui.lockScaled(ctx, acc.henrys$getX() + s.x + 7, acc.henrys$getY() + s.y - 1, cfg.lockScale);
						}
					}
				});
				ScreenEvents.remove(screen).register(s -> Config.save());
			}

			if (screen instanceof InventoryScreen inv) {
				ScreenEvents.afterRender(screen).register((scr, ctx, mx, my, td) -> drawPreview(ctx, inv, client, mx, my));
				ScreenMouseEvents.allowMouseClick(screen).register((scr, ev) -> {
					if (!pvShown) return true;
					double mx = client.mouse.getScaledX(client.getWindow());
					double my = client.mouse.getScaledY(client.getWindow());
					if (mx < pvX || mx >= pvX + pvW || my < pvY || my >= pvY + pvH) return true;
					if (ev.button() == 0) {
						pvDrag = true;
						pvGrabX = (int) mx - pvX;
						pvGrabY = (int) my - pvY;
					} else if (ev.button() == 1) {
						Config.get().pvCustom = false;
						Config.save();
					}
					return false;
				});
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
				final String who = pendingInvSee;
				final String kind = pendingKind;
				pendingInvSee = null;
				final int[] counter = {0};
				ScreenEvents.afterTick(screen).register(s -> {
					int n = counter[0]++;
					if (kind.equals("refresh")) {
						if (n == 4) {
							captureInvSee(client, hs2, who);
							client.execute(() -> client.setScreen(null));
						}
					} else if (n % 10 == 1) captureInvSee(client, hs2, who);
				});
				pendingKind = "invsee";
			}
		});
	}

	// ---- unsichtbare Live-Aktualisierung von INVSEE+
	private static String silentWho = "";
	private static long silentMs;
	private static net.minecraft.screen.ScreenHandler silentHandler;
	private static int silentTicks;

	/** Wartet gerade eine Live-Aktualisierung auf das Inventar vom Server? */
	public static boolean silentPending() {
		return silentMs != 0 && silentHandler == null && Util.getMeasuringTimeMs() - silentMs < 4000;
	}

	public static void silentOpened(net.minecraft.screen.ScreenHandler h) {
		silentHandler = h;
		silentTicks = 0;
	}

	private static void silentTick(MinecraftClient mc) {
		if (silentMs == 0) return;
		if (mc.player == null) {
			silentMs = 0;
			silentHandler = null;
			return;
		}
		if (silentHandler == null) {
			if (Util.getMeasuringTimeMs() - silentMs > 4000) silentMs = 0; // keine Antwort vom Server
			return;
		}
		// zwei Ticks warten, bis der Inhalt angekommen ist, dann lesen und den Container wieder schließen
		if (++silentTicks < 2) return;
		PlayerInventory own = mc.player.getInventory();
		List<Slot> list = new ArrayList<>();
		for (Slot s : silentHandler.slots) if (s.inventory != own) list.add(s);
		boolean any = false;
		for (Slot s : list) if (!s.getStack().isEmpty()) any = true;
		if (any || silentTicks > 10) {
			if (any) {
				Snap snap = Snap.fromSlots(list, "InvSee: " + silentWho);
				Config cfg = Config.get();
				int idx = -1;
				for (int i = 0; i < cfg.snaps.size(); i++) if (cfg.snaps.get(i).name.equals(snap.name)) idx = i;
				if (idx >= 0) cfg.snaps.set(idx, snap);
				else {
					cfg.snaps.add(snap);
					idx = cfg.snaps.size() - 1;
				}
				cfg.activeSnap = idx;
				InvSeePlus.update(snap, silentWho);
			}
			mc.player.networkHandler.sendPacket(new net.minecraft.network.packet.c2s.play.CloseHandledScreenC2SPacket(silentHandler.syncId));
			if (mc.player.currentScreenHandler == silentHandler) mc.player.currentScreenHandler = mc.player.playerScreenHandler;
			silentHandler = null;
			silentMs = 0;
		}
	}

	/** INVSEE+ aktualisieren: /invsee erneut senden, Inhalt lesen, Fenster gleich wieder schließen. */
	private static void refresh(MinecraftClient mc) {
		String who = InvSeePlus.who();
		if (who.isEmpty() || mc.player == null) return;
		pendingKind = "refresh";
		pendingInvSee = who;
		pendingMs = Util.getMeasuringTimeMs();
		mc.player.networkHandler.sendChatCommand("invsee " + who);
	}

	private static void drawPreview(DrawContext ctx, InventoryScreen inv, MinecraftClient mc, int mouseX, int mouseY) {
		Config cfg = Config.get();
		pvShown = false;
		if (!(Config.on("invsave") || Config.on("invsee")) || !cfg.showPreview || cfg.activeSnap < 0 || cfg.activeSnap >= cfg.snaps.size()) return;
		Snap s = cfg.snaps.get(cfg.activeSnap);
		int[] size = InvPreview.size(s, cfg.previewScale);
		HandledScreenAccessor acc = (HandledScreenAccessor) inv;
		int x = acc.henrys$getX() + 176 + 8;
		int y = acc.henrys$getY();
		if (x + size[0] > ctx.getScaledWindowWidth()) x = Math.max(2, acc.henrys$getX() - size[0] - 8);
		if (pvDrag) {
			if (!leftDown(mc)) {
				pvDrag = false;
				Config.save();
			} else {
				cfg.pvCustom = true;
				cfg.pvX = mouseX - pvGrabX;
				cfg.pvY = mouseY - pvGrabY;
			}
		}
		if (cfg.pvCustom) {
			x = cfg.pvX;
			y = cfg.pvY;
		}
		x = Math.max(0, Math.min(x, ctx.getScaledWindowWidth() - size[0]));
		y = Math.max(0, Math.min(y, ctx.getScaledWindowHeight() - size[1]));
		InvPreview.draw(ctx, mc.textRenderer, s, x, y, cfg.previewScale, cfg.pvCompare && mc.player != null ? mc.player.getInventory() : null);
		boolean over = mouseX >= x && mouseX < x + size[0] && mouseY >= y && mouseY < y + size[1];
		if (over && !pvDrag) {
			// Hilfe nur, wenn die Maus darauf steht
			ctx.drawTextWithShadow(mc.textRenderer, "Ziehen · Mausrad = Größe · Rechtsklick = zurück", x, y + size[1] + 4, 0xFFA0A0B4);
			net.minecraft.item.ItemStack st = InvPreview.at(s, (mouseX - x) / cfg.previewScale, (mouseY - y) / cfg.previewScale);
			if (!st.isEmpty()) ctx.drawItemTooltip(mc.textRenderer, st, mouseX, mouseY);
		}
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
		InvSeePlus.update(snap, who);
	}

	private static void onHit(LivingEntity le) {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		if (!Config.on("effects") && !Config.on("sound") || mc.player == null) return;
		boolean smash = mc.player.getMainHandStack().isOf(Items.MACE) && falling(mc);
		// Doppelte Meldung desselben Treffers überspringen, aber nie einen Mace-Schlag direkt nach dem Schwert (Swap)
		if (le == lastTarget && now - lastHitMs < 250 && (!smash || lastSmash)) return;
		if (falling(mc)) {
			smashTarget = le;
			smashMs = now;
			smashClick = smash;
		}
		// Mace im Fall: erst zeigen, wenn der Server den Schlag wirklich ausführt (Mace-Sound, siehe smashed)
		if (!smash) hitEffect(le, false, now);
		lastTarget = le;
		lastHitMs = now;
		lastSmash = smash;
	}

	private static void hitEffect(LivingEntity le, boolean smash, long now) {
		Config cfg = Config.get();
		if (Config.on("effects")) HitFx.spawn(smash ? cfg.fxMace : cfg.fxHit, le, 1f);
		SoundMixer.playEvent(smash ? "mace" : "hit");
		shownOn = le;
		shownMs = now;
		lastTarget = le;
		lastHitMs = now;
		lastSmash = smash;
	}

	/** Im Fall geschlagenes Ziel: hier wird auf den echten Mace-Schlag gewartet (auch beim Wechsel vom Schwert auf den Mace). */
	private static LivingEntity smashTarget, shownOn;
	private static long shownMs = -100000, smashMs, maceMs = -100000;
	private static boolean lastSmash, smashClick;

	/** Gleiche Regel wie in Minecraft: ab 1,5 Blöcken Fall und nicht mit Elytra. */
	private static boolean falling(MinecraftClient mc) {
		return net.minecraft.item.MaceItem.shouldDealAdditionalDamage(mc.player);
	}

	private static boolean waiting(MinecraftClient mc) {
		return smashTarget != null && mc.player != null && Util.getMeasuringTimeMs() - smashMs < 1000;
	}

	/** Der Mace-Sound vom Server: nur dann war es wirklich ein Mace-Schlag. at = wo der Schlagende steht. */
	static void smashed(net.minecraft.util.math.Vec3d at) {
		MinecraftClient mc = MinecraftClient.getInstance();
		long now = Util.getMeasuringTimeMs();
		if (!waiting(mc) || !mc.player.getMainHandStack().isOf(Items.MACE) && now - maceMs > 1000) return;
		double dx = at.x - mc.player.getX(), dz = at.z - mc.player.getZ();
		if (dx * dx + dz * dz > 6 * 6) return;
		LivingEntity le = smashTarget;
		smashTarget = null;
		hitEffect(le, true, now);
	}

	/** Mit dem Mace getroffen, aber ohne Mace-Schlag: normaler Treffer. Ein Mace-Sound darf danach trotzdem noch kommen. */
	static void plainHit(net.minecraft.entity.Entity e) {
		if (e != smashTarget || !smashClick || !waiting(MinecraftClient.getInstance())) return;
		// die Meldung gehört zum Schwert-Schlag kurz davor, der seinen Effekt schon hat
		if (e == shownOn && Util.getMeasuringTimeMs() - shownMs < 1000) return;
		smashClick = false;
		hitEffect(smashTarget, false, Util.getMeasuringTimeMs());
	}

	/** Falls der Angriff-Hook nicht greift: Treffer am Verletzungs-Zustand des Ziels erkennen. */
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
}
