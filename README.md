# Offline Reader

A native Kotlin + Jetpack Compose ebook reader for Android 8.0+ phones and tablets.
All library and reading operations run on-device. The application does not request
INTERNET, analytics, account, cloud backup, or broad storage permissions.

## Build and install

1. Clone or download this repository, then open its root folder in Android Studio.
2. Use JDK 17 and install Android SDK Platform 36. Allow the first Gradle sync to
   download dependencies. Building requires internet once; using the installed app does not.
3. Run on a connected Android device, or select **Build > Build APK(s)**.

Command line (Windows: use `gradlew.bat`):

```sh
./gradlew testDebugUnitTest lintDebug assembleDebug
adb install app/build/outputs/apk/debug/app-debug.apk
```

The pinned build uses AGP 8.10.1, Gradle 8.11.1, SDK Build Tools 35.0.0 and JDK 17.
The app compiles against and targets Android 16 (API 36); Android 8.0 (API 26)
remains the minimum supported version. Kotlin, KSP, Compose and Room versions are
unchanged by this SDK update.

A GitHub Actions workflow is included. Put the contents of this folder at a repository's
root, then push or run **Build Android APK**. Download the `Offline-Reader-debug-apk`
artifact from the workflow run. It is signed with the debug key for personal testing.
For long-term updates, generate and preserve your own release signing key in Android
Studio.

## Signed release build

Add these repository secrets under **Settings > Secrets and variables > Actions**:

- `RELEASE_KEYSTORE_BASE64`: Base64-encoded contents of your release keystore file.
- `STORE_PASSWORD`: Password for that keystore.
- `KEY_ALIAS`: Alias of the release signing key inside the keystore.
- `KEY_PASSWORD`: Password for that signing key.

In **Actions > Android Release > Run workflow**, select the branch and run it by hand.
Run from `main`, it publishes the signed `Offline-Reader-<versionName>.apk` on the
**Releases** page under the tag `v<versionName>` (running it again for the same version
replaces the APK). Every run also keeps the APK as the `Offline-Reader-<versionName>`
run artifact. Release builds without all four signing environment
variables stay unsigned.

A release-signed APK cannot install over a debug build. Export a library backup first,
uninstall the debug build, then install the signed APK and restore the backup.

## Use

- Tap **Import books**, choose Files/Downloads, and select one or several local files.
  Files chosen from an unavailable cloud provider must first be downloaded in Files.
- Imports are copied into private storage. Moving the original does not break reading.
  Identical file bytes are recognized instead of creating duplicate books.
- The library is a bookshelf. The buttons beside **Sort** switch between covers standing on
  wooden shelves and book spines side by side. Sort by recently read, reading status, author,
  title or colour; the app remembers your choice.
- Tap a cover to open or resume a book. Tap a spine, or press and hold a cover, for its details.
  Scroll vertically in both EPUB and PDF.
- Tap the page or the bottom chevron to show/hide controls. Controls also hide after
  a short idle period. Use the contents icon, bookmark buttons, or appearance button.
- After a jump (slider, Contents, page number or bookmark), a **Back to** button returns to the
  place you were reading. The cross beside it dismisses it. Once you read on, it shows only with the controls.
- A deleted bookmark stays in the Bookmarks list with **Undo** until you close the book.
- PDFs have page navigation and a separate pinch/pan zoom view. Tap **Done** to leave zoom.
- The screen stays on while a book is open. After 10 minutes without a touch or scroll, the phone's
  own screen timeout takes over again.
- Use **Remove from library** in a book's details to remove the imported copy and its bookmarks.
  The original file is retained. Uninstalling the app deletes the private library.

## Export and restore a library

Open **Library actions** (the three dots at the top), tap **Export library** and choose a destination in Files
(for example Downloads). The ZIP contains original books, metadata, saved reading
positions, bookmarks and reading preferences. Automatic Android/cloud backups remain off.
Exports are limited to 1 GB per original, 8 GB of original files in total, and 8 MB of metadata.

