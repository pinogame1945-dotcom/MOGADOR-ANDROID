#!/usr/bin/env python3
import json,sys,time,uuid,hmac,hashlib,base64,urllib.request,os
cfg=json.load(open(os.path.expanduser('~/.switchbot.json')))
tok,sec=cfg['token'],cfg['secret']
def req(method,path,body=None):
    t=str(int(time.time()*1000)); n=str(uuid.uuid4())
    sign=base64.b64encode(hmac.new(sec.encode(),(tok+t+n).encode(),hashlib.sha256).digest()).decode()
    r=urllib.request.Request('https://api.switch-bot.com'+path,method=method,
        data=json.dumps(body).encode() if body else None,
        headers={'Authorization':tok,'sign':sign,'t':t,'nonce':n,'Content-Type':'application/json'})
    with urllib.request.urlopen(r,timeout=20) as resp:
        return json.load(resp)
cmd=sys.argv[1] if len(sys.argv)>1 else 'list'
if cmd=='list':
    d=req('GET','/v1.1/devices')['body']
    for x in d.get('deviceList',[])+d.get('infraredRemoteList',[]):
        print(x.get('deviceId'),x.get('deviceType'),x.get('deviceName'))
elif cmd=='status':
    print(json.dumps(req('GET',f'/v1.1/devices/{sys.argv[2]}/status'),ensure_ascii=False))
elif cmd=='cmd':
    body={'command':sys.argv[3],'parameter':sys.argv[4] if len(sys.argv)>4 else 'default','commandType':'command'}
    print(json.dumps(req('POST',f'/v1.1/devices/{sys.argv[2]}/commands',body),ensure_ascii=False))
