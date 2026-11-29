"""Static source consistency checks; not a compilation or a Minecraft test."""
from pathlib import Path
import itertools, re, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
java=root/'src/main/java/dev/godshards'
main=(java/'Godshards.java').read_text(); engine=(java/'AbilityEngine.java').read_text()
gods=[x.strip() for x in re.search(r'enum God \{([^}]+)\}',main).group(1).split(';')[0].split(',')]
assert len(gods)==10 and gods[-2:]==['CRONUS','CHAOS']
standards=re.findall(r'add\(([A-Z]+),"([a-z_]+)",(\d+),"([a-z_]+)",(\d+)\)',engine)
assert [x[0] for x in standards]==gods
assert len({x[i] for x in standards for i in (1,3)})==20
pairs=re.findall(r'h\("([a-z_]+)","[^"]+",(\d+),(\d+)\)',engine)
expected={a.lower()+'_'+b.lower() for a,b in itertools.combinations(gods[:-2],2)}
assert len(pairs)==28 and {x[0] for x in pairs}==expected
config=(root/'src/main/resources/config.yml').read_text()
for name,_,_ in pairs:
    assert re.search(r'    '+name+r':\n      enabled: true\n      cooldown-seconds: 360\n',config),name
assert 'hybrid-default-cooldown-seconds: 360' in config
assert 'Math.min(arrow?8:6' in engine
assert 'Math.min(2,level)' in (java/'Effects.java').read_text()
assert 'boolean active(){return false;}' in (java/'DivineEvents.java').read_text()
version=ET.parse(root/'pom.xml').find('{http://maven.apache.org/POM/4.0.0}version').text
assert 'version: '+version+'\n' in (root/'src/main/resources/plugin.yml').read_text()
print(f'{version}: 10 gods, 20 standard IDs, 28 non-Cronus pairs, six-minute hybrid base cooldowns, version and rule consistency passed.')
import json
pack=root/'resource-pack'
import struct
if pack.is_dir():
    for g in gods:
        name=g.lower()
        model=json.loads((pack/'assets/godshards/models/item'/f'{name}.json').read_text())
        assert model['parent']=='minecraft:item/generated' and 'elements' not in model
        texture=pack/'assets/godshards/textures/item'/f'{name}.png'
        with texture.open('rb') as f:
            head=f.read(24)
        assert head[:8]==b'\x89PNG\r\n\x1a\n'
        width,height=struct.unpack('>II',head[16:24]);assert (width,height)==(128,128*64)
        animation=json.loads(Path(str(texture)+'.mcmeta').read_text())['animation']
        assert all(0<= (frame if isinstance(frame,int) else frame['index']) <64 for frame in animation.get('frames',range(64)))
else:
    print('Separate resource pack not present; texture checks skipped.')
assert 'godshards.admin.give' in main and 'godshards.admin.give:' in (root/'src/main/resources/plugin.yml').read_text()
assert 'selfGiveAllowed' in (java/'ShardMenu.java').read_text()
assert 'GameRule.DO_DAYLIGHT_CYCLE' not in engine and engine.count('GameRule.ADVANCE_TIME')>=3
assert 'godshards.admin.cooldowns:' in (root/'src/main/resources/plugin.yml').read_text()
assert 'resetcooldowns' in main and 'confirmReset' in (java/'ShardMenu.java').read_text()
print('Admin self-grant, cooldown reset and daylight API fix: static checks passed.')
# Flat shard routing and ability model mappings.
if pack.is_dir():
    for i,g in enumerate(gods,1001):
        name=g.lower(); base='dragon_egg' if name=='cronus' else 'amethyst_shard'
        dispatch=json.loads((pack/'assets/minecraft/items'/f'{base}.json').read_text())['model']
        entry=next(e for e in dispatch['entries'] if e['threshold']==i)['model']
        assert entry=={'type':'minecraft:model','model':f'godshards:item/{name}'}
        assert f'case {g} -> {i}' in (java/'ShardModels.java').read_text()
    assert not list((pack/'assets/godshards/models/item').glob('*_3d.json'))
    entries=json.loads((pack/'assets/minecraft/items/amethyst_shard.json').read_text())['model']['entries']
    assert [e['threshold'] for e in entries]==sorted({e['threshold'] for e in entries})
    lookup={e['threshold']:e['model']['model'] for e in entries}
    expected={1200+10*i+j:'fx_'+g.lower()+'_'+kind for i,g in enumerate(gods) for j,kind in enumerate(('ring','beam','core','barrier','bolt'))}
    expected.update({1300:'fx_lunar_black_beam',1301:'fx_meteor'})
    for ident,name in expected.items():
        assert lookup[ident]==f'godshards:item/{name}'
        mesh=json.loads((pack/'assets/godshards/models/item'/f'{name}.json').read_text())
        assert mesh['elements']
        for ref in mesh['textures'].values():
            ns,path=ref.split(':',1); assert (pack/'assets'/ns/'textures'/f'{path}.png').is_file()
        for e in mesh['elements']:
            assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to'])),(name,e)
            assert all(f['texture'][1:] in mesh['textures'] for f in e['faces'].values())
    assert len(expected)==52
    for i,n in enumerate(('menu_altar','menu_offering','menu_ascension'),1101):assert lookup[i]==f'godshards:item/{n}'
    for p in pack.rglob('*.json'):json.loads(p.read_text())
    for p in pack.rglob('*.mcmeta'):json.loads(p.read_text())
else:
    print('Separate resource pack not present; model-file checks skipped.')
