package net.henrysmod.mixin;

import net.henrysmod.NameIcon;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Viele Server zeigen Namen als schwebenden Text statt als Namensschild: auch dort das Icon vor deinen Namen setzen. */
@Mixin(targets = "net.minecraft.client.render.entity.DisplayEntityRenderer$TextDisplayEntityRenderer")
public class TextDisplayMixin {
	@ModifyVariable(method = "getLines", at = @At("HEAD"), argsOnly = true)
	private Text henrys$icon(Text text) {
		return NameIcon.tag(text);
	}
}
