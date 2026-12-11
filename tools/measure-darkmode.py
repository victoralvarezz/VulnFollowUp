"""Luminancia media de las capturas reales (claro vs oscuro) como indicador de luz emitida (pantallas OLED).
Es un indicador relativo, no una medición de batería: la medición de consumo real requiere dispositivo y medidor."""
import sys, json
from PIL import Image
def lin(c): c/=255; return c/12.92 if c<=.04045 else ((c+.055)/1.055)**2.4
LUT=[lin(i) for i in range(256)]
def mean_lum(path):
    im=Image.open(path).convert('RGB').resize((340,215)); px=list(im.getdata())
    return sum(.2126*LUT[r]+.7152*LUT[g]+.0722*LUT[b] for r,g,b in px)/len(px)
d=sys.argv[1]; out={}
for name in ['01-login','03-panel','04-activos','06-vulnerabilidades','10-proveedores']:
    l=mean_lum(f'{d}/{name}-claro.png'); o=mean_lum(f'{d}/{name}-oscuro.png'); out[name]={'claro':round(l,4),'oscuro':round(o,4),'reduccionPct':round(100*(1-o/l),1)}
avg=sum(v['reduccionPct'] for v in out.values())/len(out); out['mediaReduccionPct']=round(avg,1)
print(json.dumps(out,indent=2)); open(sys.argv[2],'w').write(json.dumps(out,indent=2))
