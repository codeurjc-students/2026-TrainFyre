# Optimizations of version 0.2

Before preparing the deployment, the application was measured with Gatling on a simulated server of 2 cores, the size of machine it is expected to run on. It could not take the load, so version 0.2 includes a series of optimizations. This document records why each one was made and the evidence of its effect. The measurements and their conditions are in [Load tests](TESTING.md#load-tests).

## Result

The same load, about 80 requests per second, before and after:

| Before: 56 % of the requests fail | After: every request is answered in time |
| --- | --- |
| ![Gatling report before the optimizations](images/18-gatling-before.png) | ![Gatling report after the optimizations](images/19-gatling-after.png) |

| | Before | After |
| --- | --- | --- |
| Failed requests | 56.0 % | 0 % |
| Correct responses per second | 31.6 | 84.9 |
| Response time, 95th percentile | 26,078 ms | 190 ms |
| Memory of the application, peak | 4.2 GB | 709 MB |

These figures are the effect of all the changes together. The conditions were harder in the second measurement, where the 2 cores were shared by every container and the memory was limited. The effect of a single change is only given below where it was measured on its own.

## Method

1. Update the load simulation so it does what a real visitor does: open the maps of EMT Madrid, Metro de Madrid and Renfe with the geometry of their lines.
2. Measure the version without changes and keep it as the reference.
3. Look for the cause with data: response times by request, a CPU and memory profile (Java Flight Recorder) and the log of the garbage collector.
4. Change it, with its tests, and measure again.

## Optimizations

### Maps answered from memory

- **Problem.** Every visitor who opened EMT Madrid made the server read its lines from the database, rebuild their geometry and send 1.38 MB without compression. Even the list of maps loaded the geometry of all of them.
- **Reason for the solution.** There are three maps, they change rarely and everybody reads them, which is the best case for a cache.
- **Change.** `MapResponseCacheFilter` keeps the responses already serialized and compressed, and forgets a map as soon as it changes. A browser that already has the map receives an empty `304`.
- **Evidence.** The geometry of EMT Madrid is now 438 KB. The 95th percentile of its request went from 26,697 ms to 32 ms, and its failures from 46.6 % to 0 % (with all the changes).

### Memory limited and returned

- **Problem.** Without a limit, Java took up to 4.4 GB and did not give them back: after the test, with the application idle, it still held 4.3 GB. A small server does not have that memory.
- **Change.** The container has a limit of 768 MB and the Java heap takes half of it. The garbage collector also works when the application is idle and returns what is not used.
- **Evidence.** After the `stress` profile, the application goes from 711 MB to 431 MB in one minute. With the first setting, one collection per minute, the memory sometimes was still held several minutes later. The log of the collector showed that it needs three collections to return it, so the interval was reduced to 20 seconds.

### Passwords hashed in turns

- **Problem.** Argon2 is slow and uses 16 MB for each password on purpose, to resist attacks. Many people signing in at once could exhaust the memory of the server. In the profile it was the operation that used the most CPU (about 23 % of the samples) and memory (24 % of the allocations).
- **Change.** `ConcurrencyLimitedPasswordEncoder` hashes at most one password per core at once and the rest wait. The strength of the algorithm was not reduced.

### Total of incidences remembered

- **Problem.** Each page of the list shows the total, and counting it reads the whole table. A cache existed since version 0.1.0, but it had never been active.
- **Change.** `CachedCount` keeps the total for ten seconds, or until the next write, in the two storages.
- **Evidence.** In ScyllaDB, with 20,000 incidences on 2 cores, the list went from about 13 to 304 responses per second. The first figure comes from a run that was discarded for other reasons, so it is only indicative.

### Old incidences deleted

- **Problem.** Incidences were never deleted, so the table and the time to list them would grow for ever.
- **Change.** They are deleted 8 days after they end, only when their statistics are already stored and the provider no longer reports them. See [Storage of the incidences](ARCHITECTURE.md#storage-of-the-incidences).

### Statistics that ask once

- **Problem.** Every hour, the cycle of the statistics asked the database line by line and period by period whether each statistic was already stored. Almost all of them always are.
- **Change.** It asks once for each period which statistics the map has and calculates only the missing ones. If nothing is missing, it does not read the incidences either. Made after version 0.2.
- **Evidence.** With the 238 lines of the real maps and everything stored, on a local PostgreSQL, a cycle went from 2,408 queries and between 3.5 and 3.9 seconds to 24 queries and about 90 ms.

### Less data over the network and on the disk

- Text responses are compressed, and the browser keeps the files of the client for a year, because their names change with their content.
- The handled events are deleted from the registry of Spring Modulith, and the logs of each container are limited to 30 MB.
- The image went from 664 MB to 520 MB by changing its base to Alpine. It is now 614 MB because it includes the tool that downloads the map.

## Decision: PostgreSQL or ScyllaDB

ScyllaDB was considered for the incidences because of its speed and its automatic expiry of rows. Instead of assuming it, an adapter was written behind the same port and both were compared on machines of 2, 4 and 8 cores, with 300 and 20,000 incidences: 36 measurements.

**PostgreSQL was kept.** With 20,000 incidences it lists between 1.4 and 2.1 times faster, which is the operation of every visitor, and its advantage grows with the cores. ScyllaDB was clearly faster only when reading by identifier on 2 and 4 cores, and it needs one more service. The figures, the decision for each machine and the limits of the test, which did not include a cluster of several servers, are in [the comparison](TESTING.md#postgresql-or-scylladb-for-the-incidences).

A first comparison, on 2 cores and with a mixed load, had suggested that ScyllaDB was slower at everything. It was repeated with more resources and each operation apart, because one operation was hiding the others, and that corrected part of the conclusion.

## What is left

With four times the load (`stress` profile), 27.1 % of the requests still fail on 2 cores, against 90.8 % before. The limit is about 100 correct responses per second. Beyond it, the options are more cores or several copies of the application.

## How to repeat the measurements

| Measurement | Command |
| --- | --- |
| General load | `TrainFyreLoadSimulation`, explained in `backend/TrainFyre/src/test/java/es/codeurjc/students/trainfyre/load/README.md` |
| Comparison of storages | `scripts/compare-incidence-stores.sh` |

The complete Gatling reports take 190 MB, so they are not in the repository. The author keeps them and can provide them.
