package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.Hitbox;
import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitbox-Farbe: ersetzt nur das Aussehen. Welche Hitboxen es gibt, entscheidet weiter Minecraft (unsichtbare fehlen). */
@Mixin(EntityHitboxDebugRenderer.class)
public class EntityHitboxDebugRendererMixin {
	@Inject(method = "drawHitbox", at = @At("HEAD"), cancellable = true)
	private void henrys$draw(Entity e, float tickProgress, boolean server, CallbackInfo ci) {
		if (server || !Config.on("hitbox")) return;
		Hitbox.draw(e, tickProgress);
		ci.cancel();
	}
}
