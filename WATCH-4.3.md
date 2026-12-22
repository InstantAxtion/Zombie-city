# Why an outbreak can feel boring • 60 findings

The test is simple. Place zombies, press Play, put the phone down, then glance back. Can you tell what changed, why it changed and where to look next? A spectator should never have to run a police department to keep the story going.

## What the 4.2 experiments showed

Standard rules, no orders, six Florida starting locations. Each 1-zombie run used one of 40 seeds per city. The 1,000 and 10,000 groups used eight each. Active includes carriers and zombies in transit. Nearby county spread was sampled every 30 simulated minutes and counts zombies present at a location, so brief visits can be missed. These are simulation observations. They do not measure player enjoyment.

| Starting zombies | Runs | Active after 6 hours | Active after 24 hours | Seen in another county |
|---|---:|---:|---:|---:|
| 1 | 240 | 56 | 6 | 1 |
| 1,000 | 48 | 48 | 47 | 46 |
| 10,000 | 48 | 48 | 48 | 48 |

1. Only 6 of 240 single introductions lasted a day. A player following patient zero usually gets a short story.
2. Only one of those 240 reached another county during sampling. Most never use the statewide map.
3. Just 10 of 240 were clear after one hour. Many runs take a while to arrive at the same quiet ending.
4. All 40 single introductions in Key West had ended by hour six. A dramatic bottleneck may never get used.
5. Even in Miami, 11 of 40 were active at hour six and zero at hour 24. An apparently promising start often fades.
6. The default 1,000 stayed active a day in 47 of 48 trials. Early containment is scarcely a question at that size.
7. Every 10,000 start crossed a county boundary. A border alone rarely makes a memorable defense.
8. Key West averaged about 31,398 zombies after a day from 1,000 and 29,943 from 10,000. Bigger seeds need not create bigger spectacles. Eight runs per group cannot establish a general rule.
9. Orlando and Key West averaged 3.37 million and 31 thousand zombies from the same 1,000. The game needs to explain why geography matters so much.
10. The most interesting starting size between one and a thousand is hard to discover. These tests leave that interval open.

## Where the 4.2 interface asked too much • addressed in 4.3

11. Ops occupied prime screen space before anything happened. Incoming now shows approaching threats.
12. Orders suggested every incident needed instructions. Status now opens local conditions.
13. The guide taught deployment procedures before explaining autonomous response. It now starts with watching.
14. A player had to infer the next exposed town from moving dots. At-risk stops now show an ETA.
15. A carrier on the road could disappear from local statistics. Incoming lists infected groups in transit.
16. A quiet map could mean containment or a lull. The containment message includes travelers.
17. Ordinary towns had little civilian activity before contact. Commuter trips now create movement.
18. Daytime population was disconnected from workplaces. Returning shifts can carry exposure home.
19. Nearby residents had little reason to leave before local contact. Warnings now encourage relocation.
20. Shelter behavior depended heavily on player-created camps. Eligible receiving towns can open their own.
21. A packed hospital was largely an invisible modifier. The hospital view exposes demand.
22. A regional traffic jam was hard to locate. The pressure panel points to the busiest junction.
23. Green population glow could overwhelm a battle. Fronts can be emphasized separately.
24. A convoy's medical contribution was hard to see. Status now separates available and incoming kits.
25. Players needed several settings or direct orders to explore different responses. Tune groups travel, backup and care.

## Remaining simulation risks • code review and design hypotheses

26. A five-minute tick bundles reporting, bites and firing into one apparent jump.
27. A cell can represent many neighborhoods. A single local result hides the street-by-street struggle.
28. Moving toward the most attractive neighboring population can send multiple hordes down similar routes.
29. Zombies do not maintain a long-term destination across several junctions. A long march can look indecisive.
30. Police and troops at a location share ammunition. A fresh arrival can mask an exhausted local department.
31. Local police losses are deducted before military losses. Mixed defenses can tell the same casualty story repeatedly.
32. Backup requests use common thresholds. Separate departments may appear to make identical decisions.
33. The Florida routing budget limits requests per step. Simultaneous emergencies can look like unexplained inaction.
34. Non-Florida automatic dispatch simplifies travel. Players expecting Florida-style road routing everywhere may be disappointed.
35. A depleted donor may have people but no rounds. Observers need a reason when obvious nearby help stays put.
36. Hospital usage combines carriers and recovering patients. It is an estimate of pressure, not a hospital census.
37. A medical delivery depends on the supply system. A town can wait for care despite nearby staff.
38. Commuters are pooled. Following a particular person or family through the simulation is impossible.
39. A shift unable to return safely can leave residents at work. The consequences are easy to miss.
40. Regular travel uses broad time bands. Many towns can develop similar rhythms.
41. A single load value per location hides which approach is congested.
42. A closed route can turn back an entire group. There is no visible queue of individual vehicles.
43. Rural travel links are approximations. An unexpected shortcut can undermine a chokepoint.
44. Once a large population is gone, an empty region can stay visually uninteresting for hours.
45. A surviving isolated pocket and a fully contained state need different summaries even if both maps look quiet.

## Remaining viewing risks • verify on a phone

46. A single headline can bury a second, more interesting event happening elsewhere.
47. High speed can compress a report, defense and collapse into a blink.
48. At real-time speed the first tick takes five minutes. The player can mistake the wait for a freeze.
49. Opening most reports pauses the action. Reading the situation can interrupt the experience.
50. The daily commute can visually compete with a critical convoy. Test at statewide zoom.
51. Dense metro labels can hide small neighboring towns. Test Miami and Tampa on narrow screens.
52. A bright red city communicates size better than momentum. A shrinking horde may still look threatening.
53. Statewide totals hide local reversals. A county can recover while the state deteriorates.
54. Local totals can drop because people leave or because they die. The distinction deserves immediate feedback.
55. The first stop of an infected group is not necessarily where it finishes. An arrival marker can look like a guaranteed outbreak.
56. Alerts show a result more easily than its cause. A defense falling after the ammunition truck turns back deserves one connected headline.
57. Hourly replay can miss a fight that began and ended between snapshots.
58. The seven-day history eventually loses the earliest events of a long run.
59. The short dispatch log can lose the first call during a statewide crisis.
60. After containment, the map gives little explanation of the decisive moment. A short automatic recap would reward watching to the end.

## What to try next

- Compare 10, 30, 100 and 300 introductions in the same cities. Look for a range where both containment and escape happen naturally.
- Turn dispatch, travel and loss events into a single causal timeline for each county. Show the most important change without opening a menu.
- Test five minutes of hands-off viewing at three speeds on a small Android screen. Ask which town fell first, where survivors fled and what stopped the outbreak.
- Keep the player in control of placement and camera. Do not force spread, respawn zombies or invent waves to prolong quiet runs.
