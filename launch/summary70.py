"""Reproduce the Miami comparison and paired CPU summary in FaultLines.md."""
from collections import defaultdict
from pathlib import Path
from statistics import mean, median
import sys

root=Path(__file__).parent
def compare_miami(name):
    fields=(root/f"{name}-miami.txt").read_text().splitlines()
    rows=[list(map(int,x.split())) for x in fields[1:]]
    assert len(set((r[0],r[1]) for r in rows))==len(rows)==72
    contained=lambda r:r[4]+r[5]==0
    print(name, "contained",sum(map(contained,rows)), "middle",sum(2500<r[3]<556962 for r in rows),
          "2h contact",sum(r[6]>=120 for r in rows),"troops",sum(r[7]>0 for r in rows))
    print("size | contained | median contact (minutes) | troops | median peak")
    for size in sorted(set(r[0] for r in rows)):
        batch=[r for r in rows if r[0]==size]
        assert [r[1] for r in batch]==list(range(1,9))
        print(size,sum(map(contained,batch)),median(r[6] for r in batch),sum(r[7]>0 for r in batch),median(r[3] for r in batch))
    return rows

compare_miami("baseline")
actual=compare_miami("source")
checks=[list(map(int,row.split())) for row in (root/"miami70.txt").read_text().splitlines() if row.split()[0].isdigit()]
assert len(checks)==72
for a,b in zip(actual,checks):
    assert a==[b[k] for k in [0,1,2,4,5,6,7,9,10]],(a,b)
print("Session and simulation agree on all 72 starts.")
if "--miami" in sys.argv:sys.exit(0)
rows=defaultdict(dict)
for line in (root/"trials70.txt").read_text().splitlines():
    fields=line.split()
    if fields[0]=="Trial":trial=int(fields[1])
    elif len(fields)==1:key=fields[0]
    else:
        version,tick,trips,cost,p95,signature,exposed,risk,crossings=fields
        rows[key][trial,version,int(tick)//288]=(float(cost),trips,signature,exposed,risk,crossings)
for key in ["S12","WORLD"]:
    data=rows[key]
    assert len(data)==56
    for v in ["6.4","7.0"]:
        for day in range(1,8):
            assert len({data[trial,v,day][1:] for trial in range(4)})==1
    for group,ids in [("first",range(2)),("quiet",range(2,4)),("combined",range(4))]:
        for start in (1,5):
            a,b=[mean(row[0] for (t,v,d),row in data.items() if d>=start and v==version and t in ids) for version in ("6.4","7.0")]
            print(f"{key} {group} days {start}–7   {a:.3f} → {b:.3f} ms   {(b/a-1)*100:+.1f}%")
