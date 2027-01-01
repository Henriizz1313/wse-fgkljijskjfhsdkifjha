package net.henrysmod;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Alle Styles als Daten: Themen mit ihren Looks und die kleinen selbst gemalten Pixel-Bilder (Mützen und kleine Details).
 * Gemalt wird in StyleArt. Reines Java, damit man es ohne Spiel testen kann.
 */
public final class StyleData {
	private StyleData() {
	}

	/** Ein Thema mit Überschrift; icon = Item-Name für die Themen-Leiste. */
	public record Theme(String id, String name, String icon, int color, String tags, Look[] looks) {}

	/** Ein Look: drei Farben, dazu Mütze und kleines Detail fürs Totem. */
	public record Look(String id, String name, String theme, int main, int second, int gem, String hat, String detail) {}

	/** Farben der gemalten Bilder. Ziffern: 1-5 Hauptfarbe dunkel bis hell, 6-8 zweite Farbe, 9 und 0 Leuchtfarbe hell und dunkel. */
	static int color(char c) {
		return switch (c) {
			case 'k' -> 0x1B1622;
			case 'K' -> 0x3F3D4C;
			case 'g' -> 0x8B8D9A;
			case 'W' -> 0xC6CAD8;
			case 'w' -> 0xF7F7FF;
			case 'r' -> 0xDB2B32;
			case 'R' -> 0x8C1422;
			case 'p' -> 0xFF8CBC;
			case 'P' -> 0xD43C98;
			case 'o' -> 0xF58A22;
			case 'O' -> 0xB4500F;
			case 'y' -> 0xFFDA45;
			case 'Y' -> 0xC98A14;
			case 'l' -> 0x8EDF4E;
			case 'G' -> 0x33993D;
			case 'D' -> 0x175A28;
			case 'c' -> 0x68E4EE;
			case 'b' -> 0x3C7BEE;
			case 'B' -> 0x1E3688;
			case 'v' -> 0xA262F0;
			case 'V' -> 0x542A9C;
			case 'n' -> 0x8C5C32;
			case 'N' -> 0x4E3018;
			case 't' -> 0xE2B67A;
			case 's' -> 0xF0BA92;
			default -> -1;
		};
	}

