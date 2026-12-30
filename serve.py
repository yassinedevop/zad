#!/usr/bin/env python3
"""python3 serve.py          this computer only
python3 serve.py --lan    also phones on the same Wi-Fi"""
import functools, http.server, os, socket, sys
lan = '--lan' in sys.argv
os.chdir(os.path.dirname(os.path.abspath(__file__)))
H = functools.partial(http.server.SimpleHTTPRequestHandler, directory='web')
s = http.server.ThreadingHTTPServer(('0.0.0.0' if lan else '127.0.0.1', 8420), H)
print('http://localhost:8420')
if lan:
    try:
        c = socket.socket(socket.AF_INET, socket.SOCK_DGRAM); c.connect(('192.0.2.1', 9)); print(f'http://{c.getsockname()[0]}:8420')
    except OSError: pass
try: s.serve_forever()
except KeyboardInterrupt: pass
