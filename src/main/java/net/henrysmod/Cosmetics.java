package net.henrysmod;

/**
 * Liste aller Cosmetics. tex = Datei in assets/henrysmod/textures/cosmetic (ohne .png).
 * Capes sind Animationen: FRAMES Bilder untereinander, dazu <tex>_glow.png als Leucht-Ebene.
 * Flügel: <tex>.png und <tex>_glow.png. color = Akzentfarbe für Menü und Leuchten.
 */
public final class Cosmetics {
	public record Item(String id, String name, String tex, int color) {}

	/** Bilder pro Cape-Animation, Bildgröße in Pixeln. */
	public static final int CAPE_FRAMES = 8, CAPE_W = 120, CAPE_H = 192;
	public static final double CAPE_FPS = 6.0;

	public static final Item[] CAPES = {
		new Item("neon_purple", "Neon Blitz Lila", "cape_neon_purple", 0xFFB055FF),
		new Item("neon_blue", "Neon Blitz Blau", "cape_neon_blue", 0xFF3DB7FF),
		new Item("neon_green", "Neon Blitz Grün", "cape_neon_green", 0xFF4AFF7A),
		new Item("neon_red", "Neon Blitz Rot", "cape_neon_red", 0xFFFF3B3B),
		new Item("galaxy", "Galaxie", "cape_galaxy2", 0xFFC27BFF),
		new Item("ocean", "Ozean", "cape_ocean2", 0xFF3DD8FF),
		new Item("inferno", "Inferno", "cape_inferno", 0xFFFF7A1A),
		new Item("sakura", "Kirschblüte", "cape_sakura2", 0xFFFF7AB0),
		new Item("snowstorm", "Schneesturm", "cape_snowstorm", 0xFFA8E4FF),
		new Item("matrix", "Matrix", "cape_matrix", 0xFF3CFF7A),
		new Item("plasma_pink", "Pink Plasma", "cape_plasma_pink", 0xFFFF3FB0),
		new Item("plasma_white", "Marmor", "cape_plasma_white", 0xFFD8D8E4),
		new Item("plasma_cyan", "Cyan Plasma", "cape_plasma_cyan", 0xFF46E6FF),
		new Item("aurora", "Nordlicht", "cape_aurora2", 0xFF5CFFB0),
		new Item("ghost", "Geist", "cape_ghost", 0xFF5AE0FF),
		new Item("pumpkin", "Kürbis", "cape_pumpkin", 0xFFFF8A1A),
		new Item("ender", "Ender-Sterne", "cape_ender2", 0xFFB478FF),
		new Item("rainbow", "Regenbogen", "cape_rainbow2", 0xFFFFFFFF),
		new Item("henriizz", "Henriizz", "cape_henriizz2", 0xFF9B5CFF),
		new Item("sunflower", "Sonnenblume", "cape_sunflower", 0xFFFFC21A),
		new Item("synthwave", "Synthwave", "cape_synthwave", 0xFFFF40C8),
		new Item("lava", "Lava-Strom", "cape_lava", 0xFFFF6A1A),
		new Item("shooting_stars", "Sternschnuppen", "cape_shooting_stars", 0xFF9AC8FF),
		new Item("crystal_cave", "Kristallhöhle", "cape_crystal_cave", 0xFFC890FF),
		new Item("dragon_scales", "Drachenschuppen", "cape_dragon_scales", 0xFF3AC86A),
		new Item("aurora_pink", "Polarlicht Pink", "cape_aurora_pink", 0xFFFF6AC8),
		new Item("thunder", "Gewittersturm", "cape_thunder", 0xFF8AC8FF),
		new Item("koi", "Koi-Teich", "cape_koi", 0xFFFF8A3A),
		new Item("autumn", "Herbstwald", "cape_autumn", 0xFFFFA03A),
		new Item("cyber_grid", "Cyber-Gitter", "cape_cyber_grid", 0xFF3AF0FF),
		new Item("royal", "Königsmantel", "cape_royal", 0xFFFFD04A),
		new Item("frost", "Eiskristall", "cape_frost", 0xFFBFEFFF),
		new Item("fireworks", "Feuerwerk", "cape_fireworks", 0xFFFFD84A),
		new Item("carbon", "Karbon Racing", "cape_carbon", 0xFFFF2A2A),
		new Item("honey", "Honigwaben", "cape_honey", 0xFFFFC21A),
		new Item("end_portal", "End-Portal", "cape_end_portal", 0xFF3AF0C8),
		new Item("christmas", "Lichterkette", "cape_christmas", 0xFF3AD86A),
		new Item("candy_cane", "Zuckerstange", "cape_candy_cane", 0xFFE0202E),
		new Item("blood_moon", "Blutmond", "cape_blood_moon", 0xFFFF2A2A),
		new Item("runes", "Smaragd-Runen", "cape_runes", 0xFF4AFF8A),
		new Item("holo", "Holo-Folie", "cape_holo", 0xFFE8D8FF),
		new Item("velvet_crimson", "Samt Karmesin", "cape_velvet_crimson", 0xFFD8A83A),
		new Item("silk_midnight", "Mitternachtsseide", "cape_silk_midnight", 0xFFB8C8E8),
		new Item("wolf_fur", "Wolfspelz", "cape_wolf_fur", 0xFFB8BAC0),
		new Item("leather_ranger", "Waldläufer-Leder", "cape_leather_ranger", 0xFFB07A4A),
		new Item("knight_crest", "Ritterwappen", "cape_knight_crest", 0xFFE8C860),
		new Item("starry_night", "Sternennacht", "cape_starry_night", 0xFF8A9AD8),
		new Item("misty_forest", "Nebelwald", "cape_misty_forest", 0xFFB8C8C0),
		new Item("glacier", "Gletscher", "cape_glacier", 0xFFBFF4FF),
		new Item("ember_ash", "Glut & Asche", "cape_ember_ash", 0xFFFF7A2A),
		new Item("deep_sea", "Tiefsee", "cape_deep_sea", 0xFF6AFFE8),
		new Item("ravens", "Rabenschwarm", "cape_ravens", 0xFF9AA0AA),
		new Item("phoenix", "Phönix", "cape_phoenix", 0xFFFF8A2A),
		new Item("rose_garden", "Rosengarten", "cape_rose_garden", 0xFFFF4A6A),
		new Item("butterflies", "Schmetterlinge", "cape_butterflies", 0xFF6AC8FF),
		new Item("sunset_beach", "Sonnenuntergang", "cape_sunset_beach", 0xFFFFA05A),
		new Item("torii", "Torii-Tor", "cape_torii", 0xFFFF5A3A),
		new Item("peacock_feather", "Pfauenfeder", "cape_peacock_feather", 0xFF2AD8A8),
		new Item("stained_glass", "Buntglas", "cape_stained_glass", 0xFFFFD04A),
		new Item("black_gold", "Schwarz-Gold", "cape_black_gold", 0xFFFFD06A),
		new Item("ringed_planet", "Ringplanet", "cape_ringed_planet", 0xFFC8A0FF),
		new Item("tiger", "Tiger", "cape_tiger", 0xFFFF9A2A),
		new Item("lotus_pond", "Lotusteich", "cape_lotus_pond", 0xFFFF9AC8),
		new Item("mountain_sunset", "Berge im Abendlicht", "cape_mountain_sunset", 0xFFFF9A7A),
		new Item("diamond", "Diamant", "cape_diamond", 0xFF8AE8FF),
		new Item("candy_hearts", "Zuckerherzen", "cape_candy_hearts", 0xFFFF8AC0),
		new Item("winter_village", "Winterdorf", "cape_winter_village", 0xFFBFD8FF),
		new Item("xmas_tree", "Weihnachtsbaum", "cape_xmas_tree", 0xFF3AB062),
		new Item("gift_wrap", "Geschenk", "cape_gift_wrap", 0xFFE23A42),
		new Item("haunted_night", "Spukschloss", "cape_haunted_night", 0xFFFF8A2A),
		new Item("spiderweb", "Spinnennetz", "cape_spiderweb", 0xFFB08AFF),
		new Item("neon_city", "Neon-Skyline", "cape_neon_city", 0xFFFF4AD8),
		new Item("candy_shop", "Süßigkeiten", "cape_candy_shop", 0xFFFF8AC0),
		new Item("volcano", "Vulkan", "cape_volcano", 0xFFFF7A1A),
		new Item("ice_palace", "Eispalast", "cape_ice_palace", 0xFF6AB8F0),
		new Item("fairy_lights", "Lichterketten", "cape_fairy_lights", 0xFF2E9A56),
		new Item("graveyard", "Friedhof", "cape_graveyard", 0xFF5AE0B0),
		new Item("witch_brew", "Hexenkessel", "cape_witch_brew", 0xFF7AE04A),
		new Item("magma_tiles", "Magmaplatten", "cape_magma_tiles", 0xFFFF8A1E),
		new Item("blue_inferno", "Blaues Inferno", "cape_blue_inferno", 0xFF3A9AFF),
		new Item("lavender", "Lavendelfeld", "cape_lavender", 0xFF9A7AE8),
		new Item("waterfall", "Wasserfall", "cape_waterfall", 0xFF5AC8E0),
		new Item("giraffe", "Giraffe", "cape_giraffe", 0xFFC88040),
		new Item("panda_bamboo", "Panda im Bambus", "cape_panda_bamboo", 0xFF7ACA5A),
		new Item("lighthouse", "Leuchtturm", "cape_lighthouse", 0xFFE8505A),
		new Item("coral_reef", "Korallenriff", "cape_coral_reef", 0xFF2AB8E0),
		new Item("black_hole", "Schwarzes Loch", "cape_black_hole", 0xFFFFA04A),
		new Item("alien_planet", "Alien-Planet", "cape_alien_planet", 0xFF8A5AE0),
		new Item("dragon_eye", "Drachenauge", "cape_dragon_eye", 0xFFFF7A1E),
		new Item("mushroom_forest", "Leuchtpilz-Wald", "cape_mushroom_forest", 0xFF6A7AF0),
		new Item("angel_feathers", "Engelsfedern", "cape_angel_feathers", 0xFFFFE8A0),
		new Item("royal_blue", "Königsblau", "cape_royal_blue", 0xFF3A5AD8),
		new Item("emerald_facets", "Smaragd", "cape_emerald_facets", 0xFF2AD07A),
		new Item("geode", "Amethyst-Geode", "cape_geode", 0xFFA06AE8),
		new Item("samurai_sun", "Rote Sonne", "cape_samurai_sun", 0xFFD8202E),
		new Item("battle_crest", "Schwerter und Schild", "cape_battle_crest", 0xFFC8A040),
		new Item("circuit_board", "Platine", "cape_circuit_board", 0xFF3AF0A0),
		new Item("equalizer", "Equalizer", "cape_equalizer", 0xFFFF4AC8),
		new Item("donut_rain", "Donuts", "cape_donut_rain", 0xFFFF8AC0),
		new Item("strawberries", "Erdbeeren", "cape_strawberries", 0xFFF0405A),
		new Item("watermelon_slice", "Wassermelone", "cape_watermelon_slice", 0xFFF04A5A),
		new Item("balloons", "Luftballons", "cape_balloons", 0xFF5AB0FF),
		new Item("love_roses", "Herz und Rosen", "cape_love_roses", 0xFFE8406A),
		new Item("tartan", "Schottenkaro", "cape_tartan", 0xFFB02A34),
		new Item("denim", "Jeans", "cape_denim", 0xFF4A78B8),
	};
	public static final Item[] WINGS = {
		new Item("seraph", "Seraph", "wings_seraph", 0xFFFFE08A),
		new Item("sky_angel", "Himmelsengel", "wings_sky_angel", 0xFF9FD0FF),
		new Item("light", "Lichtflügel", "wings_light", 0xFFCFF4FF),
		new Item("raven", "Rabe", "wings_raven", 0xFF55555F),
		new Item("phoenix", "Phönix", "wings_phoenix", 0xFFFF7A1A),
		new Item("soulfire", "Seelenfeuer", "wings_soulfire", 0xFF3DC8FF),
		new Item("sapphire_dragon", "Saphir-Drache", "wings_sapphire_dragon", 0xFF3D8CFF),
		new Item("void_wyvern", "Void-Wyvern", "wings_void_wyvern", 0xFF9B3BFF),
		new Item("bone", "Knochenflügel", "wings_bone", 0xFFC070FF),
		new Item("azure_butterfly", "Azur-Falter", "wings_azure_butterfly", 0xFF55B8FF),
		new Item("frost_fairy", "Frost-Fee", "wings_frost_fairy", 0xFFBFEAFF),
		new Item("rose_fairy", "Rosen-Fee", "wings_rose_fairy", 0xFFFF8CC8),
		new Item("neonblade", "Neon-Klingen", "wings_neonblade", 0xFF28DCFF),
		new Item("mecha", "Mecha", "wings_mecha", 0xFFFF463C),
		new Item("tansanit", "Tansanit", "wings_tansanit", 0xFF8C7CFF),
		new Item("leaf", "Blätterranke", "wings_leaf", 0xFF7FD45A),
		new Item("constellation", "Sternbild", "wings_constellation", 0xFFBFD8FF),
		new Item("hex", "Energie-Waben", "wings_hex", 0xFF3CFFE6),
		new Item("gold_angel", "Goldengel", "wings_gold_angel", 0xFFFFD86A),
		new Item("swan", "Schwan", "wings_swan", 0xFFF4F6FA),
		new Item("dark_angel", "Dunkler Engel", "wings_dark_angel", 0xFFB04AFF),
		new Item("owl", "Eule", "wings_owl", 0xFFC8A070),
		new Item("peacock", "Pfau", "wings_peacock", 0xFF1AC88A),
		new Item("hummingbird", "Kolibri", "wings_hummingbird", 0xFF2AC86A),
		new Item("galaxy_feathers", "Galaxie-Federn", "wings_galaxy_feathers", 0xFFB070FF),
		new Item("ice_feathers", "Eisfedern", "wings_ice_feathers", 0xFF8AD8FF),
		new Item("rainbow_feathers", "Regenbogen-Federn", "wings_rainbow_feathers", 0xFFFF6AD5),
		new Item("bat", "Fledermaus", "wings_bat", 0xFF6A5A64),
		new Item("lava_dragon", "Lava-Drache", "wings_lava_dragon", 0xFFFF6A1A),
		new Item("ice_dragon", "Eis-Drache", "wings_ice_dragon", 0xFF8AE8FF),
		new Item("shadow_dragon", "Schatten-Drache", "wings_shadow_dragon", 0xFFC060FF),
		new Item("emerald_dragon", "Smaragd-Drache", "wings_emerald_dragon", 0xFF3AC86A),
		new Item("monarch", "Monarchfalter", "wings_monarch", 0xFFFF9A2A),
		new Item("luna_moth", "Mondfalter", "wings_luna_moth", 0xFFB8FFC8),
		new Item("purple_emperor", "Kaiserfalter", "wings_purple_emperor", 0xFF8A4AE0),
		new Item("crystal", "Kristallsplitter", "wings_crystal", 0xFF8AE8FF),
		new Item("amethyst_shards", "Amethyst-Splitter", "wings_amethyst_shards", 0xFFC890FF),
		new Item("neon_wire", "Neon-Gitter", "wings_neon_wire", 0xFF3AF0FF),
		new Item("pink_wire", "Pink-Gitter", "wings_pink_wire", 0xFFFF4AC8),
		new Item("blue_flames", "Blaue Flammen", "wings_blue_flames", 0xFF3AA8FF),
		new Item("green_flames", "Grüne Flammen", "wings_green_flames", 0xFF6AE04A),
		new Item("petals", "Blütenblätter", "wings_petals", 0xFFFF8AB8),
		new Item("sunflower", "Sonnenblume", "wings_sunflower", 0xFFFFC21A),
		new Item("snow_owl", "Schneeeule", "wings_snow_owl", 0xFFF0F2F6),
		new Item("eagle", "Adler", "wings_eagle", 0xFFA87A4A),
		new Item("grey_raven", "Grauer Rabe", "wings_grey_raven", 0xFF8A8E96),
		new Item("peacock_blue", "Pfauenfeder", "wings_peacock", 0xFF3AC8A8),
		new Item("dragonfly", "Libelle", "wings_dragonfly", 0xFF8AF0FF),
		new Item("fire_moth", "Feuerfalter", "wings_fire_moth", 0xFFFF8A1A),
		new Item("ice_feather", "Eisfeder", "wings_ice_feather", 0xFFBFF4FF),
		new Item("golden", "Goldschwinge", "wings_golden", 0xFFFFD24A),
		new Item("storm", "Sturmfeder", "wings_storm", 0xFF9AD8FF),
		new Item("gold_dragon", "Golddrache", "wings_gold_dragon", 0xFFFFD050),
		new Item("crimson_dragon", "Blutdrache", "wings_crimson_dragon", 0xFFE8283A),
		new Item("galaxy_dragon", "Galaxie-Drache", "wings_galaxy_dragon", 0xFFA070FF),
		new Item("cherry_butterfly", "Kirsch-Schmetterling", "wings_cherry_butterfly", 0xFFFF8AC0),
		new Item("emerald_butterfly", "Smaragd-Schmetterling", "wings_emerald_butterfly", 0xFF3AE08A),
		new Item("ruby_shards", "Rubin-Splitter", "wings_ruby_shards", 0xFFFF3A5A),
		new Item("obsidian_shards", "Obsidian-Splitter", "wings_obsidian_shards", 0xFF8A5AE0),
		new Item("inferno_flames", "Inferno", "wings_inferno_flames", 0xFFFF6A1A),
		new Item("autumn_leaf", "Herbstlaub", "wings_autumn_leaf", 0xFFE8882A),
		new Item("steampunk", "Steampunk", "wings_steampunk", 0xFFD09A4A),
		new Item("music", "Musik", "wings_music", 0xFFFF7AE0),
		new Item("santa_feathers", "Weihnachtsfedern", "wings_santa_feathers", 0xFFE0303C),
		new Item("evergreen_feathers", "Tannenfedern", "wings_evergreen_feathers", 0xFF2E9A56),
		new Item("ghost_feathers", "Geisterfedern", "wings_ghost_feathers", 0xFF9AF0E0),
		new Item("snow_crystal", "Schneekristall", "wings_snow_crystal", 0xFFD8F4FF),
		new Item("pumpkin_bat", "Kürbis-Fledermaus", "wings_pumpkin_bat", 0xFFFFA03A),
		new Item("web_wings", "Spinnennetz", "wings_web_wings", 0xFFB88AFF),
		new Item("toxic_dragon", "Giftdrache", "wings_toxic_dragon", 0xFFA8FF3A),
		new Item("ocean_feathers", "Ozeanfedern", "wings_ocean_feathers", 0xFF3DC8FF),
		new Item("aurora_feathers", "Polarlicht-Federn", "wings_aurora_feathers", 0xFF6AFFC0),
		new Item("candy_feathers", "Zuckerfedern", "wings_candy_feathers", 0xFFFF8AC0),
	};
	public static final Item[] HEAD = {
		new Item("halo", "Heiligenschein", "white", 0xFFFFE066),
		new Item("frost_halo", "Frost-Halo", "white", 0xFF8FD8FF),
		new Item("obsidian_halo", "Obsidian-Halo", "white", 0xFF7A3CE0),
		new Item("crown", "Goldkrone", "white", 0xFFFFC21A),
		new Item("royal_crown", "Königskrone", "white", 0xFFFFD45A),
		new Item("amethyst_crown", "Amethyst-Krone", "white", 0xFFB98CFF),
		new Item("crystal", "Schwebender Kristall", "white", 0xFF5CE1FF),
		new Item("horns", "Dämonenhörner", "white", 0xFFFF3B3B),
		new Item("horns_malachit", "Malachit-Hörner", "white", 0xFF5CFF7A),
		new Item("horns_rhodonit", "Rhodonit-Hörner", "white", 0xFFFF7AC8),
		new Item("horns_tansanit", "Tansanit-Hörner", "white", 0xFF9A8CFF),
		new Item("orbit", "Sternenkreis", "white", 0xFFFFF0A0),
		new Item("flame", "Flammenkrone", "white", 0xFFFF7A1A),
		new Item("bandana_frost", "Frost-Bandana", "bandana_frost", 0xFF8FD8FF),
		new Item("bandana_flame", "Flammen-Bandana", "bandana_flame", 0xFFFF7A1A),
		new Item("bandana_galaxy", "Galaxie-Bandana", "bandana_galaxy", 0xFFB06CFF),
		new Item("bandana_toxic", "Gift-Bandana", "bandana_toxic", 0xFF9CFF5A),
		new Item("bandana_blossom", "Blüten-Bandana", "bandana_blossom", 0xFFFF8AB8),
		new Item("bandana_classic", "Klassik-Bandana", "bandana_classic", 0xFFD02A2A),
		new Item("beanie_red", "Strickmütze Rot-Weiß", "white", 0xFFD23A3A),
		new Item("beanie_nordic", "Nordische Mütze", "white", 0xFF26457A),
		new Item("beanie_pine", "Tannen-Mütze", "white", 0xFF4E7D3A),
		new Item("headphones", "Kopfhörer-Mütze", "white", 0xFF6FD6C4),
		new Item("bear", "Bären-Mütze", "white", 0xFF8A5A3A),
		new Item("penguin", "Pinguin-Mütze", "white", 0xFF4E6A9A),
		new Item("sheep", "Schaf-Mütze", "white", 0xFFF4F2EE),
		new Item("slime", "Schleim-Mütze", "white", 0xFF7FD45A),
		new Item("shark", "Hai-Mütze", "white", 0xFF6F92B8),
		new Item("frog", "Frosch-Mütze", "white", 0xFF52C44A),
		new Item("creeper", "Creeper-Mütze", "white", 0xFF5CB84A),
		new Item("straw", "Strohhut", "white", 0xFFE9C46A),
		new Item("cap", "Basecap", "white", 0xFF2D4F8C),
		new Item("beret", "Barett", "white", 0xFFD2503A),
		new Item("jester", "Narrenkappe", "white", 0xFFC0392B),
		new Item("pancakes", "Pfannkuchen", "white", 0xFFE0A45A),
		new Item("wreath_lotus", "Blütenkranz", "white", 0xFFFFC8DC),
		new Item("wreath_sun", "Sonnenblumenkranz", "white", 0xFFFFD21A),
		new Item("bunny_ears", "Hasenohren", "white", 0xFFF5A3B8),
		new Item("eyeballs", "Wackelaugen", "white", 0xFF8A3A9A),
		new Item("love", "Liebesblasen", "white", 0xFFFF7AB0),
		new Item("zzz", "Müde Zzz", "white", 0xFF4FB4FF),
		new Item("santa_hat", "Weihnachtsmütze", "white", 0xFFD8202E),
		new Item("santa_green", "Weihnachtsmütze Grün", "white", 0xFF1E8A3A),
		new Item("santa_blue", "Weihnachtsmütze Blau", "white", 0xFF2A5AD8),
		new Item("antlers", "Rentiergeweih", "white", 0xFF7A5030),
		new Item("top_hat", "Zylinder", "white", 0xFF2A2A30),
		new Item("witch_hat", "Hexenhut", "white", 0xFF7A3ACF),
		new Item("wizard_hat", "Zauberhut", "white", 0xFF2A42A0),
		new Item("party_hat", "Partyhut", "white", 0xFFFF4A8A),
		new Item("cowboy", "Cowboyhut", "white", 0xFF8A5A2A),
		new Item("viking", "Wikingerhelm", "white", 0xFF9AA0AA),
		new Item("pirate", "Piratenhut", "white", 0xFF1A1A1E),
		new Item("chef", "Kochmütze", "white", 0xFFF8F8F8),
		new Item("graduation", "Doktorhut", "white", 0xFFFFC21A),
		new Item("cat_ears", "Katzenohren", "white", 0xFFF5A3B8),
		new Item("fox_ears", "Fuchsohren", "white", 0xFFE37C30),
		new Item("bunny_white", "Lange Hasenohren", "white", 0xFFF8F6F8),
		new Item("sunglasses", "Sonnenbrille", "white", 0xFF101018),
		new Item("heart_glasses", "Herzbrille", "white", 0xFFFF3A8A),
		new Item("mushroom", "Pilzhut", "white", 0xFFD8202E),
		new Item("ufo", "Mini-UFO", "white", 0xFF8AF0FF),
		new Item("rain_cloud", "Regenwolke", "white", 0xFF6AB8FF),
		new Item("propeller", "Propellermütze", "white", 0xFFFFD04A),
		new Item("ice_crown", "Eiskrone", "white", 0xFF8AE0FF),
		new Item("gamer_headset", "Gaming-Headset", "white", 0xFF3AF0A0),
		new Item("earmuffs", "Ohrenschützer", "white", 0xFFFF8AB8),
		new Item("pumpkin_head", "Kürbiskopf", "white", 0xFFE8801A),
		new Item("flower_crown", "Blumenkranz", "white", 0xFFFF8AB8),
		new Item("laurel", "Lorbeerkranz", "white", 0xFFE0B04A),
		new Item("pirate_hat", "Kapitänshut", "white", 0xFFD8B04A),
		new Item("chef_hat", "Große Kochmütze", "white", 0xFFFBFAF6),
		new Item("knight_helm", "Ritterhelm", "white", 0xFFB8BEC8),
		new Item("star_tiara", "Sternendiadem", "white", 0xFFFFF0A0),
		new Item("bucket_hat", "Fischerhut", "white", 0xFF6A8A5A),
		new Item("wolf_ears", "Wolfsohren", "white", 0xFF8A8E96),
		new Item("feather_cap", "Federhut", "white", 0xFF2A5A3A),
		new Item("viking_helm", "Nordmann-Helm", "white", 0xFF9AA0AA),
		new Item("bandana_samurai", "Samurai-Bandana", "bandana_samurai", 0xFFE8283A),
		new Item("bandana_camo", "Tarn-Bandana", "bandana_camo", 0xFF7A8A4A),
		new Item("bandana_royal", "Königs-Bandana", "bandana_royal", 0xFFC8A0FF),
		new Item("bandana_ocean", "Ozean-Bandana", "bandana_ocean", 0xFF3AC8FF),
		new Item("samurai_helm", "Samurai-Helm", "white", 0xFFB8202E),
		new Item("astronaut", "Astronautenhelm", "white", 0xFFF2F4F8),
		new Item("unicorn_horn", "Einhorn", "white", 0xFFFFD070),
		new Item("duck_hat", "Entenmütze", "white", 0xFFFFDC4A),
		new Item("cake", "Geburtstagstorte", "white", 0xFFFF9AC0),
		new Item("burger", "Burger", "white", 0xFFE09A48),
		new Item("cactus_hat", "Kaktus im Topf", "white", 0xFF6AC04E),
		new Item("alien_antenna", "Alien-Fühler", "white", 0xFFB4FF5A),
		new Item("sushi", "Sushi", "white", 0xFFFF7A42),
		new Item("axolotl_hat", "Axolotl-Mütze", "white", 0xFFFFB0D0),
		new Item("ruby_crown", "Rubinkrone", "white", 0xFFE8203A),
		new Item("dragon_horns", "Drachenhörner", "white", 0xFFB89AE8),
		new Item("sombrero", "Sombrero", "white", 0xFFE8C070),
		new Item("donut", "Schwebender Donut", "white", 0xFFFF7AB8),
		new Item("xmas_tree_hat", "Tannenbaum", "white", 0xFF2FA052),
		new Item("gift_hat", "Geschenk", "white", 0xFFD8202E),
		new Item("snowman_hat", "Schneemann", "white", 0xFFCFE8FF),
		new Item("elf_hat", "Weihnachtself", "white", 0xFF2A9A48),
		new Item("bauble_band", "Christbaumkugeln", "white", 0xFFFFC94A),
		new Item("candle_crown", "Kerzenkranz", "white", 0xFFFFD870),
		new Item("ski_goggles", "Skibrille", "white", 0xFF4AB8FF),
		new Item("skull_hat", "Totenkopf mit Kerze", "white", 0xFFF0E8D8),
		new Item("black_cat_hat", "Schwarze Katze", "white", 0xFF3A3048),
		new Item("snowflake_halo", "Schwebende Schneeflocke", "white", 0xFF9ADCFF),
		new Item("gingerbread_hat", "Lebkuchenmann", "white", 0xFFC87A3A),
		new Item("spider_hat", "Kopfspinne", "white", 0xFFFF3A4A),
		new Item("ghost_hat", "Kleiner Geist", "white", 0xFFCFEFFF),
		new Item("cauldron_hat", "Hexenkessel", "white", 0xFF7AF03A),
		new Item("bat_band", "Fledermaus-Reif", "white", 0xFF8A5AC8),
		new Item("octopus_hat", "Oktopus-Mütze", "white", 0xFFFF6A9A),
		new Item("snorkel", "Taucherbrille", "white", 0xFFFF8A3A),
		new Item("shell_crown", "Muschelkrone", "white", 0xFF3AC0C8),
		new Item("saturn_hat", "Schwebender Saturn", "white", 0xFFE8B070),
		new Item("rocket_hat", "Rakete", "white", 0xFFFF5A5A),
		new Item("ice_cream", "Eiswaffel", "white", 0xFFFFA8C8),
		new Item("popcorn", "Popcorn", "white", 0xFFFFE08A),
		new Item("pizza", "Pizza", "white", 0xFFFFB03A),
		new Item("watermelon", "Wassermelone", "white", 0xFF5AC85A),
		new Item("cupcake", "Cupcake", "white", 0xFFFF9AC8),
		new Item("ladybug", "Marienkäfer", "white", 0xFFE02A2A),
		new Item("sprout", "Keimling", "white", 0xFF6AD04E),
		new Item("volcano_hat", "Vulkan", "white", 0xFFFF6A1A),
		new Item("disco_ball", "Discokugel", "white", 0xFFC8D8F8),
		new Item("cyber_visor", "Cyber-Visier", "white", 0xFF3AF0FF),
	};
	/** Auren: die ersten sind echte 3D-Effekte (Farbe und Größe einstellbar), danach Partikel-Auren. */
	public static final Item[] AURA = {
		new Item("glow_rings", "Leuchtringe", "3d", 0xFF5AD8FF),
		new Item("helix", "Lichtspirale", "3d", 0xFFB070FF),
		new Item("magic_circle", "Magiekreis", "3d", 0xFF8A7AFF),
		new Item("flame_ring", "Feuerkranz", "3d", 0xFFFF7A1A),
		new Item("pillar", "Lichtsäule", "3d", 0xFFFFE08A),
		new Item("orbs", "Energiekugeln", "3d", 0xFF3AF0C8),
		new Item("crystal_ring", "Kristallkranz", "3d", 0xFFC890FF),
		new Item("heart_ring", "Herzenkreis", "3d", 0xFFFF4A8A),
		new Item("sparkles", "Funkelsterne", "3d", 0xFFFFE07A),
		new Item("lightning", "Blitzfeld", "3d", 0xFF8AC8FF),
		new Item("snow_globe", "Schneegestöber", "3d", 0xFFEAF6FF),
		new Item("ripples", "Wellenkreise", "3d", 0xFF3AC8FF),
		new Item("galaxy_disc", "Galaxie-Scheibe", "3d", 0xFFB06CFF),
		new Item("petal_swirl", "Blütenwirbel", "3d", 0xFFFF9AC8),
		new Item("force_field", "Schutzschild", "3d", 0xFF4AC8FF),
		new Item("butterflies", "Schmetterlinge", "3d", 0xFFFF9AD8),
		new Item("tornado", "Wirbelwind", "3d", 0xFFBFE8FF),
		new Item("spirit_dragon", "Drachengeist", "3d", 0xFF5AF0B0),
		new Item("atom", "Atom", "3d", 0xFF7AE0FF),
		new Item("planets", "Planeten", "3d", 0xFFFFD08A),
		new Item("star", "Sterne", "white", 0xFFFFFFFF),
		new Item("fire", "Feuer", "white", 0xFFFF9A2A),
		new Item("soul", "Seelenfeuer", "white", 0xFF3FD8FF),
		new Item("magic", "Magie", "white", 0xFFB9A5FF),
		new Item("snow", "Schneeflocken", "white", 0xFFEAF6FF),
		new Item("blizzard", "Schneesturm", "white", 0xFFBFE4FF),
		new Item("hearts", "Herzen", "white", 0xFFFF5A8A),
		new Item("notes", "Musiknoten", "white", 0xFF5CE1FF),
		new Item("sakura", "Kirschblüten", "white", 0xFFFFA8C8),
		new Item("leaves", "Herbstblätter", "white", 0xFFFF9A2A),
		new Item("bubbles", "Seifenblasen", "white", 0xFF9FE8FF),
		new Item("glitter", "Goldglitzer", "white", 0xFFFFD84A),
		new Item("galaxy", "Galaxie", "white", 0xFFB06CFF),
		new Item("toxic", "Giftdampf", "white", 0xFF8CFF4A),
		new Item("embers", "Glut", "white", 0xFFFF5A1A),
		new Item("ender", "Ender", "white", 0xFFD07AFF),
		new Item("electric", "Elektro", "white", 0xFF9FD8FF),
		new Item("rainbow", "Regenbogen", "white", 0xFFFF6AD5),
		new Item("fireflies", "Glühwürmchen", "white", 0xFFD8FF6A),
		new Item("void", "Leere", "white", 0xFF6A3ACF),
		new Item("raven_swarm", "Rabenschwarm", "white", 0xFF6A6E76),
		new Item("frost_breath", "Frosthauch", "white", 0xFFBFF4FF),
		new Item("cherry_rain", "Blütenregen", "white", 0xFFFFB7D5),
		new Item("gold_dust", "Goldstaub", "white", 0xFFFFD24A),
		new Item("smoke_ring", "Rauchring", "white", 0xFF9A9AA4),
		new Item("water_drops", "Wassertropfen", "white", 0xFF3AC8FF),
		new Item("lava_drip", "Lavatropfen", "white", 0xFFFF6A1A),
		new Item("spirit_wisps", "Irrlichter", "white", 0xFF8AF0FF),
		new Item("stardust_trail", "Sternenstaub", "white", 0xFFE0D0FF),
		new Item("dark_flame", "Dunkle Flamme", "white", 0xFF6A3ACF),
		new Item("xmas_lights", "Lichterkette", "3d", 0xFFFF5A5A),
		new Item("snowflake_ring", "Schneeflocken-Kreis", "3d", 0xFF9ADCFF),
		new Item("gift_ring", "Geschenke-Kreis", "3d", 0xFFE0303E),
		new Item("pumpkin_ring", "Kürbis-Kreis", "3d", 0xFFFF8A2A),
		new Item("bat_ring", "Fledermaus-Schwarm", "3d", 0xFF8A5AC8),
		new Item("candy_ring", "Bonbon-Kreis", "3d", 0xFFFF6AB0),
		new Item("bauble_ring", "Christbaumkugel-Kreis", "3d", 0xFFF03A4A),
		new Item("ghost_ring", "Geister-Kreis", "3d", 0xFFD8F8FF),
		new Item("fish_ring", "Fischschwarm", "3d", 0xFF4AB8FF),
		new Item("shroom_ring", "Pilz-Kreis", "3d", 0xFFE83A3E),
		new Item("star_ring", "Sternen-Kreis", "3d", 0xFFFFE066),
	};
	public static final Item[] PETS = {
		new Item("fox", "Fuchs", "white", 0xFFE37C30),
		new Item("dog", "Hund", "white", 0xFFD9D4CC),
		new Item("cat", "Katze", "white", 0xFF3A3A44),
		new Item("bunny", "Hase", "white", 0xFFF2F0F0),
		new Item("penguin", "Pinguin", "white", 0xFF2A2A38),
		new Item("dragon", "Mini-Drache", "white", 0xFF9B5CFF),
		new Item("panda", "Panda", "white", 0xFFF2F2F0),
		new Item("red_panda", "Roter Panda", "white", 0xFFC8502A),
		new Item("frog", "Frosch", "white", 0xFF5AAE3A),
		new Item("axolotl", "Axolotl", "white", 0xFFFF9EC8),
		new Item("bee", "Biene", "white", 0xFFFFC21A),
		new Item("owl", "Eule", "white", 0xFF8A6440),
		new Item("duck", "Ente", "white", 0xFFFFE04A),
		new Item("chick", "Küken", "white", 0xFFFFE87A),
		new Item("pig", "Schwein", "white", 0xFFF2A8B4),
		new Item("sheep", "Schaf", "white", 0xFFF4F2EE),
		new Item("turtle", "Schildkröte", "white", 0xFF3A7A3A),
		new Item("slime", "Schleim", "white", 0xFF6ADB4A),
		new Item("ghost", "Geist", "white", 0xFFF4F6FF),
		new Item("unicorn", "Einhorn", "white", 0xFFFF6AB4),
		new Item("phoenix", "Phönix", "white", 0xFFFF5A1A),
		new Item("hamster", "Hamster", "white", 0xFFE8B070),
		new Item("bat", "Fledermaus", "white", 0xFF5A4A5A),
		new Item("koala", "Koala", "white", 0xFF9A9AA4),
		new Item("hedgehog", "Igel", "white", 0xFF8A6A4A),
		new Item("raccoon", "Waschbär", "white", 0xFF8A8A92),
		new Item("parrot", "Papagei", "white", 0xFF2AB84A),
		new Item("mouse", "Maus", "white", 0xFFB8B4B0),
		new Item("snail", "Schnecke", "white", 0xFFC8843A),
		new Item("crab", "Krabbe", "white", 0xFFE0502A),
		new Item("cow", "Kuh", "white", 0xFFF4F2EE),
		new Item("wolf_pup", "Wolfswelpe", "white", 0xFFB8BCC4),
		new Item("seal", "Robbe", "white", 0xFFC8CCD4),
		new Item("octopus", "Oktopus", "white", 0xFFB86AE0),
		new Item("tiger", "Tiger", "white", 0xFFF09A3A),
		new Item("elephant", "Elefant", "white", 0xFF9AA4B4),
		new Item("giraffe", "Giraffe", "white", 0xFFF4C860),
		new Item("robot", "Roboter", "white", 0xFF3AF0FF),
		new Item("dino", "Mini-Dino", "white", 0xFF5CB85A),
		new Item("monkey", "Affe", "white", 0xFF8A5432),
		new Item("reindeer", "Rentier", "white", 0xFFC88A4A),
		new Item("snowman", "Schneemann", "white", 0xFFCFE8FF),
		new Item("polar_bear", "Eisbär", "white", 0xFFDCEBFF),
		new Item("gingerbread", "Lebkuchenmann", "white", 0xFFC87A3A),
		new Item("elf_pal", "Weihnachtself", "white", 0xFF2FA052),
		new Item("reaper", "Kleiner Sensenmann", "white", 0xFF5A4A7A),
		new Item("spider", "Spinne", "white", 0xFF8A5AC8),
		new Item("pumpkin_pal", "Kürbis", "white", 0xFFFF8A2A),
		new Item("shark", "Baby-Hai", "white", 0xFF5A86B8),
		new Item("whale", "Wal", "white", 0xFF3A8AE8),
		new Item("squirrel", "Eichhörnchen", "white", 0xFFD87A3A),
		new Item("lion", "Löwe", "white", 0xFFFFB84A),
		new Item("alien", "Alien", "white", 0xFF7AE05A),
		new Item("cactus_pal", "Kaktus", "white", 0xFF5AC85A),
	};
	/** Glint-artige Muster, die über den Skin laufen. */
	public static final Item[] OVERLAYS = {
		new Item("aurora", "Nordlicht", "overlay_aurora", 0xFF40FFAA),
		new Item("heavenly", "Himmlisch", "overlay_heavenly", 0xFFFFDC5A),
		new Item("frost", "Frost", "overlay_frost", 0xFF78C8FF),
		new Item("lotus", "Lotus", "overlay_lotus", 0xFFFF78BE),
		new Item("poppy", "Mohn", "overlay_poppy", 0xFFFF3C32),
		new Item("cornflower", "Kornblume", "overlay_cornflower", 0xFF4678FF),
		new Item("clover", "Klee", "overlay_clover", 0xFF3CFF5A),
		new Item("marigold", "Ringelblume", "overlay_marigold", 0xFFFF8C1E),
		new Item("lightning", "Gewitter", "overlay_lightning", 0xFF96DCFF),
		new Item("galaxy", "Galaxie", "overlay_galaxy", 0xFFAA46FF),
		new Item("rainbow", "Regenbogen", "overlay_rainbow", 0xFFFF6AD5),
		new Item("ember", "Glut", "overlay_ember", 0xFFFF4614),
		new Item("neon_grid", "Neon-Gitter", "overlay_neon_grid", 0xFF3AF0FF),
		new Item("honeycomb", "Waben", "overlay_honeycomb", 0xFFFFC21A),
		new Item("hearts", "Herzen", "overlay_hearts", 0xFFFF3A8A),
		new Item("snowflakes", "Schneeflocken", "overlay_snowflakes", 0xFFCFF4FF),
		new Item("flames", "Flammen", "overlay_flames", 0xFFFF6A1A),
		new Item("water", "Wasser", "overlay_water", 0xFF3AC8FF),
		new Item("matrix", "Matrix", "overlay_matrix", 0xFF1AFF5A),
		new Item("zebra", "Zebra", "overlay_zebra", 0xFFFFFFFF),
		new Item("leopard", "Leopard", "overlay_leopard", 0xFFFFD06A),
		new Item("diamonds", "Diamanten", "overlay_diamonds", 0xFFFF6AD5),
		new Item("stardust", "Sternenstaub", "overlay_stardust", 0xFFE0D0FF),
		new Item("waves", "Wellen", "overlay_waves", 0xFF3AF0E0),
		new Item("lava_cracks", "Lava-Risse", "overlay_lava_cracks", 0xFFFF6A1A),
		new Item("checker", "Schachbrett", "overlay_checker", 0xFFB07AFF),
		new Item("plasma", "Plasma", "overlay_plasma", 0xFF6AD8FF),
		new Item("blossoms", "Blüten", "overlay_blossoms", 0xFFFF8AC8),
		new Item("circuit", "Schaltkreis", "overlay_circuit", 0xFF3AFF8A),
		new Item("silk", "Seidenglanz", "overlay_silk", 0xFFE8D8FF),
		new Item("marble", "Marmor", "overlay_marble", 0xFFF4F0FF),
		new Item("damask", "Damast", "overlay_damask", 0xFFFFD86A),
		new Item("raindrops", "Regentropfen", "overlay_raindrops", 0xFFBFE8FF),
		new Item("woodgrain", "Holzmaserung", "overlay_woodgrain", 0xFFFFB86A),
		new Item("fireflies", "Glühwürmchen", "overlay_fireflies", 0xFFD8FF6A),
		new Item("nebula", "Nebel-Galaxie", "overlay_nebula", 0xFF8A6AFF),
		new Item("scales", "Schuppen", "overlay_scales", 0xFF3AF08A),
		new Item("lace", "Spitze", "overlay_lace", 0xFFFFFFFF),
		new Item("pulse", "Herzschlag", "overlay_pulse", 0xFFFF4A8A),
		new Item("butterfly", "Schmetterlinge", "overlay_butterfly", 0xFF6AC8FF),
		new Item("golden_stars", "Goldsterne", "overlay_golden_stars", 0xFFFFD84A),
		new Item("tiger", "Tiger", "overlay_tiger", 0xFFFF9A3A),
		new Item("crystal", "Kristall", "overlay_crystal", 0xFF8AE8FF),
		new Item("runes", "Runen", "overlay_runes", 0xFFB08AFF),
		new Item("music", "Musiknoten", "overlay_music", 0xFFFF7AC8),
		new Item("paws", "Pfoten", "overlay_paws", 0xFFFFC89A),
		new Item("bubbles", "Seifenblasen", "overlay_bubbles", 0xFF9FE8FF),
		new Item("holo", "Holo-Folie", "overlay_holo", 0xFFE8D8FF),
		new Item("vines", "Ranken", "overlay_vines", 0xFF6AE07A),
		new Item("xmas", "Weihnachten", "overlay_xmas", 0xFFE8404E),
		new Item("knit", "Strickmuster", "overlay_knit", 0xFFD02436),
		new Item("skulls", "Totenköpfe", "overlay_skulls", 0xFFB06AFF),
		new Item("pumpkins", "Kürbisse", "overlay_pumpkins", 0xFFFF8A2A),
		new Item("spiderweb", "Spinnennetz", "overlay_spiderweb", 0xFFC8A8FF),
		new Item("sweets", "Süßigkeiten", "overlay_sweets", 0xFFFF8AC0),
		new Item("fishes", "Fische", "overlay_fishes", 0xFF4AC8FF),
		new Item("autumn_leaves", "Herbstlaub", "overlay_autumn_leaves", 0xFFFF8A3A),
	};
	/** Augen wurden entfernt (bleibt leer, damit alte Profile weiter laden). */
	public static final Item[] EYES = {};
	/** Accessoires: Rucksack, Gitarre, Jetpack, Schmuck ..., Schwerter und Mini-Me. */
	public static final Item[] ACCESSORIES = {
		new Item("backpack", "Rucksack", "white", 0xFF8A5A2A),
		new Item("guitar", "Gitarre", "white", 0xFFC8782A),
		new Item("round_shield", "Rundschild", "white", 0xFF9AA0AA),
		new Item("quiver", "Köcher", "white", 0xFF7A4A24),
		new Item("jetpack", "Jetpack", "white", 0xFFFF8A1A),
		new Item("scarf", "Winterschal", "white", 0xFFD8202E),
		new Item("amulet", "Amulett", "white", 0xFF3AE0FF),
		new Item("lantern", "Laterne", "white", 0xFFFFC84A),
		new Item("balloon", "Luftballon", "white", 0xFFE8203A),
		new Item("magic_orb", "Magische Kugel", "white", 0xFFB07AFF),
		new Item("spellbook", "Zauberbuch", "white", 0xFF8A4AE0),
		new Item("bow_tie", "Fliege", "white", 0xFFD8202E),
		new Item("tie", "Krawatte", "white", 0xFF2A42A0),
		new Item("pickaxe", "Diamant-Spitzhacke", "white", 0xFF3AE0D8),
		new Item("satchel", "Umhängetasche", "white", 0xFF8A5A2A),
		new Item("candy_cane", "Zuckerstange", "white", 0xFFE0202E),
		new Item("katana_frost", "Frost-Katana", "white", 0xFF6FCBFF),
		new Item("katana_ember", "Glut-Katana", "white", 0xFFFF7A2A),
		new Item("katana_violet", "Violett-Katana", "white", 0xFFB86AFF),
		new Item("katana_jade", "Jade-Katana", "white", 0xFF5CFFC8),
		new Item("katana_crimson", "Purpur-Katana", "white", 0xFFFF5A6A),
		new Item("sword_moon", "Mondlicht-Schwert", "white", 0xFFA8D8FF),
		new Item("katana_malachit", "Malachit-Katana", "white", 0xFF5CFF7A),
		new Item("katana_rhodonit", "Rhodonit-Katana", "white", 0xFFFF5CC0),
		new Item("katana_tansanit", "Tansanit-Katana", "white", 0xFF8C7CFF),
		new Item("minime_shoulder", "Mini-Me Schulter", "white", 0xFFFFD08A),
		new Item("minime_charm", "Mini-Me Anhänger", "white", 0xFFFFD08A),
		new Item("minime_back", "Mini-Me Huckepack", "white", 0xFFFFD08A),
		new Item("umbrella", "Regenschirm", "white", 0xFF2A6AD8),
		new Item("violin", "Geige", "white", 0xFFA8501A),
		new Item("longbow", "Langbogen", "white", 0xFF8A5A2A),
		new Item("kite_shield", "Wappenschild", "white", 0xFF1A3A8A),
		new Item("wizard_staff", "Zauberstab", "white", 0xFF6AD8FF),
		new Item("medal", "Medaille", "white", 0xFFE0B04A),
		new Item("belt_pouch", "Gürteltasche", "white", 0xFF7A4A24),
		new Item("compass", "Kompass", "white", 0xFFD8B04A),
		new Item("fairy", "Feen-Begleiter", "white", 0xFFFFF0C8),
		new Item("crystal_shard", "Schwebender Splitter", "white", 0xFFC890FF),
		new Item("skateboard", "Skateboard", "white", 0xFFFF5A3A),
		new Item("trident", "Dreizack", "white", 0xFF3AB8A8),
		new Item("teddy", "Teddybär", "white", 0xFFB07A48),
		new Item("surfboard", "Surfbrett", "white", 0xFF3AC8E0),
		new Item("boombox", "Boombox", "white", 0xFFFF4A8A),
		new Item("rose_bouquet", "Rosenstrauß", "white", 0xFFD01A30),
		new Item("war_banner", "Kriegsbanner", "white", 0xFFB01E30),
		new Item("star_wand", "Sternenstab", "white", 0xFFFFD84A),
		new Item("gift_sack", "Geschenkesack", "white", 0xFFD8202E),
		new Item("sled", "Schlitten", "white", 0xFFC8844A),
		new Item("snowboard", "Snowboard", "white", 0xFF6A8AFF),
		new Item("xmas_wreath", "Weihnachtskranz", "white", 0xFF2FA052),
		new Item("sleigh_bells", "Glöckchen-Gürtel", "white", 0xFFFFC94A),
		new Item("snow_globe", "Schneekugel", "white", 0xFFBFEFFF),
		new Item("broom", "Hexenbesen", "white", 0xFFD8A048),
		new Item("scythe", "Sense", "white", 0xFFB070FF),
		new Item("toy_drum", "Trommel", "white", 0xFFE03A44),
		new Item("coffin", "Sarg", "white", 0xFF8A5A34),
		new Item("pumpkin_bucket", "Kürbis-Eimer", "white", 0xFFFF8A2A),
		new Item("anchor", "Anker", "white", 0xFF8A9AB0),
		new Item("treasure_chest", "Schatztruhe", "white", 0xFFFFC94A),
		new Item("heart_balloon", "Herzballon", "white", 0xFFFF4A8A),
		new Item("hourglass", "Sanduhr", "white", 0xFFFFD88A),
		new Item("lollipop", "Riesenlutscher", "white", 0xFFFF5A9A),
		new Item("katana_candy", "Zuckerstangen-Katana", "white", 0xFFFF8A9A),
		new Item("katana_pumpkin", "Kürbis-Katana", "white", 0xFFFF9A2A),
		new Item("katana_gold", "Gold-Katana", "white", 0xFFFFD84A),
		new Item("katana_ocean", "Meeres-Katana", "white", 0xFF4AD8F0),
	};

