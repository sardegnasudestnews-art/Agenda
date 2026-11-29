import { build } from 'esbuild';
import { mkdirSync, copyFileSync, writeFileSync } from 'node:fs';
mkdirSync('www/fonts', { recursive: true });
await build({ entryPoints: ['src/bridge.js'], bundle: true, minify: true, format: 'iife', outfile: 'www/bridge.js', target: 'chrome90' });
copyFileSync('src/index.html', 'www/index.html');
let css = '';
for (const w of [400, 500, 600, 700]) { copyFileSync(`node_modules/@fontsource/figtree/files/figtree-latin-${w}-normal.woff2`, `www/fonts/figtree-${w}.woff2`); css += `@font-face{font-family:Figtree;font-weight:${w};font-display:swap;src:url(fonts/figtree-${w}.woff2) format('woff2')}\n`; }
for (const w of [500, 600]) { copyFileSync(`node_modules/@fontsource/fraunces/files/fraunces-latin-${w}-normal.woff2`, `www/fonts/fraunces-${w}.woff2`); css += `@font-face{font-family:Fraunces;font-weight:${w};font-display:swap;src:url(fonts/fraunces-${w}.woff2) format('woff2')}\n`; }
writeFileSync('www/fonts.css', css);
console.log('built www');