	/** Hüte fürs Totem: Startpunkt x,y und Zeilen. */
	private static final String HATS = """
		santa 4,0 ..rrrr.. .rrrrrRw wwwwwwww
		elf 4,0 ...99... ..7777.. .777777. 88888888
		wizard 3,0 ....77.... ...7779... ..777777.. 6666666666
		witch 3,0 ....77.... ...7777... ..999999.. 7777777777
		crown 4,0 y..yy..y yy.yy.yy yyryyryy YYYYYYYY
		tiara 4,0 ...99... y.y99y.y yyyyyyyy
		halo 3,0 ..yyyyyy.. .y......y.
		horns 3,0 7........7 77......77 .77....77. ..6....6..
		antlers 3,0 n.n....n.n .nn....nn. ..n....n..
		bunny 4,0 .w....w. .wp..pw. .wp..pw. .ww..ww.
		cat 4,0 3......3 3p3..3p3 33333333
		bear 3,0 .33....33. 3883..3883 .33....33.
		beanie 4,0 ...99... .777777. 77777777 88888888
		tophat 3,0 ...kkkk... ...kkkk... ...7777... .kkkkkkkk.
		party 5,0 ..99.. ..77.. .7887. 778877
		stem 5,0 ...GG. ..GG.. .GGGG.
		flowers 4,0 ........ p.yp.wp. pGppGwwG GGGGGGGG
		sprout 5,0 ll..ll .lGGl. ..GG..
		plume 4,0 ...77... .gg77gg. WgggggWg gggggggg
		viking 3,0 w........w wwggggggww .gWgggggg. .yyyyyyyy.
		pirate 3,0 ..kkkkkk.. .kkkwwkkk. kkkkkkkkkk .77777777.
		cap 4,0 ..7777... .777777.. 777777666
		phones 4,0 .KKKKKK. K......K K......K 9......9 9......9
		antenna 4,0 9......9 .3....3.
		bulb 6,0 .99. .KK.
		chef 4,0 .wwwwww. wwwwwwww wwWwwWww WWWWWWWW
		cowboy 3,0 ...nnnn... ..nnnnnn.. n.NNNNNN.n .nnnnnnnn.
		mohawk 6,0 7997 7997 7997
		flames 4,0 r.o.r.o. orooroor oyoyyoyo ryooooyr
		ice 4,0 c..w..c. cw.cc.wc cwccccwc cccccccc
		fin 7,0 .g gg gg
		horn 7,0 .y yw yy
		bow 3,0 pp.pp..... pPPpp..... pp.pp.....
		snow 4,0 ........ .wwwwww. wwwwwwww w.ww.w.w
		mushroom 3,0 ..rrwrrr.. .rwrrrrwr. rrrrrwrrrr WWWWWWWWWW
		bandana 3,2 .77777777. 6787878787 6.........
		star 6,0 .yy. yyyy .yy.
		hood 4,0 .677776. 67777776 67777776 6......6
		candles 4,0 o..oo..o w..ww..w 88888888
		frank 3,1 ..kkkkkk.. .kkkkkkkk. .k.k..k.k. .......... g........g
		spikes 5,0 9.99.9 949949
		wave 4,0 ..bbbb.. .bcwwcb. bbcbbcbb b.b..b.b
		cherry 6,0 .GG. rr.. rr..
		cream 4,0 ...rr... ..8888.. .888888. 88888888
		shell 5,0 .8888. 878787 877878
		helmet 4,0 .ggWWgg. ggWggggg gggggggg gggggggg
		gemband 4,2 77799777 6660.666
		fez 5,0 .r..y. rrrrry rrrrrr RRRRRR
		none 0,0 .
		""";

	/** Winzige Details auf dem Bauch vom Totem. */
	private static final String DETAILS = """
		buttons 7,9 7 . 7
		scarf 5,8 777777 ....7.
		tie 7,8 77 .7
		heart 7,9 r.r rrr .r.
		star 7,9 .y. yyy .y.
		gem 7,9 99 90
		belt 5,11 77y777
		flower 7,9 .p. pyp .p.
		moon 7,9 yy y. yy
		note 7,9 .cc .c. cc.
		none 0,0 .
		""";

