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
    h=d.execute_async_script("var cb=arguments[0];fetch(location.href,{credentials:'include'}).then(function(r){return r.text()}).then(cb)")
    i=h.index('window.yterr='); print(h[i:i+1100])
    # replay the page's own order in a fresh frame, recording every error
    r=d.execute_async_script('''var cb=arguments[1],h=arguments[0];
      h=h.replace(/<script/,'<script>window.__E=[];addEventListener("error",function(e){__E.push((e.message||"load fail "+(e.target.src||e.target.href))+" @"+String(e.filename).slice(-50)+":"+e.lineno+":"+e.colno+" "+(e.error&&e.error.stack||"").slice(0,900))},true);addEventListener("unhandledrejection",function(e){__E.push("REJ "+e.reason)})<\\/script><script').replace(/writeEmbed\\(\\);/,'__E.push("at call: "+typeof writeEmbed);writeEmbed();');
      var f=document.createElement('iframe');f.style.cssText='width:900px;height:500px;position:fixed;left:0;top:0';document.body.appendChild(f);var w=f.contentWindow;w.document.open();w.document.write(h);w.document.close();setTimeout(function(){cb(w.wrappedJSObject?JSON.stringify(w.wrappedJSObject.__E):JSON.stringify(w.__E))},9000)''',h)
    print('REPLAY',r)
finally:
    print('\n'.join(x for x in open('gd.log').read().split('\n') if 'error' in x.lower())[-5000:])
