// Read the original TypeScript directly using Node 24 type stripping.
// This does not change the original project or its balance.
import { createRun, newMeta, step, choose, maxHp } from '../../pocketarcade_2/src/games/thornveil/logic.ts';
import { writeFileSync, mkdirSync } from 'node:fs';
const out=[];
for (const [diff,map] of [['easy',0],['normal',1],['hard',2]]) {
  const r=createRun(7,diff,map,newMeta());
  for(let tick=1;tick<=36001;tick++) {
    r.hp=maxHp(r); // Controlled fixture keeps the hero alive; no change to damage rules.
    step(r,1/60,(tick%240<120 ? 1 : -1),0);
    while(r.phase==='level') choose(r,0);
    if([600,4500,10800,36001].includes(tick)) {
      const p=`${diff}.${map}.${tick}`;
      for(const k of ['seed','level','xp','kills','coins','nextId','elites','boss']) out.push(`${p}.${k}=${r[k]}`);
      out.push(`${p}.foes=${r.foes.length}`,`${p}.shots=${r.shots.length}`,`${p}.drops=${r.drops.length}`);
      for(const k of ['x','y','t','dmgDealt']) out.push(`${p}.${k}=${r[k]}`);
    }
  }
}
mkdirSync(new URL('../core/src/test/resources/',import.meta.url),{recursive:true});
writeFileSync(new URL('../core/src/test/resources/reference.properties',import.meta.url),out.join('\n')+'\n');
console.log(`Recorded ${out.length} values from original TypeScript.`);
