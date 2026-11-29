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
def round_volume(y,h,outer,inner=0,res=48,t='energy'):
 # Horizontal voxel strips, merged along adjacent rows when their extents match.
 # True circular cross section with sub-block coordinates; no square planes across the interior.
 step=16/res; runs={}; finished=[]
 for iz in range(res):
  z=(iz+.5)*step-8; bits=[]
  for ix in range(res):
   x=(ix+.5)*step-8; rr=x*x+z*z
   bits.append(inner*inner<=rr<=outer*outer)
  spans=[]; i=0
  while i<res:
   if not bits[i]: i+=1;continue
   a=i
   while i<res and bits[i]:i+=1
   spans.append((a,i))
  for span in list(runs):
   if span not in spans:finished.append((*span,runs.pop(span),iz))
  for span in spans:runs.setdefault(span,iz)
 for span,iz in runs.items():finished.append((*span,iz,res))
 return [cube([round(x*step,4),y,round(z*step,4)],[round(xx*step,4),y+h,round(zz*step,4)],t) for x,xx,z,zz in finished]
def ring(y=7.5,h=1,w=1):
 return round_volume(y,h,8,8-w,48)
def sphere(radius,t='energy',layers=10):
 a=[]; step=2*radius/layers
 for i in range(layers):
  y=8-radius+i*step; middle=y+step/2-8; rr=math.sqrt(max(0,radius*radius-middle*middle))
  a+=round_volume(round(y,4),round(step,4),rr,0,24,t)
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
 # Circular geometry in all ten palettes. Two different ring heights add depth without a filled disc.
 r=ring(7.5,.65,1.1)+round_volume(8.15,.35,7.0,6.65,32,'core')
 model('fx_'+g+'_ring',r,'fx_'+g,'fx_'+g+'_core')
 b=round_volume(0,16,2.1,0,24,'core')+round_volume(0,16,3.3,2.1,32,'energy')
 model('fx_'+g+'_beam',b,'fx_'+g,'fx_'+g+'_core')
 orb=sphere(5.2,'core' if g=='chaos' else 'energy',8)+ring(7.5,.7,1.15)
 if g=='chaos':
  for x,y,z in [(2,11,4),(12,3,10),(12,11,3),(3,3,12)]:orb.append(cube([x,y,z],[x+2,y+3,z+2]))
 model('fx_'+g+'_core',orb,'fx_'+g,'fx_'+g+'_core')
 barrier=ring(0,.8,1)+ring(15.2,.8,1)+ring(7.6,.8,.65)
 for j in range(16):
  theta=j*math.tau/16;x=8+7.05*math.cos(theta);z=8+7.05*math.sin(theta)
  barrier.append(cube([round(x-.33,4),.8,round(z-.33,4)],[round(x+.33,4),15.2,round(z+.33,4)]))
 model('fx_'+g+'_barrier',barrier,'fx_'+g,'fx_'+g+'_core')
 bolt=round_volume(1,11,1.3,0,24,'energy')+round_volume(12,2,2.1,0,24,'core')+round_volume(14,1,1.3,0,24,'energy')+round_volume(15,1,.65,0,24,'energy')+round_volume(1,2,3.4,2.0,32,'energy')
 model('fx_'+g+'_bolt',bolt,'fx_'+g,'fx_'+g+'_core')
texture('fx_lunar_black',(42,9,75),True)
model('fx_lunar_black_beam',round_volume(0,16,2.6,0,24,'core')+round_volume(0,16,3.4,2.6,32,'energy'),'fx_artemis','fx_lunar_black')
model('fx_meteor',sphere(6.9,'core',10)+ring(7.5,1.2,1.25),'fx_chaos','fx_chaos_core')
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
p=root/'pack.mcmeta';d=json.loads(p.read_text());d['pack']['description']='Godshards v0.28.6 | Circular Ability Models';write(p,d)
