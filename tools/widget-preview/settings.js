// Concept screens for Settings > Widgets. HTML drawings in the app's colours, holding the real widget previews.
// Usage: node settings.js OUTPUT_DIR   (after run.sh; Roboto woff2 files in build/fonts, else a system font)
const { chromium } = require('playwright'), path = require('path'), fs = require('fs')
const out = path.resolve(process.argv[2] || 'build/sheets'), root = __dirname + '/build/'
const url = p => 'file://' + root + p
const W = { s: 158, m: 330 }
const dyn = (scene, size, style = '2-stride', theme = 'light', more = '') => `<img class=w style="width:${W[size[0]]}px" src="${url(`previews/dynamic/${style}/${scene}--${size}--${theme}--100${more}.png`)}">`
const stat = (scene, size, style = '2-stride', theme = 'light') => `<img class=w style="width:${W[size[0]]}px" src="${url(`previews/static/${style}/${scene}--${size}--${theme}--100.png`)}">`
const thumb = (html, w) => html.replace(/width:\d+px/, `width:${w}px`)
const bar = (t, right = '') => `<header><b class=back>‹</b><h1>${t}</h1>${right}</header>`
const seg = (items, on) => `<div class=seg role=radiogroup>${items.map(i => `<span class="${i === on ? 'on' : ''}">${i === on ? '✓ ' : ''}${i}</span>`).join('')}</div>`
const row = (a, b = '', c = '›') => `<div class=row><div><div class=t>${a}</div>${b ? `<div class=sub>${b}</div>` : ''}</div><div class=end>${c}</div></div>`
const sw = on => `<span class="sw ${on ? 'on' : ''}"><i></i></span>`
const card = (h, body) => `<section>${h ? `<h2>${h}</h2>` : ''}${body}</section>`
const buttons = (ok = true) => `<footer><span class=btn>Cancel</span><span class="btn fill ${ok ? '' : 'off'}">Save</span></footer>`
const chosen = (items, move = true) => items.map(([n, on, note]) => `<div class=row><div class="tick ${on ? 'on' : ''}">${on ? '✓' : ''}</div><div class=grow><div class=t>${n}</div>${note ? `<div class=sub>${note}</div>` : ''}</div>${move && on ? '<div class=mv><span>↑</span><span>↓</span></div>' : ''}</div>`).join('')
const why = t => `<p class=why>${t}</p>`
const size = on => seg(['Small', 'Medium', 'Large'], on)

const settings = bar('Settings') + ['Your profile|Goals, schedule and units', 'Health and connected data|Health Connect access, activity source and weight', 'Reminders|Evening-before preparation for planned runs', 'Appearance and updates|Colours and app updates'].map(x => card('', row(...x.split('|')))).join('') +
  `<div class=hot>${card('', row('Widgets', 'What your Home Screen shows, and how it looks'))}</div>` + card('', row('Data and storage', 'Backup, restore, recording storage and diagnostics'))
const home = bar('Widgets') + `<div class=stage>${dyn('partial', 'medium')}</div>` +
  card('Standard setup', row('Smart · Stride', 'New widgets start like this')) +
  card('On your Home Screen', [['Race countdown', 'Small · Fixed · Stride', stat('race', 'small')], ['Training', 'Small · Rotating every hour · Stride', dyn('strength', 'small')], ['Hybrid training', 'Medium · Smart · Stride', dyn('hybrid', 'medium')], ['Running this week', 'Medium · Fixed · Clear', stat('week-run', 'medium', '1-clear')]]
    .map(([a, b, i]) => `<div class=row><div class=th>${thumb(i, i.includes('330px') ? 92 : 50)}</div><div class=grow><div class=t>${a}</div><div class=sub>${b}</div></div><div class=end>›</div></div>`).join('')) +
  card('', row('Add a widget', 'Your phone asks where to put it', '+') + row('Restore standard settings', '', ''))
