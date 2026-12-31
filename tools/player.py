import time,re
from selenium import webdriver
from selenium.webdriver.firefox.options import Options
o=Options(); o.binary_location='./firefox/firefox'
for k,v in {'media.autoplay.default':0,'browser.tabs.remote.autostart':False,'devtools.console.stdout.content':True,'browser.dom.window.dump.enabled':True}.items(): o.set_preference(k,v)
d=webdriver.Firefox(options=o,executable_path='./geckodriver',service_log_path='gd.log'); d.set_script_timeout(40)
try:
    d.get('http://127.0.0.1:8765/p.html'); time.sleep(12); print(d.execute_script("return JSON.stringify(L)"))
    d.switch_to.frame(d.find_element_by_tag_name('iframe'))
    print('errors',d.execute_script("return JSON.stringify(window.unhandledErrorMessages||(window.wrappedJSObject||{}).unhandledErrorMessages||null)"))
    print('before',d.execute_script("return [typeof window.writeEmbed,document.readyState,typeof window.ytAtR,typeof window.yt,window.yt&&Object.keys(window.yt).join()]"))
    print('call',d.execute_script("try{window.writeEmbed();return 'called'}catch(e){return String(e)+' '+e.stack}")); time.sleep(12)
    print('html',d.execute_script("return document.body.innerText.slice(0,300)"))
    print('video',d.execute_script("var v=document.querySelector('video');return v?[v.currentTime,v.videoWidth,v.videoHeight,v.error&&v.error.code]:null"))
    d.switch_to.default_content(); print(d.execute_script("return JSON.stringify(L)")); d.save_screenshot('out/pc.png')
    # where writeEmbed is set
    import urllib.request as u
    d.switch_to.frame(d.find_element_by_tag_name('iframe'))
    for x in d.execute_script("return [].map.call(document.scripts,function(s){return s.src}).filter(Boolean)"):
        t=u.urlopen(x).read().decode('utf8','replace')
        for m in re.finditer('writeEmbed',t): print(x[-45:],m.start(),t[max(0,m.start()-1200):m.start()+300]); print('=====')
finally:
    print('\n'.join(x for x in open('gd.log').read().split('\n') if 'error' in x.lower())[-5000:])
