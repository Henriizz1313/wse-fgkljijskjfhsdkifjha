package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.henrysmod.LootInfo;
import net.henrysmod.LootRender;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.ItemEntityRenderer;
import net.minecraft.client.render.entity.state.ItemEntityRenderState;
import net.minecraft.client.render.state.CameraRenderState;
import net.minecraft.client.util.math.MatrixStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Dropped Loot, Größe und Pickup-Animation: eigenes Zeichnen der Items auf dem Boden. */
@Mixin(value = ItemEntityRenderer.class, priority = 100)
public abstract class ItemEntityRendererMixin {
	@Inject(method = "render(Lnet/minecraft/client/render/entity/state/ItemEntityRenderState;"
		+ "Lnet/minecraft/client/util/math/MatrixStack;"
		+ "Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;"
		+ "Lnet/minecraft/client/render/state/CameraRenderState;)V", at = @At("HEAD"), cancellable = true)
	private void henrysmod$draw(ItemEntityRenderState state, MatrixStack matrices, OrderedRenderCommandQueue queue, CameraRenderState camera, CallbackInfo ci) {
		LootInfo info = ((LootInfo.Holder) state).henrysmod$loot();
		if (info.pickup == null && !Config.on("loot") && !Config.on("scale")) return;
		if (LootRender.draw(state, info, matrices, queue, camera)) ci.cancel();
	}
}
