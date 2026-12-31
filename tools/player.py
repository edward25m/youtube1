import time
from selenium import webdriver
from selenium.webdriver.firefox.options import Options
o=Options(); o.binary_location='./firefox/firefox'
for k,v in {'media.autoplay.default':0,'browser.tabs.remote.autostart':False,'devtools.console.stdout.content':True,'browser.dom.window.dump.enabled':True,'layers.acceleration.disabled':True}.items(): o.set_preference(k,v)
d=webdriver.Firefox(options=o,executable_path='./geckodriver',service_log_path='gd.log')
try:
    print(d.capabilities['browserVersion'])
    d.get('http://127.0.0.1:8765/p.html')
    for i in range(5):
        time.sleep(6); print(i,d.execute_script("return JSON.stringify([L,window.P&&P.getCurrentTime&&P.getCurrentTime(),window.P&&P.getPlaybackQuality&&P.getPlaybackQuality()])"))
    d.save_screenshot('out/pc.png')
    d.switch_to.frame(d.find_element_by_tag_name('iframe'))
    print(d.execute_script("return document.title+' | '+document.body.innerText.slice(0,600)+' | '+document.body.innerHTML.length+' | '+[].map.call(document.scripts,function(s){return s.src}).join(' ')"))
    print(d.execute_script("var v=document.querySelector('video');return v?[v.currentTime,v.videoWidth,v.videoHeight,v.error&&v.error.code]:null"))
finally:
    print(open('gd.log').read()[-9000:])