Choose **Import library** from the same menu, select the exported ZIP, and confirm
**Restore**. Missing books are added with their archived reading state. For matching books,
the most recently saved reading position is kept (the backup wins if save times are equal),
and bookmarks are merged without adding duplicates at the same passage/page and less than
20 scroll-offset units apart. Existing bookmarks are kept. Reading preferences are restored,
and unrelated books stay. Export
your current library first to keep a copy of its state. Invalid archives are rejected
and newly added books are removed if restore fails.
If a newer app version splits a book into passages differently, the book is still
restored and its reading position and bookmarks are moved to the nearest matching spot.

## Supported content

| Format | Reading behavior |
| --- | --- |
| EPUB 2/3 without DRM | Reflowable text, basic headings, raster illustrations, cover, spine order, EPUB 3 navigation / EPUB 2 NCX, bookmarks |
| PDF without password/DRM | Android PdfRenderer, continuous page scrolling, page jump, zoom/pan, page + scroll-offset bookmarks |
| TXT | Streaming UTF-8 import |
| MD | Plain Markdown source, read as text |
| HTML / HTM | Text, headings; embedded scripts/styles removed |
| FB2 | Text, headings, title and author |

EPUB uses a calm, consistent reading style rather than reproducing publisher CSS,
embedded fonts, scripts, complex tables or fixed-page layouts. Local raster EPUB images
are supported; SVG, math layout and FB2 embedded images are not rendered. External image
and web resources never load; they are left out and the rest of the book opens. A chapter file
missing from an EPUB is left out too, with a short note in its place. Image-based EPUBs using only unsupported vector graphics
may not import. MOBI, AZW/AZW3, CBZ and DRM removal are not included.
PDFs retain their page layout, so font and line spacing apply only to reflowable formats.
PDF dark/sepia appearance filters the whole page, including pictures. PDF outlines,
text search, selection and annotation editing are not included in this first version.

## Position and offline persistence

Room stores books, bookmarks and a singleton preference record. Each book has a private
directory containing its original file and prepared local reading data. Reflowable text
is indexed by UTF-8 byte range, then fetched only for visible passages. PDF bitmaps are
capped near two million pixels per page and render on IO behind a mutex.

Positions use a stable passage/page index and scroll offset. Scrolling queues frequent
writes (roughly every 150 ms during movement), with explicit capture on backgrounding
and reader disposal. Same-layout reopening restores the saved offset. Changing font size,
orientation, display scale or window size preserves the passage/page; the exact visual
line may shift because the layout changes. Transient PDF zoom/pan is not persisted.
Progress is an approximate fraction of text passages or PDF pages, rather than a publisher
page count. A very abrupt process kill can lose the most recent fraction of a second.

Import runs on Dispatchers.IO, uses SHA-256 duplicate detection, and commits the Room row
only after parsing succeeds. Failed imports clean up their staging directory. Limits:
1 GB source file, 100 MB normalized text / expanded EPUB text, 8 MB per EPUB text
resource, 12 MB per raster image and 500 MB of images per EPUB (images beyond that are left out), 16 MB HTML/FB2, and 150,000 text units. These bounds
protect against malformed or unexpectedly huge content; they are shown as import errors.

## Code map

- `Data.kt`: Room entities, DAO, database and application dependencies.
- `BookRepository.kt`: private copies, import, EPUB spine/TOC parser, disk text index.
- `TextIndex.kt`: stable text chunks and document model.
- `ReaderViewModel.kt`: StateFlow state, import jobs, preferences and save queue.
- `MainActivity.kt`: Compose theme and library screen.
- `Bookshelf.kt`: bookshelf drawing (covers and spines), sort/switch controls, book details sheet.
- `ShelfLayout.kt`: shelf sorting, grouping, spine sizes and packing, cover colour picking.
- `BookColours.kt`: each book's main colour, from a tiny copy of its cover.
- `ReaderScreen.kt`: reading UI, contents/bookmarks/preferences, lifecycle saving.
- `KeepAwake.kt`: keeps the screen on while reading.
- `PdfSource.kt`: serialized background PDF rendering and resource lifecycle.

The Gradle wrapper is included. Dependencies are pinned to a compatible toolchain rather
than automatically tracking the latest releases. Room schemas are exported under
`app/schemas`; add a Room migration before increasing the database version.

## Validation

See `VALIDATION.md` for build results and the device acceptance checklist. The Android 16
upgrade still requires the full checklist on an Android 16 device or emulator, including
back gestures, bottom sheets, edge-to-edge insets and full-screen reading.