	/** Accessoires: mehrere gleichzeitig, mit Komma getrennt (ein einzelnes wie früher ist einfach eine Liste mit einem Eintrag). */
	public static java.util.List<Item> accessories(String ids) {
		java.util.List<Item> out = new java.util.ArrayList<>();
		if (ids == null || ids.isEmpty()) return out;
		for (String id : ids.split(",")) {
			Item it = find(ACCESSORIES, id);
			if (it != null && !out.contains(it)) out.add(it);
		}
		return out;
	}

	/** Accessoire an- oder ablegen; die Reihenfolge ist immer die der Liste. */
	public static String toggleAccessory(String ids, String id) {
		java.util.List<Item> on = accessories(ids);
		StringBuilder s = new StringBuilder();
		for (Item it : ACCESSORIES)
			if (on.contains(it) != it.id().equals(id)) s.append(s.isEmpty() ? "" : ",").append(it.id());
		return s.toString();
	}

	public static Item find(Item[] list, String id) {
		for (Item i : list) if (i.id().equals(id)) return i;
		return null;
	}

	public static String tex(Item[] list, String id) {
		Item i = find(list, id);
		return i == null ? null : i.tex();
	}

	/** Aktuelles Animationsbild eines Capes. */
	/** Ausgewählte Cosmetics eines Spielers (eigene aus der Config, andere vom Online-Server). */
	public static final class Profile {
		public String cosCape = "", cosWings = "", cosHead = "", cosEyes = "", cosAura = "", cosPet = "", cosOverlay = "", cosAcc = "";
		public boolean cosHeadSpin = true, cosSwordSide = false;
		/** Aura-/Pet-Farbe (0 = Standard), Größe; Overlay-Tempo und -Stärke. */
		public int cosAuraColor = 0, cosPetColor = 0;
		public float cosAuraSize = 1f, cosPetSize = 1f, cosOvSpeed = 1f, cosOvStrength = 1f;
		/** Name, wenn das Profil als Avatar gespeichert ist. */
		public String name = "";

