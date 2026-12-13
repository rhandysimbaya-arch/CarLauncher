def render(vals,out):
    im=Image.open('/tmp/tn/_base.png').convert('RGB')
    car=Image.open('/home/claude/CarLauncher/app/src/main/res/drawable-nodpi/car_tunnel.png'); car=car.resize((315,int(car.height*315/car.width)),Image.LANCZOS)
    
    d=ImageDraw.Draw(im,'RGBA')
    text(im,'speed',vals['speed']); text(im,'road',vals['road']); text(im,'nav',vals['nav'])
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
