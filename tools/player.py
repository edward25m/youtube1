import time,re,urllib.request as u
from selenium import webdriver
from selenium.webdriver.firefox.options import Options
o=Options(); o.binary_location='./firefox/firefox'
for k,v in {'media.autoplay.default':0,'browser.tabs.remote.autostart':False,'devtools.console.stdout.content':True,'browser.dom.window.dump.enabled':True}.items(): o.set_preference(k,v)
d=webdriver.Firefox(options=o,executable_path='./geckodriver',service_log_path='gd.log')
try:
    seen={}
    for n in range(5):
        d.get('http://127.0.0.1:8765/p.html?%d'%n); time.sleep(14)
        L=d.execute_script("return JSON.stringify(L)")
        d.switch_to.frame(d.find_element_by_tag_name('iframe'))
        s=d.execute_script("return [].map.call(document.scripts,function(s){return s.src}).filter(Boolean)")
        print(n,L,s)
        for x in s:
            if x in seen: continue
            t=u.urlopen(u.Request(x,headers={'User-Agent':'Mozilla/5.0 (X11; Linux x86_64; rv:68.0) Gecko/20100101 Firefox/68.0'})).read().decode('utf8','replace'); seen[x]=t
            r=d.execute_script("try{new Function(arguments[0]);return 'parses'}catch(e){return e.name+': '+e.message+' line '+e.lineNumber+' col '+e.columnNumber}",t)
            m=re.search(r'line (\d+) col (\d+)',r); ctx=''
            if m:
                ln=t.split('\n'); k=int(m.group(1)); 
                for off in (1,2,3):
                    if 0<=k-off<len(ln): ctx+='\n   [%d] '%off+ln[k-off][max(0,int(m.group(2))-90):int(m.group(2))+50]
            print('  ',len(t),r,ctx,'| ?.',len(re.findall(r'\w\?\.\w',t)),'| ??',t.count('??'),'| static{',t.count('static{'))
            if 'base.js' in x:
                r=d.execute_script("try{(0,eval)(arguments[0]);return 'ran, writeEmbed='+typeof window.writeEmbed}catch(e){return e.name+': '+e.message+'\\n'+(e.stack||'').slice(0,500)}",t); print('   run:',r)
        d.switch_to.default_content()
    d.save_screenshot('out/pc.png')
finally:
    print(open('gd.log').read()[-5000:])
