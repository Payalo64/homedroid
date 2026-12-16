'use strict';
// Settings → "Keep logs in memory only" (issue #146) in dashboard.html. Loading and saving the
// checkbox is covered in ipcam-dashboard.test.cjs, the API in dashboard-mock.test.cjs, and the
// phone side (buffered log files, Caddy and sshd changes) in LogStoreCoreTest.kt and friends.
const {test} = require('node:test');
const assert = require('node:assert/strict');
const fs = require('node:fs');
const vm = require('node:vm');
const html = fs.readFileSync('app/src/main/assets/dashboard.html', 'utf8');
const script = html.split('<script>')[1].split('</script>')[0];
const section = script.slice(script.indexOf('// ---- Log storage ---'), script.indexOf('// ---- IPCam and settings ---'));

function load(language) {
  const els = {};
  const ctx = vm.createContext({$: sel => els[sel] ||= {textContent: '', lang: '', dir: ''}, moduleConnectionLocale: () => language});
  vm.runInContext(section, ctx);
  return {ctx, els};
}

test('the Settings form has the memory-only logs checkbox, off unless the phone says otherwise', () => {
  const form = html.slice(html.indexOf('<form class="card pad ipcam-stack" id="settingsForm">'), html.indexOf('</form>', html.indexOf('id="settingsForm"')));
  assert.match(form, /<input id="settingsMemoryLogs" type="checkbox"[^>]*aria-describedby="memoryLogsHelp">/);
  assert.match(form, /<span id="memoryLogsLabel">Keep logs in memory only<\/span>/);
  assert.match(form, /id="memoryLogsHelp">[^<]*lost when the server restarts/);
  assert.doesNotMatch(form, /id="settingsMemoryLogs"[^>]*checked/);
  assert.ok(section.length > 0, 'the section marker exists');
});

test('the copy exists in English and Ukrainian with the same keys', () => {
  const copy = vm.runInContext('logStorageCopy', load('en').ctx);
  assert.deepEqual(Object.keys(copy).sort(), ['en', 'uk']);
  const keys = Object.keys(copy.en).sort();
  for (const locale of ['uk']) {
    assert.deepEqual(Object.keys(copy[locale]).sort(), keys, locale);
    for (const k of keys) assert.ok(copy[locale][k] && copy[locale][k] !== copy.en[k], `${locale}.${k}`);
  }
  // The static HTML is the English copy, so a page that fails to run scripts still reads right.
  assert.ok(html.includes(`<span id="memoryLogsLabel">${copy.en.label}</span>`));
  assert.ok(html.includes(`id="memoryLogsHelp">${copy.en.hint}</div>`));
});

test('the label and hint follow the browser language', () => {
  const uk = load('uk');
  assert.equal(uk.els['#memoryLogsLabel'].textContent, 'Зберігати журнали лише в пам’яті');
  assert.equal(uk.els['#memoryLogsHelp'].lang, 'uk');
  assert.equal(uk.els['#memoryLogsHelp'].dir, 'ltr');
  const other = load('fr');
  assert.equal(other.els['#memoryLogsLabel'].textContent, 'Keep logs in memory only');
  assert.equal(other.els['#memoryLogsLabel'].lang, 'en');
});
