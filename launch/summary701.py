"""Check paired outcomes, then summarize per-tick CPU cost."""
from pathlib import Path
from statistics import mean
from collections import defaultdict
raw=defaultdict(dict)
for line in (Path(__file__).parent/'three-way.txt').read_text().splitlines():
    a=line.split()
    if a[0]=='Trial':
        trial=int(a[1])
    elif len(a)==1:
        region=a[0]
    else:
        version,tick,trips,cost,p95,signature,exposed,risk,crossings=a
        raw[region,trial,int(tick)//288][version]=(float(cost),trips,signature,exposed,risk,crossings)
assert len(raw)==42
for k,r in raw.items():
    assert r['7.0.0'][1:]==r['7.0.1'][1:],k
    for version,values in r.items():
        assert values[1:]==raw[k[0],0,k[2]][version][1:]
print("Daily population hashes, trips, exposed sites, risk and crossings match for 7.0.0 and 7.0.1.")
for region in ['S12','WORLD']:
    for first in (1,5):
        rows=[raw[region,t,d] for t in range(3) for d in range(first,8)]
        history=[mean(r[v][0] for r in rows) for v in ['6.4.0','7.0.0','7.0.1']]
        base,regular,patch=history
        print(region,'days',first,'to 7',' '.join(f'{v:.3f}' for v in history),
              f'vs 7.0.0 {patch/regular-1:+.1%}',f'vs 6.4 {patch/base-1:+.1%}')
repeat=Path(__file__).parent/'quiet701.txt'
if repeat.is_file():
    clean=defaultdict(dict)
    for line in repeat.read_text().splitlines():
        a=line.split()
        if a[0]=='Trial':trial=int(a[1]);continue
        version,tick,trips,cost,p95,signature,exposed,risk,crossings=a
        day=int(tick)//288
        assert raw['S12',0,day][version][1:]==(trips,signature,exposed,risk,crossings)
        clean[trial,day][version]=float(cost)
    assert len(clean)==28
    for first in (1,5):
        rows=[r for (_,d),r in clean.items() if d>=first]
        a,b=[mean(r[v] for r in rows) for v in ['7.0.0','7.0.1']]
        print(f"Florida repeat days {first} to 7 {a:.3f} {b:.3f} vs 7.0.0 {b/a-1:+.1%}")
