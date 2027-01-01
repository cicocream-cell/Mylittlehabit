# Render Nunas 3D. Jalankan dari akar repo: python3 tools/generate_mascot.py
import numpy as np
from PIL import Image
N=1000
L=np.array([-0.45,-0.65,0.6]); L/=np.linalg.norm(L)
H=L+np.array([0,0,1.0]); H/=np.linalg.norm(H)
def rgb(h): return np.array([int(h[i:i+2],16) for i in (1,3,5)],float)

class Scene:
    def __init__(s):
        s.c=np.zeros((N,N,3)); s.a=np.zeros((N,N)); s.z=np.full((N,N),-1e9)
    def ball(s,p,r,col,ang=0,gloss=0.35):
        cx,cy,cz=p; a,b,c=r; m=int(max(a,b))+2
        x0,x1=max(int(cx)-m,0),min(int(cx)+m,N); y0,y1=max(int(cy)-m,0),min(int(cy)+m,N)
        Y,X=np.mgrid[y0:y1,x0:x1].astype(float); X-=cx; Y-=cy
        t=np.radians(ang); u=X*np.cos(t)+Y*np.sin(t); v=-X*np.sin(t)+Y*np.cos(t)
        q=1-(u/a)**2-(v/b)**2; k=np.sqrt(np.clip(q,0,1)); z=cz+c*k
        hit=(q>0)&(z>s.z[y0:y1,x0:x1])
        nu,nv,nz=u/a**2,v/b**2,k/c
        n=np.stack([nu*np.cos(t)-nv*np.sin(t),nu*np.sin(t)+nv*np.cos(t),nz],-1)
        n/=np.linalg.norm(n,axis=-1,keepdims=True)+1e-9
        dif=np.clip(n@L,0,1); sp=np.clip(n@H,0,1)**40*gloss
        col=rgb(col)*(0.42+0.68*dif)[...,None]+255*sp[...,None]
        s.c[y0:y1,x0:x1][hit]=np.clip(col,0,255)[hit]
        s.z[y0:y1,x0:x1][hit]=z[hit]; s.a[y0:y1,x0:x1][hit]=1
    def tube(s,pts,r,col,gloss=0.2):
        for p,q in zip(pts,pts[1:]):
            p,q=np.array(p,float),np.array(q,float)
            for t in np.linspace(0,1,int(np.linalg.norm(q-p)/4)+2):
                s.ball(p+(q-p)*t,(r,r,r),col,gloss=gloss)

def make(l):
    s=Scene()
    body=["#7FD36B","#C3D84E","#FF9F2E","#F0433A"][l]
    limb=["#5DB84E","#A3BA35","#E07F12","#C92C27"][l]
    leaf=["#36A64A","#6C9C36","#B4732A","#A0271F"][l]
    ink="#221E28"; white="#FFFFFF"
    def sz(x,y,o=0): return 240*np.sqrt(max(1-((x-500)/270)**2-((y-545)/280)**2,0))+o
    def P(x,y,o=8): return (x,y,sz(x,y,o))
    for d in (-1,1):
        s.tube([(500+d*95,770,0),(500+d*125,890,20)],42,limb)
        s.ball((500+d*150,915,50),(95,50,100),limb)
    s.ball((500,545,0),(270,280,240),body)
    s.tube([(500,285,0),(500,190,0)],18,leaf)
    ang=[25,8,-25,40][l]
    for d in (-1,1):
        s.ball((500+d*95,[150,170,215,125][l],10),(112,48,30),leaf,ang=-d*ang)
    for d in (-1,1):
        x=500+d*100; ey=495
        s.ball(P(x,ey,-6),(66,[80,60,66,70][l],30),white,gloss=0.1)
        s.ball(P(x-d*8,ey+8,30),(36,[46,32,36,32][l],18),ink,gloss=0.6)
        s.ball(P(x-d*8-12,ey-8,52),(11,11,8),white)
    if l:
        t=[0,8,40,62][l]
        for d in (-1,1):
            s.tube([P(500+d*180,415-t//2,30),P(500+d*45,405+t,40)],[0,14,19,23][l],ink)
    else:
        for d in (-1,1):
            s.tube([P(500+d*155,392,14),P(500+d*105,380,16),P(500+d*55,388,14)],11,ink)
    if l==0:
        s.tube([P(430,625),P(460,662),P(500,675),P(540,662),P(570,625)],16,ink)
        for d in (-1,1): s.ball(P(500+d*185,600,-10),(48,30,18),"#FF8E9B",gloss=0)
    elif l==1:
        s.tube([P(440,645),P(510,635),P(565,648)],13,ink)
    elif l==2:
        s.tube([P(425,675),P(460,635),P(500,625),P(540,635),P(575,675)],17,ink)
    else:
        s.ball(P(500,660,-20),(112,85,42),ink)
        for x in (450,500,550): s.ball(P(x,606,20),(27,22,14),white)
        s.ball(P(500,712,12),(60,26,22),"#FF6F7D")
    def hand(p,r=62): s.ball(p,(r,r,r),body)
    if l==0:
        s.tube([(260,590,60),(165,660,90),(140,730,110)],36,limb); hand((138,750,115))
        s.tube([(740,560,60),(860,510,90),(885,385,110)],36,limb); hand((885,345,115),66)
        for x,y in ((830,300),(880,265),(935,295)): s.tube([(885,345,115),(x,y,115)],21,body)
    elif l==1:
        s.tube([(255,575,40),(225,700,190),(380,745,265),(610,690,285)],36,limb); hand((625,685,290),50)
        s.tube([(745,575,40),(775,690,190),(620,715,300),(390,690,290)],36,limb); hand((375,685,295),50)
    elif l==2:
        for d in (-1,1):
            s.tube([(500+d*240,550,40),(500+d*395,645,60),(500+d*245,745,170)],38,limb)
            hand((500+d*235,750,180),60)
    else:
        for d in (-1,1):
            s.tube([(500+d*235,560,60),(500+d*385,520,110),(500+d*350,370,170)],42,limb)
            fx=500+d*345; hand((fx,335,180),86)
            for i in (-1,0,1): s.ball((fx+i*46,300,240),(27,34,26),body)
        for d in (-1,1):
            for x,y,r in ((300,150,44),(245,110,34),(205,65,24)):
                s.ball((500+d*x,y,0),(r,r,r),"#E9ECF2",gloss=0.1)
    img=np.dstack([s.c,s.a*255])
    Y,X=np.mgrid[0:N,0:N].astype(float)
    sh=np.clip(1-((X-500)/330)**2-((Y-955)/42)**2,0,1)*120
    free=s.a==0; img[...,3][free]=sh[free]
    return Image.fromarray(img.astype(np.uint8),"RGBA").resize((384,384),Image.LANCZOS)

for i in range(4):
    make(i).save("app/src/main/res/drawable-nodpi/mascot_%d.png" % i, optimize=True)
