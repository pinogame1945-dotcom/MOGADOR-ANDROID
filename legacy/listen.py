import subprocess, json, os, re, time
BASE=os.path.expanduser('~/mogador')
WAKE=['モガドール','モバドール','もがどーる','モガちゃん','もがちゃん','もこちゃん','モコちゃん','もがどーるちゃん','岡ちゃん','おかちゃん','わかちゃん','ワカちゃん']
DEV={'ライト':'01-DEVICE_ID_DUMMY-84754109','ライト2':'01-DEVICE_ID_DUMMY-52764351','エアコン':'01-DEVICE_ID_DUMMY-81663825','扇風機':'01-DEVICE_ID_DUMMY-60861044'}
def speak(t):
    h=time.localtime().tm_hour
    if 6<=h<22:
        subprocess.run(['termux-tts-speak',t],timeout=30)
def handle(q):
    m=re.search(r'(ライト2|ライト|エアコン|扇風機).*(つけて|付けて|点けて|オン|消して|けして|消し|けし|オフ)',q)
    if m:
        on=bool(re.search(r'つけて|付けて|点けて|オン',m.group(2)))
        subprocess.run(['python',os.path.join(BASE,'switchbot.py'),'cmd',DEV[m.group(1)],'turnOn' if on else 'turnOff'],timeout=30)
        speak('はーい指揮官、'+m.group(1)+('つけたよぉ。' if on else '消したよぉ。'))
        return
    with open(os.path.join(BASE,'inbox.jsonl'),'a') as f:
        f.write(json.dumps({'ts':int(time.time()),'q':q},ensure_ascii=False)+'\n')
    speak('わかったよぉ、指揮官。ちょっと待ってねぇ。')
awaiting=False
while True:
    try:
        r=subprocess.run(['termux-speech-to-text'],capture_output=True,text=True,timeout=120)
        raw=(r.stdout or '').strip()
        t=raw
        try:
            d=json.loads(raw)
            t=d.get('text','') or ''
            if not t:
                with open(os.path.join(BASE,'listen.log'),'a') as f: f.write('RAW:'+raw+'\n')
        except Exception:
            pass
        t=t.strip()
    except Exception:
        time.sleep(2); continue
    if not t:
        time.sleep(0.5); continue
    with open(os.path.join(BASE,'listen.log'),'a') as f:
        f.write(t+'\n')
    if awaiting:
        awaiting=False; handle(t); continue
    for w in WAKE:
        if w in t:
            rest=t.split(w,1)[1].strip(' 、,。')
            if rest: handle(rest)
            else:
                awaiting=True; speak('呼んだぁ、指揮官？どうしたのぉ。')
            break
