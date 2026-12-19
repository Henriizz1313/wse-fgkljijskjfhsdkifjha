package net.henrysmod.gui;

import net.henrysmod.Config;
import net.henrysmod.Themes;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Util;

import java.util.List;
import java.util.function.Supplier;

public class MenuScreen extends BaseScreen {
	private record Mod(String id, String l1, String l2, Item icon, int kind, Supplier<Screen> open) {}

	private final List<Mod> mods = List.of(
		new Mod("lock", "Drop", "Protection", null, 0, () -> new DropProtectionScreen(null)),
		new Mod("loot", "Dropped", "Loot", Items.DIAMOND, 0, () -> new DroppedLootScreen(null)),
		new Mod("effects", "Effects", null, Items.NETHER_STAR, 0, () -> new EffectsScreen(null)),
		new Mod("hand", "Handheld", "Items Size", Items.DIAMOND_SWORD, 0, () -> new HandheldScreen(null)),
		new Mod("scale", "Dropped Item", "Scale", Items.EMERALD, 0, () -> new ItemPickerScreen(null, ItemPickerScreen.Mode.SCALE)),
		new Mod("totem", "Totem Pop", "Size", Items.TOTEM_OF_UNDYING, 0, () -> new TotemScreen(null)),
		new Mod("invsee", "InvSee", "Summary", Items.ENDER_EYE, 0, () -> new InvSeeScreen(null)),
		new Mod("invsave", "Inventory", "Save", Items.CHEST, 0, () -> new InventorySaveScreen(null)),
		new Mod("clean", "Clean", "Hit", Items.IRON_SWORD, 0, () -> new ItemPickerScreen(null, ItemPickerScreen.Mode.CLEAN)),
		new Mod("giveaway", "Giveaways", null, null, 1, () -> new GiveawayScreen(null)),
		new Mod("rounded", "Rounded", "UI", Items.PAINTING, 0, () -> new RoundedScreen(null)),
		new Mod("sound", "Sound", "Mixer", Items.JUKEBOX, 0, () -> new SoundMixerScreen(null)),
		new Mod("tracker", "Player", "Tracker", Items.PLAYER_HEAD, 0, () -> new TrackerScreen(null)),
		new Mod("invseeplus", "INVSEE+", "Info-Fenster", Items.SPYGLASS, 0, () -> new ItemPickerScreen(null, ItemPickerScreen.Mode.INVSEE)),
		new Mod("textures", "Styles", null, Items.GRASS_BLOCK, 0, () -> new TexturesScreen(null)),
		new Mod("cosmetics", "Cosmetics", null, Items.ELYTRA, 0, () -> new CosmeticsScreen(null)),
		new Mod("font", "Schriftart", null, Items.WRITABLE_BOOK, 0, () -> new GameFontScreen(null)),
		new Mod("menubg", "Custom", "Backgrounds", Items.ITEM_FRAME, 0, () -> new MenuBgScreen(null)),
		new Mod("sky", "Custom", "Skies", Items.SUNFLOWER, 0, () -> new SkyScreen(null)),
		new Mod("pickup", "Item Pickup", "Animation", Items.HOPPER, 0, () -> new PickupScreen(null)),
		new Mod("blockbreak", "Block Break", "Animation", Items.IRON_PICKAXE, 0, () -> new BlockBreakScreen(null))
	);
	private int rowOffset;
	private static final int COLS = 4, VIS_ROWS = 2;

	public MenuScreen() {
		super("Henriizz Mod", null);
		pw = 460;
		ph = 250;
	}

	@Override
	protected void onScroll(double v) {
		int maxRow = Math.max(0, (mods.size() + COLS - 1) / COLS - VIS_ROWS);
		rowOffset = Math.max(0, Math.min(maxRow, rowOffset - (int) Math.signum(v)));
	}

