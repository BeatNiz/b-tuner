"""Generate the original Cruz Azul-inspired vector artwork used by B-Tuner.
No downloaded club art; bevels, blue cross and red enamel echo the club identity.
Run from the repository root. Gradle generates legacy raster fallbacks for vector gradients.
"""
from pathlib import Path
from math import sin, cos, pi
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
silver=['#F3FAFF','#8DA8C5','#E4EFF7','#536C88','#D9E7F5']
blue=['#548DE3','#184A9D','#092C6B','#061B42']
pick='M64,5 C90,5 116,13 115,39 C114,69 89,103 64,123 C39,103 14,69 13,39 C12,13 38,5 64,5 Z'
cross='M56,35 L72,35 L72,49 L86,49 L86,65 L72,65 L72,79 L56,79 L56,65 L42,65 L42,49 L56,49 Z'
brand=path(pick,'#AAC4DE',gradient=silver)
brand+='<group android:pivotX="64" android:pivotY="64" android:scaleX="0.93" android:scaleY="0.93">'+path(pick,'#163F80',gradient=blue)+'</group>'
brand+=path('M25,31 C36,9 94,10 104,30 C78,19 46,25 25,31 Z','#28FFFFFF')
brand+=circle(64,57,37,'#091B3C','#C7D9ED',1.4)
brand+=circle(64,57,33,'#DAE7F2',gradient=['#FFFFFF','#D2DFED','#9BB4D2'])
brand+=path('M37,30 L91,30 L91,84 L37,84 Z','#AD263C',gradient=['#E75C6C','#BA243B','#74182B'])
brand+=path('M41,34 L87,34 L87,80 L41,80 Z','#F1F5FB',gradient=['#FFFFFF','#E9EFF7','#A6BEDB'])
brand+=path(cross,'#17488D','#082B63',.7,blue)
brand+=path('M57,36 L71,36 M43,50 L56,50 M73,50 L85,50','#00000000','#A7CFFF',.8)
for angle in range(0,360,45):
 a=angle*pi/180; x=64+35*sin(a);y=57+35*cos(a)
 brand+=circle(round(x,2),round(y,2),.8,'#91ACCC')
brand+=path('M42,96 Q64,103 86,96 M48,102 Q64,108 80,102','#00000000','#BBCFE4',1.2)
brand+=path('M60,109 L68,109','#00000000','#D24D5E',2)
vector('brand_cruz_azul',brand)
# A monochrome engraving remains recognisable in Android themed launcher icons.
vector('brand_cruz_azul_mono',path('M64,5 C90,5 116,13 115,39 C114,69 89,103 64,123 C39,103 14,69 13,39 C12,13 38,5 64,5 Z M57,35 L57,50 L42,50 L42,64 L57,64 L57,79 L71,79 L71,64 L86,64 L86,50 L71,50 L71,35 Z','#FFFFFF').replace('<path ','<path android:fillType="evenOdd" '))
# Dial medallion: centred, recessed blue enamel and machined concentric grooves.
dial=circle(64,59,45,'#253E62','#879FB9',1.2, silver)
dial+=circle(64,59,42,'#123A78',gradient=blue)
for r in [39,37,35]:dial+=circle(64,59,r,'#00000000','#6C8DB5',.45)
dial+=path('M35,30 L93,30 L93,88 L35,88 Z','#9F3144','#C7C5CD',1)
dial+=path('M39,34 L89,34 L89,84 L39,84 Z','#CBD8E7',gradient=['#F4F6F9','#AFBED3','#E1E9F4'])
dial+=path(cross,'#134787','#345F97',.8,blue)
dial+=path('M26,99 Q64,111 102,99 M36,106 Q64,114 92,106','#00000000','#7290B3',1)
dial+=path('M26,27 Q64,8 102,27','#00000000','#C8D7E6',1)
vector('dial_cruz_azul',dial,128,118)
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