		/** Die Cosmetics dieses Profils anlegen. */
		public void apply(net.henrysmod.Config c) {
			fixNulls();
			c.cosCape = cosCape;
			c.cosWings = cosWings;
			c.cosHead = cosHead;
			c.cosEyes = cosEyes;
			c.cosAura = cosAura;
			c.cosPet = cosPet;
			c.cosOverlay = cosOverlay;
			c.cosAcc = cosAcc;
			c.cosHeadSpin = cosHeadSpin;
			c.cosSwordSide = cosSwordSide;
			c.cosAuraColor = cosAuraColor;
			c.cosPetColor = cosPetColor;
			c.cosAuraSize = cosAuraSize;
			c.cosPetSize = cosPetSize;
			c.cosOvSpeed = cosOvSpeed;
			c.cosOvStrength = cosOvStrength;
		}

		/** Gleiche Cosmetics (Name egal)? */
		public boolean same(Profile o) {
			fixNulls();
			o.fixNulls();
			return cosCape.equals(o.cosCape) && cosWings.equals(o.cosWings) && cosHead.equals(o.cosHead) && cosEyes.equals(o.cosEyes)
				&& cosAura.equals(o.cosAura) && cosPet.equals(o.cosPet) && cosOverlay.equals(o.cosOverlay) && cosAcc.equals(o.cosAcc)
				&& cosHeadSpin == o.cosHeadSpin && cosSwordSide == o.cosSwordSide && cosAuraColor == o.cosAuraColor && cosPetColor == o.cosPetColor
				&& cosAuraSize == o.cosAuraSize && cosPetSize == o.cosPetSize && cosOvSpeed == o.cosOvSpeed && cosOvStrength == o.cosOvStrength;
		}

