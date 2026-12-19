package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.License;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import net.minecraft.util.Util;

/** Schicker Knopf ganz oben im Hauptmenü: kleines Vorschaubild des Hintergrunds, Name und leuchtender Rand. */
public class MenuBgButton extends ClickableWidget {
	private final Screen parent;
	private float hoverAnim;
	private long last;

	public MenuBgButton(Screen parent, int x, int y) {
		super(x, y, 176, 28, Text.literal("Hintergrund"));
		this.parent = parent;
	}

	@Override
	protected void renderWidget(DrawContext c, int mouseX, int mouseY, float delta) {
		var tr = MinecraftClient.getInstance().textRenderer;
		Config cfg = Config.get();
		int accent = cfg.accent();
		long now = Util.getMeasuringTimeMs();
		float dt = last == 0 ? 0 : Math.min(0.1f, (now - last) / 1000f);
		last = now;
		hoverAnim += ((isHovered() ? 1f : 0f) - hoverAnim) * (1f - (float) Math.exp(-dt * 12));
		int x = getX(), y = getY(), w = getWidth(), h = getHeight();
		double t = now / 1000.0;

		// leuchtender Rand (pulsiert leicht, beim Drüberfahren stärker)
		float pulse = 0.5f + 0.5f * (float) Math.sin(t * 2.2);
		Ui.rrad(c, x - 3, y - 3, w + 6, h + 6, 10, Ui.alpha(accent, (int) (0x18 + 0x30 * pulse + 0x60 * hoverAnim)));
		Ui.rrad(c, x - 1, y - 1, w + 2, h + 2, 8, Ui.alpha(accent, (int) (0x90 + 0x6F * hoverAnim)));
		Ui.rrad(c, x, y, w, h, 7, 0xE8101018);
		c.fillGradient(x + 2, y + 1, x + w - 2, y + h / 2, 0x22FFFFFF, 0x00FFFFFF);

		// Vorschaubild des aktuellen Hintergrunds
		int iw = 44, ih = h - 6, ix = x + 3, iy = y + 3;
		c.enableScissor(ix, iy, ix + iw, iy + ih);
		if (cfg.menuBg == null || cfg.menuBg.isEmpty()) {
			c.fillGradient(ix, iy, ix + iw, iy + ih, 0xFF6E9CD8, 0xFF3C5E3A);
		} else {
			Backgrounds.drawBg(c, cfg.menuBg, ix, iy, iw, ih, t);
		}
		// Glanz, der über das Bild läuft
		int sx = ix - 20 + (int) (((t * 0.6) % 2.0) / 2.0 * (iw + 40));
		for (int k = 0; k < 8; k++) c.fill(sx + k, iy, sx + k + 1, iy + ih, Ui.alpha(0xFFFFFF, 0x10 + k * 3));
		c.disableScissor();
		Ui.outline(c, ix, iy, iw, ih, 0x60FFFFFF);

		// Text
		String name = cfg.menuBg == null || cfg.menuBg.isEmpty() ? "Minecraft-Panorama"
			: cfg.menuBg.startsWith(Backgrounds.CUSTOM) ? Backgrounds.label(cfg.menuBg) : cfg.menuBg;
		int tx = ix + iw + 7;
		c.drawTextWithShadow(tr, Text.literal("HINTERGRUND"), tx, y + 5, Ui.lerp(0xFFFFFFFF, accent, 0.35f + 0.4f * hoverAnim));
		String sub = name;
		int maxW = x + w - tx - 18;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(tx, y + 16);
		c.getMatrices().scale(0.75f, 0.75f);
		while (tr.getWidth(sub) * 0.75f > maxW && sub.length() > 3) sub = sub.substring(0, sub.length() - 2);
		if (!sub.equals(name)) sub += "…";
		c.drawTextWithShadow(tr, Text.literal(sub), 0, 0, 0xFFB8B8CC);
		c.getMatrices().popMatrix();
		// Pfeil rechts
		int ax = x + w - 12 + (int) (hoverAnim * 2);
		c.drawTextWithShadow(tr, Text.literal("›"), ax, y + h / 2 - 4, Ui.alpha(accent, 0xFF));
	}

	@Override
	public void onClick(Click click, boolean doubled) {
		Ui.click();
		MinecraftClient.getInstance().setScreen(License.ok() ? new MenuBgScreen(parent) : new ActivationScreen(null));
	}

	@Override
	protected void appendClickableNarrations(NarrationMessageBuilder builder) {
	}
}