assert 'impacts.models.clear()' in engine and 'impacts.models.meteor(top)' in engine
assert 'impacts.models.projectile(key' in engine
assert '1200+god.ordinal()*10+shape' in (java/'AbilityModels.java').read_text()
print('Ability display integration: static checks passed.')
# v0.28.4 source invariants (not a gameplay test).
awakening=(java/'ChaosAwakening.java').read_text(); menu=(java/'ShardMenu.java').read_text()
assert 'static boolean commandLength' in main and 'giveAll(p)' in main
assert 'if(!commandLength(args,2))' in main and 'Godshards.commandLength(a,2)' in awakening
assert 'choices.add("confirm")' not in main
assert 'getStorageContents()' in main and 'if(!resetBackup())' in main
assert 'godshard give all' in menu and 'p.performCommand("godshard reset "+kind);View' not in menu
assert 'chaos.origin' in awakening and 'levitation-height' in awakening and 'cinematicTeleport' in awakening
assert 'EntityPickupItemEvent' in awakening and 'levitation-height: 3.0' in config
print('Immediate admin commands, bulk grant preflight, GUI actions and scripted lift wiring: static checks passed.')

# Duration countdown integration checks (not server execution).
hud=(java/'CooldownHud.java').read_text()
assert 'DurationTimer.fromMillis(f.until()-n)' in engine
assert 'DurationTimer.fromTicks(durationTicks()' in awakening
assert hud.index('plugin.awakening(p)') < hud.index('held.isEmpty()')
assert 'new CooldownHud(this,abilities)::tick,1,5' in main
assert 'ACTIVE " + DurationTimer.format(activeSeconds)' in hud
print('Duration HUD and fusion countdown wiring: static checks passed.')

# v0.28.6 static domain and terrain wiring
phase_match=re.search(r'OLYMPUS_NAMES=\{([^}]+)\}',engine)
assert phase_match and len(re.findall(r'"[^"]+"',phase_match.group(1)))==8
assert 'int stage=OlympusCycle.phase(age)' in engine
assert 'realitySunriseSpent' not in engine
assert 'timeFrozenRemaining(Player p)' in engine and '&&!a.p().equals(p)&&a.end()>n&&valid(a)' in engine
assert 'freezeMove(PlayerMoveEvent e)' in engine and 'freezeAttack(EntityDamageByEntityEvent e)' in engine
assert 'TIME FROZEN' in hud and 'engine.timeFrozenRemaining(p)' in hud
assert 'if(plugin.timeFrozen(p))return;' in awakening
assert 'm.visual()!=null&&m.visual().isValid()' in engine
impact=(java/'ImpactEffects.java').read_text()
assert 'surface-search-depth' in impact and 'report(id+": removed="+count' in impact
assert 'lowerEvent.isCancelled()' in impact
assert 'crater(p,at,id); // Gameplay' in impact
assert 'mergeTerrainDefaults(); key' in main and 'contains(full,true)' in main
assert 'String testTerrain(Player p)' in engine and 'terrainCommand(sender,args)' in main
assert 'last=at;if(!at.getBlock().isPassable())break' in engine
if pack.is_dir():
    for name in gods:
        ring=json.loads((pack/'assets/godshards/models/item'/f'fx_{name.lower()}_ring.json').read_text())['elements']
        assert len(ring)>30
        for element in ring:
            a,b=element['from'],element['to']
            assert not (a[0]<=8<=b[0] and a[2]<=8<=b[2]), name
        assert min(e['from'][0] for e in ring)==0 and max(e['to'][0] for e in ring)==16
print('Eight ultimate phase names, time-freeze hooks, terrain diagnostics and available round-ring checks passed.')

# Food exception must not allow block use or re-enable shard mouse controls.
assert 'e.getItem().getType().isEdible()' in engine
assert 'e.setUseInteractedBlock(Event.Result.DENY);return;' in engine
assert 'plugin.awakening(e.getPlayer())||!e.getItem().getType().isEdible()' in engine
assert '||plugin.timeFrozen(p))return null;' in (java/'ShardControls.java').read_text()
print('Frozen food interaction and consumption: static checks passed.')

# Training dummy and freeze integration (static checks only).
dummy=(java/'TrainingDummy.java').read_text()
assert 'trainingDummy=new TrainingDummy(this,abilities)' in main
assert all('Material.DIAMOND_'+p in dummy for p in ('HELMET','CHESTPLATE','LEGGINGS','BOOTS'))
assert 'Enchantment.PROTECTION,4' in dummy and 'e.getFinalDamage()' in dummy
assert 'frozenKnockback(EntityKnockbackEvent e)' in engine and 'if(immobilized(e.getEntity()))e.setCancelled(true)' in engine
assert 'frozenVelocity(PlayerVelocityEvent e)' in engine and 'if(!immobilized(e))e.setVelocity(v)' in engine
assert 'root(e,m?5:3)' in engine and 'if(root&&five)root(e,2)' in engine
assert 'plugin.abilityForce(q,' in (java/'OmniBlade.java').read_text()
print('Training dummy armor, reporting and freeze knockback wiring: static checks passed.')

# v0.30.4 primordial exemption and tab lifecycle (static checks only)
assert 'if(omniKill&&!g.primordial()){if(!shatterShard(e,g))return;continue;}' in main
assert 'if(g.primordial())throw new IllegalArgumentException' in main
assert 'cronus-rediscovery' not in main and 'retryCronusDiscovery' not in main
assert 'data.set("identities."+g,UUID.randomUUID().toString())' in main
assert 'updateTabName(p)' in main and 'restoreTabName(e.getPlayer())' in main
print('Primordial shatter exemption, ordinary shard identity rotation and tab lifecycle: static checks passed.')
