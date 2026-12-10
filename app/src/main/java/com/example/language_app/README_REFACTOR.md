# Refactoring Documentation

## Overview
This document describes the architectural refactoring performed on the Android app to eliminate code duplication and improve maintainability.

The utility layer was originally written in Kotlin and has been migrated to Java so the app has a single implementation language. There are no `.kt` source files left in `app/src`, and AGP's built-in Kotlin support is disabled (`android.builtInKotlin=false` in `gradle.properties`), so a stray Kotlin file fails the build.

## Problem Statement
**Before Refactoring:**
- 10 Activity classes with significant code duplication (~200+ lines of repetitive `onCreate()` code)
- Manual image loading repeated in each activity (8-16 images per activity)
- Button click listeners manually wired in each activity (2-8 buttons per activity)
- `EditText` `TextWatcher`s manually configured in each activity
- No centralized error handling or validation
- Changes to image loading logic required updates to 10 files

## Solution Architecture

### Utility Layer

#### 1. **ImageLoaderUtil**
- Centralizes static drawable loading
- Provides null-safe view binding
- **Usage:**
  ```java
  ImageView imageView = findViewById(R.id.image_id);
  ImageLoaderUtil.loadImage(this, R.drawable.my_image, imageView);
  ```

#### 2. **ButtonManagerUtil**
- Encapsulates button click listener setup
- Maps button IDs to `Runnable` callbacks
- Provides single and batch setup methods
- **Usage:**
  ```java
  Map<Integer, Runnable> buttonConfigs = new HashMap<>();
  buttonConfigs.put(R.id.button1, this::onButton1Clicked);
  buttonConfigs.put(R.id.button2, () -> onButton2Clicked());
  ButtonManagerUtil.setupButtons(this, buttonConfigs);
  ```

#### 3. **InputManagerUtil**
- Handles `EditText` state management and `TextWatcher`s
- Provides callbacks for text change events
- Supports single and batch `TextWatcher` setup
- **Usage:**
  ```java
  InputManagerUtil.setupTextWatcher(this, R.id.edit_text, newValue -> {
      myValue = newValue;
  });
  ```

#### 4. **UIBinderUtil**
- Safe `findViewById` wrapper with null checks
- Batch view binding with error logging
- Prevents `NullPointerException` crashes
- **Usage:**
  ```java
  TextView view = UIBinderUtil.findViewById(this, R.id.view_id);
  ```

#### 5. **BaseActivity**
- Abstract base Activity with common lifecycle logic
- Calls abstract `setupUI()` automatically after the content view is attached
- Logs lifecycle events through `logLifecycle()`
- **Usage:**
  ```java
  public class MyActivity extends BaseActivity {
      @Override
      protected void onCreate(Bundle savedInstanceState) {
          super.onCreate(savedInstanceState);
          setContentView(R.layout.my_layout);
      }

      @Override
      protected void setupUI() {
          // All UI initialization here
      }
  }
  ```

#### 6. **ScreenNavigator**
- Central navigation helper matching the Figma prototype flow
- `open()` keeps the current screen on the back stack (detail screens)
- `switchTab()` brings a bottom-navigation tab to the front and closes the current screen

#### 7. **DeckStore**
- Local, JSON-backed storage for the user's deck list (`SharedPreferences` name `deck_store`)
- `load()`, `save()`, `newDeck()` and the nested `Deck` model

### Error Handling
- **ErrorHandler**: centralized error logging and user feedback
  - Logs errors to Logcat with consistent formatting
  - Prevents null reference exceptions
  - Provides optional user-facing error messages

### Language packs and guest profile

- **`LanguagePackStore`** persists the languages listed on the “Ngôn ngữ & đồng bộ” screen
  (`SharedPreferences` name `language_packs`) and exposes a catalog of Google ML Kit
  translation models. Models are downloaded/deleted through `RemoteModelManager`; the
  store only remembers which languages the user chose and the Wi-Fi-only preference.
- **`screens/NgonNguVaDongBo`** uses a `RecyclerView` of packs with real download, cancel
  and delete actions, and a sync card that reads the `auth` preferences instead of Firebase.
- **Guest profile:** `ProfileActivity` works without an account. Guests get a locally stored
  display name (`profile_settings`), use `AvatarStore`’s `avatar_guest` slot, and can browse
  every tab and the language screen. Account-only actions (settings, password/email change,
  logout, sync) prompt the login screen.

### Text scanning (phase 1)

The scanning feature is on-device only: no backend OCR or translation endpoint is involved.

