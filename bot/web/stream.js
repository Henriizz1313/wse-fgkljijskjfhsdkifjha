'use strict';
// Seite „Stream“: Start-Bild, Pausen-Bild, letzter Sub und die Tafeln für unter den Stream
const Stream = (() => {
	const kleine = new Set();
	let laeuft = false;
	/** Alle kleinen Vorschauen laufen über eine Grafik-Ausgabe, nur was man gerade sieht wird gerechnet. */
	function loop() {
		laeuft = kleine.size > 0;
		if (!laeuft) return;
		const t = 20 + performance.now() / 1000;
		for (const c of kleine) {
			if (!c.isConnected) { if (c.da) kleine.delete(c); continue; }
			c.da = true;
			const r = c.getBoundingClientRect();
			if (r.bottom > 0 && r.top < innerHeight && r.width) Bilder.malen(c.getContext('2d'), c.bild, t);
		}
		setTimeout(() => requestAnimationFrame(loop), 30);
	}
	function mini(k, w = 320) {
		const c = h('canvas', { width: w, height: w * 9 / 16 });
		c.bild = k; kleine.add(c);
		if (!laeuft) { laeuft = true; requestAnimationFrame(loop); }
		return c;
	}
	/** Alle Designs zum Anklicken, dazu die eigenen Bilder und Videos. */
	function wahl(pfad, eigene, danach) {
		const box = h('div.bilder', { role: 'group' });
		const knopf = (k, name, el) => h('button.bildwahl', { type: 'button', ariaPressed: get(pfad) === k, onclick: async e => { for (const b of box.children) b.ariaPressed = b === e.currentTarget; await set(pfad, k); danach?.(); } }, el, h('span', null, name));
		const datei = f => { const u = '/eigene/' + encodeURIComponent(f); return /\.(mp4|webm)$/i.test(f) ? h('video', { src: u, muted: true, loop: true, autoplay: true }) : h('img', { src: u, alt: '' }); };
		const bau = () => box.replaceChildren(...Object.entries(Bilder.namen).map(([k, n]) => knopf(k, n, mini(k))), ...(eigene ? S.dateien.map(f => knopf('eigen:' + f, f, datei(f))) : []));
		let alt = null;
		on(() => { const k = JSON.stringify(S.dateien); if (k !== alt) { alt = k; bau(); } });
		return box;
	}
	const vorschau = u => h('div.vorschau', null, h('iframe', { src: u + '?klein', title: 'Vorschau' }));
	async function hoch(l) {
		for (const f of l) {
			toast(f.name + ' wird gespeichert ...');
			const r = await fetch('/api/datei?name=' + encodeURIComponent(f.name), { method: 'POST', headers: { 'X-Bot': '1' }, body: f }).catch(() => null), j = await r?.json().catch(() => ({}));
			if (!r?.ok) return toast(j?.error || 'Das hat nicht geklappt', true);
		}
		toast('Gespeichert'); pull();
	}
	const dateien = () => {
		const i = h('input', { type: 'file', multiple: true, accept: '.png,.jpg,.jpeg,.webp,.gif,.mp4,.webm', hidden: true, onchange: e => hoch([...e.target.files]) });
		const ziel = h('div.ablage', { ondragover: e => { e.preventDefault(); ziel.classList.add('an'); }, ondragleave: () => ziel.classList.remove('an'), ondrop: e => { e.preventDefault(); ziel.classList.remove('an'); hoch([...e.dataTransfer.files]); } }, h('p', null, 'Zieh Bilder oder Videos hier rein.'), button('Datei aussuchen', () => i.click()), i);
		return [ziel, fillIn(h('div'), () => S.dateien.map(f => h('div.line', null, h('span.grow', null, f), button('Löschen', () => confirm(f + ' wirklich löschen?') && act({ act: 'dateiWeg', name: f }, 'Gelöscht', true), '.mini'))))];
	};

	// ---- Tafeln
	const TAFELN = { mod: ['MEINE MOD', 'So bekommst du sie'], discord: ['DISCORD', 'Komm in die Community'], ich: ['ÜBER MICH', 'Wer ist Henriizz?'], regeln: ['REGELN', 'Bitte kurz lesen'] };
	/** Zeichnet eine Tafel. Twitch zeigt sie 320 Punkte breit, doppelt so groß bleibt sie scharf. */
	function tafel(c, k) {
		const x = c.getContext('2d'), W = c.width = 640, H = c.height = 200, b = get('szenen.tafeln.bild'), [l, m, d] = Bilder.ton(b), g = document.createElement('canvas'), [t, u] = TAFELN[k];
		g.width = 640; g.height = 360;
		Bilder.malen(g.getContext('2d'), b, 24 + Object.keys(TAFELN).indexOf(k) * 7);
		x.save(); x.beginPath(); x.roundRect(0, 0, W, H, 26); x.clip();
		x.drawImage(g, 0, -80); x.fillStyle = '#0006'; x.fillRect(0, 0, W, H);
		x.textAlign = 'center'; x.font = '84px "Franklin Gothic Heavy","Arial Black",Impact,sans-serif';
		const v = x.createLinearGradient(0, 38, 0, 112); [[0, l], [.45, m], [.55, d], [1, l]].forEach(a => v.addColorStop(...a));
		x.shadowColor = d; x.shadowBlur = 26; x.fillStyle = v; x.fillText(t, W / 2, 106, W - 50);
		x.shadowColor = '#000'; x.shadowBlur = 6; x.fillText(t, W / 2, 106, W - 50);
		x.font = '600 32px "Segoe UI",sans-serif'; x.fillStyle = '#fff'; x.shadowBlur = 8; x.fillText(u, W / 2, 158, W - 50);
		x.restore();
		x.strokeStyle = m; x.lineWidth = 5; x.beginPath(); x.roundRect(3, 3, W - 6, H - 6, 24); x.stroke();
	}
	const laden = (c, n) => c.toBlob(b => { const a = h('a', { href: URL.createObjectURL(b), download: n }); a.click(); setTimeout(() => URL.revokeObjectURL(a.href), 5000); });
	function tafeln() {
		const cs = Object.keys(TAFELN).map(k => [k, h('canvas.tafel')]), malen = () => cs.forEach(([k, c]) => tafel(c, k));
		malen();
		const mitLink = t => t.replace('{discord}', S.discord.invite || '').trim();
		return card('Tafeln für unter deinen Stream', h('p.soft', null, 'Such dir ein Design aus. Dann lädst du die Bilder herunter und fügst sie auf Twitch ein.'), wahl('szenen.tafeln.bild', false, malen),
			h('div.two', { style: 'margin-top:20px' }, cs.map(([k, c]) => h('div', null, c, area('Text darunter', 'szenen.tafeln.' + k), h('div.row', null, button('Bild herunterladen', () => laden(c, 'tafel-' + k + '.png'), '.main'), button('Text kopieren', () => copy(mitLink(get('szenen.tafeln.' + k)), 'Text kopiert')))))),
			h('div', { style: 'margin-top:20px' }, how(['Öffne ', ext('https://www.twitch.tv/' + S.twitch.channel + '/about', 'deine Kanal-Seite'), ' und schalt „Panels bearbeiten“ an.'], 'Drück auf das Plus und dann auf „Text- oder Bild-Panel hinzufügen“.', 'Lade das Bild hoch und füg den Text ein. Bei Discord kommt der Link auch in das Feld für den Bild-Link.')));
	}

	function seite() {
		const zeigt = f => fillIn(h('div'), f), rest = () => S.szene?.left;
		const stand = h('p.warn', { role: 'status', style: 'margin:0' });
		let ende = null;
		const holen = async () => { try { const d = await (await fetch('/api/szene')).json(); ende = d.left === null ? null : Date.now() + d.left; } catch { } };
		const cd = (how, t) => button(t, async () => { await act({ act: 'countdown', how }, '', true); await holen(); }, how === 'los' ? '.main' : '');
		holen();
		let n = 0;
		on(() => { if (++n % 3 === 0) holen(); const l = ende === null ? null : ende - Date.now(); stand.textContent = l === null ? 'Der Countdown steht.' : l > 0 ? 'Noch ' + time(l) : 'Der Countdown ist fertig.'; });
		const pw = h('div'), pz = () => pw.replaceChildren(...[get('szenen.pause.was') === 'clips' && label('Reihenfolge', choose({ zufall: 'Gemischt', beliebt: 'Die beliebtesten zuerst', neu: 'Die neuesten zuerst' }, get('szenen.pause.folge'), v => set('szenen.pause.folge', v))), get('szenen.pause.was') === 'youtube' && h('div', null, label('YouTube-Link', yl), yh)].filter(Boolean));
		const yh = h('p.soft.small', { role: 'status', style: 'margin:6px 0 0' });
		const yt = async () => { const z = get('szenen.pause.yt'); yh.textContent = 'Kopier den Link von einem Video oder einer Playlist und füg ihn hier ein.'; if (z) try { const d = await (await fetch('/api/szene')).json(); yh.textContent = d.yt ? 'Der Link passt. Das Video läuft in Dauerschleife. Geht es mal nicht, laufen deine Clips.' : 'Das ist kein YouTube-Link. Kopier ihn am besten oben aus der Adresszeile.'; } catch { } };
		const yl = h('input', { placeholder: 'https://www.youtube.com/watch?v=...', maxLength: 300, value: get('szenen.pause.yt'), spellcheck: false, oninput: e => { clearTimeout(yl.t); yl.t = setTimeout(() => set('szenen.pause.yt', e.target.value.trim()).then(yt), 400); } });
		yt();
		pz();
		const ls = h('input', { placeholder: 'Name', maxLength: 25 });
		return [
			...head('Stream', 'Start-Bild, Pausen-Bild, letzter Sub und die Tafeln unter deinem Stream. Was du hier anklickst, ändert sich in OBS sofort.'),
			card('Start-Bild', h('div.two', null, vorschau('/start.html'), h('div', null,
				text('Überschrift', 'szenen.start.titel'), text('Wenn die Zeit um ist', 'szenen.start.ende'), label('Countdown in Minuten', num('szenen.start.min', 1, 180)),
				h('div.row', null, sw('Startet von selbst, wenn du die Szene öffnest', 'szenen.start.auto')), h('div.row', null, sw('Letzten Sub und Follower zeigen', 'szenen.start.letzte')),
				h('div.row', { style: 'margin-top:12px' }, cd('los', 'Countdown starten'), cd('plus', '+1 Minute'), cd('stopp', 'Stopp')), stand)), h('h2', { style: 'margin-top:22px' }, 'Hintergrund'), wahl('szenen.start.bild', true)),
			card('Pausen-Bild', h('div.two', null, vorschau('/pause.html'), h('div', null,
				text('Überschrift', 'szenen.pause.titel'), label('Was soll laufen?', choose({ clips: 'Alle meine Twitch-Clips', youtube: 'Ein YouTube-Video', eigene: 'Meine eigenen Bilder und Videos', bild: 'Nur das bewegte Bild' }, get('szenen.pause.was'), v => set('szenen.pause.was', v).then(pz))), pw,
				h('div.row', null, sw('Mit Ton', 'szenen.pause.ton')), h('div.row', null, sw('Letzten Sub und Follower zeigen', 'szenen.pause.letzte')))), h('h2', { style: 'margin-top:22px' }, 'Hintergrund'), wahl('szenen.pause.bild', true)),
			card('Eigene Bilder und Videos', h('p.soft', null, 'Die kannst du als Hintergrund nehmen oder in der Pause abspielen. Sie bleiben auf deinem PC.'), dateien()),
			card('Letzter Sub und letzter Follower', h('p.soft', null, 'Der Follower kommt von Twitch. Subs merkt sich der Bot, sobald einer kommt. Den jetzigen kannst du eintragen.'),
				h('form.row', { onsubmit: e => { e.preventDefault(); if (ls.value.trim()) act({ act: 'letzterSub', name: ls.value }, 'Gespeichert', true).then(j => { if (j) ls.value = ''; }); } }, h('div.grow', null, ls), h('button', null, 'Als letzten Sub eintragen')),
				h('div.zeile', null, h('iframe', { src: '/letzte.html', title: 'Vorschau' })), label('Farbe', choose(Bilder.namen, get('szenen.letzte.bild'), v => set('szenen.letzte.bild', v)))),
			tafeln(),
			card('Adressen für OBS', h('p.soft', null, 'Für die Quelle „Browser“, 1920 mal 1080.'), ...[['Start-Bild', 'start'], ['Pausen-Bild', 'pause'], ['Letzter Sub', 'letzte']].map(([t, f]) => h('div.line', null, h('span.grow', null, t), h('a.btn.mini', { href: `/${f}.html`, target: '_blank' }, 'Ansehen'), button('Adresse kopieren', () => copy(location.origin + `/${f}.html`, 'Adresse kopiert'), '.mini')))),
		];
	}
	return { seite };
})();
