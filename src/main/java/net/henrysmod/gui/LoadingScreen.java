package net.henrysmod.gui;

import net.henrysmod.Config;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

import java.nio.file.Path;
import java.util.List;

/** Ladebildschirm: rechts alle Bilder, links die Vorschau mit Animation, Leiste und Schaltern. */
public class LoadingScreen extends PickerScreen {
	private static final int LW = 252;
	private static int tab;

	public LoadingScreen(Screen parent) {
		super("Ladebildschirm", parent);
		pw = 650;
		ph = 352;
	}

	private static float progress() {
		double t = Util.getMeasuringTimeMs() % 6000 / 5000.0;
		return (float) Math.min(1, t * t * (3 - 2 * Math.min(1, t)));
	}

	private List<String> keys() {
		return switch (tab) {
			case 1 -> Loading.motifs();
			case 2 -> Backgrounds.all().stream().filter(k -> !k.startsWith(Backgrounds.CUSTOM)).toList();
			case 3 -> Backgrounds.customs();
			default -> Loading.all();
		};
	}

	/** Auswahl mit Pfeilen: ‹ Name ›. */
	private void choose(DrawContext c, int x, int y, int w, String label, String[] names, int cur, java.util.function.IntConsumer set) {
		text(c, label, x, y + 5, 0xFFDDDDEE);
		int bx = x + 62, bw = w - 62;
		btn(c, bx, y, 18, 18, "‹", () -> {
			set.accept(Math.floorMod(cur - 1, names.length));
			Config.save();
		});
		btn(c, bx + bw - 18, y, 18, 18, "›", () -> {
			set.accept(Math.floorMod(cur + 1, names.length));
			Config.save();
		});
		centeredFit(c, names[cur], bx + bw / 2, y + 5, bw - 40, 0xFFFFFFFF);
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Ladebildschirm");
		int x = px + 14, y = py + 40, h = LW * 9 / 16;
		Ui.shadow(c, x, y, LW, h, 8, Ui.alpha(cfg.accent(), 0x50));
		Ui.rrad(c, x - 1, y - 1, LW + 2, h + 2, 4, Ui.alpha(cfg.accent(), 0x90));
		c.enableScissor(x, y, x + LW, y + h);
		Loading.compose(c, cfg.ldBg, x, y, LW, h, Text.literal("Verbinde mit dem Server …"), progress(), true, 0.6f);
		c.disableScissor();
		int y2 = y + h + 8;
		choose(c, x, y2, LW, "Animation", Loading.ANIMS, Math.floorMod(cfg.ldAnim, Loading.ANIMS.length), v -> cfg.ldAnim = v);
		choose(c, x, y2 + 21, LW, "Leiste", Loading.BARS, Math.floorMod(cfg.ldBar, Loading.BARS.length), v -> cfg.ldBar = v);
		slider(c, "ldd", x, y2 + 46, LW, "Abdunkeln", 0f, 0.8f, cfg.ldDark, v -> cfg.ldDark = v, BaseScreen::pct);
		int half = (LW - 6) / 2;
		toggle(c, x, y2 + 70, half, 18, "Zufälliges Bild", cfg.ldRandom, () -> flip(() -> cfg.ldRandom = !cfg.ldRandom));
		toggle(c, x + half + 6, y2 + 70, half, 18, "Tipps", cfg.ldTips, () -> flip(() -> cfg.ldTips = !cfg.ldTips));
		toggle(c, x, y2 + 91, LW, 18, "Auch beim Starten von Minecraft", cfg.ldBoot, () -> flip(() -> cfg.ldBoot = !cfg.ldBoot));
		primary(c, x, y2 + 114, LW, 20, "Groß ansehen", () -> client.setScreen(new Show(this)));

		int gx = x + LW + 14, gw = pw - 28 - LW - 14;
		tabs(c, gx + 2, y, 15, new String[]{"Alle", "Minecraft", "Szenen", "Eigene"}, tab, i -> {
			tab = i;
			scroll = 0;
		});
		btn(c, gx + gw - 96, y - 1, 96, 17, LinkImport.busy() ? "Lädt …" : "Bild aus Link", () -> {
			status = "Bild wird geladen …";
			LinkImport.start(client.keyboard.getClipboard(), f -> filesDropped(List.of(f)), e -> status = e);
		});
		double t = Util.getMeasuringTimeMs() / 1000.0;
		List<String> keys = keys();
		grid(c, gx, y + 23, gw - 10, ph - 88, keys, cfg.ldBg,
			(cc, k, bx, by, w, bh) -> Loading.image(cc, k, bx, by, w, bh, k.startsWith(Loading.MOTIF) && !hit(bx, by, w, bh) ? 7 : t),
			Loading::label,
			k -> {
				cfg.ldBg = k;
				cfg.ldRandom = false;
				Config.save();
				status = Loading.label(k) + " ist jetzt dein Ladebildschirm!";
			},
			k -> k.startsWith(Backgrounds.CUSTOM),
			k -> {
				Backgrounds.delete(k);
				if (cfg.ldBg.equals(k)) cfg.ldBg = Loading.known("");
				if (cfg.menuBg.equals(k)) cfg.menuBg = "";
				if (cfg.stylesBg.equals(k)) cfg.stylesBg = Backgrounds.DEFAULT;
				Config.save();
			},
			Backgrounds.customDir(), "Bild / GIF");
		String info = status.isEmpty() ? Loading.all().size() + " Bilder · Klick = auswählen · eigenes Bild reinziehen" : status;
		centeredFit(c, info, gx + gw / 2, py + ph - 16, gw, status.isEmpty() ? 0xFF8888A0 : 0xFF9CFFB0);
	}

	private void flip(Runnable r) {
		r.run();
		Config.save();
	}

	@Override
	protected void filesDropped(List<Path> paths) {
		String last = null;
		for (Path f : paths) {
			try {
				String n = Backgrounds.importFile(f);
				if (n != null) last = n;
			} catch (Exception ignored) {
			}
		}
		if (last != null) {
			cfg.ldBg = last;
			cfg.ldRandom = false;
			Config.save();
			status = Loading.label(last) + " hinzugefügt und gesetzt!";
		} else status = "Nur PNG, JPG, BMP, GIF oder MP4-Video gehen als Bild.";
	}

	/** Der Ladebildschirm in voller Größe; Klick oder ESC geht zurück. */
	private static final class Show extends Screen {
		private final Screen back;

		Show(Screen back) {
			super(Text.literal("Ladebildschirm"));
			this.back = back;
		}

		@Override
		public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
		}

		@Override
		public void render(DrawContext c, int mouseX, int mouseY, float delta) {
			Loading.full(c, width, height, Text.literal("Verbinde mit dem Server …"), progress(), true);
			c.drawCenteredTextWithShadow(textRenderer, "Klick zum Schließen", width / 2, height - 22, 0xA0FFFFFF);
		}

		@Override
		public boolean mouseClicked(Click click, boolean doubled) {
			close();
			return true;
		}

		@Override
		public boolean shouldPause() {
			return false;
		}

		@Override
		public void close() {
			client.setScreen(back);
		}
	}
}
