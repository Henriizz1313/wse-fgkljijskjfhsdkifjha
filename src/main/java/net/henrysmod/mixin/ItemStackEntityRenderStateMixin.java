package net.henrysmod.mixin;

import net.henrysmod.LootInfo;
import net.henrysmod.LootRender;
import net.minecraft.client.item.ItemModelManager;
import net.minecraft.client.render.entity.state.EntityRenderState;
import net.minecraft.client.render.entity.state.ItemStackEntityRenderState;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemStackEntityRenderState.class)
public class ItemStackEntityRenderStateMixin implements LootInfo.Holder {
	@Unique
	private final LootInfo henrysmod$info = new LootInfo();

	@Override
	public LootInfo henrysmod$loot() {
		return henrysmod$info;
	}

	@Inject(method = "update", at = @At("TAIL"))
	private void henrysmod$update(Entity entity, ItemStack stack, ItemModelManager manager, CallbackInfo ci) {
		LootRender.fill(henrysmod$info, entity, stack, ((EntityRenderState) (Object) this).age);
	}
}
