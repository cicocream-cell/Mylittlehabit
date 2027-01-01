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
        wrap=np.clip((n@L+0.6)/1.6,0,1); sp=np.clip(n@H,0,1)**24*gloss*0.5
        rim=(1-np.clip(n[...,2],0,1))**3*0.22
        col=rgb(col)*(0.70+0.36*wrap)[...,None]
        col=col+(255-col)*np.clip(sp+rim,0,1)[...,None]
        s.c[y0:y1,x0:x1][hit]=np.clip(col,0,255)[hit]
        s.z[y0:y1,x0:x1][hit]=z[hit]; s.a[y0:y1,x0:x1][hit]=1
    def tube(s,pts,r,col,gloss=0.2):
        for p,q in zip(pts,pts[1:]):
            p,q=np.array(p,float),np.array(q,float)
            for t in np.linspace(0,1,int(np.linalg.norm(q-p)/4)+2):
                s.ball(p+(q-p)*t,(r,r,r),col,gloss=gloss)

def make(l):
    s=Scene()
    body=["#72D6A0","#F2D164","#FF9D57","#F45D5D"][l]
    limb=["#5BC48C","#E0BC4C","#ED8641","#DE4A4C"][l]
    ink="#232633"
    def P(x,y,o=0): return (x,y,250*np.sqrt(max(1-((x-500)/275)**2-((y-550)/265)**2,0))+o)
    for d in (-1,1):
        s.tube([(500+d*85,770,0),(500+d*95,885,10)],30,limb,gloss=0.1)
        s.ball((500+d*112,905,30),(68,36,70),limb,gloss=0.15)
    arms=[[[(250,590),(175,665),(150,745)],[(750,570),(850,500),(865,385)]],
          [[(248,590),(255,715),(560,705)],[(752,590),(745,745),(440,735)]],
          [[(245,560),(130,660),(265,735)],[(755,560),(870,660),(735,735)]],
          [[(250,575),(125,530),(140,385)],[(750,575),(875,530),(860,385)]]][l]
    s.ball((500,550,0),(275,265,250),body,gloss=0.3)
    for i,a in enumerate(arms):
        z=[40,80,100]
        if l==1: z=[40,250+i*20,300+i*10]
        if l==2: z=[60,230+i*30,190]
        pts=[(x,y,k) for (x,y),k in zip(a,z)]
        s.tube(pts,26,limb,gloss=0.1)
        s.ball(pts[-1],[(46,46,46),(42,42,42),(46,46,46),(68,68,68)][l],body)
    s.tube([(500,295,0),(500,215,0)],13,limb)
    lift,ang=[(185,28),(205,8),(240,-22),(160,48)][l]
    for d in (-1,1):
        s.ball((500+d*78,lift,0),(90,40,24),limb,ang=-d*ang)
    for d in (-1,1):
        x=500+d*92
        h=[52,26,40,40][l]
        s.ball(P(x,510,2),(32,h,16),ink,gloss=0.5)
        s.ball(P(x-11,510-h*0.4,22),(10,10,8),"#FFFFFF")
        if l:
            t=[0,0,28,45][l]
            s.tube([P(x+d*55,440-t*0.6,8),P(x-d*40,440+t*0.6,10)],[0,10,13,16][l],ink,gloss=0)
    if l==0:
        s.tube([P(448,595,6),P(474,622,6),P(500,630,6),P(526,622,6),P(552,595,6)],11,ink,gloss=0)
    elif l==1:
        s.tube([P(465,620,6),P(535,620,6)],10,ink,gloss=0)
    elif l==2:
        s.tube([P(455,640,6),P(478,618,6),P(500,612,6),P(522,618,6),P(545,640,6)],12,ink,gloss=0)
    else:
        s.ball(P(500,635,-18),(70,52,34),ink,gloss=0)
        s.ball(P(500,662,2),(38,18,18),"#FF8A8F",gloss=0)
    img=np.dstack([s.c,s.a*255])
    Y,X=np.mgrid[0:N,0:N].astype(float)
    sh=np.clip(1-((X-500)/270)**2-((Y-950)/34)**2,0,1)*70
    free=s.a==0; img[...,3][free]=sh[free]
    return Image.fromarray(img.astype(np.uint8),"RGBA").resize((384,384),Image.LANCZOS)

for i in range(4):
    make(i).save("app/src/main/res/drawable-nodpi/mascot_%d.png" % i, optimize=True)
