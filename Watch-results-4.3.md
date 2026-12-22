# Watching Florida • Zombie City Atlas 4.3.0

## Choosing an outbreak

- For a local scare, place 30 in Miami. All twelve trials ended within one day.
- For an uncertain result, try 750 or 1,000. Each escaped containment for at least a day in five of twelve trials.
- For a large visible response, place 10,000. All twelve trials mobilized military units and reached another county.
- For a quiet introduction, place one. Only three of 240 single introductions across six cities were still active at 24 hours.

These samples come from the shipping Java simulation. No player orders, artificial waves or automatic zombie injections. Results are illustrative, not guaranteed odds.

## Six-city comparison

Each city uses its largest population group. Seeds start at 118. Each version has 40 seeds per city for one zombie and eight per city for each larger introduction. The 24-hour outcome includes zombies and incubating carriers, even when traveling. County crossings count observed zombies on the ground every 30 simulated minutes. Short visits can be missed. Random draws diverge as behavior changes across versions.

|Placed|Test count per version|4.2 active after 24h|4.3 active after 24h|4.2 crossed county|4.3 crossed county|
|---:|---:|---:|---:|---:|---:|
|1|240|6|3|1|1|
|1,000|48|47|42|46|42|
|10,000|48|48|48|48|48|

## Additional Miami runs in 4.3

These use the Miami label on the map, group 900 with 39,379 residents, and seeds 10000 through 10011. Location and seed selection differ from the comparison above. Columns count trials with a peak of more than twice the original number of zombies, police reinforcements observed traveling, military active or traveling, any open camp, a convoy with medicine, zombies present in another county, and any active infection after 24 hours. Travelers are observed at five-minute steps. Local police can fight without any reinforcements.

~~~
starting at 900 Miami pop 39379
10 12 trials double0 police0 troops0 camps12 medical0 other0 active24h0
30 12 trials double0 police1 troops0 camps12 medical0 other0 active24h0
100 12 trials double0 police0 troops0 camps12 medical12 other0 active24h0
300 12 trials double0 police2 troops0 camps12 medical12 other0 active24h1
500 12 trials double0 police7 troops0 camps12 medical12 other0 active24h2
750 12 trials double4 police6 troops4 camps12 medical12 other2 active24h5
1000 12 trials double4 police10 troops4 camps12 medical12 other3 active24h5
10000 12 trials double12 police12 troops12 camps12 medical12 other12 active24h12
~~~

## CPU timing on the build host

Same 128 MiB JVM heap limit, same 144 warmup steps, 576 measured steps per scenario, two passes in reverse order. Values are milliseconds per five-minute simulation step. The 1M case starts at 50 locations, others at Miami. No rendering or real phone is involved. Active workloads change as each outbreak evolves, so timing differences can reflect different stories. In particular, the 4.3 thousand-zombie run cleared early. Idle travel has a real cost, and the million-zombie sample showed little difference.

~~~
4.2.0
start 0 mean 0.035 p95 0.104 peak trips 0
start 1000 mean 3.565 p95 6.634 peak trips 4319
start 10000 mean 2.742 p95 4.694 peak trips 6492
start 1000000 mean 0.875 p95 2.570 peak trips 15275
4.3.0
start 0 mean 0.253 p95 0.900 peak trips 284
start 1000 mean 0.227 p95 0.805 peak trips 284
start 10000 mean 3.023 p95 5.329 peak trips 6344
start 1000000 mean 0.905 p95 2.842 peak trips 15239
4.3.0
start 0 mean 0.150 p95 0.351 peak trips 284
start 1000 mean 0.211 p95 0.568 peak trips 284
start 10000 mean 2.694 p95 4.708 peak trips 6344
start 1000000 mean 0.818 p95 2.377 peak trips 15239
4.2.0
start 0 mean 0.035 p95 0.089 peak trips 0
start 1000 mean 2.991 p95 5.118 peak trips 4319
start 10000 mean 2.703 p95 4.615 peak trips 6492
start 1000000 mean 0.831 p95 2.604 peak trips 15275
~~~

## Raw city results

### 4.2.0

~~~
Miami 1 n40 clear1h=2 active6h=11 active24h=0 otherCounty=0 avgZ=0 deaths=0
Miami 1000 n8 clear1h=0 active6h=8 active24h=7 otherCounty=6 avgZ=1423120 deaths=356292
Miami 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=4889258 deaths=1119006
Orlando 1 n40 clear1h=3 active6h=8 active24h=0 otherCounty=0 avgZ=0 deaths=0
Orlando 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=3372189 deaths=795150
Orlando 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=4528139 deaths=1062275
Key West 1 n40 clear1h=2 active6h=0 active24h=0 otherCounty=0 avgZ=0 deaths=0
Key West 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=31398 deaths=14619
Key West 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=29943 deaths=14217
Tallahassee 1 n40 clear1h=1 active6h=12 active24h=0 otherCounty=0 avgZ=0 deaths=1
Tallahassee 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=277254 deaths=90843
Tallahassee 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=297764 deaths=95147
Tampa 1 n40 clear1h=2 active6h=12 active24h=2 otherCounty=0 avgZ=0 deaths=1
Tampa 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1975897 deaths=465543
Tampa 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=2879410 deaths=675378
Jacksonville 1 n40 clear1h=0 active6h=13 active24h=4 otherCounty=1 avgZ=0 deaths=3
Jacksonville 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1245239 deaths=307712
Jacksonville 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1532306 deaths=395496
~~~

### 4.3.0

~~~
Miami 1 n40 clear1h=2 active6h=9 active24h=0 otherCounty=0 avgZ=0 deaths=0
Miami 1000 n8 clear1h=0 active6h=8 active24h=3 otherCounty=2 avgZ=242913 deaths=63569
Miami 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=4894142 deaths=1115978
Orlando 1 n40 clear1h=3 active6h=9 active24h=0 otherCounty=0 avgZ=0 deaths=0
Orlando 1000 n8 clear1h=0 active6h=8 active24h=7 otherCounty=8 avgZ=2628739 deaths=622663
Orlando 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=4440813 deaths=1043734
Key West 1 n40 clear1h=2 active6h=0 active24h=0 otherCounty=0 avgZ=0 deaths=0
Key West 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=27143 deaths=14193
Key West 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=28326 deaths=13866
Tallahassee 1 n40 clear1h=1 active6h=7 active24h=0 otherCounty=1 avgZ=0 deaths=1
Tallahassee 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=233269 deaths=87303
Tallahassee 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=246765 deaths=90812
Tampa 1 n40 clear1h=2 active6h=11 active24h=0 otherCounty=0 avgZ=0 deaths=0
Tampa 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1685486 deaths=413603
Tampa 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=2783756 deaths=662558
Jacksonville 1 n40 clear1h=0 active6h=16 active24h=3 otherCounty=0 avgZ=2 deaths=3
Jacksonville 1000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1200525 deaths=299161
Jacksonville 10000 n8 clear1h=0 active6h=8 active24h=8 otherCounty=8 avgZ=1486102 deaths=382502
~~~
