package net.henrysmod;

import net.minecraft.item.Item;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Themen der Cosmetics: in jeder Kategorie stehen die Sachen eines Themas direkt hintereinander, mit Überschrift. */
public final class CosGroups {
	/** ids je Kategorie: Capes, Flügel, Kopf, Auren, Pets, Overlays, Accessoires. */
	public record Group(String name, Item icon, int color, String... ids) {}

	public static final Group[] ALL = {
		new Group("Weihnachten & Winter", Items.SNOWBALL, 0xFFE8404E,
			"ice_palace fairy_lights winter_village xmas_tree gift_wrap christmas candy_cane snowstorm frost glacier",
			"evergreen_feathers santa_feathers snow_crystal ice_feathers ice_feather frost_fairy ice_dragon snow_owl",
			"candle_crown ski_goggles santa_hat santa_green santa_blue xmas_tree_hat gift_hat snowman_hat elf_hat bauble_band gingerbread_hat antlers snowflake_halo frost_halo ice_crown bandana_frost beanie_red beanie_nordic beanie_pine earmuffs penguin",
			"bauble_ring xmas_lights gift_ring snowflake_ring snow_globe snow blizzard frost_breath",
			"elf_pal reindeer snowman gingerbread polar_bear penguin seal",
			"knit xmas frost snowflakes",
			"toy_drum gift_sack xmas_wreath sleigh_bells snow_globe sled snowboard candy_cane katana_candy katana_frost scarf"),
		new Group("Halloween & Dunkel", Items.JACK_O_LANTERN, 0xFFFF8A2A,
			"graveyard witch_brew haunted_night spiderweb pumpkin ghost blood_moon ravens",
			"ghost_feathers pumpkin_bat web_wings bat bone raven grey_raven dark_angel shadow_dragon",
			"skull_hat black_cat_hat pumpkin_head witch_hat spider_hat ghost_hat cauldron_hat bat_band horns eyeballs obsidian_halo",
			"ghost_ring pumpkin_ring bat_ring raven_swarm dark_flame soul smoke_ring void",
			"reaper pumpkin_pal spider ghost bat",
			"skulls pumpkins spiderweb",
			"coffin broom scythe pumpkin_bucket katana_pumpkin"),
		new Group("Feuer & Lava", Items.BLAZE_POWDER, 0xFFFF6A1A,
			"magma_tiles blue_inferno volcano inferno lava ember_ash phoenix",
			"phoenix lava_dragon soulfire blue_flames green_flames inferno_flames fire_moth",
			"volcano_hat flame bandana_flame",
			"flame_ring fire embers lava_drip",
			"phoenix",
			"flames ember lava_cracks",
			"katana_ember"),
		new Group("Blumen & Natur", Items.CHERRY_LEAVES, 0xFFFF7AB0,
			"lavender waterfall sakura sunflower rose_garden lotus_pond torii autumn misty_forest mountain_sunset honey",
			"petals sunflower leaf autumn_leaf rose_fairy cherry_butterfly",
			"wreath_lotus wreath_sun flower_crown laurel bandana_blossom sprout mushroom cactus_hat",
			"petal_swirl shroom_ring sakura cherry_rain leaves fireflies",
			"cactus_pal",
			"lotus poppy cornflower clover marigold blossoms vines autumn_leaves honeycomb woodgrain fireflies",
			"rose_bouquet"),
		new Group("Tiere", Items.BONE, 0xFFE8A05A,
			"giraffe panda_bamboo butterflies peacock_feather tiger wolf_fur",
			"owl eagle swan peacock peacock_blue hummingbird azure_butterfly monarch luna_moth purple_emperor emerald_butterfly dragonfly",
			"cat_ears fox_ears wolf_ears bunny_ears bunny_white bear sheep frog ladybug duck_hat",
			"butterflies",
			"dog cat fox bunny wolf_pup panda red_panda koala raccoon squirrel hedgehog hamster mouse pig cow sheep duck chick owl parrot bee snail frog tiger lion elephant giraffe monkey",
			"zebra leopard tiger paws butterfly",
			"teddy"),
		new Group("Meer & Strand", Items.TROPICAL_FISH, 0xFF3DC8FF,
			"lighthouse coral_reef ocean deep_sea koi sunset_beach",
			"ocean_feathers",
			"shark octopus_hat axolotl_hat shell_crown snorkel pirate pirate_hat bandana_ocean",
			"fish_ring bubbles water_drops ripples",
			"shark whale octopus crab turtle axolotl",
			"water waves fishes bubbles raindrops",
			"trident anchor treasure_chest surfboard katana_ocean"),
		new Group("Weltall & Sterne", Items.NETHER_STAR, 0xFFB08AFF,
			"black_hole alien_planet galaxy starry_night shooting_stars ringed_planet ender end_portal aurora aurora_pink",
			"galaxy_feathers galaxy_dragon constellation aurora_feathers",
			"orbit star_tiara saturn_hat rocket_hat ufo astronaut alien_antenna bandana_galaxy",
			"galaxy_disc planets star_ring sparkles star galaxy stardust_trail ender",
			"alien",
			"galaxy nebula stardust golden_stars aurora",
			"star_wand sword_moon"),
		new Group("Drachen & Fantasy", Items.DRAGON_HEAD, 0xFFA06AF0,
			"dragon_eye mushroom_forest dragon_scales runes",
			"sapphire_dragon emerald_dragon crimson_dragon gold_dragon toxic_dragon void_wyvern",
			"wizard_hat dragon_horns unicorn_horn horns_malachit horns_rhodonit horns_tansanit slime creeper bandana_toxic",
			"magic_circle spirit_dragon helix orbs magic toxic spirit_wisps",
			"dragon unicorn slime dino",
			"scales runes",
			"spellbook wizard_staff magic_orb fairy katana_violet"),
		new Group("Engel & Könige", Items.GOLDEN_HELMET, 0xFFFFD05A,
			"angel_feathers royal_blue royal black_gold",
			"seraph sky_angel light gold_angel golden",
			"halo crown royal_crown ruby_crown bandana_royal",
			"pillar glow_rings gold_dust glitter",
			"",
			"heavenly damask",
			"amulet katana_gold"),
		new Group("Kristalle & Edelsteine", Items.AMETHYST_SHARD, 0xFF6AE0F0,
			"emerald_facets geode crystal_cave diamond stained_glass",
			"crystal amethyst_shards tansanit ruby_shards obsidian_shards",
			"amethyst_crown crystal",
			"crystal_ring",
			"",
			"diamonds crystal",
			"crystal_shard katana_malachit katana_rhodonit katana_tansanit katana_jade"),
		new Group("Krieger & Abenteuer", Items.IRON_SWORD, 0xFFB8C0CC,
			"samurai_sun battle_crest knight_crest leather_ranger thunder",
			"storm",
			"knight_helm samurai_helm viking viking_helm bandana_samurai bandana_camo bandana_classic cowboy feather_cap",
			"tornado lightning force_field electric",
			"",
			"lightning",
			"round_shield kite_shield war_banner katana_crimson longbow quiver pickaxe backpack satchel belt_pouch lantern compass hourglass"),
		new Group("Neon & Technik", Items.REDSTONE, 0xFF3AF0FF,
			"circuit_board equalizer neon_city neon_purple neon_blue neon_green neon_red synthwave cyber_grid matrix plasma_pink plasma_cyan holo carbon",
			"neonblade mecha hex neon_wire pink_wire steampunk",
			"cyber_visor gamer_headset headphones",
			"atom",
			"robot",
			"neon_grid circuit matrix plasma holo pulse",
			"jetpack boombox"),
		new Group("Essen & Süßes", Items.CAKE, 0xFFFF9AC8,
			"donut_rain strawberries watermelon_slice candy_shop",
			"candy_feathers",
			"cake cupcake donut ice_cream pancakes popcorn pizza burger sushi watermelon chef chef_hat",
			"candy_ring",
			"",
			"sweets",
			"lollipop"),
		new Group("Liebe & Party", Items.FIREWORK_ROCKET, 0xFFFF5A9A,
			"balloons love_roses candy_hearts fireworks rainbow",
			"rainbow_feathers music",
			"love heart_glasses party_hat disco_ball jester zzz",
			"heart_ring hearts notes rainbow",
			"",
			"hearts rainbow music",
			"balloon heart_balloon guitar violin"),
		new Group("Style & Stoffe", Items.LEATHER_CHESTPLATE, 0xFFC8B8E8,
			"tartan denim henriizz plasma_white velvet_crimson silk_midnight",
			"",
			"cap beret bucket_hat straw sombrero top_hat graduation sunglasses propeller rain_cloud",
			"",
			"",
			"checker silk marble lace",
			"bow_tie tie umbrella skateboard medal minime_shoulder minime_charm minime_back"),
	};

