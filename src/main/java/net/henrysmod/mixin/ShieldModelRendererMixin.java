package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.henrysmod.Shields;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.model.ShieldEntityModel;
import net.minecraft.client.render.item.model.special.ShieldModelRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.component.ComponentMap;
import net.minecraft.item.ItemDisplayContext;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Schild-Designs: umschließt die ganze Methode, damit das Design auch zusammen mit anderen Schild-Mods erscheint. */
@Mixin(ShieldModelRenderer.class)
public class ShieldModelRendererMixin {
	@Shadow
	@Final
	private ShieldEntityModel model;

	@ModifyReturnValue(method = "getData(Lnet/minecraft/item/ItemStack;)Lnet/minecraft/component/ComponentMap;", at = @At("RETURN"))
	private ComponentMap henrys$owner(ComponentMap data) {
		return Shields.mark(data);
	}

	@WrapMethod(method = "render(Lnet/minecraft/component/ComponentMap;Lnet/minecraft/item/ItemDisplayContext;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/command/OrderedRenderCommandQueue;IIZI)V")
	private void henrys$design(ComponentMap data, ItemDisplayContext ctx, MatrixStack matrices, OrderedRenderCommandQueue queue, int light, int overlay, boolean glint, int outline, Operation<Void> original) {
		if (Shields.active(data) && Shields.draw(data, model.getPlate(), model.getHandle(), ctx, matrices, queue, light, overlay, glint, outline)) return;
		original.call(data, ctx, matrices, queue, light, overlay, glint, outline);
	}
}
