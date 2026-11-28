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