	private static final Map<String, Integer> OF = new HashMap<>();

	static {
		for (int g = 0; g < ALL.length; g++)
			for (int t = 0; t < ALL[g].ids().length; t++)
				for (String id : ALL[g].ids()[t].split(" ")) if (!id.isEmpty()) OF.put(t + ":" + id, g);
	}

	private CosGroups() {
	}

	/** Nummer des Themas (letztes Thema, falls nichts eingetragen ist). */
	public static int of(int tab, String id) {
		return OF.getOrDefault(tab + ":" + id, ALL.length - 1);
	}

	/** Sachen nach Themen sortiert, in der Reihenfolge der Listen oben. Leere Themen fehlen. */
	public static List<Section> sections(int tab, List<Cosmetics.Item> items) {
		List<Section> out = new ArrayList<>();
		for (int g = 0; g < ALL.length; g++) {
			List<String> order = tab < ALL[g].ids().length ? List.of(ALL[g].ids()[tab].split(" ")) : List.of();
			List<Cosmetics.Item> in = new ArrayList<>();
			for (Cosmetics.Item it : items) if (of(tab, it.id()) == g) in.add(it);
			in.sort(java.util.Comparator.comparingInt(it -> {
				int i = order.indexOf(it.id());
				return i < 0 ? 999 : i;
			}));
			if (!in.isEmpty()) out.add(new Section(g, in));
		}
		return out;
	}

	public record Section(int group, List<Cosmetics.Item> items) {}
}
