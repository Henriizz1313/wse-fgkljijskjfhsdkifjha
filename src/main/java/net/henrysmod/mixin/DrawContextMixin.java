package net.henrysmod.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.henrysmod.gui.RoundedUi;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.Scaling;
import net.minecraft.client.texture.Sprite;
import net.minecraft.client.texture.SpriteAtlasTexture;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rounded UI: zeichnet Hotbar und Knöpfe mit ihrer echten Textur, nur mit runden Ecken. */
@Mixin(DrawContext.class)
public abstract class DrawContextMixin {
	@Shadow
	@Final
	private SpriteAtlasTexture spriteAtlasTexture;

	@Shadow
	private static Scaling getScaling(Sprite sprite) {
		throw new AssertionError();
	}

	@Inject(method = "drawGuiTexture(Lcom/mojang/blaze3d/pipeline/RenderPipeline;Lnet/minecraft/util/Identifier;IIIII)V", at = @At("HEAD"), cancellable = true)
	private void henrys$round(RenderPipeline pipeline, Identifier id, int x, int y, int w, int h, int color, CallbackInfo ci) {
		// Holo-TV: kein Fadenkreuz im Bild, solange das Hologramm offen ist
		if (id.getPath().startsWith("hud/crosshair") && net.henrysmod.Holo.noCross()) {
			ci.cancel();
			return;
		}
		if (net.henrysmod.gui.Crosshair.hud((DrawContext) (Object) this, id, x, y, w, h)) {
			ci.cancel();
			return;
		}
		if (id.getPath().equals("hud/hotbar_selection") && net.henrysmod.SlotGlide.hud((DrawContext) (Object) this, id, spriteAtlasTexture.getSprite(id), x, y, w, h, color)) {
			ci.cancel();
			return;
		}
		float r = RoundedUi.radius(id);
		if (r < 0.5f) return;
		Sprite sprite = spriteAtlasTexture.getSprite(id);
		if (RoundedUi.sprite((DrawContext) (Object) this, id, sprite, getScaling(sprite), x, y, w, h, color, r)) ci.cancel();
	}
}
