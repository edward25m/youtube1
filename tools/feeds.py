import re,urllib.request as u
H=['Vevo','TrapNation','NPRMusic','COLORSxSTUDIOS','AfroNation','BoomplayMusic','FIFA','premierleague','SkySportsPL','UEFA','LaLiga','beINSPORTS','ESPNFC','NBA','WWE','CocomelonNurseryRhymes','Cocomelon','PinkfongBabyShark','Blippi','SuperSimpleSongs','PeppaPigOfficial','sesamestreet','NatGeoKids','BBCNews','aljazeeraenglish','dwnews','CNN','BBCNewsAfrica','SkyNews','AssociatedPress','RottenTomatoesTRAILERS','netflix','MOVIECLIPS','FilmRiseMovies','MarvelEntertainment']
def g(x): return u.urlopen(u.Request(x,headers={'User-Agent':'Mozilla/5.0','Accept-Language':'en'}),timeout=20).read().decode('utf8','replace')
for h in H:
    try:
        p=g('https://www.youtube.com/@'+h); c=(re.search(r'"externalId":"(UC[^"]+)"',p) or re.search(r'channel_id=(UC[\w-]+)',p)).group(1)
        try:
            f=g('https://www.youtube.com/feeds/videos.xml?channel_id='+c); t=re.findall(r'<title>([^<]*)',f); print(h,c,'|',t[0],'|',len(t)-1,'|',t[1:3],'|',re.findall(r'<published>([^<]*)',f)[1:2])
        except Exception as e: print(h,c,'FEED',e)
    except Exception as e: print(h,'PAGE',repr(e))
