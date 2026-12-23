"""Plot one cell per Florida run, sorted by opening size and seed."""
from pathlib import Path
from html import escape
root=Path(__file__).parent
paper='#0A1721'
muted='#A3BBCC'
pale='#F0F7FA'
mint='#78E6C0'
gold='#FFD178'
coral='#FF786D'
svg=['<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 800 746" width="800" height="746" role="img" aria-labelledby="title desc">',
     '<title id="title">Miami after one day</title>',
     '<desc id="desc">Eight seeds per opening size. Round cells indicate containment, square cells indicate active infections. A gold center shows Guard presence at some point that day.</desc>']
def rect(x,y,w,h,fill,r=0):
    svg.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" fill="{fill}"/>')
def label(x,y,s,size=18,color=pale,weight=400,anchor="start"):
    svg.append(f'<text x="{x}" y="{y}" fill="{color}" font-family="DejaVu Sans, sans-serif" font-size="{size}" font-weight="{weight}" text-anchor="{anchor}">{escape(s)}</text>')
def dot(x,y,safe,guard):
    rect(x-14,y-14,28,28,mint if safe else coral,14 if safe else 4)
    if guard:
        rect(x-9,y-9,18,18,paper,9)
        rect(x-5,y-5,10,10,gold,5)
rect(0,0,800,746,paper,19)
label(30,43,'FLORIDA    /    STANDARD RULES',16,mint,700)
label(30,95,'Miami after one day',40,pale,700)
label(30,132,'Each column follows one seed, from 1 to 8, for each release.',20,muted)
dot(45,177,True,False)
label(72,184,'Contained',19)
dot(240,177,False,False)
label(266,184,'Still active',19)
rect(422,163,28,28,'#364959',14)
rect(416+15,172,10,10,gold,5)
label(462,184,'Guard reached Miami',19)
label(105,246,'Start',19,muted,700,'end')
for i in range(9):
    if i%2==0:rect(18,268+i*43,764,42,'#102632',7)
for name,file,x in [('6.4.0','baseline',149),('7.0','source',494)]:
    rows=[list(map(int,row.split())) for row in (root/f'{file}-miami.txt').read_text().splitlines()[1:]]
    assert len(rows)==72
    label(x+133,247,name,23,pale,700,'middle')
    count=0
    for i,size in enumerate(sorted(set(row[0] for row in rows))):
        y=289+i*43
        if file=='baseline':label(105,y+6,f'{size:,}',18,pale,400,'end')
        for j,row in enumerate(r for r in rows if r[0]==size):
            assert row[1]==j+1
            guard=row[7]>0
            count+=guard
            dot(x+j*38,y,row[4]+row[5]==0,guard)
    label(x+133,701,f'Guard in {count} of 72 runs',19,gold,700,'middle')
(root/'miami.svg').write_text('\n'.join(svg+['</svg>'])+'\n')
