package net.henrysmod.mixin;

import net.henrysmod.NameIcon;
import net.minecraft.client.gui.hud.PlayerListHud;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerListHud.class)
public class PlayerListHudMixin {
	/** Icon in der Tab-Liste vor deinen Namen, mit Rang davor ganz links. */
	@Inject(method = "getPlayerName", at = @At("RETURN"), cancellable = true)
	private void henrys$nameIcon(PlayerListEntry entry, CallbackInfoReturnable<Text> cir) {
		Text t = cir.getReturnValue();
		Text d = net.henrysmod.Fonts.name(NameIcon.decorate(t, true));
		if (d != t) cir.setReturnValue(d);
	}
}
