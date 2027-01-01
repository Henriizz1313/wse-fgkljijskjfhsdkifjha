package net.henrysmod.mixin;

import net.henrysmod.NameIcon;
import net.minecraft.client.render.command.BatchingRenderCommandQueue;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Jedes Namensschild läuft hier durch: steht ein Name mit der Mod darin, kommt das Icon rechts daneben. */
@Mixin(BatchingRenderCommandQueue.class)
public class LabelQueueMixin {
	@ModifyVariable(method = "submitLabel", at = @At("HEAD"), argsOnly = true)
	private Text henrys$icon(Text label) {
		return net.henrysmod.Fonts.name(NameIcon.tag(label));
	}
}
