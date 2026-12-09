import json, numpy as np, subprocess, wave
SR=44100; T=json.load(open('times.json')); N=int(SR*20)
fx=np.zeros(N)
def add(sig,t):
    i=int(t*SR); fx[i:i+len(sig)]+=sig[:max(0,N-i)]
def pop(freq=520,dur=0.09,amp=0.5):
    t=np.arange(int(SR*dur))/SR; f=freq*(1+1.2*np.exp(-t*40))
    return amp*np.sin(2*np.pi*np.cumsum(f)/SR)*np.exp(-t*38)
def chime(notes,start,step=0.09,amp=0.28):
    for k,n in enumerate(notes):
        t=np.arange(int(SR*0.9))/SR; s=amp*(np.sin(2*np.pi*n*t)+0.3*np.sin(4*np.pi*n*t))*np.exp(-t*4.5); add(s,start+k*step)
for k,d in enumerate(T['drops']):
    add(pop(480+40*(k%5)),d['t']-0.02)
    if d['full']: chime([784,988,1175],d['t']+0.05,0.07,0.18)
chime([523,659,784,1047],T['win'])
chime([659,784,988,1319],T['end']+0.15,0.1,0.22)
fx=np.clip(fx,-1,1)
with wave.open('fx.wav','wb') as w:
    w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((fx*32767).astype(np.int16).tobytes())
