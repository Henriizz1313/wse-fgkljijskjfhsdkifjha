package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SkyBox;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;

import java.nio.file.Path;
import java.util.List;

/** Custom Skies: vorgefertigte Himmel oder eigenes Bild als echte Skybox rundherum. */
public class SkyScreen extends PickerScreen {
	public SkyScreen(Screen parent) {
		super("Custom Skies", parent);
		pw = 600;
		ph = 352;
		glass = true;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		// halb durchsichtig: im Spiel sieht man den neuen Himmel direkt dahinter
		Ui.rrad(c, px, py, pw, ph, 10, 0x9A0A0A12);
		header(c, "Custom Skies");
		int bw = 128;
		toggle(c, px + 16, py + 36, bw, 16, "Tag & Nacht", cfg.skyDayNight, () -> {
			cfg.skyDayNight = !cfg.skyDayNight;
			Config.save();
		});
		toggle(c, px + 22 + bw, py + 36, bw, 16, "Langsam drehen", cfg.skySpin, () -> {
			cfg.skySpin = !cfg.skySpin;
			Config.save();
		});
		String cur = SkyBox.label(cfg.sky);
		String st = SkyBox.failed(cfg.sky) ? " – Bild konnte nicht gelesen werden" : client.world != null && SkyBox.loading() ? " – wird berechnet …" : "";
		grid(c, px + 16, py + 60, pw - 40, ph - 100, SkyBox.all(), cfg.sky,
			(cc, k, x, y, w, h) -> {
				SkyBox.drawThumb(cc, k, x, y, w, h);
				if (k.isEmpty()) small(cc, "Minecraft", x + w / 2, y + h / 2 - 3, w, 0xFFFFFFFF);
			},
			SkyBox::label,
			k -> {
				cfg.sky = k;
				Config.save();
				status = k.isEmpty() ? "Normaler Minecraft-Himmel" : SkyBox.label(k) + " ist jetzt dein Himmel!";
			},
			k -> k.startsWith(SkyBox.CUSTOM),
			k -> {
				SkyBox.delete(k);
				if (cfg.sky.equals(k)) cfg.sky = "";
				Config.save();
			},
			SkyBox.dir(), "Himmel-Bild");
		toggle(c, px + 28 + bw * 2, py + 36, 110, 16, "Vögel", cfg.skyBirds, () -> {
			cfg.skyBirds = !cfg.skyBirds;
			Config.save();
		});
		textFit(c, net.henrysmod.SkyPresets.ALL.length + " Himmel", px + 144 + bw * 2, py + 40, pw - 150 - 150 - bw * 2, 0xFF9999AA);
		btn(c, px + pw - 150, py + 36, 134, 16, LinkImport.busy() ? "Lädt …" : "Bild aus Link laden", () -> {
			status = "Bild wird geladen …";
			LinkImport.start(client.keyboard.getClipboard(), f -> filesDropped(List.of(f)), e -> status = e);
		});
		centered(c, (status.isEmpty() ? "Aktuell: " + cur : status) + st + " · Klick = setzen · Bild reinziehen oder Link kopieren → „Bild aus Link laden“",
			px + pw / 2, py + ph - 30, status.isEmpty() ? 0xFFB8B8CC : 0xFF9CFFB0);
		centered(c, "Beste Bilder: 360°-Panorama (2:1) oder Würfel-Kreuz (4:3) · normale Fotos werden nahtlos rundherum gelegt",
			px + pw / 2, py + ph - 18, 0xFF77778C);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		String last = null;
		int bad = 0;
		for (Path f : paths) {
			try {
				String n = SkyBox.importFile(f);
				if (n == null) bad++;
				else last = n;
			} catch (Exception e) {
				bad++;
			}
		}
		if (last != null) {
			cfg.sky = last;
			Config.save();
			status = SkyBox.label(last) + " hinzugefügt und als Himmel gesetzt!";
		} else if (bad > 0) status = "Nur PNG, JPG, BMP oder GIF gehen als Himmel.";
	}
}
