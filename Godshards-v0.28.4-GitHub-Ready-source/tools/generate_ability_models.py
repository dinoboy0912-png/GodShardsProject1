from pathlib import Path
import json, math
from PIL import Image
root=Path(__file__).resolve().parents[1]/'resource-pack'
base=root/'assets/godshards'; models=base/'models/item'; tex=base/'textures/item'
gods=['zeus','poseidon','hades','hermes','ares','demeter','apollo','artemis','cronus','chaos']
colors=[(255,206,45),(20,155,245),(35,219,193),(196,235,255),(224,30,46),(76,191,55),(255,171,20),(155,156,245),(224,179,77),(141,32,237)]
kinds=['ring','beam','core','barrier','bolt']
def write(path,obj): path.write_text(json.dumps(obj,indent=2)+'\n')
def cube(a,b,t='energy'):
 return {'from':a,'to':b,'shade':False,'faces':{f:{'uv':[0,0,16,16],'texture':'#'+t} for f in ('north','south','east','west','up','down')}}
def ring(y=7.5,h=1,w=1):
 # Stepped octagon, hollow center. No solid plane across the play area.
 a=[]
 for x,z,xx,zz in [(4,0,12,w),(4,16-w,12,16),(0,4,w,12),(16-w,4,16,12),(2,1,4,2+w),(12,1,14,2+w),(1,2,2+w,4),(14,2,15+w,4),(1,12,2+w,14),(14,12,15+w,14),(2,14,4,15+w),(12,14,14,15+w)]:
  a.append(cube([x,y,z],[xx,y+h,zz]))
 return a
def texture(name,c,dark=False):
 im=Image.new('RGBA',(16,16*16)); px=im.load()
 for f in range(16):
  for y in range(16):
   for x in range(16):
    k=(x+2*y-f)%16; v=.50+.45*(.5+.5*math.cos(k*math.tau/16)); bright=.35 if k in (0,1) and not dark else 0
    px[x,y+f*16]=tuple(min(255,int(a*v+(255-a)*bright)) for a in c)+(255,)
 im.save(tex/(name+'.png'));write(tex/(name+'.png.mcmeta'),{'animation':{'frametime':2,'width':16,'height':16,'interpolate':False}})
def model(name,e,energy,core=None):
 textures={'energy':'godshards:item/'+energy,'particle':'godshards:item/'+energy,'core':'godshards:item/'+(core or energy)}
 write(models/(name+'.json'),{'gui_light':'front','ambientocclusion':False,'textures':textures,'elements':e})
for i,(g,c) in enumerate(zip(gods,colors)):
 texture('fx_'+g,c); texture('fx_'+g+'_core',tuple(max(7,int(v*.18)) for v in c),True)
 # Shape and silhouette vary by god, using real hollow geometry.
 r=ring()
 for j in range(4 if i%2==0 else 8):
  angle=j*math.tau/(4 if i%2==0 else 8);x=8+6*math.cos(angle);z=8+6*math.sin(angle)
  r.append(cube([round(x-.4,3),7,round(z-.4,3)],[round(x+.4,3),9+(i%3)*.4,round(z+.4,3)],'core' if i==9 else 'energy'))
 model('fx_'+g+'_ring',r,'fx_'+g,'fx_'+g+'_core')
 b=[cube([6,0,6],[10,16,10],'core')]
 for x,z in [(4,7),(10,7),(7,4),(7,10)]: b.append(cube([x,0,z],[x+2,16,z+2]))
 model('fx_'+g+'_beam',b,'fx_'+g,'fx_'+g+'_core')
 if g=='chaos':
  orb=[cube([5,5,5],[11,11,11],'core'),cube([4,6,6],[12,10,10],'core'),cube([6,4,6],[10,12,10],'core')]+ring(7,2)
  for x,y,z in [(2,11,4),(12,3,10),(12,11,3),(3,3,12)]:orb.append(cube([x,y,z],[x+2,y+3,z+2]))
 else:
  orb=[cube([5,5,5],[11,11,11]),cube([3,7,7],[13,9,9],'core'),cube([7,3,7],[9,13,9],'core'),cube([7,7,3],[9,9,13],'core')]+ring(7.5,.7)
 model('fx_'+g+'_core',orb,'fx_'+g,'fx_'+g+'_core')
 barrier=ring(0,1)+ring(15,1)
 for x,z in [(1,4),(1,11),(14,4),(14,11),(4,1),(11,1),(4,14),(11,14)]:barrier.append(cube([x,0,z],[x+1,16,z+1]))
 model('fx_'+g+'_barrier',barrier,'fx_'+g,'fx_'+g+'_core')
 bolt=[cube([7,1,7],[9,13,9]),cube([6,11,6],[10,14,10]),cube([7,14,7],[9,16,9]),cube([4,1,7.5],[12,4,8.5]),cube([7.5,1,4],[8.5,4,12])]
 model('fx_'+g+'_bolt',bolt,'fx_'+g,'fx_'+g+'_core')
texture('fx_lunar_black',(42,9,75),True)
model('fx_lunar_black_beam',[cube([5,0,5],[11,16,11],'core'),cube([4,0,7],[5,16,9]),cube([11,0,7],[12,16,9]),cube([7,0,4],[9,16,5]),cube([7,0,11],[9,16,12])],'fx_artemis','fx_lunar_black')
model('fx_meteor',[cube([3,3,3],[13,13,13],'core'),cube([1,5,5],[15,11,11],'core'),cube([5,1,5],[11,15,11],'core'),cube([5,5,1],[11,11,15],'core'),cube([3,7,3],[13,9,13]),cube([7,3,3],[9,13,13])],'fx_chaos','fx_chaos_core')
# Restore flat items, preserve existing GUI mappings. Use exact integer slots with fallback gaps.
for item in ['amethyst_shard','dragon_egg']:
 p=root/'assets/minecraft/items'/f'{item}.json'; data=json.loads(p.read_text()); d=data['model']
 for e in d['entries']:
  if e['model']['type']=='minecraft:select':e['model']=e['model']['cases'][0]['model']
 if item=='amethyst_shard':
  d['entries']=[e for e in d['entries'] if e['threshold']<1200]
  def add(i,n):d['entries'].append({'threshold':i,'model':{'type':'minecraft:model','model':f'godshards:item/{n}'}})
  for i,g in enumerate(gods):
   for j,k in enumerate(kinds):add(1200+10*i+j,'fx_'+g+'_'+k)
   d['entries'].append({'threshold':1200+10*i+5,'model':d['fallback']})
  add(1300,'fx_lunar_black_beam');add(1301,'fx_meteor');d['entries'].append({'threshold':1302,'model':d['fallback']})
 write(p,data)
for p in models.glob('*_3d.json'):p.unlink()
for p in tex.glob('*_edge.png'):p.unlink()
p=root/'pack.mcmeta';d=json.loads(p.read_text());d['pack']['description']='Godshards | Ability Models + Animated Shards';write(p,d)
