# Builds tunnel_bg (picture with live parts erased) + car sprite, fits text sizes, renders a preview.
import json, numpy as np, cv2
from PIL import Image, ImageDraw, ImageFont, ImageFilter
from skimage.morphology import convex_hull_image
from scipy import ndimage as ndi
SRC='/mnt/user-data/uploads/1d297f92-image.png'; RES='/home/claude/CarLauncher/app/src/main/res/'
FD=RES+'font/'
img=np.asarray(Image.open(SRC).convert('RGB')); H,W=img.shape[:2]
a=img.astype(int)
def bright(x0,y0,x1,y1,kind='white'):
    m=np.zeros((H,W),bool); c=a[y0:y1,x0:x1]
    if kind=='white': mm=c.min(2)>110
    elif kind=='blue': mm=(c[...,2]>150)&(c[...,0]<140)
    else: mm=np.ones(c.shape[:2],bool)
    m[y0:y1,x0:x1]=mm; return m
mask=np.zeros((H,W),bool)
boxes=[(755,25,930,74,'white'),(660,82,1012,109,'all'),(798,163,878,238,'white'),(722,274,955,310,'white'),(784,316,895,347,'white'),
       (1262,214,1525,260,'white'),(1262,214,1390,260,'blue'),(1196,272,1545,370,'white'),(1530,322,1610,366,'blue'),
       (1288,428,1362,462,'white'),(1464,430,1580,460,'white'),(238,497,368,531,'white'),(228,537,374,565,'white'),
       (1270,702,1332,728,'white'),(1405,702,1462,728,'white'),(1540,702,1592,728,'white')]
for x0,y0,x1,y1,k in boxes: mask|=bright(x0,y0,x1,y1,k)
# top centre (map icon, clock, weekdays, signal icon) and the two blue volume bars
mask|=bright(655,25,1025,111,'all')&(a.max(2)>60)
for x0_,x1_ in ((255,536),(1137,1417)): mask|=bright(x0_,46,x1_,72,'all')&(a.max(2)>25)
yy,xx=np.mgrid[0:H,0:W]
# scrambled dial numbers: white ink in the number band around (291,356)
rc=np.hypot(xx-291.25,yy-356.1); thc=(np.degrees(np.arctan2(yy-356.1,xx-291.25))+360)%360
band=(rc>198)&(rc<227)&~((thc>44)&(thc<132))
mask|=band&(a.min(2)>95)
# ALT gold needle
gold=(a[...,0]>150)&(a[...,1]>90)&(a[...,2]<110)&(xx>400)&(xx<492)&(yy>340)&(yy<382)
mask|=gold
# trip-computer gauges: old labels, icons and values (keep bezel, ticks, red arc)
for gx in (1298.5,1433.5,1565.0):
    gr=np.hypot(xx-gx,yy-672.5); ga=(np.degrees(np.arctan2(yy-672.5,xx-gx))+360)%360
    wht=(a.min(2)>120)
    mask|=wht&(((gr<43))|((gr<57)&(ga>212)&(ga<328))|((gr<53)&(ga>62)&(ga<118)))
# speed graph: the green/blue bar on the 50 line and the dots
grn=(a[...,1]>150)&(a[...,0]<120)
blu=(a[...,2]>110)&(a[...,0]<60)
mask|=((grn|blu)&(xx>=90)&(xx<=478)&(yy>=686)&(yy<=702))|(grn&(xx>300)&(xx<440)&(yy>704)&(yy<754))
# turn arrow under the road text, and the mic icon (replaced by a music-settings icon)
gray=(a.max(2)>12)&((a.max(2)-a.min(2))<45)
for x0_,y0_,x1_,y1_ in ((716,268,962,314),(778,312,902,350),(800,348,880,424)): mask|=gray&(xx>=x0_)&(xx<x1_)&(yy>=y0_)&(yy<y1_)
mask|=gray&(xx>1374)&(xx<1432)&(yy>824)&(yy<884)
# repeat icon (redrawn: off = white, repeat-one = neon)
mask|=gray&(xx>1050)&(xx<1112)&(yy>828)&(yy<888)
mask=ndi.binary_dilation(mask,iterations=3)
# needle: rotated rectangle around the needle at 136 deg
hub=np.array([302.,360.]); ang=np.radians(138.3); u=np.array([np.cos(ang),np.sin(ang)]); n=np.array([-u[1],u[0]])
pts=[hub+u*14+n*21,hub+u*232+n*21,hub+u*232-n*21,hub+u*14-n*21]
nm=np.zeros((H,W),np.uint8); cv2.fillPoly(nm,[np.round(pts).astype(np.int32)],1)
mask|=nm.astype(bool)
mask|=ndi.binary_dilation(nm.astype(bool),iterations=12)&(((a[...,0]>120)&(a[...,1]<110))|(a.min(2)>150))
# car (same hull as the sprite)
x0,y0,x1,y1=680,535,995,715
c=a[y0:y1,x0:x1]; cm=(c[...,0]>70)&(c[...,0]>c[...,1]*1.5)&(c[...,0]>c[...,2]*1.3)
cm=ndi.binary_opening(cm,iterations=1)
lab,k=ndi.label(ndi.binary_closing(cm,iterations=6)); s=ndi.sum(cm,lab,range(1,k+1)); cm=(lab==1+int(np.argmax(s)))&cm
h=convex_hull_image(cm); ys,xs=np.where(h); bot=ys.max()
ext=np.zeros_like(h); ext[bot:700-y0,xs.min()+12:xs.max()-12]=True; h=convex_hull_image(h|ext)
carm=np.zeros((H,W),bool); carm[y0:y1,x0:x1]=ndi.binary_dilation(h,iterations=3)
clean=cv2.inpaint(img[...,::-1].copy(),(mask).astype(np.uint8)*255,7,cv2.INPAINT_TELEA)
tun=cv2.inpaint(clean,(carm).astype(np.uint8)*255,9,cv2.INPAINT_TELEA)
clean=clean[...,::-1].copy(); tun=tun[...,::-1].copy()
# compass card is redrawn (it rotates): clear its disc
disc=np.hypot(xx-175,yy-365)<=81
for im_ in (clean,tun): im_[disc]=(9,13,19)
def up(x): # 1.5x HD upscale with mild sharpening
    im=Image.fromarray(x).resize((int(W*1.5),int(H*1.5)),Image.LANCZOS); return im.filter(ImageFilter.UnsharpMask(1.6,60,2))
