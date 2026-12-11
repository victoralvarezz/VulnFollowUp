def lum(h):
    h=h.lstrip('#'); r,g,b=[int(h[i:i+2],16)/255 for i in (0,2,4)]
    f=lambda c: c/12.92 if c<=.03928 else ((c+.055)/1.055)**2.4
    return .2126*f(r)+.7152*f(g)+.0722*f(b)
def cr(a,b):
    la,lb=lum(a),lum(b); hi,lo=max(la,lb),min(la,lb); return (hi+.05)/(lo+.05)
if __name__=='__main__':
    pairs={
     'ink/bg-light':('#0F1B2D','#F4F6F9'),'muted/surface':('#475467','#FFFFFF'),'primary/white':('#0A6A78','#FFFFFF'),
     'white/primary':('#FFFFFF','#0A6A78'),'input border/white':('#6B7A8D','#FFFFFF'),
     'crit':('#9F1C13','#FDE7E4'),'high':('#9A3F06','#FDEBD3'),'med':('#6E5200','#FFF1C2'),'low':('#0B5B36','#D5F5E3'),'none':('#3F4A5A','#E6EAF0'),
     'dark ink/bg':('#E8EEF5','#0E1621'),'dark muted/surface':('#A9B6C6','#16202D'),'dark primary/surface':('#5CC8D7','#16202D'),
     'dark input border/surface':('#7F8FA4','#16202D'),
     'dark crit':('#FFB4AB','#4A1511'),'dark high':('#FFC48A','#4A2406'),'dark med':('#F5D77A','#3F3000'),'dark low':('#8FE3B3','#0B3A22'),'dark none':('#C3CEDB','#2A3545'),
     'sidebar text':('#DCE6F2','#0F1B2D'),'sidebar active':('#FFFFFF','#0A6A78'),
    }
    for k,(a,b) in pairs.items(): print(f'{k:28s}{a} on {b}  {cr(a,b):5.2f}')
