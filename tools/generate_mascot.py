from PIL import Image, ImageDraw
S=1024
def make(l):
    im=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    body=["#8BD17C","#C9D65A","#F5A742","#EF5148"][l]
    leaf=["#3FA34D","#6E9E3A","#B9772E","#9E2B25"][l]
    ink="#25222B"
    d.line([(512,300),(512,180)],fill=leaf,width=34)
    if l<3:
        droop=l*45
        d.polygon([(512,200),(400,80+droop),(270,90+droop*2),(350,200+droop)],fill=leaf)
        d.polygon([(512,200),(624,80+droop),(754,90+droop*2),(674,200+droop)],fill=leaf)
    else:
        d.polygon([(512,220),(430,140),(250,30),(340,130),(300,190),(420,190)],fill=leaf)
        d.polygon([(512,220),(594,140),(774,30),(684,130),(724,190),(604,190)],fill=leaf)
    d.ellipse([130,260,894,970],fill=body,outline=ink,width=28)
    for x in (365,659):
        if l==0:
            d.ellipse([x-55,500,x+55,630],fill=ink); d.ellipse([x-20,520,x+20,560],fill="white")
        else:
            d.ellipse([x-55,520,x+55,630],fill=ink); d.ellipse([x-18,542,x+14,574],fill="white")
    if l==0:
        for x in (270,754): d.ellipse([x-55,665,x+55,725],fill="#FF9AA2")
        d.arc([390,620,634,800],20,160,fill=ink,width=32)
    else:
        tilt=[0,10,55,90][l]
        d.line([(280,470-tilt//3),(440,470+tilt)],fill=ink,width=38)
        d.line([(744,470-tilt//3),(584,470+tilt)],fill=ink,width=38)
        if l==1: d.line([(430,750),(594,750)],fill=ink,width=32)
        elif l==2: d.arc([400,720,624,880],200,340,fill=ink,width=34)
        else:
            d.rounded_rectangle([370,700,654,850],50,fill=ink)
            d.rectangle([405,712,619,745],fill="white")
            for cx,cy in ((835,300),(180,300)):
                for a,b in ((0,(-60,-20)),(1,(-20,-60)),(2,(20,60)),(3,(60,20))):
                    d.line([(cx+b[0]//3,cy+b[1]//3),(cx+b[0],cy+b[1])],fill="#C62828",width=30)
    return im.resize((256,256),Image.LANCZOS)

for i in range(4):
    make(i).save("app/src/main/res/drawable-nodpi/mascot_%d.png" % i, optimize=True)
