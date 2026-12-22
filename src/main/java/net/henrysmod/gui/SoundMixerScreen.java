package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.SoundMixer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.nio.file.Path;
import java.util.List;

public class SoundMixerScreen extends BaseScreen {
	private String status = "";

	public SoundMixerScreen(Screen parent) {
		super("Sound Mixer", parent);
		ph = 372;
	}

	private void cycle(String ev, int dir) {
		List<String> opts = SoundMixer.options();
		int idx = Math.max(0, opts.indexOf(SoundMixer.selection(ev)));
		String key = opts.get(Math.floorMod(idx + dir, opts.size()));
		if (key.isEmpty()) cfg.sounds.remove(ev);
		else cfg.sounds.put(ev, key);
		Config.save();
		SoundMixer.playKey(key);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Sound Mixer");
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + 20, py + 34);
		c.getMatrices().scale(1.5f, 1.5f);
		c.drawItem(new ItemStack(Items.JUKEBOX), 0, 0);
		c.getMatrices().popMatrix();
		text(c, "Gib Spielereignissen einen anderen Sound", px + 50, py + 40, 0xFFAAAAB8);

		for (int i = 0; i < SoundMixer.EVENTS.length; i++) {
			String ev = SoundMixer.EVENTS[i];
			int y = py + 62 + i * 30;
			text(c, SoundMixer.EVENT_NAMES[i], px + 16, y + 6, 0xFFFFFFFF);
			btn(c, px + 130, y, 22, 20, "◀", () -> cycle(ev, -1));
			Ui.rr(c, px + 156, y, 150, 20, 0xCC15151F);
			String label = SoundMixer.label(SoundMixer.selection(ev));
			if (textRenderer.getWidth(label) > 142) label = textRenderer.trimToWidth(label, 136) + "…";
			centered(c, label, px + 156 + 75, y + 6, cfg.accent());
			btn(c, px + 310, y, 22, 20, "▶", () -> cycle(ev, 1));
			btn(c, px + 338, y, 100, 20, "Testen", () -> {
				String k = SoundMixer.selection(ev);
				if (k.isEmpty() && ev.equals("click")) SoundMixer.playPreset(SoundMixer.find("Original Klick"));
				else SoundMixer.playKey(k);
			});
		}

		int dy = py + 62 + SoundMixer.EVENTS.length * 30 + 4;
		int dh = 52;
		boolean hv = hit(px + 16, dy, pw - 32, dh);
		Ui.rr(c, px + 16, dy, pw - 32, dh, hv ? 0xAA1E1E2C : 0x88131320);
		Ui.softOutline(c, px + 16, dy, pw - 32, dh, Ui.alpha(cfg.accent(), 0x88));
		centered(c, "MP3- oder WAV-Dateien hier hineinziehen", px + pw / 2, dy + 12, 0xFFFFFFFF);
		centered(c, "Eigene Dateien: " + SoundMixer.files().size() + " · gespeichert in config/henrysmod/sounds", px + pw / 2, dy + 26, 0xFF8888A0);
		if (!status.isEmpty()) centered(c, status, px + pw / 2, dy + 38, 0xFF9CFFB0);
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		int n = SoundMixer.importFiles(paths);
		status = n > 0 ? n + " Datei(en) hinzugefügt – mit ◀ ▶ auswählen" : "Nur .mp3 und .wav werden unterstützt";
	}
}
