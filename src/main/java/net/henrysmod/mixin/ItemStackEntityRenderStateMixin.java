package net.henrysmod.mixin;

import net.henrysmod.HenrysItemState;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.entity.state.ItemStackEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackEntityRenderState.class)
public class ItemStackEntityRenderStateMixin implements HenrysItemState {
	@Unique
	private String henrys$id = "";

	@Override
	public String henrys$getId() {
		return henrys$id;
	}

	@Inject(method = "update", at = @At("TAIL"))
	private void henrys$update(Entity entity, ItemStack stack, ItemModelManager manager, CallbackInfo ci) {
		henrys$id = Registries.ITEM.getId(stack.getItem()).toString();
	}
}