- **`screens/NhanDienVanBan`** hosts a CameraX `PreviewView` (`scan_preview`) inside the
  Figma viewfinder. It asks for `CAMERA` at open time, binds `Preview` + `ImageCapture` to the
  activity lifecycle, and captures into a JPEG in the cache directory with
  `CAPTURE_MODE_MAXIMIZE_QUALITY`. Tapping the preview triggers tap-to-focus / tap-to-meter.
  The gallery button uses the system photo picker (`PickVisualMedia`). Both paths open
  `VanBanVaBanDich` with the image location and a `camera` / `gallery` source label. Camera
  captures also carry the measured viewfinder rectangle and front-camera mirror flag. If the
  permission is denied, the screen keeps the Figma scene as a placeholder and only offers the
  gallery.
- **`utils/ScanImage`** decodes the image off the main thread, downsamples it so the longest
  side is at most 2048 px, applies the EXIF orientation, then crops the camera image to the
  viewfinder. The crop maps the preview rectangle through the `fillCenter` scaling and flips it
  for the front camera; gallery images are not cropped. The decoder recycles the intermediate
  bitmap after cropping.
- **`utils/TextScanner`** wraps ML Kit Text Recognition (Latin model, bundled in the APK). It
  merges the recognised lines into one paragraph and reports failures through a callback.
- **`utils/TranslationHelper`** translates English → Vietnamese with ML Kit Translate. It checks
  the downloaded models through `RemoteModelManager`; missing packs are downloaded first,
  honouring `LanguagePackStore.autoWifi`, before translating. Errors distinguish a failed model
  download (offer the language screen) from a failed translation (offer a retry). Only the
  inference step has a 20-second watchdog: a translation that never finishes reports a timeout
  through `Callback.onTimeout()` instead of leaving the screen on "Đang dịch…". Callbacks are
  delivered once, and `close()` marks the helper closed so a late ML Kit answer cannot touch a
  finished screen. Model downloads are deliberately excluded from the timeout.
- **`screens/VanBanVaBanDich`** fills the Figma cards with the recognised text and the
  translation and shows the image origin and time. The result screen is intentionally limited to
  the original text, the translation and the "Chạm một từ để tra nghĩa" hint; the old static
  word cards and the unused "save to history" button were removed. A 30-second watchdog recovers
  the UI if the OCR engine never answers. Every recognition run carries a token, so a late
  ML Kit callback after a timeout or `onDestroy` is ignored instead of overwriting newer text.
  The recognised text is kept in the saved instance state, which lets a rotation reuse it
  without re-reading the image.
- Camera cache hygiene: the `scan_*.jpg` file is deleted as soon as OCR succeeds, or when the
  result screen is finished without success (for example after a retry prompt). Files left
  behind by a killed process are removed by the scanner after one hour.

Dependencies: CameraX `1.6.2` (`camera-core`, `camera-camera2`, `camera-lifecycle`,
`camera-view`), `com.google.mlkit:text-recognition:16.0.1`, `androidx.exifinterface:1.4.2`,
OkHttp `4.12.1` and the existing `com.google.mlkit:translate:17.0.3`.

Not in this phase: object recognition, scan history storage, saving words to decks,
language auto-detection (the UI is fixed to English → Vietnamese).

### Typed-text translation

The "Nhập văn bản" button on `screens/NhanDienVanBan` no longer shows a placeholder toast. It
opens `res/layout/dialog_typed_text.xml`, a multi-line `TextInputLayout` (max 5,000 characters,
counter enabled) in a Material dialog. "Dịch" validates the input and opens the same
`screens/VanBanVaBanDich` result screen with `VanBanVaBanDich.EXTRA_TYPED_TEXT` and the
`NhanDienVanBan.SOURCE_TYPED` label instead of an image path. The result screen skips OCR and
camera setup, shows the typed paragraph as the original text, labels the origin "Văn bản gõ tay",
and runs the normal ML Kit translation, tap-to-word lookup, phrase detection, AI explanation and
save-to-deck flow. Re-opening the dialog does not keep previous text, and an empty input keeps
the dialog open with an inline error.

### Reading, dictionary and phrase lookup (phase 2)

The scan result screen is now a tappable reader. Everything still runs on the device; the only
network calls are the free dictionary API and, optionally, Gemini for idiom explanations and Q&A.

- **Tap a word** on `screens/VanBanVaBanDich`. `utils/WordTokenizer` keeps character offsets and
  the containing sentence, so the tapped word and its context are exact even when the OCR output
  spans several lines. The word (or the whole idiom) gets a translucent highlight.
- **`screens/WordSheetFragment`** is a Material bottom sheet with three parts:
  - the English dictionary entry (`utils/DictionaryClient`, `dictionaryapi.dev`, no API key);
  - the Vietnamese translation of the word, the first definition, the example and the sentence,
    produced by the existing `utils/TranslationHelper`;
  - a phrase card when the tap belongs to a fixed expression.
