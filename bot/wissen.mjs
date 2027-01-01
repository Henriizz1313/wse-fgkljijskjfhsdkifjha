// Gespräch aus der Anleitung, wenn Claude nicht eingerichtet ist oder gerade nicht geht.
import { guide } from './guide.mjs';
import { db } from './store.mjs';

const plain = s => ' ' + s.toLowerCase().replace(/ä/g, 'ae').replace(/ö/g, 'oe').replace(/ü/g, 'ue').replace(/ß/g, 'ss').replace(/[^a-z0-9]+/g, ' ').trim() + ' ';
const kanal = () => `**${db.set.discord.channels.get}**`;
const MENU = 'Das Menü öffnen Sie im Spiel mit der **rechten Umschalttaste**. Der Schalter macht ein Modul an, **Einstellungen** öffnet es.';
const holen = () => `Die Mod bekommen Sie als Sub auf Twitch:\n1. Machen Sie einen Sub.\n2. Gehen Sie hier auf dem Server in den Kanal ${kanal()} und drücken Sie auf **Mod holen**.\n3. Schreiben Sie die Zahl mit **!link** in den Twitch-Chat.\n4. Der Bot schickt Ihnen eine private Nachricht mit Key, Download und Anleitung.\n\nAn welcher Stelle sind Sie gerade?`;
const install = () => 'So kommt die Mod ins Spiel:\n' + guide().install.map((s, i) => `**${i + 1}. ${s.title}**\n${s.text}`).join('\n') + '\n\nBei welchem Schritt hängt es, und welchen Launcher benutzen Sie?';
const DANKE = / (danke\w*|dankeschoen|thx|klappt (jetzt|wieder|nun)|geht (jetzt|wieder)|geloest|hat geklappt|hat geholfen) /;
// Von genau nach allgemein: die erste Zeile, die passt, zählt. true = das kann am Ende nur ein Mensch erledigen
const LIST = [
	[DANKE, () => 'Sehr gern! Wenn alles passt, können Sie oben auf **Ticket schließen** drücken. Sonst fragen Sie einfach weiter.'],
	[/ (gesperrt|falscher? name|namen? (geaendert|gewechselt|aendern|wechseln)|namenswechsel|umbenannt|neuer name) /, () => 'Ein Key gilt nur für einen Minecraft-Namen. Wie hieß Ihr Konto vorher, wie heißt es jetzt, und wann haben Sie den Key bekommen?', true],
	[/ (gewinn (abholen|bekommen|erhalten)|gewonnen|mein(en)? gewinn|preis abholen) /, () => 'Herzlichen Glückwunsch! Was haben Sie gewonnen, wann war das, und wie heißen Sie in Minecraft?', true],
	[/ (bewerb\w*|supporter werden|mod(erator)? werden|team werden) /, () => 'Schön, dass Sie mithelfen möchten! Wie alt sind Sie, wann sind Sie meistens online, welche Erfahrung haben Sie, und warum möchten Sie ins Team?', true],
	[/ (partner\w*|kooperation|zusammenarbeit) /, () => 'Um welchen Server oder Kanal geht es, und wie stellen Sie sich die Partnerschaft vor? Schicken Sie bitte auch den Link dazu.', true],
	[/ (melden|beleidig\w*|gemobbt|scam\w*|betrogen|abgezogen|entbann\w*|gebannt worden|beschwer\w*) /, () => 'Das tut mir leid. Wer war beteiligt, wann und wo ist es passiert, und haben Sie Screenshots davon?', true],
	[/ (keine|nicht|nie) (\w+ )*(nachricht|dm|pn) | (nachricht|dm|pn) (\w+ )*(nicht|keine|nie) /, () => `Dann sind wahrscheinlich Ihre Direktnachrichten aus. Rechtsklick auf den Server, **Datenschutzeinstellungen**, **Direktnachrichten** anmachen. Danach drücken Sie im Kanal ${kanal()} noch mal auf **Mod holen**. Kommt die Nachricht jetzt an?`],
	[/ (key|download|datei) (\w+ )*(verloren|weg|vergessen|nochmal|noch mal|neu) | (verloren|vergessen) (\w+ )*(key|download|datei) /, () => `Drücken Sie im Kanal ${kanal()} noch mal auf **Mod holen**. Dann kommen Key, Download und Anleitung neu. Hat das geklappt?`],
	[/ key (\w+ )*(nicht|falsch|ungueltig|fehler) | (ungueltig|falsch)\w* key /, () => 'Ein Key gilt nur für den Minecraft-Namen, den Sie angegeben haben, und er muss ganz kopiert sein: im Spiel auf **Einfügen**, dann auf **Aktivieren**. Was steht genau da, wenn Sie auf Aktivieren drücken, und mit welchem Minecraft-Namen spielen Sie?'],
	[/ (crash\w*|stuerzt|absturz|abgestuerzt|startet nicht|geht nicht|laedt nicht|funktioniert nicht|klappt nicht|fehler\w*|error|bug|kaputt) /, () => 'Prüfen Sie bitte der Reihe nach:\n1. Minecraft ist genau **Java 1.21.11** mit **Fabric**.\n2. Im Ordner mods liegen die **Henriizz Mod** und die **Fabric API**, jede nur einmal.\n3. Starten Sie einmal ohne andere Mods. Geht es dann, stört eine davon.\n\nWas passiert danach genau, welchen Launcher benutzen Sie, und was steht in der Fehlermeldung?'],
	[/ (update\w*|aktualisier\w*|neue version|neue?ste version) /, () => 'Updates lädt die Mod selbst. Sie starten danach nur Minecraft neu. Welche Version zeigt Ihnen die Mod gerade an?'],
	[/ (erlaubt|legal|cheat\w*|hack\w*|gebannt) /, () => 'Ob die Mod erlaubt ist, entscheidet der Server, auf dem Sie spielen. Schauen Sie dort in die Regeln oder fragen Sie das Team von dem Server. Um welchen Server geht es denn?'],
	[/ (bedrock|handy|konsole|ps4|ps5|xbox|switch|forge|neoforge|welche version|1 (8|1[2-9]|2\d)( \d+)?) /, () => 'Die Mod läuft nur mit **Minecraft Java 1.21.11** und **Fabric**, auch im One Client oder Prism. Auf Bedrock, Handy, Konsole und mit Forge geht sie nicht. Womit spielen Sie?'],
	[/ (install\w*|reinmachen|einfuegen|ordner|launcher|fabric|aktivier\w*|key (rein|eingeben|eintragen)) /, install],
	[/ (kost\w*|kauf\w*|preis|gratis|umsonst|kostenlos) /, () => 'Kaufen kann man die Mod nicht. ' + holen()],
	[/ giveaways? /, () => 'Giveaways laufen hier auf dem Server im Giveaway-Kanal und auf Twitch. Auf Discord drücken Sie auf den Knopf unter dem Giveaway, auf Twitch schreiben Sie das angesagte Wort in den Chat. Was möchten Sie dazu wissen?'],
	[/ (menue|taste|einstellungen) /, () => MENU + ' Was möchten Sie einstellen?'],
	[/ (features?|module?|funktionen) | (was (kann|macht|ist|gibt)) (\w+ )*mod /, () => `Die Henriizz Mod ist die eigene Minecraft-Mod von Henriizz mit ${guide().modules.length} Modulen: ${guide().modules.map(m => m.name).join(', ')}. Zu welchem Modul möchten Sie mehr wissen?`],
	[/ (sub|bekomm\w*|krieg\w*|download\w*|runterlad\w*|herunterlad\w*|link|key) | mod (holen|haben) /, holen],
];
/** Der nächste Satz vom Bot. t ist das Ticket und merkt sich, wo das Gespräch steht. team = ein Mensch muss her. */
export function talkFromGuide(t, text, first) {
	const q = plain(text), hallo = first ? 'Guten Tag! Ich bin der Henriizz-Bot und helfe Ihnen gern.\n\n' : '', say = (s, team = false) => ({ text: (hallo + s).slice(0, 1900), team });
	if (t.want && !DANKE.test(q)) { t.want = false; return say('Vielen Dank, das hilft sehr. Das kann nur jemand aus dem Team für Sie erledigen, deshalb sage ich jetzt Bescheid.', true); }
	const mod = guide().modules.filter(m => q.includes(plain(m.name)) && !/^(auktion|giveaways|nachrichten|telefon|commands|effects)$/i.test(m.name)).sort((a, b) => b.name.length - a.name.length)[0], i = LIST.findIndex(([r]) => r.test(q)), hit = mod?.id || i;
	const broken = mod && i >= 0 && /geht nicht/.test(LIST[i][0].source);
	// Mitten im Gespräch ist ein Satz ohne Frage und ohne neues Problem eine Antwort auf die letzte Rückfrage
	const neu = first || t.hit === undefined || DANKE.test(q) || /\?/.test(text) || / (wie|was|wo|woher|wann|welche\w*|warum|kann|gibt|nicht|kein\w*|nie|verloren|vergessen|gewonnen|bewerb\w*) /.test(q);
	if (hit !== -1 && hit !== t.hit && neu) {
		t.hit = hit; t.lost = 0;
		if (mod) return say(`**${mod.name}:** ${mod.info}\n${mod.steps.map(s => '- ' + s).join('\n')}\n\n${MENU}\n\n${broken ? 'Was genau geht dabei nicht, und was passiert stattdessen?' : 'Klappt es damit, oder hängt es an einer Stelle?'}`);
		t.want = !!LIST[i][2];
		return say(LIST[i][1]());
	}
	if (t.called) return say('Vielen Dank für die Info. Das Team ist schon gerufen und liest hier alles mit. Haben Sie in der Zwischenzeit noch eine andere Frage?');
	t.lost = (t.lost || 0) + 1;
	if (t.lost === 1) return say(first ? 'Könnten Sie mich bitte genau über die Situation aufklären? Worum geht es, was haben Sie gemacht, und was ist dann passiert?' : 'Danke für die Antwort. Könnten Sie mir das bitte noch etwas genauer erklären? Was haben Sie zuletzt gemacht, und was ist dann passiert?');
	if (t.lost === 2) return say('Ich möchte Sie richtig verstehen: Seit wann ist das so, was haben Sie schon versucht, und was wäre für Sie die Lösung? Ein Screenshot hilft auch.');
	t.lost = 0;
	return say('Das kann ich leider wirklich nicht selbst lösen. Ich hole jemanden dazu, der Ihnen weiterhilft.', true);
}
