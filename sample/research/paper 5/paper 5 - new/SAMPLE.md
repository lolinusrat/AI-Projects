# Paper 5 — Phase 1 sample manifest (frozen)

Drawn under the protocol frozen at `62ec91d`, seed **20260908**, window
**2025-08-01 .. 2026-07-31**. 144 candidates examined;
full draw log in `sample_manifest.json`.

Repositories were **not** chosen for interest or expected data quality. Cells
were drawn at random from the 12 language x kind combinations, then the first
eligible repository in a seeded shuffle of each language frame was taken.

## The sample

| repo | language | kind | stars | created | merged PRs in window | licence |
|---|---|---|---|---|---|---|
| apache/superset | Python | application/service | 74,689 | 2015-07-21 | 4,541 | apache-2.0 |
| BabylonJS/Babylon.js | TypeScript | library/framework | 26,041 | 2013-06-27 | 1,582 | apache-2.0 |
| ManimCommunity/manim | Python | library/framework | 40,723 | 2020-05-19 | 200 | mit |
| hibernate/hibernate-orm | Java | application/service | 6,470 | 2010-10-04 | 2,004 | apache-2.0 |
| nrwl/nx | TypeScript | developer tooling | 29,310 | 2017-08-11 | 2,645 | mit |
| TanStack/query | TypeScript | application/service | 50,272 | 2019-09-10 | 890 | mit |
| juicedata/juicefs | Go | library/framework | 14,407 | 2021-01-08 | 591 | apache-2.0 |
| kubernetes/minikube | Go | application/service | 32,111 | 2016-04-15 | 953 | apache-2.0 |
| soxoj/maigret | Python | developer tooling | 37,391 | 2020-06-27 | 432 | mit |
| gocd/gocd | Java | developer tooling | 7,434 | 2013-12-13 | 605 | apache-2.0 |

Total population upper bound: **14,443 merged PRs**.

## Excluded by amendments A1/A2 during the draw

| repo | reason |
|---|---|
| rohitg00/agentmemory | A1 created 2026-02-25 > window start 2025-08-01 |
| alibaba/page-agent | A1 created 2025-09-23 > window start 2025-08-01 |
| putyy/res-downloader | A2 source_root=<repo root>, Go files=24 < 50 |
| sickn33/agentic-awesome-skills | A1 created 2026-01-14 > window start 2025-08-01 |
| mukul975/Anthropic-Cybersecurity-Skills | A1 created 2026-02-25 > window start 2025-08-01 |

## Provenance note

An initial draw under the pre-amendment frame returned three repositories
created *inside* the observation window (`rohitg00/agentmemory` 2026-02-25,
`sickn33/agentic-awesome-skills` 2026-01-14, `alibaba/page-agent` 2025-09-23)
and one catalog repository. The frame lacked a full-window-coverage criterion
and a source-project floor. Both were added as amendments A1 and A2 and the
draw was repeated **on the same seed** before any mining. See the protocol
amendment log.
