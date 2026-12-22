# Where the two apps' rules differed

Found on 12-19 by comparing iOS (`origin/main`) and Android (`origin/master`) rule by rule before
the shared module replaced both. The rules match almost line for line: levels, reasons, thresholds,
defaults, validation ranges, pavement model, moods, caption rotation, theme dates, the built-in
themes and the review policy. These are the differences, and what the shared code does.

| # | Area | iOS | Android | Shared |
|---|---|---|---|---|
| 1 | Walk look-ahead | keeps a slot exactly 24 h ahead | drops it | Android's (`<`); open to change |
| 2 | "Tomorrow" | any later calendar day | exactly the next day | Android's, which its tests pin; no current path differs |
| 3 | Unknown city offset | device zone, follows DST | device offset now, fixed | Android's; only readings cached before offsets were kept |
| 4 | Card shown | takes `hasDog` | caller folds the dog into the switch | decided 12-19: iOS's, `walkCardShown(advice, hasDog, walkCardEnabled)` |
| 5 | Untimestamped past slots | dropped, by list position | kept, by value | Android's, which its test pins; very old caches only |
| 6 | `bestTimeEpochSeconds` | none | used for the walk nudge | kept |
| 7 | Forecast standing in for an old reading | no gust | keeps the old gust | fixed: no gust, as iOS |
| 8 | UV line, peak hour without a time | "Peak N today" | "Peak N at <label>" | decided 12-19: iOS's, `UvLine.PeakToday` |
| 9 | Dust check | rounds PM2.5 and PM10 first | raw values | Android's; edge cases only |
| 10 | Wet ground unknown | `nil` | `false` | Android's `false`; iOS maps `nil` |
| 11 | Rain amount rounding | `(v*10).rounded()/10`, `%.1f` | half up on the decimal, locale digits | Android's rounding; each app formats |
| 12 | Theme JSON `null` captions or decorations | treated as missing | theme skipped | fixed: kept, as iOS |
| 13 | Theme colour `"#-12345"` | rejected | accepted | fixed: rejected, as iOS |
| 14 | Pet mood for a forecast hour | `PetMood.forHour` | current reading only | added: `petMoodForHour` |
| 15 | Theme colour `"#+12345"` | accepted | accepted | rejected: a colour is six hex digits, nothing else |
| 16 | Theme JSON `"month": 10.0` | accepted (Foundation) | rejected | rejected on both: whole numbers only |
| 17 | Old forecast without hour times, finding today | label in the phone's locale | label in the phone's locale | unchanged: each app passes the label it wrote (`legacyLabel`) |
| 18 | A day across a clock change in a cached forecast | the reading's offset | the reading's offset | fixed on both: each day is read at the offset its own hours carry |
| 19 | Rain stopping at the 2-hour window's last quarter | stops, even when later quarters are wet | same | fixed on both: the quarter after the window counts when the forecast has it |
| 20 | Wind from a negative angle | crash (index -1) | wrong point | fixed on both: any angle gives a compass point |
| 21 | Offset beyond ±18 h (corrupt data) | phone's zone | thrown | unknown, so the phone's offset; clamped where a day is read |

`DecisionsTest`, `ForecastDaysTest`, `NextRainTest` and `DisplayedTest` have a test for each fix. Not rule differences, so they stay in the apps: Remote Config parsing of junk numbers and switches
(iOS reads them as 0 or false, Android falls back to the default), the review prompt's install date,
and iOS's debug theme override.

Words: iOS builds its text inside the rules, Android returns enums and words them in the UI. The
shared rules return enums and values, as Android does; iOS moves its wording into the app.