const day = `<div class=lab>Try it with</div>${seg(['Today', 'Rest day', 'Race week'], 'Today')}`
const styles = on => `<div class=styles>${[['Stride', '2-stride'], ['Clear', '1-clear'], ['Agenda', '3-agenda']].map(([n, d]) => `<div class="${n === on ? 'on' : ''}">${thumb(stat('hybrid', 'medium', d), 88)}<span>${n === on ? '✓ ' : ''}${n}</span></div>`).join('')}</div>`
const list = [['Today', true, 'Runs, strength and climbing'], ['Next strength session', true], ['Running this week', true], ['Strength this week', true], ['Race countdown', true, 'Main goal: Manchester Half'], ['Bouldering', true], ['Week plan', false]]
const editTop = bar('Hybrid training') + `<div class=stage>${dyn('partial', 'medium')}${why('Showing this because you have more to do today.')}</div>` + size('Medium') + day +
  card('What decides the page', seg(['Fixed', 'Rotating', 'Smart'], 'Smart') + '<p class=sub>Follows your training day. It changes when you finish a session, not on a timer.</p>') + card('Pages', chosen(list)) + buttons()
const editLow = bar('Hybrid training') + card('Style', styles('Stride')) +
  card('Look', '<div class=lab>Colours</div>' + seg(['By sport', 'My app colours'], 'By sport') + '<div class=lab>Light or dark</div>' + seg(['Like phone', 'Light', 'Dark'], 'Like phone') + '<div class=lab>Detail</div>' + seg(['Detailed', 'Simple'], 'Detailed')) +
  card('Changing pages', row('Show arrows', 'A page you choose stays for 2 hours', sw(true)) + row('Keep showing one page', 'Pauses automatic changes', sw(false))) +
  card('Race', row('Main goal', 'Manchester Half · Sun 7 Feb')) + card('', row('Use the standard setup', '', '')) + buttons()
const fixed = bar('Race countdown') + `<div class=stage>${stat('race', 'small')}</div>` + size('Small') + card('What decides the page', seg(['Fixed', 'Rotating', 'Smart'], 'Fixed') + '<p class=sub>Always the one page you choose.</p>') +
  card('Page', ['Today', 'Next run', 'Next strength session', 'Running this week', 'Strength this week', 'Race countdown', 'Bouldering'].map(n => `<div class=row><div class="tick round ${n[0] === 'R' && n[1] === 'a' ? 'on' : ''}"></div><div class=grow><div class=t>${n}</div></div></div>`).join('')) + card('Race', row('Main goal', 'Manchester Half · Sun 7 Feb')) + buttons()
const rotating = bar('Training') + `<div class=stage>${dyn('strength', 'small')}</div>` + size('Small') + card('What decides the page', seg(['Fixed', 'Rotating', 'Smart'], 'Rotating') + '<p class=sub>Goes through your pages in order.</p><div class=lab>Change about every</div>' + seg(['30 min', '1 hour', '2 hours'], '1 hour') + '<p class=sub>Your phone may delay a change to save battery.</p>') +
  card('Pages', chosen([['Next run', true], ['Next strength session', true], ['Running this week', true], ['Strength this week', true], ['Race countdown', true, 'Hidden when you have no race ahead'], ['Bouldering', true], ['Week plan', false, 'Medium and large only']])) + buttons()
const invalid = bar('Training') + `<div class=stage>${stat('intervals', 'small')}</div>` + size('Small') + card('What decides the page', seg(['Fixed', 'Rotating', 'Smart'], 'Rotating')) +
  card('Pages', '<p class=err>⚠ Choose at least two pages, or use Fixed for one.</p>' + chosen([['Next run', true], ['Next strength session', false], ['Running this week', false], ['Race countdown', false], ['Bouldering', false], ['Rest day', false]])) + buttons(false)
