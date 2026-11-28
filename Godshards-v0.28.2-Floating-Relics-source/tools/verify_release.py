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
assert 'godshards.admin.give' in main and 'godshards.admin.give:' in (root/'src/main/resources/plugin.yml').read_text()
assert 'selfGiveAllowed' in (java/'ShardMenu.java').read_text()
assert 'GameRule.DO_DAYLIGHT_CYCLE' not in engine and engine.count('GameRule.ADVANCE_TIME')>=3
assert 'godshards.admin.cooldowns:' in (root/'src/main/resources/plugin.yml').read_text()
assert 'resetcooldowns' in main and 'confirmReset' in (java/'ShardMenu.java').read_text()
print('Ten animated models, admin self-grant, cooldown reset and daylight API fix: static checks passed.')
# Floating model and cosmetic ID checks (does not exercise Minecraft's renderer).
for index, name in enumerate([g.lower() for g in gods],1001):
    base='dragon_egg' if name=='cronus' else 'amethyst_shard'
    dispatch=json.loads((pack/'assets/minecraft/items'/f'{base}.json').read_text())['model']
    entry=next(e for e in dispatch['entries'] if e['threshold']==index)['model']
    assert entry['type']=='minecraft:select' and entry['property']=='minecraft:display_context'
    assert entry['cases'][0]['when']==['gui','fixed']
    assert entry['cases'][0]['model']['model']==f'godshards:item/{name}'
    assert entry['fallback']['model']==f'godshards:item/{name}_3d'
    mesh=json.loads((pack/'assets/godshards/models/item'/f'{name}_3d.json').read_text())
    assert 1<=len(mesh['elements'])<=200
    for texture_ref in mesh['textures'].values():
        namespace,path=texture_ref.split(':',1)
        assert (pack/'assets'/namespace/'textures'/f'{path}.png').is_file()
    for e in mesh['elements']:
        assert all(0<=a<b<=16 for a,b in zip(e['from'],e['to']))
        assert all(0<=v<=16 for f in e['faces'].values() for v in f['uv'])
        assert all(f['texture'][1:] in mesh['textures'] for f in e['faces'].values())
    assert f'case {name.upper()} -> {index}' in (java/'ShardModels.java').read_text()
    assert {'firstperson_righthand','firstperson_lefthand','thirdperson_righthand','thirdperson_lefthand','ground'}.issubset(mesh['display'])
entries=json.loads((pack/'assets/minecraft/items/amethyst_shard.json').read_text())['model']['entries']
assert [x['threshold'] for x in entries]==sorted(x['threshold'] for x in entries)
for ident,name in enumerate(('menu_altar','menu_offering','menu_ascension'),1101):
    assert next(e for e in entries if e['threshold']==ident)['model']['model']==f'godshards:item/{name}'
    assert (pack/'assets/godshards/models/item'/f'{name}.json').is_file()
    assert (pack/'assets/godshards/textures/item'/f'{name}.png').is_file()
assert 'ShardModels.apply(meta,g)' in (java/'ShardLore.java').read_text()
assert 'ShardModels.apply(m,g)' in (java/'ShardMenu.java').read_text()
print('10 solid extrusion meshes, display contexts, stable IDs, face/texture references and 3 cosmetic menu models: static checks passed.')
