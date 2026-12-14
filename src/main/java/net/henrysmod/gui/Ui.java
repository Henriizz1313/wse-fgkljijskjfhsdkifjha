package net.henrysmod.gui;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.registry.Registries;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.Identifier;

public final class Ui {
	/** Der Klick-Sound: heller UI-Klick, darüber ein kurzer Kristall-Ton. */
	public static void click() {
		play("ui.button.click", 1.6f, 0.7f);
		play("block.amethyst_block.chime", 1.9f, 0.45f);
	}

	private static void play(String id, float pitch, float volume) {
		SoundEvent e = Registries.SOUND_EVENT.get(Identifier.ofVanilla(id));
		if (e != null) MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.ui(e, pitch, volume));
	}

	public static int alpha(int color, int a) {
		return (a << 24) | (color & 0xFFFFFF);
	}

	/** Abgerundetes Rechteck. */
	public static void rr(DrawContext c, int x, int y, int w, int h, int col) {
		c.fill(x + 2, y, x + w - 2, y + h, col);
		c.fill(x + 1, y + 1, x + w - 1, y + h - 1, col);
		c.fill(x, y + 2, x + w, y + h - 2, col);
	}

	/** Kleines Schloss (7x9 Pixel). */
	public static void lock(DrawContext c, int x, int y) {
		int silver = 0xFFD8D8E0, dark = 0xFF4A3A0C, gold = 0xFFF2C14E;
		c.fill(x + 1, y, x + 6, y + 1, silver);
		c.fill(x + 1, y + 1, x + 2, y + 4, silver);
		c.fill(x + 5, y + 1, x + 6, y + 4, silver);
		c.fill(x, y + 4, x + 7, y + 9, dark);
		c.fill(x + 1, y + 5, x + 6, y + 8, gold);
		c.fill(x + 3, y + 6, x + 4, y + 7, dark);
	}
}
