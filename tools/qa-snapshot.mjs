// Inject ONLY into the dedicated QA emulator. No release APK debug interface.
import { spawnSync } from 'node:child_process';
import { readFileSync, writeFileSync } from 'node:fs';
const [scenario]=process.argv.slice(2);
if(!['pressure','boss-win','death'].includes(scenario)) throw Error('Choose a QA fixture');
const adb='adb';
const args=['-s','emulator-5556'];
function call(extra,input){ const r=spawnSync(adb,[...args,...extra],{input,maxBuffer:20*1024*1024}); if(r.status!==0) throw Error(r.stderr.toString()); return r.stdout; }
call(['shell','am','force-stop','com.jchua.thornveil']);
const current=spawnSync(adb,[...args,'exec-out','run-as','com.jchua.thornveil','cat','files/journey.bin']);
if(current.status===0) writeFileSync(new URL('../artifacts/pre-fixture.bin',import.meta.url),current.stdout);
const fixture=readFileSync(new URL(`../artifacts/fixtures/${scenario}.bin`,import.meta.url));
// Windows adb stdin treats 0x1a as EOF even with -T. Transport ASCII and decode on-device.
call(['shell','-T',"run-as com.jchua.thornveil sh -c 'base64 -d > files/journey.bin'"],Buffer.from(fixture.toString('base64')+'\n'));
const verified=call(['exec-out','run-as','com.jchua.thornveil','cat','files/journey.bin']);
if(!verified.equals(fixture)) throw Error('Fixture transfer was truncated; refusing to launch');
call(['shell','am','start','-W','-n','com.jchua.thornveil/.AndroidLauncher']);
console.log(`Loaded ${scenario} on dedicated QA emulator; this is a synthetic test state.`);
