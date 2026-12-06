"""Generate the PNG preview of Own's vector icon using Pillow; no image downloads."""
from pathlib import Path
import math
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]


def main():
    side = 1024
    scale = side / 108
    background = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    rounded = Image.new('L', background.size)
    ImageDraw.Draw(rounded).rounded_rectangle((4*scale, 4*scale, 104*scale, 104*scale), radius=22*scale, fill=255)
    gradient = Image.new('RGBA', background.size)
    pixels = gradient.load()
    for y in range(side):
        for x in range(side):
            factor = max(0.0, min(1.0, (x + y) / (2 * side)))
            pixels[x,y] = tuple(round(a+(b-a)*factor) for a,b in zip((21,52,76),(8,22,33))) + (255,)
    background.paste(gradient, (0,0), rounded)
    ImageDraw.Draw(background).ellipse((16*scale,16*scale,92*scale,92*scale),fill='#182e3f')
    ring_mask=Image.new('L',background.size)
    draw=ImageDraw.Draw(ring_mask)
    points=[]
    for i in range(801):
        angle=math.radians(-20 + 328*i/800)
        points.append(((54+28*math.cos(angle))*scale,(54+28*math.sin(angle))*scale))
    draw.arc((21*scale,21*scale,87*scale,87*scale),start=-20,end=308,fill=255,width=round(10*scale))
    radius=5*scale
    for x,y in (points[0],points[-1]): draw.ellipse((x-radius,y-radius,x+radius,y+radius),fill=255)
    ring=Image.new('RGBA',background.size)
    px=ring.load()
    for y in range(side):
        for x in range(side):
            factor=max(0,min(1,((x/scale-29)+(y/scale-28))/103))
            px[x,y]=tuple(round(a+(b-a)*factor) for a,b in zip((239,254,249),(86,216,194)))+(255,)
    background.paste(ring,(0,0),ring_mask)
    ImageDraw.Draw(background).polygon([(81*scale,23*scale),(89*scale,31*scale),(81*scale,39*scale),(73*scale,31*scale)], fill='#74f2ce')
    destination=ROOT/'docs/assets/own-icon.png'
    destination.parent.mkdir(parents=True,exist_ok=True)
    background.resize((512,512),Image.Resampling.LANCZOS).save(destination)
    print('Own icon preview: docs/assets/own-icon.png')


if __name__ == '__main__': main()