const races = bar('Race') + card('Count down to', ['Next race|New Year 10K · Fri 1 Jan', 'Main goal|Manchester Half · Sun 7 Feb', 'One race|Stays with the race you pick'].map((x, i) => { const [a, b] = x.split('|'); return `<div class=row><div class="tick round ${i === 1 ? 'on' : ''}"></div><div class=grow><div class=t>${a}</div><div class=sub>${b}</div></div></div>` }).join('')) +
  card('Your races ahead', [['New Year 10K', 'C · Training race · Fri 1 Jan'], ['Manchester Half', 'A · Main goal · Sun 7 Feb'], ['Great North Eastern Coastal Trail Marathon', 'B · Important · Sat 1 May']].map(x => row(...x, '')).join('') + '<p class=sub>Finished and cancelled races are not listed.</p>') + `<div class=stage>${dyn('race', 'medium')}</div>`
const iphone = bar('Widgets') + `<div class=stage>${dyn('partial', 'medium')}</div>` + card('Your setups', row('Standard', 'Smart · Stride') + row('Race countdown', 'Fixed · Stride') + row('Weekly running', 'Fixed · Clear') + row('New setup', '', '+')) +
  card('Put one on your Home Screen', '<ol><li>Hold an empty part of the Home Screen, then add a Race Day Dreams widget.</li><li>Hold the widget and choose Edit Widget.</li><li>Choose one of your setups.</li></ol><p class=sub>iPhone does not let an app add or change a placed widget. Choosing a setup needs iOS 17; earlier versions use Standard.</p>')

