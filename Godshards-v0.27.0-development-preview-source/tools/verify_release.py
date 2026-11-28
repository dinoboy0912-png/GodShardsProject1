"""Static source consistency checks; not a compilation or a Minecraft test."""
from pathlib import Path
import itertools, re, xml.etree.ElementTree as ET
root=Path(__file__).resolve().parents[1]
java=root/'src/main/java/dev/godshards'
main=(java/'Godshards.java').read_text(); engine=(java/'AbilityEngine.java').read_text()
gods=[x.strip() for x in re.search(r'enum God \{([^}]+)\}',main).group(1).split(',')]
assert len(gods)==9 and gods[-1]=='CRONUS'
standards=re.findall(r'add\(([A-Z]+),"([a-z_]+)",(\d+),"([a-z_]+)",(\d+)\)',engine)
assert [x[0] for x in standards]==gods
assert len({x[i] for x in standards for i in (1,3)})==18
pairs=re.findall(r'h\("([a-z_]+)","[^"]+",(\d+),(\d+)\)',engine)
expected={a.lower()+'_'+b.lower() for a,b in itertools.combinations(gods[:-1],2)}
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
print(f'{version}: 9 gods, 18 standard IDs, 28 non-Cronus pairs, six-minute hybrid base cooldowns, version and rule consistency passed.')
