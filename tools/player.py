import time
from selenium import webdriver
from selenium.webdriver.firefox.options import Options
o=Options(); o.binary_location='./firefox/firefox'; o.set_preference('media.autoplay.default',0); o.set_preference('app.update.enabled',False)
d=webdriver.Firefox(options=o,executable_path='./geckodriver',service_log_path='gd.log'); d.set_window_size(1280,800)
print(d.capabilities['browserVersion'])
d.get('http://127.0.0.1:8765/p.html')
for i in range(6):
    time.sleep(6)
    print(i,d.execute_script("return JSON.stringify([L,window.P&&P.getCurrentTime&&P.getCurrentTime(),window.P&&P.getPlaybackQuality&&P.getPlaybackQuality(),window.P&&P.getAvailableQualityLevels&&P.getAvailableQualityLevels()])"))
    if i in(1,5): d.save_screenshot('out/s%d.png'%i)
f=d.find_element_by_tag_name('iframe'); d.switch_to.frame(f)
print(d.execute_script("return document.body.innerText.slice(0,600)"))
print(d.execute_script("var v=document.querySelector('video');return v?[v.currentTime,v.videoWidth,v.videoHeight,v.error&&v.error.code]:null"))
d.quit()
