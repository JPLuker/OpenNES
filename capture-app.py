import re, subprocess as p, time, xml.etree.ElementTree as ET
def adb(*args, **kw): return p.run(['adb',*args],check=True,**kw)
counter=0
def dump():
    global counter
    counter+=1
    adb('shell','uiautomator','dump','/sdcard/screen.xml',stdout=p.DEVNULL)
    xml=adb('exec-out','cat','/sdcard/screen.xml',stdout=p.PIPE).stdout
    root=ET.fromstring(xml)
    words=[v for node in root.iter('node') if (v:=node.get('text') or node.get('content-desc'))]
    open(f'capture/screen-{counter:02}.txt','w').write('\n'.join(words))
    return root,words
def click(root,*options):
    for option in options:
      for el in root.iter('node'):
        if option.casefold() not in [el.get('text','').casefold(),el.get('content-desc','').casefold()]: continue
        a,b,c,d=map(int,re.findall(r'\d+',el.get('bounds')))
        if c<=a or d<=b: continue
        adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
        time.sleep(1.4)
        return True
    return False
def shot(name): 
    with open('capture/'+name+'.png','wb') as f: adb('exec-out','screencap','-p',stdout=f)
shot('welcome')
record=p.Popen(['adb','shell','screenrecord','--size','540x960','--bit-rate','900000','--time-limit','36','/sdcard/opennes.mp4'],stdout=p.DEVNULL,stderr=p.DEVNULL)
root,words=dump()
click(root,'Get started')
for i in range(7):
    root,words=dump()
    if 'Pick your controller' in words: shot('controller-setup')
    if 'How do you want to play?' in words: shot('play-style')
    if 'Extras (optional)' in words: shot('extras')
    if 'Where are your games?' in words: shot('folder')
    if not click(root,'Skip for now','Next','Start playing','Finish','Continue'): break
shot('home')
root,words=dump()
if click(root,'Settings'):
    shot('settings')
    root,words=dump()
    if click(root,'Controls'):
        root,words=dump()
        if click(root,'Controller look','Touch controller appearance'):
            shot('controller')
record.wait(timeout=45)
adb('pull','/sdcard/opennes.mp4','capture/opennes.mp4')
