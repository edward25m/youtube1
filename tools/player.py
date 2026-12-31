import time,re
from selenium import webdriver
from selenium.webdriver.firefox.options import Options
o=Options(); o.binary_location='./firefox/firefox'
for k,v in {'media.autoplay.default':0,'browser.tabs.remote.autostart':False,'devtools.console.stdout.content':True,'browser.dom.window.dump.enabled':True}.items(): o.set_preference(k,v)
d=webdriver.Firefox(options=o,executable_path='./geckodriver',service_log_path='gd.log'); d.set_script_timeout(40)
try:
    d.get('http://127.0.0.1:8765/p.html'); time.sleep(12); print(d.execute_script("return JSON.stringify(L)"))
    d.switch_to.frame(d.find_element_by_tag_name('iframe'))
    h=d.execute_async_script("var cb=arguments[0];fetch(location.href,{credentials:'include'}).then(function(r){var a='';r.headers.forEach(function(v,k){a+=k+': '+v+'\\n'});return r.text().then(function(t){cb(a+'\\n\\n'+t)})},function(e){cb('ERR '+e)})")
    print('UA',d.execute_script("return navigator.userAgent")); print(h[:h.find('\n\n')][:3000])
    for m in re.finditer(r'<script[^>]*>',h): print(m.start(),m.group(0)[:400], '>>', h[m.end():m.end()+160].replace('\n',' '))
    for w in ('writeEmbed','player_embed_tcl','EXPERIMENT_FLAGS'): print(w,[h[max(0,m.start()-120):m.start()+160] for m in re.finditer(w,h)][:4])
    # load each script again as a real tag, and catch what it throws
    r=d.execute_async_script("""var cb=arguments[0],out=[],l=[].map.call(document.scripts,function(s){return s.src}).filter(Boolean),n=[].map.call(document.scripts,function(s){return s.nonce}).filter(Boolean)[0];
      window.addEventListener('error',function(e){out.push('ERROR '+e.message+' @'+(e.filename||'').slice(-60)+':'+e.lineno+':'+e.colno+' '+(e.error&&e.error.stack||'').slice(0,700))},true);
      (function go(i){if(i==l.length){setTimeout(function(){cb(out)},1500);return}var s=document.createElement('script');if(n)s.nonce=n;s.src=l[i];s.onload=function(){out.push('loaded '+i+' writeEmbed='+typeof window.wrappedJSObject);go(i+1)};s.onerror=function(){out.push('blocked '+i);go(i+1)};document.head.appendChild(s)})(0)""")
    print('\n'.join(r)); time.sleep(3); print(d.execute_script("return [typeof window.writeEmbed,typeof (window.wrappedJSObject||{}).writeEmbed,document.body.innerHTML.length]"))
finally:
    print('\n'.join(x for x in open('gd.log').read().split('\n') if 'error' in x.lower())[-5000:])