	@Override
	protected void draw(DrawContext c, float delta) {
		Themes.Theme th = Themes.get(cfg.theme);
		String a = "Henriizz";
		String b = " Mod";
		float scale = 2.6f;
		int wa = textRenderer.getWidth(a);
		int wb = textRenderer.getWidth(b);
		float total = (wa + wb) * scale;
		float t = (Util.getMeasuringTimeMs() % 4000L) / 4000f;
		c.getMatrices().pushMatrix();
		c.getMatrices().translate(px + pw / 2f - total / 2f, py + 12f);
		c.getMatrices().scale(scale, scale);
		int cx = 0;
		for (int i = 0; i < a.length(); i++) {
			String ch = String.valueOf(a.charAt(i));
			float k = (float) (Math.sin((t + i * 0.12f) * Math.PI * 2) * 0.5 + 0.5);
			c.drawTextWithShadow(textRenderer, ch, cx, 0, Ui.lerp(th.accent(), th.accent2(), k));
			cx += textRenderer.getWidth(ch);
		}
		c.drawTextWithShadow(textRenderer, b, cx, 0, 0xFFFFFFFF);
		c.getMatrices().popMatrix();

		String cr = "Credits: ";
		int w1 = textRenderer.getWidth(tx(cr)), w2 = textRenderer.getWidth(tx("Henriizz"));
		int cxs = px + pw / 2 - (w1 + 4 + w2) / 2;
		text(c, cr, cxs, py + 46, 0xFFAAAAB8);
		text(c, "Henriizz", cxs + w1 + 4, py + 46, cfg.accent());

		btn(c, px + pw - 30, py + 10, 20, 20, "×", () -> client.setScreen(null));
		btn(c, px + 10, py + 10, 20, 20, "⚙", () -> client.setScreen(new SettingsScreen(this)));

		int tw = 104, th2 = 58, gap = 8;
		int x0 = px + (pw - (COLS * tw + (COLS - 1) * gap)) / 2;
		int y0 = py + 62;
		for (int i = 0; i < mods.size(); i++) {
			int row = i / COLS - rowOffset;
			if (row < 0 || row >= VIS_ROWS) continue;
			Mod m = mods.get(i);
			int x = x0 + (i % COLS) * (tw + gap), y = y0 + row * (th2 + 6);
			tileEnabled = Config.on(m.id());
			iconKind = m.kind();
			tile(c, x, y, tw, th2, m.icon() == null ? null : new ItemStack(m.icon()), m.l1(), m.l2(), () -> {
				Boolean cur = cfg.modules.get(m.id());
				cfg.modules.put(m.id(), cur != null && !cur);
				if (cur == null) cfg.modules.put(m.id(), false);
				Config.save();
			});
			addR(x, y, tw, th2, () -> client.setScreen(withParent(m.open().get())));
		}
		tileEnabled = true;
		iconKind = 0;

		// Scrollbalken
		int totalRows = (mods.size() + COLS - 1) / COLS;
		if (totalRows > VIS_ROWS) {
			int gh = VIS_ROWS * (th2 + 6) - 6;
			int bh = gh * VIS_ROWS / totalRows;
			int by0 = y0 + (gh - bh) * rowOffset / (totalRows - VIS_ROWS);
			Ui.rr(c, px + pw - 8, y0, 3, gh, 0x44FFFFFF);
			Ui.rr(c, px + pw - 8, by0, 3, bh, cfg.accent());
		}
		centered(c, "Linksklick = an/aus · Rechtsklick = Einstellungen · Mausrad = mehr Module", px + pw / 2, y0 + VIS_ROWS * (th2 + 6) + 2, 0xFF8888A0);

		centered(c, "Henriizz Mod · v1.3.0", px + pw / 2, py + ph - 16, 0xFF8888A0);
	}

	/** Untermenüs sollen mit „Zurück“ wieder hier landen. */
	private Screen withParent(Screen s) {
		if (s instanceof BaseScreen b) b.setParent(this);
		return s;
	}
}