		public static Profile of(net.henrysmod.Config c) {
			Profile p = new Profile();
			p.cosCape = c.cosCape;
			p.cosWings = c.cosWings;
			p.cosHead = c.cosHead;
			p.cosEyes = c.cosEyes;
			p.cosAura = c.cosAura;
			p.cosPet = c.cosPet;
			p.cosOverlay = c.cosOverlay;
			p.cosAcc = c.cosAcc;
			p.cosHeadSpin = c.cosHeadSpin;
			p.cosSwordSide = c.cosSwordSide;
			p.cosAuraColor = c.cosAuraColor;
			p.cosPetColor = c.cosPetColor;
			p.cosAuraSize = c.cosAuraSize;
			p.cosPetSize = c.cosPetSize;
			p.cosOvSpeed = c.cosOvSpeed;
			p.cosOvStrength = c.cosOvStrength;
			p.fixNulls();
			return p;
		}

		public void fixNulls() {
			if (cosCape == null) cosCape = "";
			if (cosWings == null) cosWings = "";
			if (cosHead == null) cosHead = "";
			if (cosEyes == null) cosEyes = "";
			if (cosAura == null) cosAura = "";
			if (cosPet == null) cosPet = "";
			if (cosOverlay == null) cosOverlay = "";
			if (cosAcc == null) cosAcc = "";
			if (name == null) name = "";
			if (cosAuraSize <= 0) cosAuraSize = 1f;
			if (cosPetSize <= 0) cosPetSize = 1f;
			if (cosOvSpeed <= 0) cosOvSpeed = 1f;
			if (cosOvStrength <= 0) cosOvStrength = 1f;
		}

		public boolean any() {
			return !(cosCape + cosWings + cosHead + cosAura + cosPet + cosOverlay + cosAcc).isEmpty();
		}
	}

	public static int capeFrame(double timeSec) {
		return (int) Math.floor(timeSec * CAPE_FPS) % CAPE_FRAMES;
	}
}
