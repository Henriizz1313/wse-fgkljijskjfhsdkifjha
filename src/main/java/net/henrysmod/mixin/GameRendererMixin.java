package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.TotemAnim;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
public class GameRendererMixin {
	/** Ersetzt die Vanilla-Totem-Animation durch die Version mit einstellbarer Größe. */
	@Inject(method = "showFloatingItem", at = @At("HEAD"), cancellable = true)
	private void henrys$totem(ItemStack stack, CallbackInfo ci) {
		if (Config.on("totem") && stack.isOf(Items.TOTEM_OF_UNDYING)) {
			if (!Config.get().totemSilent) net.henrysmod.SoundMixer.playEvent("totem");
			// "Minecraft normal": das Spiel zeichnet seinen eigenen Pop
			if (TotemAnim.normal()) return;
			TotemAnim.start(stack);
			ci.cancel();
		}
	}
}