- **Offline phrase index:** `assets/phrases.tsv` (~22k idioms, proverbs and phrasal verbs) is
  loaded once in the background by `utils/PhraseIndex`. `utils/PhraseMatcher` only searches
  windows that contain the tapped word (max 12 tokens) and retries lemma forms, so
  "kicked the bucket" still finds "kick the bucket".
- **AI explanations:** `utils/PhraseRepository` + `utils/LlmClient` ask Gemini for the Vietnamese
  meaning, explanation and example of the matched expression, and can also detect an expression
  that is missing from the bundled list. Results (including misses) are cached in memory.
- **Context-aware meaning:** when the dictionary returns more than one sense,
  `utils/WordInsightRepository` asks Gemini (`LlmClient.selectSense`) which numbered definition
  fits the tapped sentence. The same response supplies the short Vietnamese meaning of the word
  in that context and a translation of the chosen definition's example, so the word card,
  definition, example and the saved card all agree. The lookup cache key includes the sentence,
  so the same word can show different meanings in different passages. Without a working Gemini
  answer (offline, missing key, or no reply within 5 seconds) the first dictionary sense and the
  normal ML Kit translations are used as before.
- **Phrase-aware translation:** when the phrase card knows the meaning of an expression that
  starts with the tapped word ("school of fish" → "đàn cá"), `screens/WordSheetFragment` uses that
  meaning for the word translation and for the saved card instead of ML Kit's context-free
  translation of the single word ("trường học"). It also re-translates the "In context" sentence,
  and `screens/VanBanVaBanDich` re-translates the whole text with every known phrase replaced by a
  temporary token before substituting the Vietnamese meaning. Other words stay on-device with
  ML Kit.
