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
