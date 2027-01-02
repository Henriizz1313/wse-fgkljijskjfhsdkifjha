// Versteht Fragen zur Mod im Twitch-Chat: Geht es um die Henriizz Mod, um die anderen Mods im Spiel oder um Moderatoren?
import { guide } from './guide.mjs';

export const norm = s => s.normalize('NFKC').toLowerCase().replace(/\b([01])\s*[-–/]\s*10\b/g, '$1 bis 10').replace(/ä/g, 'ae').replace(/ö/g, 'oe').replace(/ü/g, 'ue').replace(/ß/g, 'ss').replace(/@\w+/g, ' ').replace(/[^a-z0-9? ]/g, ' ').replace(/\s+/g, ' ').trim();
const ASK = /\?|^(wie|was|wo|woher|wann|welche\w*|wer|warum|wieso|weshalb|wozu|kann|darf|gibts|gibt es|hast du|hat|ist|sind|geht|laeuft|funktioniert|lohnt|braucht?|kostet|bewert\w*|how|what|where|can|is|does)\b|\b((auf|mit|fuer) welche\w*|wie|woher|was ist|was fuern?|was kann|kann ich|kann man|gibt es|gibts|kostet|weiss wer|weiss jemand|bewert\w*|ich will|ich moechte|haette gern|how (do|can|to)|where)\b/;
const MODW = /\b(henr\w*mod|mod|mods|modd|modpack|modliste|client)\b/, OWN = /\b(henr\w* ?mod|(die|deine|deiner|der|eure|eurer|eigene|eigenen|diese|dieser|the|your) (eigenen? )?modd?)\b/;
const STAFF = /\b(moderator\w*|mod (werden|sein|rang|rechte|rolle|bewerb\w*)|mods? (da|hier|online|on|wach)|mach\w*( du)? mich|kann ich mod haben|wer (ist|sind)( hier| alles)* mods?|(brauch\w*|such\w*)( du| ihr| noch| neue)* mods?|bin (ich )?mod|bist du mod|(wird|werde|werd) (man|ich)? ?mod|(ein|einen|nen|als) mod (bannen?|hier)|(bann\w*|timeout\w*)|mods? (hat|haben) mich)\b|^(warum |wieso )?(hat |ist )?der mod (hat|ist|war|soll|macht|will|mich|ihn|so)\b/;
const GAME = /\b(gta\w*|skyrim|sims|fortnite|valorant|roblox|cs2?|ark|farming|ls\d+|euro truck|among us)\b/;
const NAMES = 'sodium|iris|optifine|litematica|minimap|xaeros?|journeymap|freecam|replay|tweakeroo|feather|jei|rei|zoom|shader|voice ?chat|lithium|essential';
const PLURAL = /\b(welche\w*|was fuer|drin\w*|benutz\w*|nutz\w*|spiel\w*|installiert|andere\w*|noch|hast du|liste|minecraft|alle\w*|laufen|im spiel|sonst)\b/;
const SONST = new RegExp(`\\b(modpack|modliste|(andere\\w*|weitere\\w*) mods?|(${NAMES}) mod|welche[nm]? client)\\b`), MITANDEREN = new RegExp(`\\b(mit|neben|zusammen) (\\w+ )*(mods|${NAMES})\\b|\\b(${NAMES})\\b`);
/** Darf man die Mod behalten, wenn der Sub ausläuft? */
export const BEHALTEN = /^(?!.*\b((geht|funktioniert|klappt|startet|laeuft)( jetzt| mehr| gar| auch| ueberhaupt)* nicht|wie (kuendig\w*|verlaenger\w*|kann ich (\w+ )*(kuendigen|verlaengern))|inventa\w*|items?)\b)(?=.*\b(mod|modd|client|sub|abo|abonnement|henr\w*mod)\b).*\b(behalt\w*|behaelt\w*|fuer immer|dauerhaft|lebenslang|(muss|muessen|musst|brauch\w*) (\w+ )*(jeden|jedes|pro) (monat|mal)|(sub|abo|abonnement) (\w+ )*(auslaeuft|ausgelaufen|ablaeuft|abgelaufen|endet|vorbei|weg|kuendig\w*|verlaenger\w*|aufhoert|zu ende)|(auslaeuft|ablaeuft|endet|kuendig\w*|verlaenger\w*) (\w+ )*(sub|abo)|(kein|nicht mehr) sub mehr|nicht mehr (sub|abonnier\w*|subbe\w*)|weiter\w* (\w+ )*ohne sub|ohne sub (\w+ )*weiter\w*)\b/;
const KIND = [
	['handy', /\b(handy|phone) ?(mode|modus|menue|hintergrund)\b/],
	['behalten', BEHALTEN],
	['rating', /\b(bewert\w*|rating|rate|[01] bis 10|eins bis zehn|wie viele? (punkte|sterne)|wie (gut|geil|toll|krass|cool) ist|(ist|findest|findet) (\w+ )*mod (\w+ )*(gut|geil|cool|toll|krass|nice|empfehl\w*)|empfiehlst|empfehlen)\b/],
	['cheat', /\b(killaura|kill aura|xray|x ray|aimbot|autoclick\w*|auto clicker|triggerbot|fly|flug ?hack|reach)\b/],
	['allowed', /\b(erlaubt|legal|cheat\w*|hack\w*|gebannt|allowed)\b/],
	['safe', /\b(virus|viren|sicher|gefaehrlich|trojaner|malware|safe)\b/],
	['update', /\b(update\w*|aktualisier\w*|neue version)\b/],
	['made', /\b(wer hat|von wem|hast du (\w+ )*(selbst|selber)|selbst (gemacht|programmiert|gecodet)|selber (gemacht|programmiert|gecodet)|gemacht|programmiert|gecodet|entwickelt|who made)\b/],
	['sichtbar', /\b(sehen (\w+ )*(andere|das|die)|(andere|freunde?|jeder|alle) (\w+ )*(sehen|sieht)|siehst? (man|jeder)|sichtbar)\b/],
	['version', /\b(version\w*|1 \d+( \d+)?|fabric|forge|neoforge|quilt|launcher|bedrock|handy|konsole|ps[45]|playstation|xbox|switch|java|lunar|badlion|one client|prism)\b/],
	['server', /\b(server\w*|multiplayer|online|singleplayer|einzelspieler|realms?|hugo\w*|opsucht)\b/],
	['why', /\b(vorteil\w*|lohnt|lohnen|nutzen|bringt|bringen|(warum|wieso|weshalb|wozu) (\w+ )*(kauf\w*|hol\w*|nehmen|haben|brauch\w*|benutz\w*|nutz\w*|installier\w*)|besonder\w*|besser)\b/],
	['price', /\b(kost\w*|kauf\w*|preis|gratis|umsonst|free|euro|teuer|price|buy)\b/],
	['install', /\b(install\w*|einfueg\w*|reinmach\w*|rein machen|ordner|aktivier\w*)\b/],
	['menu', /\b(menue?|oeffn\w*|einstell\w*|welche taste|taste)\b/],
	['fps', /\b(fps|lag\w*|ruckel\w*|performance|langsam|schlechter pc)\b/],
	['get', /\b(bekomm\w*|krieg\w*|hol\w*|download\w*|runterlad\w*|herunterlad\w*|lad\w*|link|key|woher|wo|dran|ran|haben|will|moechte|get)\b/],
	['features', /\b(features?|funktion\w*|modul\w*|drin\w*|enthalten|was gibt\w*|gibt es (da|alles|so)|was (\w+ )*kann|alles)\b/],
	['what', /\b(was (ist|fuern?|sind|macht)|welche|heisst|name|what)\b/],
];
// Wörter, unter denen Leute nach einem Modul fragen. Nur die in EIGEN gehen auch ohne das Wort Mod.
const WORTE = { 'Cosmetics': 'cosmetics?|capes?|fluegel|wings|huete?|pets?|auren|aura', '3D-Modelle': '3d modell?e?|3d figur\\w*|3d skins?|figuren', 'Emotes': 'emotes?|taenze|tanzen', 'Telefon': 'telefon\\w*|anrufen', 'Auktion': 'auktion\\w*', 'Giveaways': 'giveaways?', 'Holo-TV': 'holo ?tv|hologramm?e?', 'Soundboard': 'soundboard', 'Creamy Keys': 'creamy keys?|tastatur ?sounds?', 'Crosshair Studio': 'crosshairs?|fadenkreuz', 'Custom Sky': 'custom sky|himmel', 'Schild-Designs': 'schilde?r?|shields?', 'Leuchtende Rüstung': 'ruestung\\w*', 'Drop Protection': 'drop protection', 'INVSEE+': 'invsee', 'Inventory Save': 'inventory save', 'Totem Pop': 'totems?', 'Clean Hit': 'clean hit', 'Waffen-Tricks': 'waffen ?tricks?', 'Elytra-Spuren': 'elytra\\w*', 'Farbfilter': 'farbfilter', 'Sound Mixer': 'sound mixer|hitsounds?|hit sounds?', 'Hitbox-Farbe': 'hitbox\\w*', 'Schriftart': 'schriftart\\w*|eigene schrift', 'Styles': 'styles?|texturen|texture ?packs?', 'Geld-Rechner': 'geld ?rechner', 'Ladebildschirm': 'ladebildschirm', 'Backgrounds': 'backgrounds?|hintergr\\w*' };
const EIGEN = /\b(holo ?tv|creamy keys?|custom sky|crosshair studio|clean hit|waffen ?tricks|invsee)\b/;
/** Das Modul, nach dem jemand fragt, oder undefined */
export const modul = t => guide().modules.find(m => WORTE[m.name] && new RegExp(`\\b(${WORTE[m.name]})\\b`).test(t));
/** Wo die Mod nicht läuft, falls jemand genau danach fragt: 'Minecraft 1.21.4', 'Bedrock' … sonst '' */
export function geht_nicht(t) {
	const v = [...t.matchAll(/\b1 (\d{1,2})(?: (\d{1,2}))?\b/g)].map(x => '1.' + x[1] + (x[2] ? '.' + x[2] : '')).find(v => v !== '1.21.11' && v !== '1.10' || /version|auf 1 10/.test(t) && v === '1.10');
	if (v && !/\b1 21 11\b/.test(t)) return 'Minecraft ' + v;
	const p = [[/\bbedrock\b/, 'der Bedrock Edition'], [/\b(handy|ipad|tablet)\b/, 'dem Handy'], [/\b(ps[45]|playstation)\b/, 'der PlayStation'], [/\bxbox\b/, 'der Xbox'], [/\bswitch\b/, 'der Switch'], [/\bkonsole\b/, 'der Konsole'], [/\bneoforge\b/, 'NeoForge'], [/\bforge\b/, 'Forge']].find(([r]) => r.test(t));
	return p ? p[1] : '';
}
/** Was will jemand wissen? null = es geht nicht um eine Mod, 'others' = die anderen Mods im Spiel, '' = Frage zur Henriizz Mod, aber keine von den üblichen. */
export function modKind(text, follow = false) {
	const t = norm(text), frage = ASK.test(t);
	if (STAFF.test(t) || GAME.test(t)) return null;
	if (!MODW.test(t) && !(frage && EIGEN.test(t)) && !follow) return null;
	const own = OWN.test(t), viele = /\bmods\b/.test(t);
	if (own && frage && MITANDEREN.test(t)) return 'compat';
	if (!own && SONST.test(t)) return 'others';
	if (!own && viele) return !frage && !/\bwelche mods\b/.test(t) ? null : /\bdeine mods\b/.test(t) && !/\b(drin\w*|benutz\w*|spiel\w*|installiert)\b/.test(t) && KIND.find(([, r]) => r.test(t))?.[0] === 'get' ? 'get' : PLURAL.test(t) ? 'others' : null;
	if (!frage) return !/\b(mod|modd|henr\w*mod)\b/.test(t) ? null : KIND.find(([k, r]) => (k === 'get' || k === 'price') && r.test(t))?.[0] || 'what';
	const k = KIND.find(([, r]) => r.test(t))?.[0];
	if (modul(t) && !['rating', 'cheat', 'allowed', 'sichtbar', 'price'].includes(k)) return 'module';
	return k || (MODW.test(t) ? '' : null);
}
const kurz = m => m.info.replace(/\.$/, '');
/** Die genaue Antwort. H sind die Texte von der Website, der Rest steht hier. '' = weiß der Bot nicht. */
export function modText(k, text, H) {
	const t = norm(text), nein = geht_nicht(t), m = modul(t);
	if (k === 'version' && nein) return `@{user} Nein, auf ${nein} läuft die Henriizz Mod leider nicht. Du brauchst Minecraft Java 1.21.11 mit Fabric, das geht auch im One Client oder Prism.`;
	if (k === 'module' && m) return `@{user} Ja, das ist in der Henriizz Mod drin! ${m.name}: ${kurz(m)}. Dazu kommen noch ${guide().modules.length - 1} andere Module. Als Sub bekommst du sie im Discord: {discord}`;
	return H[k] || {
		rating: '@{user} Von 1 bis 10? Ganz klar eine 10! Ist ja auch meine eigene Mod 😄 Mit {anzahl} Modulen: eigene Styles, Capes, 3D-Figuren, Emotes, Holo-TV und mehr. Hol sie dir als Sub und bewerte sie selbst: {discord}',
		behalten: '@{user} Ja, die Henriizz Mod darfst du behalten, auch wenn dein Sub ausläuft! Einmal Sub machen, Mod und Key holen und weiterspielen: {discord}',
		cheat: '@{user} Nein, so etwas ist in der Henriizz Mod nicht drin. Dafür {anzahl} Module für Aussehen, Effekte, Sounds, Auktionen, Giveaways und mehr.',
		safe: '@{user} Die Henriizz Mod ist meine eigene Mod. Hol sie dir nur über meinen Discord, dann hast du die echte. Gib deinen Key nie weiter: {discord}',
		update: '@{user} Ja, die Mod bekommt immer wieder Updates. Die lädt sie von selbst, du musst danach nur Minecraft neu starten.',
		made: '@{user} Die Henriizz Mod ist meine eigene Mod, die gibt es nur hier bei mir. Als Sub bekommst du sie im Discord: {discord}',
		sichtbar: '@{user} Andere mit der Henriizz Mod sehen deine Cosmetics und Emotes. Wer die Mod nicht hat, sieht dich ganz normal.',
		server: '@{user} Ja, die Mod läuft bei dir im Spiel, damit geht sie im Einzelspieler und auch auf Servern. Ob sie dort erlaubt ist, steht in den Regeln vom Server.',
		why: '@{user} Du hast alles in einer Mod: eigener Look mit Styles, Capes und 3D-Figuren, Emotes zu zweit, Holo-TV, Soundboard, Auktionen, Giveaways und Schutz gegen Wegwerfen. {anzahl} Module, und du schaltest nur an, was du willst. Als Sub ist sie dabei: {discord}',
		install: '@{user} Du brauchst Minecraft Java 1.21.11 mit Fabric. Dann kommen die Henriizz Mod und die Fabric API in den Ordner mods, und im Spiel fügst du deinen Key ein. Die ganze Anleitung bekommst du mit dem Key auf dem Discord: {discord}',
		handy: '@{user} Drück im Spiel die rechte Umschalttaste, dann oben links auf das Zahnrad und schalte dort den Handy-Modus ein. Dann ist das Menü der Mod ein Handy.',
		menu: '@{user} Das Menü der Mod öffnest du im Spiel mit der rechten Umschalttaste. Dort schaltest du jedes Modul einzeln an oder aus.',
		fps: '@{user} Du kannst jedes Modul einzeln an- und ausschalten. Wenn es bei dir ruckelt, lass einfach die Module mit vielen Effekten aus.',
		compat: '@{user} Andere Fabric-Mods für 1.21.11 kannst du normalerweise einfach dazupacken. Gibt es doch mal Probleme, nimm die andere Mod wieder raus.',
	}[k] || '';
}
