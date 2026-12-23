package net.henrysmod.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.henrysmod.Shields;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.item.ItemRenderState;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemDisplayContext;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Schild-Designs: merkt sich, wer das Item trägt, damit fremde Schilde normal bleiben. */
@Mixin(ItemModelManager.class)
public class ItemModelManagerMixin {
	@WrapMethod(method = "updateForLivingEntity")
	private void henrys$holder(ItemRenderState state, ItemStack stack, ItemDisplayContext ctx, LivingEntity entity, Operation<Void> original) {
		Shields.holder = entity;
		try {
			original.call(state, stack, ctx, entity);
		} finally {
			Shields.holder = null;
		}
	}
}
