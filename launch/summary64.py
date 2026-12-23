"""Compare paired daily samples and verify reported totals and map counters."""
from collections import defaultdict
from pathlib import Path
from statistics import mean
import sys

path = Path(sys.argv[1]) if len(sys.argv)>1 else Path(__file__).with_name("trials64.txt")
results = defaultdict(dict)
for line in path.read_text().splitlines():
    fields=line.split()
    if fields[0]=="Trial":
        trial=int(fields[1])
    elif len(fields)==1:
        key=fields[0]
    else:
        version,tick,trips,cost,p95,signature,exposed,risk,crossings=fields
        results[key][trial,version,int(tick)//288]=(float(cost),trips,signature,exposed,risk,crossings)

for key in ("S12","WORLD"):
    rows=results[key]
    assert len(rows)==4*2*7, "Incomplete trial"
    for day in range(1,8):
        for release in ("6.3","6.4"):
            assert len({row[1:] for (t,v,d),row in rows.items() if d==day and v==release})==1,(release,key,day)
        assert len({row[1:] for (t,v,d),row in rows.items() if d==day})==1,(key,day,"mismatch between releases")
    for start in (1,5):
        a,b=[mean(row[0] for (t,v,d),row in rows.items() if d>=start and v==version)
             for version in ("6.3","6.4")]
        print(f"{key} days {start}–7   {a:.3f} → {b:.3f} ms   {(b/a-1)*100:+.1f}%")
