import math, json
from PIL import Image, ImageDraw, ImageFont
exec(open('/tmp/tn/preview.py').read().split("def render(")[0])   # text(), fit, C
FD='/home/claude/CarLauncher/app/src/main/res/font/'
MI=ImageFont.truetype('/tmp/fonts/mi.ttf',40)
HUB=(302,360); CC=(291.25,356.1,212.5)
def num_pos(v):
    a=math.radians(138.5+1.5*v); u=(math.cos(a),math.sin(a))
    dx,dy=HUB[0]-CC[0],HUB[1]-CC[1]; b=dx*u[0]+dy*u[1]; c=dx*dx+dy*dy-CC[2]**2
    t=-b+math.sqrt(b*b-c); x,y=HUB[0]+t*u[0],HUB[1]+t*u[1]
    return x,y,math.degrees(math.atan2(y-CC[1],x-CC[0]))
def rtext(big,s,x,y,size,rot,font,color,skew=0.0,S=4):
    f=ImageFont.truetype(font,size*S); l,t,r,b=f.getbbox(s,anchor='mm'); w,h=r-l+20*S,b-t+20*S
    tmp=Image.new('L',(int(w),int(h)),0); ImageDraw.Draw(tmp).text((w/2,h/2),s,255,font=f,anchor='mm')
    if skew: tmp=tmp.transform(tmp.size,Image.AFFINE,(1,skew,-skew*h/2,0,1,0),Image.BICUBIC)
    tmp=tmp.rotate(-rot,Image.BICUBIC,expand=True)
    big.paste(Image.new('RGBA',tmp.size,color+(255,)),(int(x*S-tmp.width/2),int(y*S-tmp.height/2)),tmp)
def icon(big,code,x,y,size,color,S=4):
    rtext(big,code,x,y,size,0,'/tmp/fonts/mi.ttf',color,S=S)
def render2(v,out):
    im=Image.open('/tmp/tn/clean.png').convert('RGB')
    car=Image.open('/home/claude/CarLauncher/app/src/main/res/drawable-nodpi/car_tunnel.png').resize((315,180),Image.LANCZOS); im.paste(car,(680,535),car)
    S=4; big=Image.new('RGBA',(1672*S,941*S)); D=ImageDraw.Draw(big)
    P=lambda pts:[(x*S,y*S) for x,y in pts]
    # side bars (music level; full when idle)
    for x0,lv in ((14,v['lvlL']),(1631,v['lvlR'])):
        if v['playing']:
            lit=round(lv*22)
            for i in range(22-lit): D.rectangle(P([(x0,301+i*19.45),(x0+28,301+(i+1)*19.45)]),fill=(0,0,0,215))
    # volume bars
    n=round(v['vol']*12)
    for i in range(12):
        f=i/11
        for side in (0,1):
            if side==0: x=261+22.4*i; lit=i<n; tilt=-3
            else: x=1411-22.4*(i+1)+2.4; lit=i<n; tilt=3
            col=tuple(int(c0+(c1-c0)*f) for c0,c1 in zip((0,192,255),(0,128,240))) if lit else (0,42,88)
            D.polygon(P([(x+tilt,52),(x+20+tilt,52),(x+20,66),(x,66)]),fill=col+(255,))
    # dial numbers
    for val in range(0,181,10):
        x,y,th=num_pos(val); rtext(big,str(val),x,y,17.5,(th-90 if 0<th<180 else th+90),FD+'roboto_medium.ttf',(236,240,245),skew=0.2)
    # compass card rotated by -bearing
    cx,cy=175,365; rot=-v['bearing']
    def pr(r,a): a=math.radians(a+rot); return (cx+r*math.cos(a),cy+r*math.sin(a))
    D.ellipse(P([(cx-79,cy-79),(cx+79,cy+79)]),outline=(120,128,140,255),width=4)
    for i in range(120):
        a=i*3; maj=i%15==0
        D.line(P([pr(77,a),pr(70 if maj else 73.5,a)]),fill=(230,232,236,255),width=6 if maj else 3)
    for i,nm in enumerate(['N','NE','E','SE','S','SW','W','NW']):
        a=-90+45*i; x,y=pr(60,a); rtext(big,nm,x,y,14,a+90+rot,FD+'roboto_bold.ttf',(235,40,40) if i==0 else (236,240,245))
    D.ellipse(P([(cx-44,cy-44),(cx+44,cy+44)]),outline=(200,205,212,255),width=6)
    D.polygon(P([pr(40,-90),pr(7,0),pr(7,180)]),fill=(40,110,255,255)); D.polygon(P([pr(40,90),pr(7,0),pr(7,180)]),fill=(235,30,30,255))
    D.ellipse(P([(cx-5,cy-5),(cx+5,cy+5)]),fill=(20,24,30,255),outline=(220,225,230,255),width=6)
    # ALT needle
    ax,ay=420.5,360.5; a=math.radians(v['alt']/1000*360); u=(math.cos(a),math.sin(a)); nn=(-u[1],u[0])
    q=lambda r,w:(ax+u[0]*r+nn[0]*w,ay+u[1]*r+nn[1]*w)
    gold=(244,170,22,255)
    D.polygon(P([q(10,4.5),q(40,4.5),q(66,1.2),q(66,-1.2),q(40,-4.5),q(10,-4.5)]),fill=gold)
    D.ellipse(P([(ax-12,ay-12),(ax+12,ay+12)]),outline=gold,width=16); D.ellipse(P([(ax-8,ay-8),(ax+8,ay+8)]),fill=(8,10,14,255))
    # top centre: BT / Wi-Fi / now playing
    bt={'conn':'','on':'','off':''}[v['bt']]; wf={'conn':'','on':'','off':''}[v['wifi']]
    colr=lambda s:(53,200,255) if s=='conn' else ((200,208,220) if s=='on' else (95,102,115))
    icon(big,bt,671,57,40,colr(v['bt'])); icon(big,wf,1005,57,40,colr(v['wifi']))
    big=big.resize((1672,941),Image.LANCZOS); im.paste(big,(0,0),big)
    def t(s,font,size,x,base,color,center=True,spacing=0):
        f=ImageFont.truetype(FD+font+'.ttf',size); d=ImageDraw.Draw(im)
        if spacing:
            w=sum(f.getlength(ch) for ch in s)+spacing*(len(s)-1); xx=x-w/2
            for ch in s: d.text((xx,base),ch,color,font=f,anchor='ls'); xx+=f.getlength(ch)+spacing
        else: d.text((x,base),s,color,font=f,anchor='ms' if center else 'ls')
    t('NOW PLAYING','roboto_bold',14,838,45,(1,174,245),spacing=2.2)
    title=v['title']; f=ImageFont.truetype(FD+'roboto_bold.ttf',28)
    while f.getlength(title)>266: title=title[:-2]
    t(title,'roboto_bold',28,838,78,(249,250,251)); t(v['artist'],'roboto_medium',17,838,102,(165,182,205))
    # rest (needle, texts) from first preview
    im.save('/tmp/tn/_base.png')
    return im
