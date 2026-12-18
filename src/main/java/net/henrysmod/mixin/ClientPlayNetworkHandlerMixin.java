package net.henrysmod.mixin;

import net.henrysmod.HenrysMod;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.OpenScreenS2CPacket;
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
		if (!mc.isOnThread() || mc.player == null || !HenrysMod.silentPending()) return;
		ScreenHandler h = packet.getScreenHandlerType().create(packet.getSyncId(), mc.player.getInventory());
		mc.player.currentScreenHandler = h;
		HenrysMod.silentOpened(h);
		ci.cancel();
	}
}
