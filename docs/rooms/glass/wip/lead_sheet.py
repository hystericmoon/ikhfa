import sys
from PIL import Image
d,out,h=sys.argv[1],sys.argv[2],int(sys.argv[3])
ims=[Image.open(f'{d}/{n}.png').convert('RGB') for n in sys.argv[4:]]
ims=[i.resize((int(i.width*h/i.height),h)) for i in ims]
o=Image.new('RGB',(sum(i.width+12 for i in ims),h),(120,120,120)); x=0
for i in ims: o.paste(i,(x,0)); x+=i.width+12
o.save(out)