- **Robust token substitution:** `utils/TranslationTokens` replaces a placeholder after ML Kit has
  translated the rest of the sentence. Matching ignores case and tolerates spaces, hyphens or
  underscores that ML Kit may insert inside the token (`ZQXQA`, `zqxqa`, `ZQXQ A`, `ZQXQ-A`), and
  replaces every occurrence while escaping `$` and `\` in the Vietnamese meaning. Both the sheet
  sentence and the whole-text retranslation normalize whitespace before sending the marked text
  to ML Kit, so the first pass and the phrase-corrected pass translate the same shape of input.
- **Ask AI about this word** opens `screens/ChatActivity`, a small chat grounded in the scanned
  text with suggestion chips (summarise, main idea, translate all).
- **Saving words:** `screens/WordSheetFragment` has a "Lưu vào bộ thẻ" button. When more than one
  deck exists it asks which deck to use; otherwise cards go to the first deck. Cards are stored
  by `data/LocalCardRepository` behind the `data/CardRepository` interface (device-generated
  UUIDs, `created_at` / `updated_at` / `deleted_at`, soft delete). A remote implementation can be
  added later without touching the UI.
- **Deck library:** `screens/ThuVienBoThe` no longer trusts the seeded numbers. Every deck's
  total/due/learning counts are computed from the active cards in `data/SavedWords` /
  `LocalCardRepository`, so the library always matches what the user saved. Tapping a deck (or
  "Xem N từ") opens `screens/BoTheChiTiet`, which lists the deck's words with phonetic, meaning
  and saved date, opens full details on tap, and soft-deletes a word after confirmation. Deleting
  a deck also soft-deletes its cards so they are not left orphaned.
- **Review:** "Ôn N từ" opens `screens/OnTheMatTu` / `screens/OnTheMatNghia` with the real cards
  of that deck. The front shows the word and phonetic, the back shows the Vietnamese meaning,
  English definition and example, and the three rating buttons move to the next card (the last
  one finishes the session with a summary toast).

Setup and caveats:

- `GEMINI_API_KEY` is read from `local.properties` at build time (see the `buildConfigField` in
  `app/build.gradle.kts`); `local.properties` is git-ignored. Without a key the sheet still shows
  the dictionary/translation and the offline phrase card, and the chat explains that Q&A is off.
- The key is compiled into the APK. This is a temporary arrangement for testing; production
  should proxy Gemini through a backend.
- `phrases.tsv` comes from the McGraw-Hill Dictionary of American Idioms and Phrasal Verbs; check
  the licence before shipping the app commercially.
- The translation model is downloaded on first use, so the very first lookup needs internet.


## Search history

`screens/LichSuTraCuu` is no longer a static Figma mock. It reads real entries from
`data/HistoryStore`, a JSON/`SharedPreferences` store (`history_store`) that follows the same
pattern as `LocalCardRepository` and `DeckStore`.

- **What is recorded:** a word lookup in `WordSheetFragment`, a translated paragraph in
  `VanBanVaBanDich` (OCR or typed text), and a non-empty object detection in `NhanDienDoVat`.
  Entries carry the title, phonetic/meaning or translation, the context sentence or image source,
  and a timestamp.
- **Deduplication and cap:** repeated lookups with the same type, content and context update the
  existing entry and move it to the top instead of creating duplicates. The store keeps at most
  200 entries, newest first, so `SharedPreferences` stays small.
- **Filters and search:** the existing Tất cả / Từ vựng / Văn bản / Đồ vật chips now change the
  rendered list and their selected colours; the search box filters by title, subtitle, meaning,
  context and translation.
- **Details:** tapping a word reopens `WordSheetFragment` with the stored word and sentence;
  tapping a translated text shows the source and translation and can reopen it in
  `VanBanVaBanDich` through `EXTRA_TYPED_TEXT`; tapping an object group shows the recognised words
  and meanings. The screen has an empty state and a confirmed "Xoá lịch sử" action. History is
  device-local; saving cards and decks is unaffected by clearing it.

## Migration Results

| Item | Before | After |
|------|--------|-------|
| Kotlin source files | 27 | 0 |
| Java source files | 20 | 44 |
| Build language | Kotlin + Java | Java only |
| Dead Kotlin files | 4 | removed |

Deleted as unused (zero references in the whole repository):
- `ActivityExtensions.kt`
- `UtilityContainer.kt`
- `ButtonAction.kt`
- `ScreenConfig.kt`

### Benefits
- Single language across the app
- Update image loading logic in one place (`ImageLoaderUtil`)
- Utilities can be unit tested independently
- Centralized error logging with graceful fallbacks
- No UI or layout changes

## Migration Guide

### For New Activities
1. **Extend `BaseActivity`** instead of `AppCompatActivity`.
2. **Call `setContentView()`** in `onCreate()`.
3. **Implement `setupUI()`** with all UI initialization.
4. **Replace manual image calls** with `ImageLoaderUtil.loadImage()`.
5. **Replace button listener setup** with `ButtonManagerUtil.setupButtons()`.
6. **Replace `TextWatcher`s** with `InputManagerUtil.setupTextWatcher()`.

### Example

```java
public class MyActivity extends BaseActivity {
    private String myValue = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.my_layout);
    }

    @Override
    protected void setupUI() {
        ImageLoaderUtil.loadImage(this, R.drawable.image1, findViewById(R.id.image1));
        ImageLoaderUtil.loadImage(this, R.drawable.image2, findViewById(R.id.image2));

        Map<Integer, Runnable> buttonConfigs = new HashMap<>();
        buttonConfigs.put(R.id.button1, this::onButton1Clicked);
        ButtonManagerUtil.setupButtons(this, buttonConfigs);

        InputManagerUtil.setupTextWatcher(this, R.id.input, newValue -> {
            myValue = newValue;
        });
    }
}
```

## Optional Utilities

### ViewStateManager
Automatically save/restore `EditText` values across configuration changes:
```java
@Override
protected void onSaveInstanceState(Bundle outState) {
    super.onSaveInstanceState(outState);
    ViewStateManager.saveEditTextState(outState, this, R.id.input1, R.id.input2);
}
```

### AnalyticsLogger
Track user interactions without affecting existing code:
```java
AnalyticsLogger.logButtonClick(getClass().getSimpleName(), R.id.button1);
```

### PerformanceMonitor
Identify performance bottlenecks:
```java
PerformanceMonitor.startOperation("load_images");
// ... loading code ...
PerformanceMonitor.endOperation("load_images", 500L);
```

## Testing Recommendations

1. **Unit Tests**: test utility classes independently
   - `UIBinderUtil`: null view handling
   - `ImageLoaderUtil`: null `ImageView` handling
   - `InputManagerUtil`: `TextWatcher` callback invocation

2. **Integration Tests**: test Activities with utilities
   - Verify images load correctly
   - Verify button clicks trigger expected callbacks
   - Verify `EditText` `TextWatcher`s update values

3. **Visual Regression Tests**: screenshot comparison
   - Compare layout rendering on various devices

## Frequently Asked Questions

**Q: Will this break existing functionality?**
A: No. The migration is a 1:1 translation; no UI layouts or navigation targets changed.

**Q: Can I add a Kotlin file later?**
A: Not without re-enabling built-in Kotlin. The project is configured Java-only on purpose.

**Q: How do I handle image loading errors?**
A: `ImageLoaderUtil` handles null views; use `ErrorHandler` for custom error handling.

**Q: Can I use these utilities in fragments?**
A: Most utilities accept an `Activity`; they can be adapted for a `Fragment` context.

---

**Migration date**: 2026-11-13
**Status**: Complete - all Kotlin screens and utilities migrated to Java
