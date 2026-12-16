package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.henrysmod.Textures;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.nio.file.Files;

/** Pixel-Editor: Textur selbst ausmalen und als eigene Textur anwenden. */
public class PixelEditorScreen extends BaseScreen {
	private static final int[] PALETTE = {
		0xFFFFFFFF, 0xFFD0D0D0, 0xFF909090, 0xFF505050, 0xFF202020, 0xFF000000, 0xFF7A4B2A, 0xFFB5793A,
		0xFFFF3B3B, 0xFFFF7A1A, 0xFFFFC21A, 0xFFFFF04A, 0xFFB6F04A, 0xFF4ADE80, 0xFF1FA84F, 0xFF0F6B3A,
		0xFF4AE0E0, 0xFF3DB7FF, 0xFF2F6BFF, 0xFF1A3FA8, 0xFF9B5CFF, 0xFFC27BFF, 0xFFFF5CCB, 0xFFB01A6B,
		0xFFFFB39B, 0xFFE0A07A, 0xFF5A3A24, 0xFF3A2A1A, 0xFFEAD9A0, 0xFF8FD0FF, 0xFFA855F7, 0x00000000
	};
	private final String path;
	private int n = 16;
	private int[] px2;
	private int color = 0xFFFFFFFF;
	private String status = "";

	public PixelEditorScreen(Screen parent, String path) {
		super("Selber pixeln", parent);
		this.path = path;
		ph = 300;
		load();
	}

	private void load() {
		BufferedImage img = Textures.effective(path);
		if (img == null) {
			n = 16;
			px2 = new int[n * n];
			return;
		}
		int fw = Math.min(img.getWidth(), img.getHeight());
		n = Math.min(32, fw);
		px2 = new int[n * n];
		int step = Math.max(1, fw / n);
		for (int j = 0; j < n; j++)
			for (int i = 0; i < n; i++) px2[j * n + i] = img.getRGB(i * step, j * step);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Selber pixeln");
		text(c, path, px + 20, py + 36, 0xFF8888A0);
		int cell = 192 / n;
		int cx0 = px + 20, cy0 = py + 52;
		Ui.rr(c, cx0 - 2, cy0 - 2, cell * n + 4, cell * n + 4, 0xFF000000);
		for (int j = 0; j < n; j++) {
			for (int i = 0; i < n; i++) {
				int x = cx0 + i * cell, y = cy0 + j * cell;
				c.fill(x, y, x + cell, y + cell, ((i + j) % 2 == 0) ? 0xFF2A2A34 : 0xFF23232C);
				int p = px2[j * n + i];
				if ((p >>> 24) > 0) c.fill(x, y, x + cell, y + cell, p | 0xFF000000);
			}
		}
		// Malen mit gedrückter linker Maustaste
		if (HenrysMod.leftDown(client) && mx >= cx0 && my >= cy0 && mx < cx0 + cell * n && my < cy0 + cell * n) {
			int i = (mx - cx0) / cell, j = (my - cy0) / cell;
			px2[j * n + i] = color;
		}
		// Palette
		int palX = px + 240;
		text(c, "Farben", palX, py + 36, 0xFFAAAAB8);
		for (int k = 0; k < PALETTE.length; k++) {
			int x = palX + (k % 8) * 24, y = py + 52 + (k / 8) * 24;
			boolean sel = PALETTE[k] == color;
			if (sel) Ui.outline(c, x - 2, y - 2, 22, 22, 0xFFFFFFFF);
			if ((PALETTE[k] >>> 24) == 0) {
				Ui.rr(c, x, y, 18, 18, 0xFF444444);
				c.drawCenteredTextWithShadow(textRenderer, "×", x + 9, y + 5, 0xFFFF6B6B);
			} else Ui.rr(c, x, y, 18, 18, PALETTE[k]);
			final int col = PALETTE[k];
			add(x, y, 18, 18, () -> color = col);
		}
		// Vorschau in Originalgröße
		text(c, "Vorschau", palX, py + 160, 0xFFAAAAB8);
		for (int j = 0; j < n; j++)
			for (int i = 0; i < n; i++) {
				int p = px2[j * n + i];
				if ((p >>> 24) > 0) c.fill(palX + i * 2, py + 174 + j * 2, palX + i * 2 + 2, py + 174 + j * 2 + 2, p | 0xFF000000);
			}
		btn(c, px + pw - 150, py + ph - 36, 130, 22, "Anwenden", this::apply);
		btn(c, px + pw - 290, py + ph - 36, 130, 22, "Zurücksetzen", this::load);
		btn(c, px + pw - 430, py + ph - 36, 130, 22, "Alles leeren", () -> px2 = new int[n * n]);
		if (!status.isEmpty()) text(c, status, px + 20, py + ph - 28, 0xFF9CFFB0);
	}

	private void apply() {
		try {
			BufferedImage out = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
			for (int j = 0; j < n; j++) for (int i = 0; i < n; i++) out.setRGB(i, j, px2[j * n + i]);
			Files.createDirectories(Textures.customDir());
			ImageIO.write(out, "png", Textures.customFile(path).toFile());
			cfg.customs.add(path);
			for (Textures.Cat cat : Textures.CATS) {
				if (cat.paths()[0].equals(path)) cfg.mix.put(cat.name(), "custom");
			}
			Config.save();
			status = Textures.applyAndReload();
		} catch (Exception e) {
			status = "Fehler: " + e.getMessage();
		}
	}
}
