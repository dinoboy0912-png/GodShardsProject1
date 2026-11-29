"""Build the Cronus clock upgrade on top of the complete outward-serpent pack.
Usage: python build_cronus_clock_pack.py input.zip output.zip [preview.png]
Requires Pillow. Existing non-clock assets are copied byte-for-byte.
"""
import io, json, math, sys, zipfile
from PIL import Image, ImageDraw, ImageFilter
N=768; C=N/2; R=365

def xy(angle,r): return (C+math.sin(angle)*r,C-math.cos(angle)*r)
def png(im):
    b=io.BytesIO();im.save(b,format='PNG');return b.getvalue()
def blank():return Image.new('RGBA',(N,N))
def ellipse(d,r,**kw):d.ellipse((C-r,C-r,C+r,C+r),**kw)
# A sparse opaque pattern under a translucent wash preserves some terrain visibility
# even if the client's item pipeline treats low alpha as cutout.
face=blank(); d=ImageDraw.Draw(face)
ellipse(d,R,fill=(8,25,65,85))
for y in range(0,N,3):
    for x in range(0,N,3):
        if (x-C)**2+(y-C)**2<(R-12)**2 and (x//3+y//3)%3==0:
            d.rectangle((x,y,x+1,y+1),fill=(12,31,68,150))
for r,w,col in [(R,4,(145,211,255,255)),(R-7,7,(52,131,255,235)),(R-18,3,(241,207,125,255)),(R-55,4,(77,151,231,220)),(R-62,1,(151,211,255,200))]:
    ellipse(d,r,outline=col,width=w)
for i in range(60):
    a=i*math.tau/60; major=i%5==0
    length=35 if major else 9; width=13 if major else 5
    r=R-25; p=xy(a,r);q=xy(a,r-length)
    d.line((p,q), fill=(255,232,164,255) if major else (211,228,255,230),width=width)
for r,col,w in [(39,(77,151,231,220),2),(28,(255,217,125,255),4),(17,(255,237,178,255),2)]: ellipse(d,r,outline=col,width=w)
# A few broken outer arc details, all contained within the 60-block clock.
for i in range(12):
    a=i*30+4;d.arc((C-R+11,C-R+11,C+R-11,C+R-11),a,a+10,fill=(179,231,255,240),width=3)

def hand(length,width,head):
    im=blank();d=ImageDraw.Draw(im)
    points=[(C-width,C+25),(C+width,C+25),(C+width,C-length+head),(C+width*2.3,C-length+head),(C,C-length),(C-width*2.3,C-length+head),(C-width,C-length+head)]
    d.polygon(points,fill=(184,112,35,255)); inset=[(C-width*.68,C+19),(C+width*.68,C+19),(C+width*.68,C-length+head+4),(C+width*1.78,C-length+head+4),(C,C-length+6),(C-width*1.78,C-length+head+4),(C-width*.68,C-length+head+4)]
    d.polygon(inset,fill=(255,224,135,255));d.line((C,C+12,C,C-length+head+5),fill=(255,246,201,255),width=max(2,int(width*.55)));ellipse(d,13,fill=(255,227,153,255),outline=(153,88,28,255),width=3)
    return im
hour=hand(196,10,41);minute=hand(286,8,50)
assets={};names=['fx_cronus_clock_face','fx_cronus_clock_hour','fx_cronus_clock_minute']
for name,im in zip(names,[face,hour,minute]):
    path='godshards:item/'+name
    model={'gui_light':'front','ambientocclusion':False,'textures':{'particle':path,'clock':path},'elements':[{'from':[0,7.995,0],'to':[16,8.005,16],'shade':False,'faces':{k:{'uv':[0,0,16,16],'texture':'#clock'} for k in ['up','down']}}]}
    assets['assets/godshards/models/item/'+name+'.json']=json.dumps(model,separators=(',',':')).encode()
    assets['assets/godshards/textures/item/'+name+'.png']=png(im)
with zipfile.ZipFile(sys.argv[1]) as src:
    dispatch='assets/minecraft/items/amethyst_shard.json';doc=json.loads(src.read(dispatch)); entries=doc['model']['entries']; assert not any(e['threshold']>=1630 for e in entries)
    for i,name in enumerate(names,1630):entries.append({'threshold':i,'model':{'type':'minecraft:model','model':'godshards:item/'+name}})
    entries.append({'threshold':1633,'model':{'type':'minecraft:model','model':'minecraft:item/amethyst_shard'}})
    assets[dispatch]=json.dumps(doc,separators=(',',':')).encode()
    pack=json.loads(src.read('pack.mcmeta'));pack['pack']['description']='Godshards 0.30.6 | End of Time clock + Outward Serpent';assets['pack.mcmeta']=json.dumps(pack).encode()
    with zipfile.ZipFile(sys.argv[2],'w',compression=zipfile.ZIP_DEFLATED,compresslevel=3) as out:
        for item in src.infolist():
            if item.filename not in assets:out.writestr(item,src.read(item.filename))
        for path,content in assets.items():out.writestr(path,content)
if len(sys.argv)>3:
    # Composited from the shipped textures, not a Minecraft screenshot.
    bg=Image.new('RGBA',(N,N),(35,48,36,255));d=ImageDraw.Draw(bg)
    for y in range(0,N,24):
        for x in range(0,N,24):
            v=(x*13+y*7+x*y)%25;d.rectangle((x,y,x+23,y+23),fill=(38+v,55+v,32+v,255))
    bg.alpha_composite(face);bg.alpha_composite(hour.rotate(-math.degrees(.30),resample=Image.Resampling.BICUBIC));bg.alpha_composite(minute.rotate(-math.degrees(1.25),resample=Image.Resampling.BICUBIC));bg.convert('RGB').save(sys.argv[3])
