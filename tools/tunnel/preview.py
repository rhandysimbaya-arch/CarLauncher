import json, sys, numpy as np
from PIL import Image, ImageDraw, ImageFont
FD='/home/claude/CarLauncher/app/src/main/res/font/'
fit=json.load(open('/tmp/tn/fit.json'))
orig=np.asarray(Image.open('/mnt/user-data/uploads/1d297f92-image.png').convert('RGB'))
def col(x0,y0,x1,y1,blue=False):
    c=orig[y0:y1,x0:x1].reshape(-1,3).astype(int)
    m=(c[:,2]>150)&(c[:,0]<140) if blue else c.min(1)>190
    return tuple(int(v) for v in np.median(c[m],0))
C=dict(topclock=col(762,31,922,68),speed=col(804,169,871,232),road=col(728,280,949,304),nav=col(790,321,889,341),day=col(666,88,702,101),
 dateb=col(1273,220,1373,255,True),datew=col(1392,223,1517,250),bigtime=col(1204,279,1536,362),ampm=col(1536,328,1603,359,True),
 temp=col(1294,433,1354,455),city=col(1470,435,1572,453),trip1=col(245,502,361,526),trip2=col(233,542,367,560),gval=col(1547,706,1583,723))
FONT=dict(topclock='michroma',speed='michroma',road='roboto_bold',nav='roboto_medium',day='roboto_medium',dateb='exo_bold_italic',datew='exo_italic',
 bigtime='exo_bold_italic',ampm='exo_bold_italic',temp='roboto_medium',city='roboto_medium',trip1='michroma',trip2='michroma',gval='roboto_medium')
for k in fit: fit[k]['sx']=round(1/fit[k]['w_ratio'],3); fit[k]['color']='%02X%02X%02X'%C[k]; fit[k]['font']=FONT[k]
json.dump(fit,open('/tmp/tn/fit2.json','w'))
SW=dict(topclock=1.3,speed=1.6,trip1=0.9,trip2=0.6)
def text(im,key,s,x=None,align=None,color=None,sx=None):
    sp=fit[key]; f=ImageFont.truetype(FD+sp['font']+'.ttf',sp['size'])
    sw=SW.get(key,0); F=ImageFont.truetype(FD+sp['font']+'.ttf',sp['size']*4)
    sx=sp['sx'] if sx is None else sx
    l,t,r,b=f.getbbox(s,anchor='ls'); w=r-l+8; h=b-t+8
    tmp=Image.new('L',(int(w*4),int(h*4)),0); ImageDraw.Draw(tmp).text(((4-l)*4,(4-t)*4),s,255,font=F,anchor='ls',stroke_width=int(round(sw*2)),stroke_fill=255)
    tmp=tmp.resize((max(1,int(w*sx)),int(h)),Image.LANCZOS)
    x=sp['x'] if x is None else x; al=align or ('c' if key in('topclock','speed','road','nav','day','trip1','trip2','gval') else 'l')
    adv=f.getlength(s)*sx
    x0=x-adv/2 if al=='c' else x
    px=int(round(x0+ (l-4)*sx)); py=int(round(sp['base']+t-4))
    im.paste(Image.new('RGB',tmp.size,color or C[key]),(px,py),tmp)
    return adv
def render(vals,out):
    im=Image.open('/tmp/tn/clean.png').convert('RGB')
    car=Image.open('/home/claude/CarLauncher/app/src/main/res/drawable-nodpi/car_tunnel.png'); car=car.resize((315,int(car.height*315/car.width)),Image.LANCZOS)
    im.paste(car,(680,535),car)
    d=ImageDraw.Draw(im,'RGBA')
    text(im,'topclock',vals['hm']); text(im,'speed',vals['speed']); text(im,'road',vals['road']); text(im,'nav',vals['nav'])
    xs=[684,735,784.5,835,883,929.5,981.5]
    for i,dn in enumerate(['MON','TUE','WED','THU','FRI','SAT','SUN']):
        if i==vals['dow']: d.rounded_rectangle((xs[i]-24.5,84,xs[i]+24.5,105),4,fill=(240,245,252))
        text(im,'day',dn,x=xs[i],color=(10,22,48) if i==vals['dow'] else None)
    # right panel: date + time groups centred like the picture
    f=lambda k,s: ImageFont.truetype(FD+fit[k]['font']+'.ttf',fit[k]['size']).getlength(s)*fit[k]['sx']
    gap=1392-1273-f('dateb','SUN,'); wd=f('dateb',vals['d1'])+gap+f('datew',vals['d2']); x=1395-wd/2
    text(im,'dateb',vals['d1'],x=x); text(im,'datew',vals['d2'],x=x+f('dateb',vals['d1'])+gap)
    gap2=fit['ampm']['x']-1204-f('bigtime','10:22'); wt=f('bigtime',vals['t'])+gap2+f('ampm',vals['ap']); x=1403.5-wt/2
    text(im,'bigtime',vals['t'],x=x); text(im,'ampm',vals['ap'],x=x+f('bigtime',vals['t'])+gap2)
    text(im,'temp',vals['temp']); text(im,'city',vals['city'])
    text(im,'trip1',vals['trip1']); text(im,'trip2',vals['trip2'])
    for cx,v in zip([1300,1433,1565],vals['g']): text(im,'gval',v,x=cx)
    # needle
    import math
    hub=(302,360); a=math.radians(138.5+270*min(vals['kmh'],180)/180); u=(math.cos(a),math.sin(a)); n=(-u[1],u[0])
    def q(r0,r1,hw): return [(hub[0]+u[0]*r+n[0]*s*hw,hub[1]+u[1]*r+n[1]*s*hw) for r,s in((r0,1),(r1,1),(r1,-1),(r0,-1))]
    big=Image.new('RGBA',(1672*4,941*4)); D=ImageDraw.Draw(big)
    S=lambda pts:[(x*4,y*4) for x,y in pts]
    D.polygon(S(q(22,212,9)),fill=(230,20,20)); D.polygon(S(q(25,209,6.5)),fill=(6,6,8)); D.polygon(S(q(118,209,6.5)),fill=(250,250,250))
    D.ellipse((285*4,343*4,319*4,377*4),fill=(26,34,46),outline=(205,210,216),width=10)
    big=big.resize((1672,941),Image.LANCZOS); im.paste(big,(0,0),big)
    im.save(out)
render(dict(hm='10:22',speed='0',road='Unknown road',nav='Navigation',dow=6,d1='SUN,',d2='DEC 14',t='10:22',ap='AM',temp='29°C',city='Koronadal',trip1='00:00',trip2='0.00 Km',g=['13.5 V','87°C','72%'],kmh=0),'/tmp/tn/p_same.png')
render(dict(hm='09:05',speed='62',road='Chapman Ave',nav='300 m',dow=2,d1='WED,',d2='DEC 16',t='9:05',ap='PM',temp='27°C',city='Koronadal',trip1='00:32',trip2='12.40 Km',g=['61%','33°C','23%'],kmh=62),'/tmp/tn/p_live.png')
o=Image.open('/mnt/user-data/uploads/1d297f92-image.png').convert('RGB'); s=Image.open('/tmp/tn/p_same.png')
cmp=Image.new('RGB',(1672,941*2)); cmp.paste(o,(0,0)); cmp.paste(s,(0,941)); cmp.save('/tmp/tn/cmp.png')
