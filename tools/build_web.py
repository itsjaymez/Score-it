"""Wraps web/app.html (the same page as the Claude artifact) into the full
document the Android app loads: app/src/main/assets/index.html.
Run after editing web/app.html:  python3 tools/build_web.py"""
import os
root = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
body = open(os.path.join(root, 'web/app.html'), encoding='utf-8').read()
head = ('<!doctype html>\n<html lang="en">\n<head>\n<meta charset="utf-8">\n'
        '<meta name="viewport" content="width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no,viewport-fit=cover">\n'
        '<style>html,body{margin:0}</style>\n</head>\n<body>\n')
out = os.path.join(root, 'app/src/main/assets/index.html')
os.makedirs(os.path.dirname(out), exist_ok=True)
open(out, 'w', encoding='utf-8').write(head + body + '\n</body>\n</html>\n')
print('Wrote app/src/main/assets/index.html')
