#!/usr/bin/env python3
"""Ritaglio dell'icona sopra un nome della Home della Postazione (prova delle porte, tema delle icone, 9 dicembre 2026).

Uso: ritaglio_icona.py <schermata.png> <x del nome> <y del nome> <etichetta>
Scrive i punti rossi e verdi pieni nell'icona (i disegni del pacchetto di icone di prova) e il ritaglio in PNG base64
(gli artefatti della prova non si leggono da ogni posto). Solo libreria standard.
"""
import base64
import struct
import sys
import zlib

f, cx, cy, nome = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]), sys.argv[4]
d = open(f, 'rb').read()
i = 8
w = h = ct = 0
idat = b''
while i < len(d):
    n, t = struct.unpack('>I4s', d[i:i + 8])
    c = d[i + 8:i + 8 + n]
    i += 12 + n
    if t == b'IHDR':
        w, h, _bd, ct = struct.unpack('>IIBB', c[:10])
    elif t == b'IDAT':
        idat += c
raw = zlib.decompress(idat)
bpp = 4 if ct == 6 else 3
st = w * bpp
rows = []
prev = bytearray(st)
p = 0
for _ in range(h):
    ft = raw[p]
    line = bytearray(raw[p + 1:p + 1 + st])
    p += 1 + st
    for k in range(st):
        a = line[k - bpp] if k >= bpp else 0
        b = prev[k]
        cc = prev[k - bpp] if k >= bpp else 0
        if ft == 1:
            line[k] = (line[k] + a) & 255
        elif ft == 2:
            line[k] = (line[k] + b) & 255
        elif ft == 3:
            line[k] = (line[k] + (a + b) // 2) & 255
        elif ft == 4:
            pa, pb, pc = abs(b - cc), abs(a - cc), abs(a + b - 2 * cc)
            line[k] = (line[k] + (a if pa <= pb and pa <= pc else b if pb <= pc else cc)) & 255
    rows.append(line)
    prev = line

# L'icona sta sopra il nome.
x0, x1 = max(0, cx - 80), min(w, cx + 80)
y0, y1 = max(0, cy - 190), max(0, cy - 25)
rossi = verdi = 0
for y in range(y0, y1):
    for x in range(x0, x1):
        r_, g_, b_ = rows[y][x * bpp:x * bpp + 3]
        if r_ > 200 and g_ < 60 and b_ < 60:
            rossi += 1
        if g_ > 160 and r_ < 60 and b_ < 90:
            verdi += 1
print('%s: rossi %d verdi %d' % (nome, rossi, verdi))


def png(x0, y0, x1, y1):
    data = b''.join(b'\x00' + bytes(rows[y][x0 * bpp:x1 * bpp]) for y in range(y0, y1))

    def ch(t, c):
        return struct.pack('>I', len(c)) + t + c + struct.pack('>I', zlib.crc32(t + c) & 0xffffffff)
    return (b'\x89PNG\r\n\x1a\n' + ch(b'IHDR', struct.pack('>IIBBBBB', x1 - x0, y1 - y0, 8, ct, 0, 0, 0))
            + ch(b'IDAT', zlib.compress(data, 9)) + ch(b'IEND', b''))


print('RITAGLIO %s %s' % (nome, base64.b64encode(png(x0, y0, x1, min(h, cy + 20))).decode()))
