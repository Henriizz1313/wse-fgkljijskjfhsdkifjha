package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.debug.DebugHudEntries;
import net.minecraft.client.render.Frustum;
import net.minecraft.client.render.debug.DebugRenderer;
import net.minecraft.client.render.debug.EntityHitboxDebugRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitboxen auch ohne F3 + B zeigen. Verbietet der Server die Debug-Infos, bleiben sie wie in Minecraft aus. */
@Mixin(DebugRenderer.class)
public class DebugRendererMixin {
	@Unique
	private EntityHitboxDebugRenderer henrys$boxes;

	@Inject(method = "render", at = @At("TAIL"))
	private void henrys$always(Frustum frustum, double x, double y, double z, float tickProgress, CallbackInfo ci) {
		MinecraftClient mc = MinecraftClient.getInstance();
		if (!Config.get().hbShow || !Config.on("hitbox") || mc.world == null || mc.getNetworkHandler() == null || mc.hasReducedDebugInfo()
			|| mc.debugHudEntryList.isEntryVisible(DebugHudEntries.ENTITY_HITBOXES)) return;
		if (henrys$boxes == null) henrys$boxes = new EntityHitboxDebugRenderer(mc);
		henrys$boxes.render(x, y, z, mc.getNetworkHandler().getDebugDataStore(), frustum, tickProgress);
	}
}
