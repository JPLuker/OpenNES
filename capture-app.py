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

def go(*options): return click(dump()[0],*options)
def back():
    adb('shell','input','keyevent','KEYCODE_BACK')
    time.sleep(1.25)
def swipe():
    adb('shell','input','swipe','410','970','410','420','470')
    time.sleep(1.3)

shot('welcome')
go('Get started')
go('Skip for now')
shot('controller-setup')
go('Next')
shot('extras')
go('Start playing')
if go('Choose NES folder','Choose folder'):
    shot('picker')
    root,words=dump()
    if not click(root,'OpenNESDemo'):
        click(root,'Show roots','Show navigation drawer')
        go('Downloads','Download')
        go('OpenNESDemo')
    if go('Use this folder','USE THIS FOLDER'):
        go('Allow','ALLOW','Confirm')
    time.sleep(8)

adb('shell','pm','grant','com.jpluker.opennes.debug','android.permission.POST_NOTIFICATIONS')
shot('library')
for index,name in enumerate(['Lan','Tobu','Lan Master','Tobu NES']):
    if not go(name): continue
    shot(f'details-{index}')
    if not go('Play','Start','Play game','Launch game','Resume'): continue
    time.sleep(2)
    shot(f'launch-{index}')
    root,words=dump()
    if 'Got it' in words:
        click(root,'Got it')
        root,words=dump()
    if 'Make your controller yours' in words:
        shot('controller-guide')
        if not click(root,'Save controller & continue','Save and continue','Continue','Done'):
            swipe()
            go('Save controller & continue','Save and continue','Continue','Done')
        root,words=dump()
    if 'Your Library' in words: continue
    if 'Allow' in words: click(root,'Allow');root,words=dump()
    shot('game')
    click(root,'Start')
    root,words=dump()
    shot('gameplay')
    if not click(root,'Menu','Game menu','Open game menu','Pause','Open menu'):
        adb('shell','input','tap','647','1072')
        time.sleep(2)
        root,words=dump()
        if 'Edit Controls' not in words and 'Edit touch controls' not in words: back()
    shot('game-menu')
    root,words=dump()
    if click(root,'Achievements','RetroAchievements','Game Achievements'):
        shot('ra-game')
        back()
    if go('Edit Controls','Edit touch controls','Edit controls'):
        shot('editor')
        if go('Fine-tune','Fine tune','Sliders'): shot('fine-tune')
        break
