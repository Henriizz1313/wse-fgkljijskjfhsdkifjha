package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.HenrysMod;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;

import java.util.List;

/** Tasten von Holo-TV direkt hier aussuchen: Feld anklicken, dann Taste oder Maustaste drücken. */
public class HoloKeysScreen extends BaseScreen {
	private static final String[] WHAT = {"Scrollen beim Laufen", "Like", "Autoscroller an/aus", "Play / Pause", "Vollbild", "Mit der Maus bedienen", "Hologramm an/aus"};
	private KeyBinding wait;

	public HoloKeysScreen(Screen parent) {
		super("Holo-TV", parent);
		pw = 372;
		ph = 290;
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		header(c, "Tasten");
		int x = px + 14, w = pw - 28, y = py + 42;
		List<KeyBinding> keys = HenrysMod.holoKeys();
		for (int i = 0; i < WHAT.length; i++) {
			KeyBinding k = keys.get(i);
			int ry = y + i * 24;
			textFit(c, WHAT[i], x + 2, ry + 6, w - 150, 0xFFFFFFFF);
			btn(c, x + w - 140, ry, 116, 20, wait == k ? "Taste drücken …" : k.isUnbound() ? "keine" : k.getBoundKeyLocalizedText().getString(), () -> wait = k);
			btn(c, x + w - 20, ry, 20, 20, "×", () -> set(k, InputUtil.UNKNOWN_KEY));
		}
		y += WHAT.length * 24 + 4;
		toggle(c, x, y, w, 20, "Nur scrollen, solange die Taste gedrückt ist", cfg.hoHold, () -> {
			cfg.hoHold = !cfg.hoHold;
			Config.save();
		});
		centeredFit(c, "Beim Scrollen: Mausrad = weiter, Mausrad drücken = Like. Laufen geht ganz normal.", x + w / 2, y + 28, w, 0xFFA0A0B4);
		centeredFit(c, "Auch Q geht: Bei offenem Hologramm wirfst du damit nichts weg.", x + w / 2, y + 41, w, 0xFFA0A0B4);
	}

	private void set(KeyBinding k, InputUtil.Key key) {
		wait = null;
		k.setBoundKey(key);
		KeyBinding.updateKeysByCode();
		client.options.write();
	}

	@Override
	public boolean keyPressed(KeyInput in) {
		if (wait == null) return super.keyPressed(in);
		if (in.key() == 256) wait = null;
		else set(wait, InputUtil.fromKeyCode(in));
		return true;
	}

	@Override
	public boolean mouseClicked(Click click, boolean doubled) {
		if (wait != null && click.button() > 2) {
			set(wait, InputUtil.Type.MOUSE.createFromCode(click.button()));
			return true;
		}
		wait = null;
		return super.mouseClicked(click, doubled);
	}
}