	/** Themen: Kopfzeile „# id|Name|Icon|Farbe|Suchwörter“, danach Name|Haupt|Zweite|Leucht|Mütze Detail. */
	private static final String LOOKS = """
		# formen|Verrückte Waffen|minecraft:firework_star|FF7AC8|formen anders lustig verrückt besonders neu
		Zuckerstange|F6F4F8|DC2A38|3CB45C|santa belt
		Bratpfanne|4A4E5C|8C919E|FFD23A|chef belt
		Lebkuchen|B0703A|FFF0E0|F05A6A|cap buttons
		Eiszapfen|8CD0F4|D4F4FF|FFFFFF|ice gem
		Tannenbaum|2C8C3C|E23A3A|FFE04A|star buttons
		Kürbis|F0801C|4C8A30|FFE03C|stem none
		Knochen|EEE8D4|B8AE94|E03C3C|none none
		Fledermaus|3A2C5C|7A60C0|F25A6E|cat none
		Lutscher|F4509C|FFFFFF|6CD4F4|party scarf
		Karotte|F0842A|4CA83C|FFC46A|sprout none
		Flamme|E0401C|FC9A28|FFF0A0|flames none
		Blitz|FFD830|3C4470|FFFFFF|mohawk star
		Laserklinge|28304C|38E4F8|F43CA4|phones gem
		Galaxie|2C1C64|8C44E0|FF9CE8|star star
		Rose|3C8C3C|2C6030|F04868|flowers flower
		Schwertfisch|3C8CD8|A8E0F8|F8E070|fin none
		Bleistift|F8C42C|E09A1C|F08CB0|party none
		Baguette|D8984A|B87430|F8E0A8|chef belt
		Drache|B82C24|F0803C|FFE45C|horns none
		Regenbogen|F05A5A|FFD84A|5AB4F0|bow scarf
		Schleim|6CD04C|A8F080|E0FFD0|none none
		Kristall|9C5CE0|D0A0FF|FFD8FF|ice gem
		Eis am Stiel|6C3E22|F8A4C4|FFF0D8|cream buttons
		Kaktus|4C9C44|78BC58|F4F0C0|sprout buttons
		Goldschlüssel|F4C434|C88A1C|FFF8C4|crown gem
		Pizza|F8C850|D43C2C|4C9C3C|chef belt
		Honigbiene|F8C034|2C2420|FFFFFF|antenna scarf
		Herzpfeil|F0508C|FFC4DC|FFFFFF|bow heart
		Katana|B8C0CC|5C6478|FFFFFF|hood belt
		Wassermelone|4CAC44|24702C|F04858|sprout buttons
		Gitarre|C8642C|8C3A18|FFE0A0|phones none
		Werkstatt|C0C6D0|6A7080|F89020|hood belt
		Baseball|D8A060|A8703C|E03A3A|cap belt
		# xmas|Weihnachten|minecraft:spruce_sapling|E8404E|weihnachten christmas xmas winter advent nikolaus
		Weihnachtsmann|D42A34|F4F4FC|FFD84A|santa belt
		Zuckerstange|F6F4F8|DC2A38|FF9AB4|bow scarf
		Tannenbaum|2C8C3C|E23A3A|FFE04A|star buttons
		Geschenk|C8202E|F2C83A|FFF2A0|bow none
		Rentier|8E5C34|D8A870|FF3A34|antlers none
		Lebkuchen|A8683A|FFF0E0|F05A6A|cap buttons
		Weihnachtself|3C9E3A|D8303A|FFE27A|elf belt
		Schneemann|EEF4FC|34384A|F58A28|tophat scarf
		Christbaumkugel|B81E4C|F0C24A|FFE8F0|crown buttons
		Goldglocke|E8B42E|A03028|FFF6C0|halo tie
		Adventskranz|2A6E38|B42A2A|FFB03A|candles flower
		Kaminfeuer|8A2E24|3C3438|FFA82E|santa tie
		Nussknacker|2C4CB0|D22E34|FFD24A|plume belt
		Weihnachtsnacht|1E2E66|F4F6FF|FFE47A|santa star
		Polarexpress|24242E|C22A34|F6C644|cap buttons
		# winter|Winter und Eis|minecraft:blue_ice|7AD8FF|winter eis schnee kalt frost ice snow
		Schneeflocke|8CD4F6|FFFFFF|C8F8FF|snow buttons
		Pinguin|2A2E42|F6F8FF|F59A2E|beanie none
		Eiskönigin|6AB8F0|E8F6FF|B48CFF|tiara gem
		Gletscher|4A9AD8|D4F4FF|8CFFF6|ice none
		Eisbär|F0F4FA|A8BCD4|58A8E8|bear scarf
		Blaues Eis|5C9CF2|A6D0FF|F0FAFF|ice gem
		Nordlicht|1C3A5C|4AE6A8|B474F4|beanie moon
		Schneesturm|B4C4DA|EEF4FF|6A8CC0|hood scarf
		Iglu|D8E8F6|8CB4D8|4A78B0|snow buttons
		Yeti|C4DCEC|6C94C0|F2FAFF|horns none
		Skipiste|E8F0FA|E2483E|3A8CE0|beanie scarf
		Frostschwert|9CE4FF|3C6CB4|FFFFFF|helmet belt
		Polarnacht|242C5A|7AA0E8|D8F0FF|hood none
		Wintermantel|7C3E5C|F2E8EC|D8A0B4|beanie belt
		Eisdrache|58C4E4|D8F8FF|3C5CC8|horns none
		# halloween|Halloween|minecraft:jack_o_lantern|FF8A2A|halloween grusel kürbis dunkel spooky geist
		Kürbis|EE7E1C|4C8A30|FFE03C|stem none
		Geist|EEF0FA|A8AED0|7AE8F0|none none
		Skelett|E8E6DA|7A7886|2A2630|none none
		Vampir|2C2634|B41C2C|FF4A4A|mohawk tie
		Hexe|56308C|2C2436|8CF048|witch belt
		Mumie|D8CCAA|A89878|F0D040|none none
		Frankenstein|6CA04C|3A3444|B4F060|frank buttons
		Sensenmann|24222E|5A5870|E8E8F4|hood belt
		Schwarze Katze|28242E|4C4658|FFD63A|cat tie
		Spinnennetz|34303E|E4E6F0|D8303A|horns none
		Hexenkessel|322E3A|6CDC3C|C4FF6A|cream none
		Blutmond|5A1420|1E1620|FF5038|horns moon
		Fledermaus|4A3868|241C34|F25A6E|cat none
		Augapfel|F2EEF0|C82E3C|4AB4F0|none buttons
		Süßes oder Saures|F2EEE0|F08A24|F8D83A|party scarf
		# spring|Ostern und Frühling|minecraft:pink_tulip|FFA0D0|ostern frühling hase ei easter bunny spring
		Osterhase|F4ECEC|F4A8C4|7CC8F0|bunny none
		Buntes Ei|F29CC4|8CE0E4|FFE85A|party scarf
		Küken|FFD93E|F59424|FFFBD0|sprout none
		Karotte|F0842A|4CA83C|FFC46A|sprout scarf
		Tulpe|E84C78|4CA048|FFE05A|flowers flower
		Lämmchen|F6F2EA|4A4048|F4B4C8|cream none
		Schmetterling|5CA8F0|F4A03C|FFFFFF|antenna buttons
		Frühlingswiese|7CC84A|F4F0A0|FF8CB8|flowers flower
		Schokohase|7A4626|C89058|F0D8A8|bunny tie
		Regenbogen|F05A5A|FFD84A|5AB4F0|bow scarf
		Zitronenfalter|F4EC5C|A8CC3C|FFFFFF|antenna none
		Ostergras|58B43C|A4E45C|F4D03C|sprout flower
		Pastelltraum|C8B4F4|F8C8DC|B4F0E0|bunny heart
		Goldenes Ei|F0C03A|FFF0A8|F07C9C|crown buttons
		Regentag|6C94B8|F0D040|A8DCF8|cap scarf
		# party|Silvester und Party|minecraft:firework_rocket|FFD84A|silvester party neujahr geburtstag feuerwerk konfetti
		Feuerwerk|28285C|F04868|FFD84A|party star
		Konfetti|F4F0F8|F0508C|3CC8F0|party buttons
		Champagner|E8CC7C|2C5C38|FFFAD8|tophat tie
		Geburtstag|F490B8|FFF0D8|6CC8F4|candles heart
		Glücksklee|3EA444|F0CC4C|C8FF8C|tophat tie
		Discokugel|A8B4D0|E468D8|FFFFFF|phones star
		Luftballon|E8383C|4C8CF0|FFFFFF|party heart
		Mitternacht|1C1E3C|E8C04C|FFF4B0|tophat tie
		Karneval|8C44D0|3CB45C|FFD23C|fez scarf
		Clown|F6F0F0|E8443C|4CB0F0|mohawk buttons
		Goldregen|2A2430|F2BE3A|FFF0B0|crown gem
		Liebe|EE4870|FFC4D8|FFFFFF|bow heart
		Glückspilz|DC3A34|F4ECDC|7CD04C|mushroom none
		Neonparty|24203C|F23CC8|4CF4F0|phones note
		Magier|3C2C80|F0C850|C494FF|tophat belt
		# fire|Feuer und Lava|minecraft:blaze_powder|FF6A1A|feuer lava flamme heiß magma nether fire
		Flamme|EE6A1C|FFC83A|FFF4B0|flames none
		Magmablock|4A2018|E8641C|FFC040|horns none
		Vulkan|3E3436|F0541E|FFD04A|flames none
		Phönix|E8481E|FFC43C|FFF0A0|crown none
		Seelenfeuer|1E5C74|48E4F0|D8FFFF|hood none
		Glut|582420|F87C28|FFE070|none buttons
		Blitz|3C4470|FFE040|FFFFFF|mohawk star
		Sonne|FCC02E|F07C1E|FFFCD0|flames none
		Asche|4E4A50|948C90|FF7C34|hood scarf
		Höllenstein|7A2A2A|3E1418|FF9038|horns buttons
		Grünes Feuer|1E6C34|7CF04C|F0FFB0|flames none
		Lavadrache|7C1C1C|F88C20|FFE45C|horns none
		Rauchquarz|38323E|B45C34|F4A04C|gemband belt
		Abendrot|C83C5C|F8A03C|FFE4A0|bandana scarf
		Schmiede|5C5A66|F07828|FFD878|bandana belt
		# ocean|Meer und Strand|minecraft:tropical_fish|3DC8FF|meer wasser strand fisch ocean sommer sea
		Korallenriff|F0647C|F8B048|6CF0E4|shell buttons
		Hai|6C8498|E4ECF2|E03C44|fin none
		Clownfisch|F47C24|FFFFFF|2A2430|fin scarf
		Tiefsee|142C54|2C6CA0|58F4DC|antenna none
		Krake|A848A8|F0A8D8|FFE05C|none none
		Strandtag|F0D49C|3CB4E4|F0605C|cap scarf
		Pirat|3C2C28|C4343C|F0C850|pirate buttons
		Seestern|F4943C|FFD474|FFFFFF|star none
		Welle|2C84D8|A4E8F8|FFFFFF|wave scarf
		Krabbe|DC3C30|F8B08C|FFFFFF|antenna none
		Perle|F0E4EC|C4B4D8|FFFFFF|shell gem
		Schildkröte|4C9450|C4B46C|F0F0B0|none none
		Leuchtturm|F4F0EC|D8343C|FFE45C|cap scarf
		Meerjungfrau|38B4A4|C46CD8|FFC4E4|tiara none
		Gefrorenes Meer|4C8CB4|B4E4F0|E4FFFF|ice scarf
		# flowers|Blumen und Natur|minecraft:cherry_leaves|FF7AB0|blumen natur pflanze wald garten flower
		Kirschblüte|F4A4C8|7C4C44|FFF0F8|flowers flower
		Rose|C82440|2C7034|FF8CA0|flowers heart
		Sonnenblume|F8C42C|5C3C1C|7CB43C|flowers flower
		Gänseblümchen|74B848|FFFFFF|FFDC3C|sprout flower
		Fliegenpilz|D42C2C|F8F0E4|5C9C3C|mushroom none
		Kaktus|4C9C44|C4DC7C|F47CB4|sprout buttons
		Honigbiene|F8C034|2C2420|FFFFFF|antenna scarf
		Eichenholz|946C3C|C49C5C|7CB44C|sprout buttons
		Herbstlaub|C8642C|E8AC3C|8C2C24|flowers scarf
		Lavendel|9474D0|78A05C|E4D0FF|flowers buttons
		Dschungel|2C6C34|7CC43C|F0E05C|bandana flower
		Moosstein|747C74|6C9C3C|B4D06C|snow flower
		Seerose|3C8C74|F0A4D0|F8F0A0|flowers scarf
		Birke|E8E4D4|4C4844|94C850|sprout buttons
		Vergissmeinnicht|5C8CE4|F8E460|FFFFFF|bow flower
		# animals|Tiere|minecraft:bone|E8A05A|tiere tier hund katze animal pet
		Hund|A87044|ECD4AC|E04C54|bear none
		Fuchs|E87C2C|F8F4EC|2C2428|cat none
		Panda|E4ECDC|2C2C34|7CC44C|bear none
		Frosch|6CC83C|D4F08C|F0C83C|none none
		Tiger|F08C2C|2C2424|FFFFFF|cat scarf
		Schweinchen|F4A4AC|D8707C|FFFFFF|cat tie
		Eule|8C6844|D8C09C|FFC83C|horns none
		Wolf|94989C|DCE0E4|58ACE8|cat scarf
		Löwe|D8A03C|8C5424|FFF0A0|flames none
		Axolotl|F8ACC8|D85C9C|FFFFFF|horns buttons
		Giraffe|F0CC74|A8682C|5C3C1C|antenna buttons
		Kuh|F0ECE8|3C3430|F0A4A8|horns none
		Leopard|E4B45C|5C3C20|FFFFFF|cat buttons
		Zebra|F4F4F4|28282C|E85C5C|mohawk scarf
		Papagei|DC3434|2C7CDC|FFD43C|mohawk none
		# space|Weltall|minecraft:nether_star|B08AFF|weltall sterne galaxie space planet galaxy
		Galaxie|2C1C64|8C44E0|FF9CE8|star star
		Astronaut|ECECF4|4C5870|F07C3C|bulb gem
		Alien|6CD85C|3C3C5C|E8FF6C|antenna none
		Saturn|E4B464|A46C3C|FFF0C0|halo scarf
		Mars|C4583C|7C2C24|FFB48C|antenna buttons
		Mond|C8CCD8|7C8098|FFF4B0|halo moon
		Rakete|F0F0F4|DC3440|3CA4E8|party gem
		Schwarzes Loch|14101E|7C2CC8|FF9434|hood none
		Komet|2C3C8C|6CD4FC|FFFFFF|flames buttons
		Sternenhimmel|182048|5C74C4|FFF0A0|star star
		Ufo|8C94AC|4CE078|C4FFC4|bulb gem
		Nebel|7C2C74|3C64C4|FFB4D8|tiara gem
		Sonnenwind|F0A02C|C42C5C|FFF8C8|mohawk none
		Erde|2C74C8|54A84C|F4F8FF|sprout scarf
		Polarlicht|182C4C|3CE49C|E47CF0|hood scarf
		# food|Süßes und Essen|minecraft:cookie|F4A8C8|essen süß food kuchen obst candy
		Donut|E89CC0|C88C4C|7CE0F0|cream none
		Erdbeere|E4343C|4C9C3C|FFE07C|sprout none
		Wassermelone|E8485C|3C8C3C|2C2428|sprout buttons
		Schokolade|5C3420|94603C|F0D8B0|cream buttons
		Keks|D8A05C|6C3C1C|FFF0D0|cap buttons
		Eiscreme|F8D0DC|8C5C3C|A4E8D0|cream none
		Lutscher|F05C8C|FFFFFF|6CD4F4|party scarf
		Pizza|F0C04C|C83C2C|5C9C3C|chef belt
		Burger|C88440|6CA83C|F0D04C|chef scarf
		Kirsche|C81C34|3C7C34|FFB4C0|cherry none
		Cupcake|B47CE0|F8E4C4|FF7C9C|cream buttons
		Zuckerwatte|F8B4E0|9CD4F8|FFFFFF|bow heart
		Banane|F8DC4C|7C5C24|FFFCD0|none tie
		Blaubeere|4454B4|7CB44C|C4CCFF|sprout none
		Karamell|B4682C|F0BC64|FFF4D8|chef buttons
		# magic|Drachen und Magie|minecraft:dragon_breath|A06AF0|magie drache zauber fantasy magic einhorn
		Enderdrache|241C30|6C3CA0|E87CFC|horns none
		Zauberer|3444B4|2C2C6C|F4D44C|wizard belt
		Einhorn|F8F4FC|F0A4DC|FFDC6C|horn scarf
		Zauberbuch|6C3424|D8B45C|A47CFC|wizard belt
		Grüner Drache|3C8C3C|B4DC5C|F0E04C|horns none
		Kristallkugel|7C5CD0|F0C04C|F0D0FF|gemband gem
		Fee|A4E4C4|F8B4DC|FFFFB4|flowers flower
		Runenstein|545C6C|2C3440|5CF0F4|helmet gem
		Liebestrank|D84C94|FFB4DC|FFFFFF|bow heart
		Gifttrank|3C5C24|94E034|E4FF7C|witch none
		Dämon|8C1C2C|2C1C24|FFA434|horns gem
		Engel|F8F4E4|ECC85C|A4DCFC|halo none
		Schattenmagie|1C1828|5C2C8C|A85CFC|hood gem
		Feenstaub|C48CF0|8CE4F4|FFF4A4|tiara buttons
		Roter Drache|B42C24|F0A43C|FFE88C|horns none
		# gems|Edelsteine und Erze|minecraft:amethyst_shard|6AE0F0|edelstein erz diamant metall gem kristall
		Diamant|48DCD4|1C8C94|E4FFFF|tiara gem
		Rubin|D4203C|7C0C24|FFB4C0|tiara gem
		Smaragd|24BC54|0C6C34|C4FFD0|gemband gem
		Amethyst|9C64DC|54308C|F0D4FF|ice gem
		Gold|F4C434|A8701C|FFFCD4|crown gem
		Kupfer|DC7C54|5CA48C|FFD4B4|helmet gem
		Lapis|2C54BC|D8B44C|A4C4FF|fez gem
		Redstone|8C1814|FF3C2C|FFB4A4|bulb gem
		Netherit|4C4448|2C2628|B48C74|helmet belt
		Quarz|ECE4DC|C4B4A8|FFFFFF|tiara buttons
		Obsidian|1C1428|4C2C7C|A474F4|horns gem
		Eisen|CCD0D4|74787C|FFFFFF|helmet belt
		Saphir|2464DC|0C2C7C|B4DCFF|gemband gem
		Opal|E0E8EC|F0A4D8|7CECDC|tiara buttons
		Kohle|34343C|5C5C68|F07C34|cap buttons
		# kings|Könige und Ritter|minecraft:golden_helmet|FFD05A|könig ritter krone burg king knight
		König|A41C34|F0C444|FFF0B4|crown belt
		Königin|7C3CA4|F0D06C|FFB4E4|tiara gem
		Ritter|A4ACB8|2C4CA4|F0F4FF|plume belt
		Schwarzer Ritter|2C2C38|8C1C2C|E8E8F0|plume gem
		Wikinger|8C6440|A4A8B0|F0D47C|viking belt
		Kreuzritter|F0F0F0|C42434|C8CCD4|helmet buttons
		Samurai|B42828|2C2830|F0C04C|horns belt
		Ninja|2C3040|C4343C|A4B0D0|hood belt
		Burgstein|848488|54545C|C4C4CC|helmet none
		Hofnarr|D43C7C|3CA4C4|F8DC4C|horns buttons
		Goldritter|ECBC3C|F4F4F8|FF6C5C|plume belt
		Pharao|2C6CAC|F0C444|F8F4E0|gemband gem
		Bogenschütze|3C6C3C|8C5C34|E8D09C|hood belt
		Gladiator|B47C44|A42C2C|F0DCA4|plume buttons
		Eiserner Thron|545C6C|2C3038|F0C850|crown belt
		# gaming|Neon und Gaming|minecraft:redstone_lamp|4CF4F0|neon gaming cool technik robot led
		Cyberpunk|241C3C|F43CA4|3CF4F4|phones gem
		Neongrün|182C20|3CF464|E4FFB4|phones note
		Neonpink|301830|FC4CC4|FFD4F4|bow heart
		Neonblau|141C3C|3C8CFC|B4F4FF|mohawk star
		Neonorange|2C1C18|FC8C2C|FFF0A4|cap scarf
		Roboter|94A0B0|4C5464|4CE8F8|bulb gem
		Retro|D8D0B8|C43C44|3C5CA4|cap buttons
		Gamer|2C2C38|8C4CF4|4CF48C|phones note
		Pokal|F0BC34|3C3C48|FFFCD0|crown gem
		Regenbogen-LED|28282F|F04C4C|4CC4F4|phones scarf
		Hacker|101C14|2CC44C|B4FFB4|hood gem
		Musik|3C2C5C|F49C3C|FC6CC4|phones note
		Zielscheibe|F0ECE8|DC3434|FFFFFF|bandana none
		Smiley|FCD43C|F0943C|FFFCD4|cap none
		Hologramm|6CC8F4|D47CF4|FFFFFF|antenna gem
		# minecraft|Minecraft|minecraft:grass_block|7CC45C|minecraft mob block creeper vanilla
		Creeper|54AC4C|A4DC94|FFFFFF|none none
		Enderman|1C1820|3C3444|E47CFC|none none
		Schleim|7CC46C|A8E898|D4FFC4|none none
		Zombie|4C7C44|2C8C9C|7C4CA4|none buttons
		Lohe|F0B42C|A4540C|FFF4A4|flames none
		TNT|D83C2C|F0ECE8|2C2428|candles scarf
		Grasblock|7C5838|6CB044|A4DC5C|snow flower
		Huhn|F4F4F4|E8B43C|D83434|mohawk none
		Netherportal|1C1428|7C2CD4|D48CFC|hood none
		Diamant-Erz|7C7C80|48DCD4|D4FFFF|helmet gem
		Schatzkiste|A46C30|3C2C1C|D0D4DC|bandana belt
		Hexenhütte|6C5438|7C3C94|7CD84C|witch belt
		Mooshuhn|A42824|E4E0DC|D4A47C|mushroom none
		Prismarin|5CA494|3C6C6C|C4F0DC|spikes none
		Endstein|E0E0A4|A8A874|B474DC|horn buttons
		""";

