package net.henrysmod.mixin;

import net.henrysmod.HenrysMod;
import net.henrysmod.KillTracker;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityDamageS2CPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import net.minecraft.screen.ScreenHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public class ClientPlayNetworkHandlerMixin {
	/** Live-Aktualisierung von INVSEE+: das von /invsee geöffnete Inventar unsichtbar annehmen, ohne ein Fenster zu öffnen. */
	@Inject(method = "onOpenScreen", at = @At("HEAD"), cancellable = true)
	private void henrys$silentInvSee(OpenScreenS2CPacket packet, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!mc.isOnThread() || mc.player == null) return;
		boolean price = net.henrysmod.Prices.pending();
		if (!price && !HenrysMod.silentPending()) return;
		ScreenHandler h = packet.getScreenHandlerType().create(packet.getSyncId(), mc.player.getInventory());
		mc.player.currentScreenHandler = h;
		if (price) net.henrysmod.Prices.opened(h);
		else HenrysMod.silentOpened(h);
		ci.cancel();
	}

	/** Schließt der Server ein unsichtbares Preis-Fenster (z. B. ein Lade-Fenster), bleibt der Geld-Rechner offen. */
	@Inject(method = "onCloseScreen", at = @At("HEAD"), cancellable = true)
	private void henrys$silentClose(net.minecraft.network.packet.s2c.play.CloseScreenS2CPacket packet, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!mc.isOnThread() || mc.player == null || !net.henrysmod.Prices.pending()) return;
		mc.player.currentScreenHandler = mc.player.playerScreenHandler;
		ci.cancel();
	}

	/** Kill-Erkennung: Schaden, Tod, Titel und Text über der Hotbar. */
	@Inject(method = "onEntityDamage", at = @At("TAIL"))
	private void henrys$damage(EntityDamageS2CPacket packet, CallbackInfo ci) {
		KillTracker.damage(packet);
		net.henrysmod.PopCause.damage(packet);
	}

	/** Mace-Sound: der Schlag wurde wirklich ausgeführt. */
	@Inject(method = "onPlaySound", at = @At("TAIL"))
	private void henrys$smash(net.minecraft.network.packet.s2c.play.PlaySoundS2CPacket packet, CallbackInfo ci) {
		net.henrysmod.PopCause.sound(packet);
	}

	@Inject(method = "onEntityStatus", at = @At("TAIL"))
	private void henrys$status(EntityStatusS2CPacket packet, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (packet.getStatus() == 3 && mc.world != null) KillTracker.died(packet.getEntity(mc.world));
		// 35 = ein Totem hat ausgelöst
		if (packet.getStatus() == 35 && mc.world != null) net.henrysmod.PopCause.pop(packet.getEntity(mc.world));
	}

	@Inject(method = "onTitle", at = @At("TAIL"))
	private void henrys$title(TitleS2CPacket packet, CallbackInfo ci) {
		KillTracker.message(packet.text(), true);
	}

	@Inject(method = "onSubtitle", at = @At("TAIL"))
	private void henrys$subtitle(SubtitleS2CPacket packet, CallbackInfo ci) {
		KillTracker.message(packet.text(), true);
	}

	@Inject(method = "onOverlayMessage", at = @At("TAIL"))
	private void henrys$overlay(OverlayMessageS2CPacket packet, CallbackInfo ci) {
		KillTracker.message(packet.text(), true);
	}
}
