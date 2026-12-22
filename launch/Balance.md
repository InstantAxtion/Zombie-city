# Holdouts · Miami opening tests

The same twelve random seeds can give a misleading impression of a starting quantity. Here are 48 runs per opening. All use Standard rules, Florida, Miami location 900 and a single manual placement at the start. No additional placements or player orders.

| Placed | Still active at 24 h | Median hours with armed contact | Median living at 24 h |
|---:|---:|---:|---:|
| 1 | 0/48 | 5.0 | 23,372,170 |
| 1,000 | 0/48 | 9.5 | 23,369,936 |
| 1,250 | 0/48 | 9.8 | 23,369,380 |
| 2,250 | 11/48 | 12.4 | 23,366,842 |
| 3,000 | 19/48 | 16.1 | 23,364,732 |
| 3,250 | 27/48 | 24.0 | 22,011,940 |
| 3,500 | 37/48 | 24.0 | 21,212,696 |
| 3,750 | 43/48 | 24.0 | 20,744,830 |
| 4,000 | 46/48 | 24.0 | 20,507,628 |
| 10,000 | 48/48 | 24.0 | 19,743,684 |

Active means at least one zombie or carrier remained, including travelers. Contact counts each five-minute interval in which zombies shared any location with armed responders who had ammunition. It does not count shots fired. Living includes carriers. This is a game balance test, not a prediction for another settlement.

To reproduce, extract the 6.1 source, open the folder containing test.sh and use the following commands.

```sh
bash test.sh
javac -cp build/test -d build/test /path/to/FloridaTrials.java
java -Xmx128m -cp build/test com.instantaxtion.zombiesandbox.FloridaTrials
```

[Full results](FloridaTrials.csv)
