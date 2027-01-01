package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.NameIcon;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.Util;

/** Das Mod-Icon neben deinem Namen: an/aus, Leuchten und Farbe. */
public class IconScreen extends BaseScreen {
	private static final Identifier ICON = Identifier.of("henrysmod", "textures/gui/icon_big.png");

	public IconScreen(Screen parent) {
		super("Icon", parent);
		pw = 460;
		ph = 322;
	}

	private void part(DrawContext c, int i, float x, float y, float size, int col) {
		new Quads(c, ICON).rect(x, y, size, size, i / 3f, 0, (i + 1) / 3f, 1, col, col).draw();
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Icon");
		int x = px + 14, y = py + 44, col = 0xFF000000 | cfg.iconColor;
		// großes Icon
		Ui.card(c, x, y, 150, 150, 14, 0f);
		float bob = (float) Math.sin(Util.getMeasuringTimeMs() / 700.0) * 2.5f, sz = 108;
		Ui.glowDot(c, x + 75, y + 75, 190, Ui.alpha(col, cfg.iconGlow ? 0x80 : 0x28));
		if (cfg.iconGlow) part(c, 2, x + 75 - sz / 2, y + 75 - sz / 2 + bob, sz, col);
		part(c, 0, x + 75 - sz / 2, y + 75 - sz / 2 + bob, sz, col);
		part(c, 1, x + 75 - sz / 2, y + 75 - sz / 2 + bob, sz, 0xFFFFFFFF);

		int rx = x + 162, rw = pw - 190;
		panel(c, rx, y, rw, 74, "So sieht es aus");
		String name = client.getSession().getUsername();
		Text ic = cfg.iconOn ? Text.empty().append(" ").append(NameIcon.icon()) : Text.empty();
		line(c, Text.empty().append(name).append(ic).append(Text.literal(": Hallo!").withColor(0xAAAAAA)), rx + 14, y + 29, 1.3f);
		Text plain = Text.empty().append(name).append(ic);
		line(c, plain, rx + 14, y + 52, 1f);
		// auf Servern mit Rang
		line(c, Text.empty().append(Text.literal("RANG ").withColor(0xFF6AF0)).append(name).append(ic), rx + 30 + textRenderer.getWidth(plain), y + 52, 1f);
		panel(c, rx, y + 82, rw, 68, "Farbe");
		colorPick(c, rx + 12, y + 101, rw - 24, cfg.iconColor, v -> cfg.iconColor = 0xFF000000 | v);

		int hw = (pw - 34) / 2, ty = y + 160;
		toggle(c, x, ty, hw, 22, "Mein Icon neben dem Namen", cfg.iconOn, () -> cfg.iconOn = !cfg.iconOn);
		toggle(c, x + hw + 6, ty, hw, 22, "Leuchten", cfg.iconGlow, () -> cfg.iconGlow = !cfg.iconGlow);
		toggle(c, x, ty + 27, hw, 22, "Am Namensschild", cfg.iconF5, () -> cfg.iconF5 = !cfg.iconF5);
		toggle(c, x + hw + 6, ty + 27, hw, 22, "Mein Schild in F5 einblenden", cfg.iconOwnTag, () -> cfg.iconOwnTag = !cfg.iconOwnTag);
		toggle(c, x, ty + 54, pw - 28, 22, "Icon auch bei anderen Spielern mit der Mod zeigen", cfg.iconOthers, () -> cfg.iconOthers = !cfg.iconOthers);
		centeredFit(c, "Jeder mit der Mod hat das Icon rechts neben dem Namen. Ränge bleiben, wie sie sind.", px + pw / 2, ty + 84, pw - 30, 0xFF9090A6);
		centeredFit(c, "„Mein Schild in F5“ brauchst du nur, wenn dort gar kein Name über dir steht.", px + pw / 2, ty + 98, pw - 30, 0xFF77778C);
	}

	private void line(DrawContext c, Text t, int x, int y, float k) {
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(x, y);
		c.getMatrices().scale(k, k);
		c.drawText(textRenderer, t, 0, 0, 0xFFFFFFFF, true);
		c.getMatrices().popMatrix();
	}
}