const sheets = {
  'settings-overview.png': ['Settings → Widgets', [['1  Settings', settings], ['2  Widgets', home], ['3  Edit one widget', editTop], ['4  Further down', editLow]]],
  'settings-modes.png': ['Settings → Widgets · modes and choices', [['Fixed', fixed], ['Rotating', rotating], ['Not enough pages: Save is off', invalid], ['Choosing the race', races]]],
  'settings-variants.png': ['Settings → Widgets · dark, large text and iPhone', [['Dark', editTop.replace(/--light--/g, '--dark--'), 'dark'], ['200% text', editTop, 'big'], ['200% text, further down', editLow, 'big'], ['iPhone', iphone]]]
}
const css = `@font-face{font-family:R;font-weight:400;src:url(${url('fonts/roboto-latin-400-normal.woff2')})}@font-face{font-family:R;font-weight:500;src:url(${url('fonts/roboto-latin-500-normal.woff2')})}@font-face{font-family:R;font-weight:700;src:url(${url('fonts/roboto-latin-700-normal.woff2')})}
*{box-sizing:border-box;margin:0}body{font:400 16px/1.35 R,sans-serif;background:#C9D3DF;color:#191C24;padding:24px;width:max-content}h3{font-size:24px}.note{margin:6px 0 20px;font-size:13px}.all{display:flex;gap:28px;align-items:flex-start}.cap{font-weight:500;margin:0 0 8px 6px}
.ph{--bg:#F8F9FF;--c:#F2F3FA;--on:#191C24;--mu:#44474F;--ac:#755600;--co:#FFE1A5;--oc:#161616;--li:#C4C6D0;width:411px;background:var(--bg);color:var(--on);border-radius:32px;padding:20px 16px;display:flex;flex-direction:column;gap:14px}
.dark{--bg:#11131A;--c:#191C24;--on:#E1E2E9;--mu:#C4C6D0;--ac:#F5C768;--co:#584000;--oc:#fff;--li:#44474F}
header{display:flex;align-items:center;gap:14px}h1{font-size:1.5em;font-weight:600}.back{font-size:30px;line-height:1;width:32px;text-align:center}
section{background:var(--c);border-radius:24px;padding:14px 16px;display:flex;flex-direction:column;gap:10px}h2{font-size:1.06em;font-weight:700}.row{display:flex;align-items:center;gap:12px;min-height:48px;justify-content:space-between}.t{font-weight:500}.sub{color:var(--mu);font-size:.875em}.end{font-size:1.4em;color:var(--mu)}.grow{flex:1}
.hot section{outline:3px solid var(--ac)}.stage{display:flex;flex-direction:column;align-items:center;gap:10px;background:#8FA3BC;border-radius:24px;padding:18px 12px}.dark .stage{background:#2C3A50}.w{display:block}.why{background:#fff;color:#191C24;border-radius:14px;padding:6px 12px;font-size:.875em}
.seg{display:flex;flex-wrap:wrap;gap:8px}.seg span{border:1px solid var(--li);border-radius:12px;min-height:48px;padding:0 14px;display:flex;align-items:center;font-weight:500;font-size:.94em}.seg .on{background:var(--co);color:var(--oc);border-color:var(--ac)}.lab{font-weight:500;font-size:.9em}
.tick{width:26px;height:26px;border:2px solid var(--mu);border-radius:7px;display:grid;place-items:center;font-weight:700;flex:none}.tick.on{background:var(--ac);border-color:var(--ac);color:var(--bg)}.round{border-radius:50%}.round.on{background:radial-gradient(var(--ac) 45%,transparent 50%)}
.mv{display:flex}.mv span{width:48px;height:48px;display:grid;place-items:center;font-size:20px}.sw{display:block;width:52px;height:32px;border-radius:16px;border:2px solid var(--mu);padding:5px}.sw i{display:block;width:18px;height:18px;border-radius:50%;background:var(--mu)}.sw.on{background:var(--ac);border-color:var(--ac)}.sw.on i{background:var(--bg);margin-left:20px}
footer{display:flex;gap:12px}.btn{flex:1;min-height:52px;border-radius:26px;border:1px solid var(--li);display:grid;place-items:center;font-weight:500}.fill{background:var(--ac);color:var(--bg);border:0}.off{background:var(--li);color:var(--mu)}.err{font-weight:500;color:#BA1A1A}ol{padding-left:22px;display:grid;gap:8px}
.styles{display:flex;gap:10px;flex-wrap:wrap}.styles div{padding:6px;border-radius:14px;border:2px solid transparent;display:grid;gap:6px;justify-items:center;font-weight:500;font-size:.9em;background:#8FA3BC55}.styles .on{border-color:var(--ac)}.th{width:92px;display:grid;place-items:center}
.big{font-size:32px}.big .tick,.big .mv span{font-size:20px}.big .back{font-size:44px}.big .row{flex-wrap:wrap}.big .grow{flex-basis:55%}`
;(async () => {
  fs.mkdirSync(out, { recursive: true }); fs.mkdirSync(root, { recursive: true })
  const b = await chromium.launch()
  await Promise.all(Object.entries(sheets).map(async ([file, [title, phones]]) => {
    const html = root + file + '.html'
    fs.writeFileSync(html, `<!doctype html><meta charset=utf-8><style>${css}</style><h3>${title}</h3><p class=note>Concept screens drawn in HTML with the app's colours; the widgets inside are the rendered design previews. Not built, not screenshots of the app.</p><div class=all>${phones.map(([c, h, k = '']) => `<div><div class=cap>${c}</div><div class="ph ${k}">${h}</div></div>`).join('')}</div>`)
    const p = await b.newPage({ deviceScaleFactor: 2, viewport: { width: 1840, height: 1000 } })
    await p.goto('file://' + html); await p.evaluate(() => document.fonts.ready)
    const bad = await p.evaluate(() => [...document.images].filter(i => !i.naturalWidth).map(i => i.src).concat([...document.querySelectorAll('.ph *')].filter(e => e.getBoundingClientRect().right > e.closest('.ph').getBoundingClientRect().right).map(e => 'too wide: ' + e.textContent.slice(0, 40))))
    if (bad.length) { console.log(file, bad); process.exitCode = 1 }
    await p.locator('body').screenshot({ path: path.join(out, file) })
  }))
  await b.close()
})()
