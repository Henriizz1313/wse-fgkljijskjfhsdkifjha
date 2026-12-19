package net.henrysmod.gui;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;

/** Textur mit weicher (linearer) Filterung: bleibt beim Zoomen und Verschieben glatt statt pixelig. */
public class SmoothTexture extends NativeImageBackedTexture {
	public SmoothTexture(String name, NativeImage img) {
		super(() -> name, img);
		this.sampler = RenderSystem.getSamplerCache().get(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
	}
}
