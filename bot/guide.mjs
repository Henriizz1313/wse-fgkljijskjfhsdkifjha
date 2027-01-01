// Die Anleitung: Installation und jedes Modul. Bilder liegen in bot/anleitung (gebaut mit bot/anleitung-bauen.mjs).
import fs from 'node:fs';
import path from 'node:path';
import { HERE } from './store.mjs';

const DIR = path.join(HERE, 'anleitung');
export const files = l => l.filter(Boolean).map(n => ({ name: n, data: fs.readFileSync(path.join(DIR, n)) }));
const G = JSON.parse(fs.readFileSync(path.join(DIR, 'anleitung.json'), 'utf8'));
export const guide = () => G;
