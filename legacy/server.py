#!/usr/bin/env python3
import http.server, json, os, time, subprocess
os.chdir(os.path.expanduser('~/mogador'))
class H(http.server.SimpleHTTPRequestHandler):
    def do_POST(self):
        if self.path == '/save-switchbot':
            n = int(self.headers.get('Content-Length', 0))
            cfg = json.loads(self.rfile.read(n).decode('utf-8'))
            p = os.path.expanduser('~/.switchbot.json')
            with open(p, 'w') as f: json.dump({'token': cfg['token'], 'secret': cfg['secret']}, f)
            os.chmod(p, 0o600)
            self.send_response(200); self.end_headers(); self.wfile.write(b'{"ok":true}'); return
        if self.path == '/log':
            n = int(self.headers.get('Content-Length', 0))
            body = self.rfile.read(n).decode('utf-8', 'replace')[:500]
            with open('browser.log', 'a', encoding='utf-8') as f: f.write(body + '\n')
            self.send_response(200); self.end_headers(); self.wfile.write(b'{"ok":true}'); return
        if self.path == '/switchbot':
            n = int(self.headers.get('Content-Length', 0))
            cfg = json.loads(self.rfile.read(n).decode('utf-8'))
            ids = {'エアコン':'01-DEVICE_ID_DUMMY-81663825','ライト':'01-DEVICE_ID_DUMMY-84754109','扇風機':'01-DEVICE_ID_DUMMY-60861044','ライト2':'01-DEVICE_ID_DUMMY-52764351','電気':'01-DEVICE_ID_DUMMY-84754109'}
            dev = ids.get(cfg.get('device',''))
            if dev:
                subprocess.Popen(['python','switchbot.py','cmd',dev,'setAll',cfg['ac']] if cfg.get('ac') else ['python','switchbot.py','cmd',dev,'turnOn' if cfg.get('on') else 'turnOff'])
            self.send_response(200); self.end_headers(); self.wfile.write(b'{"ok":true}'); return
        if self.path != '/ask':
            self.send_response(404); self.end_headers(); return
        n = int(self.headers.get('Content-Length', 0))
        body = self.rfile.read(n).decode('utf-8', 'replace')
        try:
            q = json.loads(body).get('q', '')[:500]
        except Exception:
            q = body[:500]
        with open('inbox.jsonl', 'a', encoding='utf-8') as f:
            f.write(json.dumps({'ts': int(time.time()), 'q': q}, ensure_ascii=False) + '\n')
        self.send_response(200)
        self.send_header('Content-Type', 'application/json')
        self.end_headers()
        self.wfile.write(b'{"ok":true}')
    def log_message(self, *a):
        pass
http.server.ThreadingHTTPServer(('127.0.0.1', 8765), H).serve_forever()
