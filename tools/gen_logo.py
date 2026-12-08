import math, sys, os
from PIL import Image, ImageDraw, ImageFont
R = sys.argv[1]  # project root
BG=(15,15,15,255); WHITE=(241,241,241,255); RED=(255,0,0,255)
FONT="/usr/share/fonts/truetype/roboto/unhinted/RobotoTTF/Roboto-Bold.ttf"

# Geometry in a 100x100 viewport
def hexagon(cx,cy,r):  # pointy-top
    return [(cx+r*math.cos(math.radians(a)), cy+r*math.sin(math.radians(a))) for a in (-90,-30,30,90,150,210)]
HEX = hexagon(50,50,40)
INNER = hexagon(50,50,30)
TRI = [(42,36),(42,64),(66,50)]

def fmt(pts): return "M"+" L".join(f"{x:.2f},{y:.2f}" for x,y in pts)+" Z"

# 1) vector drawable (source of truth)
vec=f'''<?xml version="1.0" encoding="utf-8"?>
<!-- 3DY-Tube logo (original): white hexagon ring ("3D" cube silhouette) + red play triangle. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="96dp" android:height="96dp"
    android:viewportWidth="100" android:viewportHeight="100">
    <path android:fillColor="@color/tdy_text_primary" android:fillType="evenOdd"
        android:pathData="{fmt(HEX)} {fmt(INNER)}"/>
    <path android:fillColor="@color/tdy_accent" android:pathData="{fmt(TRI)}"/>
</vector>
'''
open(os.path.join(R,"smarttubetv/src/main/res/drawable/tdy_logo.xml"),"w").write(vec)

def mark(size, ss=4):
    S=size*ss; im=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    k=S/100
    d.polygon([(x*k,y*k) for x,y in HEX], fill=WHITE)
    d.polygon([(x*k,y*k) for x,y in INNER], fill=(0,0,0,0))
    d.polygon([(x*k,y*k) for x,y in TRI], fill=RED)
    return im.resize((size,size),Image.LANCZOS)

def icon(size, ss=4):
    S=size*ss; im=Image.new("RGBA",(S,S),(0,0,0,0)); d=ImageDraw.Draw(im)
    d.rounded_rectangle([0,0,S-1,S-1], radius=int(S*0.22), fill=BG)
    m=mark(int(S*0.78),1); im.alpha_composite(m,((S-m.width)//2,(S-m.height)//2))
    return im.resize((size,size),Image.LANCZOS)

def banner(w,h,ss=4):
    W,H=w*ss,h*ss; im=Image.new("RGBA",(W,H),BG); d=ImageDraw.Draw(im)
    m=mark(int(H*0.56),1); x0=int(W*0.07); im.alpha_composite(m,(x0,(H-m.height)//2))
    t="3DY-Tube"; tx=x0+m.width+int(W*0.04); avail=W-tx-int(W*0.07); fs=int(H*0.26)
    while True:
        f=ImageFont.truetype(FONT,fs); bb=d.textbbox((0,0),t,font=f)
        if bb[2]-bb[0]<=avail: break
        fs-=4
    ty=(H-(bb[3]-bb[1]))//2-bb[1]
    d.text((tx,ty),t,font=f,fill=WHITE)
    return im.resize((w,h),Image.LANCZOS).convert("RGB")

st=os.path.join(R,"smarttubetv/src/ststable/res")
icon(320).save(f"{st}/mipmap-nodpi/app_icon.png")
icon(320).save(f"{st}/mipmap-nodpi-v30/app_icon.png")
mark(180).save(f"{st}/mipmap-nodpi/app_logo.png")
banner(640,360).save(f"{st}/mipmap-nodpi/app_banner.png")
print("ok")
