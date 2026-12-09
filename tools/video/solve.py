import random, json
from collections import deque
CAP=4
def moves(st):
    for i,a in enumerate(st):
        if not a: continue
        for j,b in enumerate(st):
            if i==j or len(b)>=CAP: continue
            if b and b[-1]!=a[-1]: continue
            if not b and len(set(a))==1: continue  # useless
            yield i,j
def apply(st,i,j):
    st=[list(t) for t in st]; st[j].append(st[i].pop()); return st
def key(st): return tuple(sorted(tuple(t) for t in st))
def solved(st): return all(not t or (len(t)==CAP and len(set(t))==1) for t in st)
def bfs(st):
    q=deque([(st,[])]); seen={key(st)}
    while q:
        s,p=q.popleft()
        if solved(s): return p
        for i,j in moves(s):
            n=apply(s,i,j); k=key(n)
            if k in seen: continue
            seen.add(k); q.append((n,p+[(i,j)]))
best=None
for seed in range(200):
    r=random.Random(seed); balls=[c for c in [0,1,2,3] for _ in range(CAP)]; r.shuffle(balls)
    st=[balls[k*4:(k+1)*4] for k in range(4)]+[[],[]]
    if any(len(set(t))==1 for t in st if t): continue
    p=bfs(st)
    if p and 10<=len(p)<=12: best=(st,p); break
print(json.dumps({'tubes':best[0],'sol':best[1]}))
json.dump({'tubes':best[0],'sol':best[1]},open('lvl.json','w'))