	public static final Theme[] THEMES;
	public static final List<Look> ALL = new ArrayList<>();
	private static final Map<String, Look> BY_ID = new HashMap<>();
	private static final Map<String, String[]> H = sprites(HATS), D = sprites(DETAILS);

	static {
		Map<String, List<Look>> by = new LinkedHashMap<>();
		List<String[]> heads = new ArrayList<>();
		String id = "";
		for (String l : LOOKS.split("\n")) {
			if (l.isBlank()) continue;
			String[] p = l.strip().split("\\|");
			if (l.startsWith("# ")) {
				p[0] = id = p[0].substring(2);
				heads.add(p);
				by.put(id, new ArrayList<>());
				continue;
			}
			List<Look> to = by.get(id);
			String[] t = p[4].split(" ");
			Look k = new Look(id + (to.size() + 1), p[0], id, hex(p[1]), hex(p[2]), hex(p[3]), t[0], t[1]);
			to.add(k);
			ALL.add(k);
			BY_ID.put(k.id, k);
		}
		THEMES = new Theme[heads.size()];
		for (int i = 0; i < THEMES.length; i++) {
			String[] h = heads.get(i);
			THEMES[i] = new Theme(h[0], h[1], h[2], 0xFF000000 | hex(h[3]), h[4], by.get(h[0]).toArray(new Look[0]));
		}
	}

	private static int hex(String s) {
		return Integer.parseInt(s, 16);
	}

	private static Map<String, String[]> sprites(String s) {
		Map<String, String[]> m = new HashMap<>();
		for (String l : s.split("\n")) if (!l.isBlank()) {
			String[] p = l.strip().split(" +", 2);
			m.put(p[0], p[1].split(" +"));
		}
		return m;
	}

	public static Look look(String id) {
		return BY_ID.get(id);
	}

	public static Theme theme(String id) {
		for (Theme t : THEMES) if (t.id.equals(id)) return t;
		return THEMES[0];
	}

	private static String[] need(Map<String, String[]> m, String k) {
		String[] s = m.get(k);
		if (s == null) throw new IllegalArgumentException("Bild fehlt: " + k);
		return s;
	}

	static String[] hat(String n) {
		return need(H, n);
	}

	static String[] detail(String n) {
		return need(D, n);
	}
}
