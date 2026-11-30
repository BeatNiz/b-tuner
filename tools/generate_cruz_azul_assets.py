"""Generate the supporting Cruz Azul-inspired vector artwork used by B-Tuner.
No downloaded club art; bevels, blue cross and red enamel echo the club identity.
Run from the repository root. Gradle generates legacy raster fallbacks for vector gradients.
"""
from pathlib import Path
OUT=Path(__file__).resolve().parents[1]/'app/src/main/res/drawable'
def path(d,fill='#00000000',stroke=None,width=1,gradient=None):
 attrs=f'android:pathData="{d}" android:fillColor="{fill}"'
 if stroke: attrs+=f' android:strokeColor="{stroke}" android:strokeWidth="{width}" android:strokeLineJoin="round" android:strokeLineCap="round"'
 if not gradient: return '<path '+attrs+'/>'
 attrs=attrs.replace(f' android:fillColor="{fill}"','')
 stops=''.join(f'<item android:offset="{i/(len(gradient)-1):.3f}" android:color="{c}"/>' for i,c in enumerate(gradient))
 return '<path '+attrs+'><aapt:attr name="android:fillColor"><gradient android:startX="16" android:startY="0" android:endX="100" android:endY="128" android:type="linear">'+stops+'</gradient></aapt:attr></path>'
def circle(x,y,r,fill,stroke=None,width=1,gradient=None):
 return path(f'M{x-r},{y} a{r},{r} 0,1 0,{r*2},0 a{r},{r} 0,1 0,{-r*2},0 Z',fill,stroke,width,gradient)
def vector(name,content,w=128,h=128):
 (OUT/(name+'.xml')).write_text(f'<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt" android:width="{w}dp" android:height="{h}dp" android:viewportWidth="{w}" android:viewportHeight="{h}">\n'+content+'\n</vector>\n',encoding='utf-8')
# The full-colour pick uses the imagegen asset cruz_azul_enamel.png.
# A monochrome engraving remains recognisable in Android themed launcher icons.
vector('brand_cruz_azul_mono',path('M64,5 C90,5 116,13 115,39 C114,69 89,103 64,123 C39,103 14,69 13,39 C12,13 38,5 64,5 Z M57,35 L57,50 L42,50 L42,64 L57,64 L57,79 L71,79 L71,64 L86,64 L86,50 L71,50 L71,35 Z','#FFFFFF').replace('<path ','<path android:fillType="evenOdd" '))
# The dial medallion uses the imagegen asset cruz_azul_dial_enamel.png.
seal=circle(24,24,20,'#092654','#BBD5F0',1.2)
seal+=path('M10,10 L38,10 L38,38 L10,38 Z','#B42E44')
seal+=path('M13,13 L35,13 L35,35 L13,35 Z','#EFF5FB')
seal+=path('M21,15 L27,15 L27,21 L33,21 L33,27 L27,27 L27,33 L21,33 L21,27 L15,27 L15,21 L21,21 Z','#1855A5')
seal+=path('M13,9 Q24,4 35,9','#00000000','#F9FCFF',1)
vector('cruz_azul_confirmation',seal,48,48)
# Familiar symbols, tailored engraving; recoloured dynamically to the selected light.
vector('cruz_azul_favorite',path('M12,3 L15,8.5 L21,9.3 L16.6,13.7 L17.7,20 L12,17 L6.3,20 L7.4,13.7 L3,9.3 L9,8.5 Z',stroke='#FFFFFF',width=1.6)+path('M10,11.5 L14,11.5 M12,9.5 L12,13.5',stroke='#FFFFFF',width=1.2),24,24)
vector('cruz_azul_reference',path('M7,3 L7,10 Q7,15 12,15 Q17,15 17,10 L17,3 M12,15 L12,22 M9,21 L15,21',stroke='#FFFFFF',width=1.7),24,24)
vector('cruz_azul_controls',path('M3,6 L21,6 M3,12 L21,12 M3,18 L21,18 M8,3 L8,9 M16,9 L16,15 M10,15 L10,21',stroke='#FFFFFF',width=1.6),24,24)
