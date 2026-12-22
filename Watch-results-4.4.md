# Breaking Point • Watching an outbreak without orders

These are seeded simulations of the release engine with Standard rules. A run counted as active when any zombies or incubating carriers remained, including travelers. All zombies came from the initial manual placement and subsequent infections. There were no interventions.

## Does one zombie have a chance?

| Starting group | Trials per version | 4.3 active after 24h | 4.4 active after 24h | 4.4 reached another county |
|---|---:|---:|---:|---:|
| 1 | 240 | 3 | 59 | 36 |
| 1,000 | 48 | 42 | 47 | 44 |
| 10,000 | 48 | 48 | 48 | 48 |

For one zombie, 120 of 240 were active after six hours. The 24-hour count ranged from 1 of 40 in Key West to 23 of 40 in Jacksonville. A late sighting now gives small clusters a better chance to hide in a crowd. A larger military response still depends on the threat.

The 1,000 and 10,000 groups remain biased toward persistent outbreaks. Persistence does not tell us how much territory changed hands. The 10,000 group produced about 1.85 million zombies on average at 24 hours, down from about 2.31 million in 4.3. These are sample outcomes, not forecasts.

Use tools/Play.java from the source archive to repeat this comparison. It starts at each city's largest group, using seeds beginning at 118. Other-county contact is sampled every 30 simulated minutes and brief crossings can be missed. Averages are rounded down per city.

~~~
Miami 1 n40 clear1h=4 active6h=21 active24h=9 otherCounty=2 avgZ=40413 deaths=10732
Miami 1000 n8 clear1h=0 active6h=8 active24h=7 otherCounty=4 avgZ=983179 deaths=234852
Miami 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=4047800 deaths=929839
Orlando 1 n40 clear1h=3 active6h=18 active24h=13 otherCounty=6 avgZ=42848 deaths=10503
Orlando 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=2099282 deaths=498458
Orlando 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=3088241 deaths=716730
Key West 1 n40 clear1h=5 active6h=10 active24h=1 otherCounty=1 avgZ=593 deaths=236
Key West 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=40687 deaths=12775
Key West 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=35599 deaths=13117
Tallahassee 1 n40 clear1h=0 active6h=19 active24h=2 otherCounty=3 avgZ=0 deaths=3
Tallahassee 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=266417 deaths=72499
Tallahassee 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=333802 deaths=79413
Tampa 1 n40 clear1h=4 active6h=24 active24h=11 otherCounty=4 avgZ=42219 deaths=10946
Tampa 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1251541 deaths=314317
Tampa 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=2296471 deaths=526699
Jacksonville 1 n40 clear1h=1 active6h=28 active24h=23 otherCounty=20 avgZ=56127 deaths=16608
Jacksonville 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1185757 deaths=285420
Jacksonville 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1285675 deaths=312580
~~~

## Choosing a number in Miami

Twelve fresh runs per quantity, seeds 10000–10011, at the Miami label. The columns count trials with more than twice the starting zombie count, police in transit, military present or traveling, camps, medical convoys, zombies observed in another county, and infection still active after one day. Twelve trials are too few to infer exact odds. Try 300 if you want an uncertain ending.

~~~
starting at 900 Miami pop 39379
10 12 trials double1 police2 troops0 camps12 medical1 other0 active24h2
30 12 trials double4 police9 troops4 camps12 medical6 other1 active24h9
100 12 trials double3 police11 troops3 camps12 medical12 other2 active24h11
300 12 trials double3 police7 troops3 camps12 medical12 other4 active24h6
500 12 trials double4 police11 troops4 camps12 medical12 other4 active24h8
750 12 trials double9 police12 troops9 camps12 medical12 other8 active24h10
1000 12 trials double9 police12 troops9 camps12 medical12 other7 active24h10
10000 12 trials double12 police12 troops12 camps12 medical12 other12 active24h12
~~~

## Longer runs and limits

Each row ends a simulated day. The simulation saved and reloaded at each daily boundary. Population and responder accounting was checked hourly, with a 128 MiB Java heap on the build host. The first group starts in Miami, and the million starts across 50 locations. The seed is 1006. Military and relocation values are cumulative movements. A person can move more than once.

~~~
initial10000 day1 z4027011 live18277135 military3564 regrouped0 settled0 events21
initial10000 day2 z5840397 live16009704 military4131 regrouped0 settled0 events79
initial10000 day3 z8282043 live13021582 military4131 regrouped0 settled0 events96
initial10000 day4 z13809096 live6219907 military5265 regrouped0 settled0 events96
initial10000 day5 z15798538 live3813656 military5265 regrouped0 settled0 events96
initial10000 day6 z16617550 live2787735 military6300 regrouped0 settled0 events96
initial10000 day7 z17618788 live1579126 military6399 regrouped0 settled0 events96
initial1000000 day1 z19238412 live789015 military6966 regrouped0 settled0 events96
initial1000000 day2 z19883763 live6540 military7910 regrouped0 settled0 events96
initial1000000 day3 z19889862 live0 military8100 regrouped0 settled0 events96
initial1000000 day4 z19889862 live0 military8100 regrouped0 settled0 events96
initial1000000 day5 z19889862 live0 military8100 regrouped0 settled0 events96
initial1000000 day6 z19889862 live0 military8100 regrouped0 settled0 events96
initial1000000 day7 z19889862 live0 military8100 regrouped0 settled0 events96
initial1 day3 z0 live23372208 military0 regrouped0 settled2205 events6
initial10 day3 z0 live23372046 military0 regrouped0 settled44189 events4
initial30 day3 z6044574 live15734603 military4131 regrouped0 settled0 events96
initial100 day3 z0 live23370267 military0 regrouped0 settled192299 events6
initial300 day3 z0 live23369249 military0 regrouped0 settled106371 events7
initial500 day3 z5842679 live16001704 military3757 regrouped0 settled5437 events70
initial750 day3 z5983903 live15825960 military4131 regrouped0 settled1050 events96
~~~

In the two seven-day runs the Guard deployed but did not regroup. Regrouping needs an eligible rested detachment next to a threatened approach. It remains worth checking how often that happens on a real map. Returns were visible in smaller runs. Resettlement uses groups and available housing, without tracking individual families. The timeline retains 96 changes and can miss very short events.
