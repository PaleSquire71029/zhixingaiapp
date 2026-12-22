# SearchMob engine core vendoring record

This directory records the source provenance and license for the SearchMob engine code compiled
into the Zhixing Android graphical server. The selected Kotlin engine sources live under
`server-android/app/src/main/java/org/searchmob/engine/`.

- Upstream: https://github.com/FlintWave/SearchMob
- Pinned release: `v26.11.02`
- Pinned commit: `e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2`
- License: GNU Affero General Public License v3.0 or later (AGPL-3.0-or-later)
- Upstream license text: [LICENSE](LICENSE)

The imported scope is limited to the engine adapter contract, five no-key adapters (DuckDuckGo,
Mojeek, Marginalia, Mwmbl and Wikipedia), bounded parallel aggregation, URL normalization,
date parsing, HTTP privacy handling and host politeness. SearchMob's separate UI, history database,
preferences, updater and foreground service are not included.

The engine executes inside Zhixing's existing Android foreground service. No SearchMob app,
secondary notification, loopback HTTP server or SearchMob-owned storage is required.

Copyright notices and the full upstream license are retained. This repository is public and contains
the corresponding imported source. Review the AGPL obligations before changing repository
visibility or distributing a modified binary outside this source-available project.
