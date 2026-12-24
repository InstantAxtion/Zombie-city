"""Check survival denominators and summarize the matched releases."""
from pathlib import Path
from collections import defaultdict
from statistics import mean
root=Path(__file__).resolve().parent
def rows(name):
    return [s.split() for s in (root/name).read_text().splitlines()[1:]]
def split(file):
    last={}
    for r in rows(file):
        assert len(r)==18
        k=int(r[0]); tick=int(r[1])
        assert int(r[2])==(1000 if tick<=12 else 15000)
        assert tick>last.get(k,[0,0])[1]
        last[k]=[int(r[i]) for i in range(8)]
    assert set(last)==set(range(1,9))
    return last
old=split("baseline.txt")
new=split("split.txt")
def display_time(t):
    return f"D{1+t//288} {t//12%24:02d}:{t%12*5:02d}"
def outcome(r):
    if r[3]==0:return "No civilians"
    if r[4]+r[5]==0:return "Contained"
    return "Active"
print("| Seed | 7.0.1 | 7.1.0 | Civilians left in 7.1.0 |")
print("| ---: | --- | --- | ---: |")
for k in range(1,9):
    a,b=old[k],new[k]
    print(f"| {k} | {outcome(a)} {display_time(a[1])} | {outcome(b)} {display_time(b[1])} | {b[3]:,} |")
assert sum(outcome(r)=='Contained' for r in old.values())==0
assert sum(outcome(r)=='Contained' for r in new.values())==6
print()
cities=[defaultdict(list),defaultdict(list)]
for idx,name in enumerate(["cities701.txt","cities.txt"]):
    for row in rows(name):
        assert int(row[3])==864
        cities[idx][row[1]].append(row)
print("| Opening site | 7.0.1 | 7.1.0 |")
print("| --- | ---: | ---: |")
for city in cities[0]:
    values=[]
    for sample in cities:
        batch=sample[city]
        assert [int(x[2]) for x in batch]==list(range(1,9))
        values.append(sum(int(x[4])>0 for x in batch))
    print(f"| {city.replace('_',' ')} | {values[0]} / 8 | {values[1]} / 8 |")
print()
for report in (root/'finals.txt').read_text().splitlines():
    fields=report.split()
    assert new[int(fields[1])][1]==int(fields[3])
    assert int(fields[fields.index('arrivals')+1])==sum(int(fields[fields.index(k)+1]) for k in ['healthy','infected'])+int(report.split(" turned ")[-1].split()[0])
costs=defaultdict(list)
for line in (root/'timings.txt').read_text().splitlines():
    a=line.split()
    if a[0]=='Trial':continue
    if len(a)==1:region=a[0];continue
    assert len(a)==9
    costs[region,a[0]].append(float(a[3]))
for region in ['S12','WORLD']:
    for version in ['7.0.1','7.1.0']:
        a=costs[region,version]
        assert len(a)==14
        print(region,version,round(mean(a),3))
