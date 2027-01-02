// Gespräch aus der Anleitung, wenn Claude nicht eingerichtet ist oder gerade nicht geht.
import { guide } from './guide.mjs';
import { db } from './store.mjs';
import { BEHALTEN, geht_nicht, norm } from './modfrage.mjs';

const plain = s => ' ' + s.toLowerCase().replace(/\b([01])\s*[-–/]\s*10\b/g, '$1 bis 10').replace(/ä/g, 'ae').replace(/ö/g, 'oe').replace(/ü/g, 'ue').replace(/ß/g, 'ss').replace(/[^a-z0-9]+/g, ' ').trim().replace(/\b(twich|twitsch|twicht|twtich|twitc|twith|tiwtch)\b/g, 'twitch').replace(/\b(besitzer|inhaber|chef|eigentuemer|onwer|ower|owners|henr[iy]+z*|xhenr[iy]+z*|henry)\b/g, 'owner').replace(/\b(acc|account|konto|channel|chanel|kanals|profil|seite)\b/g, 'kanal').replace(/\b(discrod|dc)\b/g, 'discord') + ' ';
const kanal = () => `**${db.set.discord.channels.get}**`;
export const twitch = () => db.twitch.main?.login || db.twitch.channel || 'xhenriizz';
const twitchLink = () => `https://www.twitch.tv/${twitch()}`, ort = (k, sonst) => db.server.ch[k] ? `<#${db.server.ch[k]}>` : sonst;
/** Muster, das nur passt, wenn es nicht um die Mod oder den Key geht */
const ohneMod = r => new RegExp('^(?!.* (mod|key|client) ).*(' + r.source + ')');
const MENU = 'Das Menü öffnen Sie im Spiel mit der **rechten Umschalttaste**. Der Schalter macht ein Modul an, **Einstellungen** öffnet es.';
const holen = () => `Die Mod bekommen Sie als Sub auf Twitch:\n1. Machen Sie einen Sub.\n2. Gehen Sie hier auf dem Server in den Kanal ${kanal()} und drücken Sie auf **Mod holen**.\n3. Schreiben Sie die Zahl mit **!link** in den Twitch-Chat.\n4. Der Bot schickt Ihnen eine private Nachricht mit Key, Download und Anleitung.\n\nAn welcher Stelle sind Sie gerade?`;
const install = () => 'So kommt die Mod ins Spiel:\n' + guide().install.filter(s => !s.extra).map((s, i) => `**${i + 1}. ${s.title}**\n${s.text}`).join('\n') + '\n\nBei welchem Schritt hängt es, und welchen Launcher benutzen Sie?';
const handy = () => guide().install.find(s => s.img === 'i7.png').text;
const GRUPPEN = {
	'Aussehen': ['Styles', 'Cosmetics', '3D-Modelle', 'Emotes', 'Leuchtende Rüstung', 'Schild-Designs', 'Elytra-Spuren', 'Waffen-Tricks', 'Sprint-Nachbild'],
	'Kampf und Effekte': ['Effects', 'Clean Hit', 'Totem Pop', 'Hitbox-Farbe', 'Crosshair Studio', 'Handheld Size'],
	'Handel und Events': ['Auktion', 'Giveaways', 'Geld-Rechner', 'Commands', 'Sub-Alarm'],
	'Mit anderen': ['Telefon', 'Nachrichten', 'Holo-TV'],
	'Items und Inventar': ['Drop Protection', 'Inventory Save', 'INVSEE+', 'Dropped Loot', 'Pickup Animation', 'Dropped Item Scale', 'Block Break'],
	'Sounds': ['Sound Mixer', 'Soundboard', 'Creamy Keys'],
	'Welt und Menüs': ['Custom Sky', 'Arena-Wetter', 'Farbfilter', 'Backgrounds', 'Ladebildschirm', 'Rounded UI', 'Schriftart', 'Wechsel-Animation'],
};
/** Alles, was in der Mod ist, nach Gruppen. Neue Module, die noch in keiner Gruppe stehen, kommen ans Ende. */
export function inhalt() {
	const da = guide().modules.map(m => m.name), drin = Object.values(GRUPPEN).flat(), rest = da.filter(n => !drin.includes(n));
	return [...Object.entries(GRUPPEN).map(([g, l]) => [g, l.filter(n => da.includes(n))]), ['Außerdem', rest]].filter(([, l]) => l.length).map(([g, l]) => `- **${g}:** ${l.join(', ')}`).join('\n');
}
export const VORTEILE = `- **Alles in einer Mod:** Styles, Cosmetics, Emotes, Sounds, Effekte und vieles mehr, statt viele einzelne Mods zu suchen.
- **Ihr eigener Look:** eigener Himmel, eigenes Crosshair, leuchtende Rüstung, Capes, Flügel und 3D-Figuren.
- **Mehr Spaß mit anderen:** Emotes zu zweit, andere Mod-Nutzer im Spiel anrufen und zusammen Videos als Hologramm schauen.
- **Praktisch:** wichtige Items gegen Wegwerfen sperren, Inventar speichern, Preise ausrechnen, Auktionen und Giveaways machen.
- **Einfach:** Sie schalten nur an, was Sie möchten, und Updates lädt die Mod selbst.`;
const DANKE = / (danke\w*|dankeschoen|thx|klappt (jetzt|wieder|nun)|geht (jetzt|wieder)|geloest|hat geklappt|hat geholfen) /;
// Von genau nach allgemein: die erste Zeile, die passt, zählt. true = das kann am Ende nur ein Mensch erledigen
const LIST = [
	[/ (handy|phone) ?(mode|modus|menue|hintergrund) | menue (\w+ )*(als|zum|wie ein) handy /, handy],
	[DANKE, () => 'Sehr gern! Wenn alles passt, können Sie oben auf **Ticket schließen** drücken. Sonst fragen Sie einfach weiter.'],
	[/ (gesperrt|falscher? name|namen? (geaendert|gewechselt|aendern|wechseln)|namenswechsel|umbenannt|neuer name) /, () => 'Ein Key gilt nur für einen Minecraft-Namen. Wie hieß Ihr Konto vorher, wie heißt es jetzt, und wann haben Sie den Key bekommen?', true],
	[/ (gewinn (abholen|bekommen|erhalten)|gewonnen|mein(en)? gewinn|preis abholen) /, () => 'Herzlichen Glückwunsch! Was haben Sie gewonnen, wann war das, und wie heißen Sie in Minecraft?', true],
	[/ (bewerb\w*|supporter werden|mod(erator)? werden|team werden) /, () => 'Schön, dass Sie mithelfen möchten! Wie alt sind Sie, wann sind Sie meistens online, welche Erfahrung haben Sie, und warum möchten Sie ins Team?', true],
	[/ (partner\w*|kooperation|zusammenarbeit) /, () => 'Um welchen Server oder Kanal geht es, und wie stellen Sie sich die Partnerschaft vor? Schicken Sie bitte auch den Link dazu.', true],
	[/ (melden|beleidig\w*|gemobbt|scam\w*|betrogen|abgezogen|entbann\w*|gebannt worden|beschwer\w*) /, () => 'Das tut mir leid. Wer war beteiligt, wann und wo ist es passiert, und haben Sie Screenshots davon?', true],
	[BEHALTEN, () => 'Ja, die Mod dürfen Sie behalten und weiter benutzen, auch wenn Ihr Sub ausläuft. Verlängern müssen Sie den Sub dafür nicht.'],
	[/ (keine|nicht|nie) (\w+ )*(nachricht|dm|pn) | (nachricht|dm|pn) (\w+ )*(nicht|keine|nie) /, () => `Dann sind wahrscheinlich Ihre Direktnachrichten aus. Rechtsklick auf den Server, **Datenschutzeinstellungen**, **Direktnachrichten** anmachen. Danach drücken Sie im Kanal ${kanal()} noch mal auf **Mod holen**. Kommt die Nachricht jetzt an?`],
	[/ (key|download|datei) (\w+ )*(verloren|weg|vergessen|nochmal|noch mal|neu) | (verloren|vergessen) (\w+ )*(key|download|datei) /, () => `Drücken Sie im Kanal ${kanal()} noch mal auf **Mod holen**. Dann kommen Key, Download und Anleitung neu. Hat das geklappt?`],
	[/ key (\w+ )*(nicht|falsch|ungueltig|fehler) | (ungueltig|falsch)\w* key /, () => 'Ein Key gilt nur für den Minecraft-Namen, den Sie angegeben haben, und er muss ganz kopiert sein: im Spiel auf **Einfügen**, dann auf **Aktivieren**. Was steht genau da, wenn Sie auf Aktivieren drücken, und mit welchem Minecraft-Namen spielen Sie?'],
	[/ (crash\w*|stuerzt|absturz|abgestuerzt|startet nicht|geht nicht|laedt nicht|funktioniert nicht|klappt nicht|fehler\w*|error|bug|kaputt) /, () => 'Prüfen Sie bitte der Reihe nach:\n1. Minecraft ist genau **Java 1.21.11** mit **Fabric**.\n2. Im Ordner mods liegen die **Henriizz Mod** und die **Fabric API**, jede nur einmal.\n3. Starten Sie einmal ohne andere Mods. Geht es dann, stört eine davon.\n\nWas passiert danach genau, welchen Launcher benutzen Sie, und was steht in der Fehlermeldung?'],
	[/ (ruckel\w*|lag|laggt?|lags|fps|langsam|haengt) /, () => 'Schalten Sie im Menü der Mod (rechte Umschalttaste) zuerst die Module mit vielen Effekten aus, zum Beispiel Effects, Totem Pop und Arena-Wetter, und dann eins nach dem anderen wieder an. So finden Sie das Modul, an dem es liegt. Wird es damit besser?'],
	[/ (update\w*|aktualisier\w*|neue version|neue?ste version) /, () => 'Updates lädt die Mod selbst. Sie starten danach nur Minecraft neu. Welche Version zeigt Ihnen die Mod gerade an?'],
	[/ (erlaubt|legal|cheat\w*|hack\w*|gebannt) /, () => 'Ob die Mod erlaubt ist, entscheidet der Server, auf dem Sie spielen. Schauen Sie dort in die Regeln oder fragen Sie das Team von dem Server. Um welchen Server geht es denn?'],
	[/ (was|welche\w*|wieviel\w*|wie viel\w*|alles) (\w+ )*(mod|client) (\w+ )*(enthalten|drin|drinnen|dabei|inhalt|beinhaltet|bietet|hat|features?|module?|funktionen) | (was|welche\w*) (\w+ )*(enthalten|drin|drinnen|features?|module?|funktionen|bietet|beinhaltet|enthaelt) (\w+ )*(mod|client) | (inhalt|umfang) (\w+ )*mod |^ (was ist |was ist da |was ist da alles |was ist alles )(enthalten|drin|drinnen|dabei) $/, () => `Das ist alles in der Henriizz Mod, zusammen ${guide().modules.length} Module:\n${inhalt()}\n\nFragen Sie mich gern nach einem Modul, dann erkläre ich es genauer.`],
	[/ (vorteil\w*|nutzen|mehrwert) | (bringt|bringen|nuetzt|hilft) (\w+ )*(mod|client) | (mod|client) (\w+ )*(bringen|bringt|lohnt|lohnen|besonder\w*|wert|besser) | lohnt (\w+ )*(mod|client) | (warum|wieso|weshalb|wozu|wofuer) (\w+ )*(mod|client) (\w+ )*(kauf\w*|hol\w*|nehmen|nutz\w*|benutz\w*|haben|brauch\w*|spielen|installier\w*|runterladen|herunterladen) |^ (und )?(was (wuerde|bringt|wuerd) (es |das )?mir (das |es )?(bringen)?|lohnt (sich|es sich) (das|es)) $/, () => `Das bringt Ihnen die Henriizz Mod:\n${VORTEILE}\n\nKaufen muss man sie nicht extra, Sie bekommen sie als Sub auf Twitch dazu: ${twitchLink()}`],
	[/ (verbind\w*|verknuepf\w*) /, () => `Drücken Sie im Kanal ${kanal()} auf **Mod holen**. Sie bekommen eine Zahl, die Sie mit **!link** in den Twitch-Chat schreiben, zum Beispiel !link 123456. Hier geht es zum Chat: ${twitchLink()}`],
	[ohneMod(/ (wann|uhrzeit|sendezeit\w*|streamplan) (\w+ )*(live|stream\w*|online|on) | (streamplan|sendezeit\w*) /), () => `Sobald Henriizz live ist, kommt eine Meldung in ${ort('twitch', 'den Twitch-Kanal hier auf dem Server')}. Am besten folgen Sie auch auf Twitch, dann verpassen Sie nichts: ${twitchLink()}`],
	[/ clips? /, () => 'Schreiben Sie im Twitch-Chat **!clip** und dahinter einen Titel, zum Beispiel `!clip Bester Sprung`. Das geht, solange der Stream läuft. Der fertige Clip kommt in den Chat und hier in den Kanal **clips**.'],
	[ohneMod(/ (youtube|yt|videos?) /), () => (db.server.yt.id ? `Hier geht es zum YouTube-Kanal: https://www.youtube.com/channel/${db.server.yt.id}\n` : '') + `Neue Videos kommen in ${ort('youtube', 'den YouTube-Kanal hier auf dem Server')}.`],
	[ohneMod(/ (wie (werde|mache|geht|bekomme)|was (kostet|bringt)) (\w+ )*sub /), () => `Gehen Sie auf ${twitchLink()} und drücken Sie dort auf **Abonnieren**. Den Preis zeigt Twitch Ihnen dort an. Als Sub bekommen Sie die Henriizz Mod dazu, die holen Sie sich im Kanal ${kanal()}.`],
	[/ (mit|an) (dem |einem |einen |den |jemand\w* )?(vom |aus dem )?(owner|admin|team|menschen?|moderator|supporter) (\w+ )*(sprechen|reden|schreiben|wenden|quatschen) /, () => 'Alles klar, ich sage jemandem aus dem Team Bescheid.', 'sofort'],
	[ohneMod(/ (twitch|ttv|stream\w*|livestream\w*) | (kanal|link) (\w+ )*owner | owner (\w+ )*(kanal|link) /), () => `Hier geht es zum Twitch-Kanal von Henriizz: ${twitchLink()}`],
	[/ (wie geht es|wie gehts|wie geht s|wie laeuft es|alles gut) /, () => 'Danke, mir geht es gut! Womit kann ich Ihnen helfen?'],
	[/ (discord (link|einladung)|einladung\w*|einladen|freunde? einlad\w*) /, () => db.discord.invite ? `Das ist der Link zu unserem Discord: ${db.discord.invite}` : 'Rechtsklick auf den Server-Namen und dann auf **Leute einladen**, dort bekommen Sie einen Link.'],
	[/ (regeln?|rules) /, () => 'Die Regeln stehen hier auf dem Server im Kanal **regeln**.'],
	[/ (wer ist|wer bist|wer sind|bist du (ein |eine )?(bot|mensch|echt|ki)|roboter) /, () => `Ich bin der Henriizz-Bot und beantworte hier die Tickets. Henriizz streamt auf Twitch und hat die Henriizz Mod gemacht: ${twitchLink()}`],
	[/^ (frage |sonstiges |hilfe )?(hallo|hi|hey|moin|servus|guten (tag|morgen|abend))( \w+)? $/, () => 'Womit kann ich Ihnen helfen?'],
	[/ (bewert\w*|[01] bis 10|eins bis zehn|wie (gut|geil|cool|toll) ist (\w+ )*mod|ist (\w+ )*mod (\w+ )*(gut|geil|cool|toll)|empfehl\w*|empfiehlst) /, () => `Von 1 bis 10? Von mir bekommt sie eine klare 10! Ganz neutral bin ich als Bot von Henriizz natürlich nicht. 😄 Das spricht für sie:\n${VORTEILE}\n\nAm besten probieren Sie sie selbst aus, als Sub auf Twitch ist sie dabei: ${twitchLink()}`],
	[/ (wer hat|von wem) (\w+ )*(mod|client) /, () => 'Die Henriizz Mod ist die eigene Mod von Henriizz, es gibt sie nur hier.'],
	[/ (mit|neben) (\w+ )*(mods|sodium|iris|optifine|litematica|minimap) /, () => 'Andere Fabric-Mods für 1.21.11 können Sie normalerweise einfach dazupacken. Gibt es doch mal Probleme, nehmen Sie die andere Mod wieder raus.'],
	[/ (bedrock|handy|konsole|ps4|ps5|xbox|switch|forge|neoforge|welche[rmn]? (minecraft )?version\w*|1 (8|1[2-9]|2\d)( \d+)?) /, own => (geht_nicht(norm(own)) ? `Nein, auf ${geht_nicht(norm(own))} läuft sie leider nicht. ` : '') + 'Die Mod läuft mit **Minecraft Java 1.21.11** und **Fabric**, auch im One Client oder Prism. Auf Bedrock, Handy, Konsole und mit Forge geht sie nicht.'],
	[/ (install\w*|reinmachen|einfuegen|ordner|launcher|fabric|aktivier\w*|key (rein|eingeben|eintragen)) /, install],
	[/ (kost\w*|kauf\w*|preis|gratis|umsonst|kostenlos) /, () => 'Kaufen kann man die Mod nicht. ' + holen()],
	[/ giveaways? /, () => 'Giveaways laufen hier auf dem Server im Giveaway-Kanal und auf Twitch. Auf Discord drücken Sie auf den Knopf unter dem Giveaway, auf Twitch schreiben Sie das angesagte Wort in den Chat. Was möchten Sie dazu wissen?'],
	[/ (menue|taste|einstellungen) /, () => MENU + ' Was möchten Sie einstellen?'],
	[/ (features?|module?|funktionen) | (was (kann|macht|ist|gibt)) (\w+ )*mod /, () => `Die Henriizz Mod ist die eigene Minecraft-Mod von Henriizz mit ${guide().modules.length} Modulen:\n${inhalt()}\n\nFragen Sie mich gern nach einem Modul, dann erkläre ich es genauer.`],
	[/ (sub|bekomm\w*|krieg\w*|download\w*|runterlad\w*|herunterlad\w*|link|key) | mod (holen|haben) /, holen],
];
/** Ist das Thema durch? 'bitte' = will das Ticket zu haben, 'zu' = klar fertig, 'frage' = wahrscheinlich, null = nein. asked = der Bot hat gerade gefragt, ob er schließen darf. */
export function endState(text, asked) {
	const q = plain(text), kurz = q.trim().split(' ').length <= 9;
	if (/ (nein|ne|nee|noch nicht|nicht|kein\w*|warte\w*|moment|stopp?|aber|doch|noch (was|eine|ein)|immer noch) /.test(q.replace(/ (kein problem|nichts mehr|keine fragen mehr|brauche nichts) /g, ' '))) return null;
	if (/ (ticket|es|das) (\w+ )*(schliessen|zumachen|dicht machen|geschlossen werden|zu machen) | (schliess|schliesse|close) (\w+ )*(ticket|es|das) | ticket (kann )?zu /.test(q) && kurz) return 'bitte';
	if (asked && kurz && !/\?/.test(text) && / (ja|jo|joa|jap|jup|jaa+|yes|klar|ok|okay|oke|passt|gerne?|kannst|koennen|koennt|mach\w*|sicher|danke\w*|dankeschoen|erledigt|fertig) /.test(q)) return 'bitte';
	if (/\?/.test(text) || !kurz || (ANFANG.test(q) && !/^ (hat|ist) (\w+ )*(erledigt|geklaert|geklappt|geholfen) /.test(q))) return null;
	const danke = / (danke\w*|dankeschoen|vielen dank|thx|thanks|merci) /.test(q), fertig = / (passt|klappt|geklappt|geht (jetzt|wieder)|funktioniert|laeuft (jetzt|wieder)|geholfen|erledigt|geklaert|geloest|alles (klar|gut)|super|perfekt|top|wars|war s|war alles|keine fragen mehr|nichts mehr) /.test(q);
	return danke && fertig || / (hat sich erledigt|alles (erledigt|geklaert)|das wars|das war s|das war alles|keine fragen mehr) /.test(q) ? 'zu' : danke || fertig ? 'frage' : null;
}
const FRAGE = / (wie|was|wo|woher|wohin|wann|welche\w*|wer|warum|wieso|kann|kannst|koennen|darf|gibt|will|moechte|wuerde|wollte|brauche|suche|zeig|schick\w*|link) /;
const ANFANG = /^ (und |aber |ok |oh )?(wie|was|wo|woher|wohin|wann|welche\w*|wer|warum|wieso|kann|kannst|koennen|darf|gibt|hast|hat|ist|sind) /, DEFEKT = ['crash', 'ruckel', ' key (\\w+ )*(nicht', '(keine|nicht|nie) (\\w+ )*(nachricht'];
const PROBLEM = / (problem\w*|hilfe|help|geht nicht|ging nicht|nicht|kein\w*|nie|komisch|falsch|kaputt|ploetzlich|fehler\w*|weg|schwarz|haengt|passiert) /;
/** Geprüfte Antwort zu einer Frage als Vorlage für die KI, '' wenn es keine gibt */
export function vorlage(text) {
	const q = plain(text); // zwei, falls jemand zwei Sachen auf einmal fragt
	return LIST.filter(([r]) => r !== DANKE && r.test(q)).slice(0, 2).map(e => e[1](text)).join('\n\n');
}
/** Kann das am Ende nur ein Mensch (Gewinn, Namenswechsel, Bewerbung …)? Dann fragt der Bot zuerst alles ab, was das Team braucht. */
export function erstFragen(text) {
	const q = plain(text), e = LIST.find(([r]) => r.test(q));
	return e?.[2] ? { antwort: e[1](text), team: e[2] === 'sofort', grund: '' } : null;
}
/** Der nächste Satz vom Bot. t ist das Ticket und merkt sich, wo das Gespräch steht. team = ein Mensch muss her, null = nichts sagen. */
export function talkFromGuide(t, text, first) {
	// Das Thema vom Ticket hilft beim Verstehen, ist aber nicht Teil der Frage
	const [, topic, body] = first && /^([^\n]*)\n([\s\S]*)$/.exec(text) || [, '', text], own = plain(body), q = plain(topic + ' ' + body);
	const say = (s, team = false) => ({ text: ((first ? 'Guten Tag! ' : '') + s).slice(0, 1900), team });
	if (!first && own.trim().length < 2) return null; // vertippt
	const find = x => { const m = guide().modules.filter(m => x.includes(plain(m.name)) && !/^(auktion|giveaways|nachrichten|telefon|commands|effects)$/i.test(m.name)).sort((a, b) => b.name.length - a.name.length)[0]; return [m, LIST.findIndex(([r]) => r.test(x))]; };
	let [mod, i] = find(own);
	if (!mod && i < 0) [mod, i] = find(q);
	const klar = /\?/.test(body) || ANFANG.test(own), frage = klar || FRAGE.test(own), panne = PROBLEM.test(own) || PROBLEM.test(plain(topic)), hit = mod?.id || i, neu = hit !== -1 && hit !== t.hit;
	if (t.human && !(frage && hit !== -1)) return null; // jemand vom Team ist da und kümmert sich
	// Der Bot hat etwas abgefragt: eine Aussage ist die Antwort darauf, eine neue Frage ist eine neue Frage
	if (t.want && klar && !neu) return say('Das sagt Ihnen das Team, sobald es Ihre Angaben hat. Schreiben Sie sie bitte einfach hier rein.');
	if (t.want && !(neu && klar) && !DANKE.test(own)) { t.want = false; return say('Vielen Dank, das hilft sehr. Das kann nur jemand aus dem Team für Sie erledigen, deshalb sage ich jetzt Bescheid.', true); }
	const kleinkram = neu && t.panne && !frage && !PROBLEM.test(own) && !DANKE.test(own); // „fabric ist drauf“ gehört noch zum Problem
	if ((neu && !kleinkram) || (hit !== -1 && frage && !t.panne)) { // noch mal dieselbe Frage: noch mal dieselbe Antwort
		t.hit = hit; t.lost = 0;
		const kaputt = / (geht|ging|klappt|funktioniert|laeuft) (\w+ )*nicht | (kaputt|fehler\w*|problem\w*|bug) /.test(own);
		t.panne = mod ? kaputt : DEFEKT.some(x => LIST[i][0].source.includes(x));
		if (mod) return say(`**${mod.name}:** ${mod.info}\n${mod.steps.map(s => '- ' + s).join('\n')}\n\n${MENU}${kaputt ? '\n\nWas genau geht dabei nicht, und was passiert stattdessen?' : ''}`);
		t.want = LIST[i][2] === true;
		return say(LIST[i][1](body), LIST[i][2] === 'sofort');
	}
	if (t.called) { if (t.gesagt) return null; t.gesagt = true; return say('Dazu habe ich leider keine Antwort, das Team ist aber schon gerufen und liest hier mit. Bei anderen Fragen helfe ich gern weiter.'); }
	t.lost = (t.lost || 0) + 1;
	t.wo ||= / (1 \d+ \d+|launcher|one client|prism|fabric|lunar|badlion) /.test(own);
	if (t.panne || (panne && !klar)) { // ein echtes Problem: gezielt nachfragen
		t.panne = true;
		if (t.lost === 1) return say(first ? 'Könnten Sie mich bitte genau über die Situation aufklären? Was haben Sie gemacht, und was ist dann passiert?' : 'Danke. Was haben Sie zuletzt gemacht, und was ist dann genau passiert?');
		if (t.lost === 2) return say(t.wo ? 'Danke, das hilft mir weiter. Steht irgendwo eine Fehlermeldung, und passiert es auch, wenn nur die Henriizz Mod und die Fabric API im Ordner sind?' : 'Danke, das hilft mir weiter. Welche Minecraft-Version und welchen Launcher benutzen Sie, und steht irgendwo eine Fehlermeldung?');
	} else if (t.lost === 1) return say(own.trim().split(' ').length < 2 ? 'Womit kann ich Ihnen helfen?' : 'Das habe ich leider nicht verstanden. Können Sie es bitte mit anderen Worten sagen?');
	t.lost = 0;
	return say('Das kann ich Ihnen leider nicht beantworten. Ich frage jemanden aus dem Team, der hilft Ihnen hier weiter.', true);
}
