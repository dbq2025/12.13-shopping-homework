"""Use a backend configured with mock-only and http://127.0.0.1:18990."""
import json
import sys
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from eval import ask


class Mock(BaseHTTPRequestHandler):
    def do_POST(self):
        assert self.headers['Authorization']=='Bearer mock-only'
        self.rfile.read(int(self.headers['Content-Length']))
        calls.append(self.path)
        self.send_response(status)
        self.end_headers()
        self.wfile.write(json.dumps({'choices':[{'finish_reason':'stop','message':{'content':body}}]}).encode())


calls=[]
with ThreadingHTTPServer(('127.0.0.1',18990),Mock) as server:
    threading.Thread(target=server.serve_forever,daemon=True).start()
    for status,body in [(429,''),(503,''),(200,'invalid'),(200,'{"intent":"SEARCH","id":123}')]:
        before=len(calls)
        d=ask(int(sys.argv[1]),'200元以内黑色耳机')
        assert len(calls)==before+1 and d['mode']=='LOCAL' and [p['id'] for p in d['products']]==['5','9']
        print('PASS',status,len(calls))
    server.shutdown()
