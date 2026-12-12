#!/usr/bin/env python3
"""Dove va la schermata della chiamata quando la chiamata finisce (prova-chiamata, 12 dicembre 2026).

Uso: fine_chiamata.py <video.mp4> <secondo di partenza> <etichetta>
La schermata della chiamata ha lo sfondo blu notte (#1F2A44). Per ogni fotogramma (12 al secondo, 3 secondi) scrive la
parte di schermo blu notte e il riquadro che la contiene, in percentuale dello schermo: se la finestra si rimpicciolisce
verso un angolo il riquadro si stringe e si sposta; se sfuma sul posto il riquadro resta intero e la parte cala.
Alla fine una riga «RIASSUNTO» con il riquadro più piccolo visto prima che il blu sparisca.
"""
import subprocess
import sys

video, ss, nome = sys.argv[1], sys.argv[2], sys.argv[3]
W, H = 72, 160
raw = subprocess.run(
    ['ffmpeg', '-loglevel', 'error', '-ss', ss, '-i', video, '-t', '3', '-vf', 'fps=12,scale=%d:%d' % (W, H),
     '-f', 'rawvideo', '-pix_fmt', 'rgb24', '-'], capture_output=True, check=False).stdout
n = len(raw) // (W * H * 3)
piu_piccolo = None
for f in range(n):
    base = f * W * H * 3
    xs, ys = [], []
    for y in range(H):
        for x in range(W):
            i = base + (y * W + x) * 3
            r, g, b = raw[i], raw[i + 1], raw[i + 2]
            if abs(r - 0x1F) < 14 and abs(g - 0x2A) < 14 and abs(b - 0x44) < 16:
                xs.append(x)
                ys.append(y)
    parte = 100 * len(xs) // (W * H)
    if xs:
        box = (100 * min(xs) // W, 100 * min(ys) // H, 100 * (max(xs) + 1) // W, 100 * (max(ys) + 1) // H)
        if parte >= 3:
            area = (box[2] - box[0]) * (box[3] - box[1])
            if piu_piccolo is None or area < piu_piccolo[0]:
                piu_piccolo = (area, f, box, parte)
        print('%s f%02d: blu %d%%, riquadro x %d-%d y %d-%d' % (nome, f, parte, box[0], box[2], box[1], box[3]))
    else:
        print('%s f%02d: blu 0%%' % (nome, f))
if piu_piccolo:
    a, f, box, parte = piu_piccolo
    print('RIASSUNTO %s: riquadro più piccolo f%02d x %d-%d y %d-%d (%d%% dello schermo, blu %d%%)'
          % (nome, f, box[0], box[2], box[1], box[3], a // 100, parte))