up(tun).save(RES+'drawable-nodpi/tunnel_bg.jpg',quality=92)
# car sprite at 3x from the original pixels
al=ndi.gaussian_filter(h.astype(float),1.0)
car=Image.fromarray(np.dstack([img[y0:y1,x0:x1],al*255]).astype(np.uint8),'RGBA')
car.resize((car.width*3,car.height*3),Image.LANCZOS).filter(ImageFilter.UnsharpMask(1.2,50,2)).save(RES+'drawable-nodpi/car_tunnel.png')
Image.fromarray(clean).save('/tmp/tn/clean.png')
# ---- fit text: (key, sample, font, bbox measured, align)
specs=[('topclock','10:22','michroma',(762,31,922,68),'c'),('speed','0','michroma',(804,169,871,232),'c'),
 ('road','Unknown road','roboto_bold',(728,280,949,304),'c'),('nav','Navigation','roboto_medium',(790,321,889,341),'c'),
 ('day','MON','roboto_medium',(666,88,702,101),'c'),
 ('dateb','SUN,','exo_bold_italic',(1273,220,1373,255),'l'),('datew','DEC 14','exo_italic',(1392,223,1517,250),'l'),
 ('bigtime','10:22','exo_bold_italic',(1204,279,1536,362),'l'),('ampm','AM','exo_bold_italic',(1536,328,1603,359),'l'),
 ('temp','29°C','roboto_medium',(1294,433,1354,455),'l'),('city','Koronadal','roboto_medium',(1470,435,1572,453),'l'),
 ('trip1','00:00','michroma',(245,502,361,526),'c'),('trip2','0.00 Km','michroma',(233,542,367,560),'c'),
 ('gval','72%','roboto_medium',(1547,706,1583,723),'c')]
out={}
for key,s,fn,(bx0,by0,bx1,by1),al_ in specs:
    best=None
    for sz10 in range(60,2400,2):
        sz=sz10/10; f=ImageFont.truetype(FD+fn+'.ttf',sz)
        l,t,r_,b_=f.getbbox(s,anchor='ls')
        if b_-t>=by1-by0+1: best=(sz,l,t,r_,b_); break
    sz,l,t,r_,b_=best
    base=by1-b_
    x=(bx0+bx1)/2 if al_=='c' else bx0-l
    out[key]=dict(size=round(sz,1),x=round(x,1),base=round(base+0.5,1),w_ratio=round((r_-l)/(bx1-bx0+1),2))
json.dump(out,open('/tmp/tn/fit.json','w'),indent=0); print(json.dumps(out))

# ---- neon line mask for the shimmer animation (alpha = line brightness)
boxes=[(36,26,600,128),(1080,26,1664,134),(1126,136,1625,268),(1148,338,1625,396),(1160,398,1645,526),
       (1226,548,1625,772),(12,760,562,898),(1160,782,1645,890)]
cl=clean.astype(int); r_,g_,b_=cl[...,0],cl[...,1],cl[...,2]
neon=(b_>90)&(b_>r_+55)&(b_>g_*0.9)
reg=np.zeros((H,W),bool)
for x0_,y0_,x1_,y1_ in boxes: reg[y0_:y1_,x0_:x1_]=True
for x0_,y0_,x1_,y1_ in ((240,40,560,80),(1120,40,1440,80),(1270,820,1335,895),(80,30,240,95),(1440,30,1600,95)): reg[y0_:y1_,x0_:x1_]=False
for gx in (1298.5,1433.5,1565.0): reg&=~(np.hypot(xx-gx,yy-672.5)<66)
al=np.where(neon&reg,np.clip((cl.max(2)-50)*1.4,0,255),0).astype(np.uint8)
al=cv2.GaussianBlur(al,(0,0),0.8)
m=Image.fromarray(np.dstack([np.full((H,W,3),255,np.uint8),al]),'RGBA').resize((int(W*1.5),int(H*1.5)),Image.LANCZOS)
m.save(RES+'drawable-nodpi/neon_mask.png')
Image.fromarray(al).save('/tmp/tn/neon_prev.png')
