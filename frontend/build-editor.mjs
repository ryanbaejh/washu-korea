import { build } from 'esbuild';
import { readFile, writeFile } from 'node:fs/promises';

await build({ entryPoints: ['frontend/editor-vendor.js'], bundle: true, format: 'esm',
  minify: true, target: ['es2022'], legalComments: 'external',
  outfile: 'src/main/resources/static/js/vendor/tiptap.js' });
const lock = JSON.parse(await readFile('package-lock.json', 'utf8'));
const notices = [];
for (const [path, pkg] of Object.entries(lock.packages)) {
  if (!path || pkg.dev) continue;
  for (const name of ['LICENSE', 'LICENSE.md', 'LICENSE.txt']) {
    try {
      notices.push(`${path} ${pkg.version}\n${await readFile(`${path}/${name}`, 'utf8')}`);
      break;
    } catch (error) { if (error.code !== 'ENOENT') throw error; }
  }
}
await writeFile('src/main/resources/static/js/vendor/THIRD_PARTY_NOTICES.txt', notices.join('\n\n---\n\n'));
