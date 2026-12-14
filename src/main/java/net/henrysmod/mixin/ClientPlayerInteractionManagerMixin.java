package net.henrysmod.mixin;

import net.henrysmod.Config;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.screen.ScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {
	/** Im Inventar: Q auf einem gesperrten Item und Wegwerfen per Klick außerhalb blockieren. Kisten bleiben erlaubt. */
	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void henrys$noDrop(int syncId, int slotId, int button, SlotActionType actionType,
							   PlayerEntity player, CallbackInfo ci) {
		ScreenHandler handler = player.currentScreenHandler;
		if (actionType == SlotActionType.THROW && slotId >= 0 && slotId < handler.slots.size()) {
			Slot slot = handler.slots.get(slotId);
			if (slot.inventory == player.getInventory() && Config.isLocked(slot.getStack())) ci.cancel();
		} else if (actionType == SlotActionType.PICKUP && slotId == -999 && Config.isLocked(handler.getCursorStack())) {
			ci.cancel();
		}
	}
}
