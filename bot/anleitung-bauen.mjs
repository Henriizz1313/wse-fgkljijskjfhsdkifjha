// Baut die gezeichneten Installations-Bilder und Anleitung.pdf mit dem installierten Chrome: node bot/anleitung-bauen.mjs
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { execFileSync } from 'node:child_process';
import { pathToFileURL } from 'node:url';
import { HERE } from './store.mjs';

const DIR = path.join(HERE, 'anleitung'), G = JSON.parse(fs.readFileSync(path.join(DIR, 'anleitung.json'), 'utf8'));
const CHROME = process.env.CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe', TMP = fs.mkdtempSync(path.join(os.tmpdir(), 'hz-anl-'));
const chrome = (...a) => execFileSync(CHROME, ['--headless=new', '--disable-gpu', '--no-first-run', '--mute-audio', '--hide-scrollbars', '--user-data-dir=' + path.join(TMP, 'profil'), ...a], { stdio: 'ignore', timeout: 90000 });
const page = (n, html) => { const f = path.join(TMP, n + '.html'); fs.writeFileSync(f, '<!doctype html><meta charset="utf-8">' + html); return pathToFileURL(f).href; };

const css = `<style>*{box-sizing:border-box}body{margin:0;width:854px;height:480px;background:linear-gradient(135deg,#4a2b4f,#1c1028);font:16px "Segoe UI";color:#222;display:grid;place-items:center}
.w{width:640px;background:#fafafa;border-radius:12px;box-shadow:0 20px 50px #0008;overflow:hidden}.t{background:#e8e8ee;padding:10px 16px;font-size:14px}.b{padding:22px}.r{display:flex;align-items:center;gap:14px;margin:12px 0}.r span{width:150px;color:#555}
.i{border:1px solid #bbb;border-radius:6px;padding:8px 12px;flex:1;background:#fff}.p{background:#d94f8a;color:#fff;padding:10px 26px;border-radius:8px;font-weight:600;display:inline-block;outline:4px solid #f9c0d8}
.f{display:flex;gap:12px;align-items:center;padding:10px 12px;border-radius:8px}.f b{width:34px;height:28px;background:#ffcf5a;border-radius:4px}.f.j b{width:28px;height:34px;background:#c7d3e8}.on{background:#fde0ec;outline:2px solid #d94f8a}</style>`;
const win = (t, b) => css + `<div class=w><div class=t>${t}</div><div class=b>${b}</div></div>`;
const row = (a, b) => `<div class=r><span>${a}</span><div class=i>${b}</div></div>`, fold = (n, c = '') => `<div class="f ${c}"><b></b>${n}</div>`;
const DRAW = {
	i1: win('Fabric Installer', row('Minecraft-Version', '1.21.11') + row('Loader-Version', 'die neueste') + row('Ordner', '.minecraft') + '<div style="text-align:right;margin-top:18px"><span class=p>Installieren</span></div>'),
	i2: win('.minecraft', fold('config') + fold('mods', 'on') + fold('resourcepacks') + fold('saves') + fold('screenshots')),
	i3: win('.minecraft › mods', fold('henriizz-mod-….jar', 'j on') + fold('fabric-api-….jar', 'j on') + '<p style="color:#666;margin:26px 12px 8px">Genau diese beiden Dateien, nicht entpackt.</p>'),
	i4: win('Minecraft Launcher', row('Profil', 'fabric-loader-1.21.11') + '<div style="text-align:center;margin-top:34px"><span class=p style="background:#3c8527;outline-color:#b9e0ab;font-size:22px;padding:14px 70px">SPIELEN</span></div>'),
};
const esc = s => s.replace(/&/g, '&amp;').replace(/</g, '&lt;');
const md = s => esc(s).replace(/\*\*(.+?)\*\*/g, '<b>$1</b>').replace(/`(.+?)`/g, '<code>$1</code>').replace(/\n/g, '<br>');
const img = f => `<img src="${pathToFileURL(path.join(DIR, f)).href}">`;
try {
	for (const [n, x] of Object.entries(DRAW)) chrome('--window-size=854,480', '--screenshot=' + path.join(TMP, n + '.png'), page(n, x));
	for (const n of Object.keys(DRAW)) fs.copyFileSync(path.join(TMP, n + '.png'), path.join(DIR, n + '.png'));
	const html = `<title>Henriizz Mod Anleitung</title><style>@page{size:A4;margin:14mm}body{font:11.5pt/1.5 "Segoe UI";color:#241730;margin:0}h1{font-size:30pt;margin:0;color:#c23f7c}h2{font-size:18pt;margin:0 0 4mm;color:#c23f7c}h3{margin:0 0 1mm;font-size:14pt}section{break-inside:avoid;margin-bottom:9mm}img{width:118mm;border-radius:3mm;display:block;margin-top:3mm}p{margin:0 0 2mm}.s{color:#6d5b77}ol{margin:0;padding-left:6mm}code{background:#f3e6f0;padding:0 1.5mm;border-radius:1mm}.toc{columns:3;padding:0;list-style:none}.neu{break-before:page}</style>
<h1>Henriizz Mod</h1><p class=s>Installation, Key und jedes Modul</p><h2 style="margin-top:8mm">Installieren</h2>${G.install.map((s, i) => `<section><h3>${i + 1}. ${esc(s.title)}</h3><p>${md(s.text)}</p>${img(s.img)}</section>`).join('')}
<h2 class=neu>Alle Module</h2><p>Öffne das Menü mit der <b>rechten Umschalttaste</b>. Mit dem Mausrad siehst du mehr Module, oben rechts kannst du suchen. Der Schalter macht ein Modul an, <b>Einstellungen</b> öffnet es.</p><ul class=toc>${G.modules.map(m => `<li>${esc(m.name)}</li>`).join('')}</ul>
${G.modules.map(m => `<section><h3>${esc(m.name)}</h3><p class=s>${esc(m.info)}</p><ol>${m.steps.map(s => `<li>${md(s)}</li>`).join('')}</ol>${img(m.img)}</section>`).join('')}`;
	chrome('--no-pdf-header-footer', '--print-to-pdf=' + path.join(DIR, 'Anleitung.pdf'), page('pdf', html));
} finally { fs.rmSync(TMP, { recursive: true, force: true, maxRetries: 5, retryDelay: 300 }); }
