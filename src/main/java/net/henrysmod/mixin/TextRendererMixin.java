package net.henrysmod.mixin;

import net.henrysmod.Fonts;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Schriftart-Modul: normale Texte nutzen die gewählte Schrift, besondere Namen (Farben, Effekte, eigene Schriften) bleiben original. */
@Mixin(TextRenderer.class)
public abstract class TextRendererMixin {
	@Unique
	private static Style henrys$style;

	@Inject(method = "getGlyph", at = @At("HEAD"))
	private void henrys$glyph(int codePoint, Style style, CallbackInfoReturnable<?> cir) {
		henrys$style = style;
	}

	/** Breitenmessung (Lambda im Konstruktor): gleiche Schrift-Wahl wie beim Zeichnen. */
	@Inject(method = "method_27516", at = @At("HEAD"), require = 0)
	private void henrys$width(int codePoint, Style style, CallbackInfoReturnable<Float> cir) {
		henrys$style = style;
	}

	@ModifyVariable(method = "getGlyphs", at = @At("HEAD"), argsOnly = true)
	private StyleSpriteSource henrys$source(StyleSpriteSource source) {
		Style st = henrys$style;
		henrys$style = null;
		return Fonts.redirect(source, st);
	}
}
