# Third-party notices

## DSH Mobile

The Android chat UI adapts portions of DSH Mobile from
https://github.com/adgry/dsh-mobile, pinned at commit
5a24137267d4d7b6d426f24f152baa2ef6ccf5b5.

Adapted areas include:
- Markdown block / inline parsing, code highlighting and rendering under
  android/app/src/main/java/us/zhixing/ai/ui/markdown/.
- DSH chat component layout and interaction patterns under
  android/app/src/main/java/us/zhixing/ai/DshMobileUi.kt (drawer, composer,
  message item and welcome pane), adapted to the Zhixing server-owned DTOs.
- The compact Material3 IconButton behavior used by DshSmallIconButton in
  android/app/src/main/java/us/zhixing/ai/ui/components/DshCommon.kt.

The DSH network client, provider settings, credentials, local conversation
store and unrelated upstream features are not included.

Copyright (c) 2026 DSH Mobile contributors.

MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.


## SimpleChat Android

The SimpleChat v1.1.3 design baseline is adapted from:
https://github.com/Pokanshuu/Simple-Chat

Pinned source tag: v1.1.3
Pinned commit: ce0e5f830794d1708ad38a6c5bb13d748ffa8ce5

Adapted areas:
- Light color palette and typography scale in
  android/app/src/main/java/us/zhixing/ai/ui/theme/ZhixingDshTheme.kt.
- Spacing, shapes and palette tokens in
  android/app/src/main/java/us/zhixing/ai/ui/theme/SimpleChatDesignTokens.kt.
- Single-row chat top bar, minimal empty state, rounded composer panel,
  compact action row and user-bubble geometry in the Zhixing chat UI.

The original SimpleChat Room database, provider clients, credential settings
and local conversation storage are not included. Zhixing keeps its own
pairing, ServerApi, SSE and server-owned SQLite history.

Copyright (c) 2026 Pokanshu

MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.


## SearchMob metasearch engine core — AGPL-3.0-or-later

- Project: [FlintWave/SearchMob](https://github.com/FlintWave/SearchMob)
- Release: `v26.11.02`
- Pinned upstream commit: `e9ee5a414f4781a0b95b153bb3347bed1d9ba5a2`
- License: GNU Affero General Public License v3.0 or later; full text retained at `server-android/vendor/SearchMob/LICENSE`.
- Imported scope: engine adapter contracts, DuckDuckGo / Mojeek / Marginalia / Mwmbl / Wikipedia public adapters, parallel aggregation, URL normalization, date parsing, privacy HTTP interceptor and host politeness controls.
- Not imported: standalone launcher UI, local history database, preferences UI, updater, companion-app foreground service or standalone HTTP server.
- Runtime: integrated sources execute in the Zhixing graphical Android server process and are started/stopped by its existing foreground service.
- Copyright remains with the upstream project and its contributors. The imported source is present in this public repository as the corresponding source for this integration. Review AGPL obligations before changing repository visibility or redistributing modified binaries outside this source-available project.