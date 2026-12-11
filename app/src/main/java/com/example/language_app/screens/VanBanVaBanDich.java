package com.example.language_app.screens;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.Layout;
import android.text.SpannableString;
import android.text.Spanned;
import android.text.style.BackgroundColorSpan;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.core.content.ContextCompat;

import com.example.language_app.AppDialog;
import com.example.language_app.AppNotice;
import com.example.language_app.R;
import com.example.language_app.data.HistoryEntry;
import com.example.language_app.data.HistoryStore;
import com.example.language_app.LanguagePackStore;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.PhraseIndex;
import com.example.language_app.utils.PhraseMatcher;
import com.example.language_app.utils.ScanImage;
import com.example.language_app.utils.ScreenNavigator;
import com.example.language_app.utils.TextScanner;
import com.example.language_app.utils.TranslationHelper;
import com.example.language_app.utils.TranslationTokens;
import com.example.language_app.utils.WordTokenizer;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Văn Bản Và Bản Dịch (Text &amp; Translation) Activity.
 *
 * <p>Màn kết quả nhận ảnh từ màn quét ({@link NhanDienVanBan}), nhận diện chữ bằng
 * {@link TextScanner} rồi dịch Anh → Việt bằng {@link TranslationHelper}. Trong lúc xử lý,
 * phần văn bản gốc và bản dịch hiển thị trạng thái thay vì nội dung mẫu của Figma.
 * Chạm một từ để mở {@link WordSheetFragment}; khi sheet nhận ra một cụm cố định, bản
 * dịch của câu được dịch lại để cụm đó mang đúng nghĩa tiếng Việt.
 */
public class VanBanVaBanDich extends BaseActivity {

    /** Chặn trường hợp OCR không bao giờ trả về (driver NNAPI lỗi trên một số máy/emulator). */
    private static final long OCR_TIMEOUT_MS = 30_000L;

    /** Văn bản gõ tay, dùng thay cho ảnh khi màn quét mở hộp thoại nhập liệu. */
    public static final String EXTRA_TYPED_TEXT = "com.example.language_app.extra.TYPED_TEXT";

    /** Văn bản đã nhận diện, lưu lại để xoay màn hình không phải OCR lại ảnh đã xoá. */
    private static final String STATE_OCR_TEXT = "com.example.language_app.state.OCR_TEXT";

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Runnable ocrTimeout;
    /** Tăng mỗi lần nhận diện; callback của lần cũ bị bỏ qua. */
    private int ocrId;
    /** Bitmap đang được ML Kit xử lý, giữ tham chiếu để dọn khi cần. */
    private Bitmap ocrBitmap;
    /** Văn bản khôi phục sau khi xoay màn hình / tiến trình bị kill. */
    private String restoredText;
    private boolean textReady;
    private ScanImage.Crop crop;
    private TextView sourceView;
    private TextView translationView;
    private SpannableString content;
    private BackgroundColorSpan highlight;
    private GestureDetector gestureDetector;
    private List<WordTokenizer.Word> words = new ArrayList<>();
    private TextScanner scanner;
    private TranslationHelper translationHelper;
    private String imageLocation;
    private String typedText;
    private String imageSource;
    private String sourceLanguage;
    private boolean processing;
    /** Tăng mỗi lần dịch để kết quả cũ không ghi đè bản mới nhất. */
    private int translationId;
    private final List<PhraseFix> phraseFixes = new ArrayList<>();

    /** Một cụm đã biết nghĩa, được thay bằng token trước khi dịch lại cả đoạn. */
    private static final class PhraseFix {
        int start;
        int end;
        String token;
        String meaning;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            restoredText = savedInstanceState.getString(STATE_OCR_TEXT);
        }
        setContentView(R.layout.activity_van_ban_va_ban_dich);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (textReady && content != null) {
            outState.putString(STATE_OCR_TEXT, content.toString());
        }
    }

    @Override
    protected void setupUI() {
        sourceView = findViewById(R.id.r5pix3wgtto);
        translationView = findViewById(R.id.rzaik44bcrk);
        ocrTimeout = this::onOcrTimeout;

        content = new SpannableString("Chưa có ảnh để nhận diện");
        sourceView.setText(content);

        // Nạp danh sách cụm từ ngoại tuyến ở luồng nền để lần chạm đầu tiên không bị trễ.
        PhraseIndex.get().preload(this);

        // Màn kết quả hiện văn bản đã nhận diện; mỗi từ có thể được chạm để mở sheet.
        getSupportFragmentManager().setFragmentResultListener(
                WordSheetFragment.REQUEST_PHRASE_SPAN, this, (requestKey, result) -> {
                    int start = result.getInt(WordSheetFragment.RESULT_START, -1);
                    int end = result.getInt(WordSheetFragment.RESULT_END, -1);
                    String meaning = result.getString(WordSheetFragment.RESULT_MEANING, "");
                    if (start >= 0 && end > start) {
                        highlight(start, end);
                        correctPhraseTranslation(start, end, meaning);
                    }
                });

        gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onDown(MotionEvent event) {
                return true;
            }

            @Override
            public boolean onSingleTapUp(MotionEvent event) {
                handleTap(event.getX(), event.getY());
                return true;
            }
        });
        sourceView.setOnTouchListener((view, event) -> gestureDetector.onTouchEvent(event));

        readImage();
        setupAllButtons();
        showTimestamp();

        if (typedText != null && !typedText.trim().isEmpty()) {
            showText(typedText.trim());
            return;
        }
        if (restoredText != null && !restoredText.trim().isEmpty()) {
            // Xoay màn hình: dùng lại kết quả cũ, ảnh cache có thể đã bị xoá.
            showText(restoredText.trim());
            return;
        }
        if (imageLocation == null) {
            sourceView.setText("Chưa có ảnh để nhận diện");
            translationView.setText("Hãy quay lại màn quét và chọn một ảnh.");
            return;
        }
        recognise();
    }

    @Override
    protected void onDestroy() {
        // Vô hiệu hoá mọi callback OCR còn bay; chúng sẽ tự bỏ qua khi trả về.
        ocrId++;
        mainHandler.removeCallbacks(ocrTimeout);
        if (scanner != null) scanner.close();
        if (translationHelper != null) translationHelper.close();
        imageExecutor.shutdownNow();
        // Chỉ xoá khi thực sự rời màn hình; xoay máy vẫn cần ảnh cho lần tạo lại.
        if (isFinishing()) deleteScanCache();
        super.onDestroy();
    }

    private void readImage() {
        Intent intent = getIntent();
        imageLocation = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_IMAGE);
        typedText = intent == null ? null : intent.getStringExtra(EXTRA_TYPED_TEXT);
        imageSource = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE);
        if (imageSource == null) {
            imageSource = typedText != null ? NhanDienVanBan.SOURCE_TYPED
                    : NhanDienVanBan.SOURCE_CAMERA;
        }
        sourceLanguage = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE_LANG);
        if (sourceLanguage == null || sourceLanguage.trim().isEmpty()) {
            sourceLanguage = LanguagePackStore.selectedSourceLanguage(this);
        }
        if (intent != null) {
            float[] bounds = intent.getFloatArrayExtra(NhanDienVanBan.EXTRA_CROP);
            if (bounds != null && bounds.length == 6) {
                crop = new ScanImage.Crop(
                        bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5],
                        intent.getBooleanExtra(NhanDienVanBan.EXTRA_MIRRORED, false));
            }
        }
    }

    private void showTimestamp() {
        TextView subtitle = findViewById(R.id.rhzn5hvj7xc);
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String origin;
        if (NhanDienVanBan.SOURCE_TYPED.equals(imageSource)) {
            origin = getString(R.string.source_typed);
        } else if (NhanDienVanBan.SOURCE_GALLERY.equals(imageSource)) {
            origin = "Ảnh từ thư viện";
        } else {
            origin = "Ảnh từ máy ảnh";
        }
        subtitle.setText(origin + " · Hôm nay, " + time);
    }

    /** Đọc ảnh trên luồng nền (ảnh máy ảnh có thể rất lớn), rồi chạy OCR. */
    private void recognise() {
        if (processing) return;
        processing = true;
        final int requestId = ++ocrId;
        sourceView.setText("Đang nhận diện văn bản…");
        translationView.setText("Đang chờ kết quả nhận diện");
        mainHandler.postDelayed(ocrTimeout, OCR_TIMEOUT_MS);

        String location = imageLocation;
        ScanImage.Crop target = crop;
        imageExecutor.execute(() -> {
            Bitmap bitmap;
            try {
                bitmap = ScanImage.decode(this, location, target);
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (requestId == ocrId) onImageError(error);
                });
                return;
            }
            runOnUiThread(() -> runOcr(bitmap, requestId));
        });
    }

    private void runOcr(Bitmap bitmap, int requestId) {
        if (requestId != ocrId || isFinishing() || isDestroyed()) {
            bitmap.recycle();
            return;
        }
        if (scanner == null) scanner = new TextScanner();
        ocrBitmap = bitmap;

        scanner.scan(bitmap, new TextScanner.Callback() {
            @Override
            public void onSuccess(String text) {
                // Kết quả của lần nhận diện đã bị huỷ (timeout hoặc activity đóng) thì bỏ.
                if (requestId != ocrId) {
                    recycleOcrBitmap(bitmap);
                    return;
                }
                mainHandler.removeCallbacks(ocrTimeout);
                recycleOcrBitmap(bitmap);
                processing = false;
                String cleaned = text == null ? "" : text.trim();
                if (cleaned.isEmpty()) {
                    sourceView.setText("Không tìm thấy văn bản trong ảnh");
                    translationView.setText("Hãy chụp lại với ánh sáng tốt hơn.");
                    askRetry();
                    return;
                }
                showText(cleaned);
                // Đã có văn bản trong bộ nhớ (và trong saved state), ảnh cache không cần nữa.
                deleteScanCache();
            }

            @Override
            public void onError(Exception error) {
                if (requestId != ocrId) {
                    recycleOcrBitmap(bitmap);
                    return;
                }
                mainHandler.removeCallbacks(ocrTimeout);
                recycleOcrBitmap(bitmap);
                processing = false;
                logLifecycle("OCR failed: " + error.getMessage());
                sourceView.setText("Không nhận diện được văn bản");
                translationView.setText("Hãy thử lại với ảnh rõ hơn.");
                askRetry();
            }
        });
    }

    private void recycleOcrBitmap(Bitmap bitmap) {
        if (bitmap == null) return;
        if (bitmap == ocrBitmap) ocrBitmap = null;
        if (!bitmap.isRecycled()) bitmap.recycle();
    }

    /** Xoá ảnh tạm trong cache (cả ảnh chụp lẫn bản cắt từ thư viện); ảnh gốc của người dùng giữ nguyên. */
    private void deleteScanCache() {
        if (imageLocation == null) {
            return;
        }
        String path = imageLocation.startsWith("file:")
                ? imageLocation.substring("file:".length())
                : imageLocation;
        File file = new File(path);
        if (!file.getName().startsWith("scan_") || !file.getName().endsWith(".jpg")) return;
        File parent = file.getParentFile();
        if (parent == null || !parent.equals(getCacheDir())) return;
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    /** Hiển thị văn bản đã có (OCR xong hoặc người dùng gõ tay) và bắt đầu dịch. */
    private void showText(String text) {
        content = new SpannableString(text);
        sourceView.setText(content);
        words = WordTokenizer.tokenize(text);
        phraseFixes.clear();
        textReady = true;
        translate(text);
    }

    private void translate(String text) {
        translationView.setText("Đang dịch sang tiếng Việt…");
        if (translationHelper == null) {
            translationHelper = new TranslationHelper(this, sourceLanguage);
        }

        LanguagePackStore.Pack pack = LanguagePackStore.packFor(sourceLanguage);
        String sourceLangName = pack != null ? pack.name : "Anh";

        final int requestId = ++translationId;
        // ML Kit dịch tốt nhất với đoạn văn liền mạch, nên gộp các dòng lại.
        String paragraph = text.replaceAll("\\s+", " ").trim();
        translationHelper.translate(paragraph, new TranslationHelper.Callback() {
            @Override
            public void onDownloadingModel() {
                translationView.setText("Đang tải gói dịch " + sourceLangName + " → Việt…");
            }

            @Override
            public void onSuccess(String translated) {
                if (requestId != translationId) return;
                translationView.setText(translated);
                recordHistory(paragraph, translated);
            }

            @Override
            public void onError(String message, boolean modelMissing) {
                translationView.setText("Chưa dịch được đoạn văn này.");
                if (isFinishing() || isDestroyed()) return;
                if (modelMissing) {
                    AppDialog.show(VanBanVaBanDich.this, "Thiếu gói dịch", message,
                            "Mở Ngôn ngữ & đồng bộ",
                            () -> startActivity(new Intent(VanBanVaBanDich.this, NgonNguVaDongBo.class)),
                            "Để sau", null, false);
                } else {
                    AppDialog.show(VanBanVaBanDich.this, "Không dịch được", message,
                            "Thử lại", () -> translate(paragraph),
                            "Đóng", null, false);
                }
            }

            @Override
            public void onTimeout() {
                // Không mở dialog thử lại cho timeout; chỉ báo trạng thái để người dùng
                // có thể chạm từ hoặc quay lại sau.
                if (requestId != translationId) return;
                translationView.setText("Dịch quá lâu. Hãy thử lại sau.");
            }
        });
    }

    /**
     * Lưu đoạn văn và bản dịch vào lịch sử tra cứu trên thiết bị. Gọi lại khi
     * bản dịch được sửa theo cụm sẽ cập nhật đúng bản ghi cũ nhờ khoá chống trùng.
     */
    private void recordHistory(String source, String translated) {
        if (source == null || source.trim().isEmpty()) {
            return;
        }
        HistoryEntry entry = new HistoryEntry();
        entry.type = HistoryEntry.TYPE_TEXT;
        entry.title = source.trim();
        entry.context = source.trim();
        entry.detail = translated == null ? "" : translated.trim();
        entry.translation = entry.detail;
        HistoryStore.record(this, entry);
    }

    /**
     * ML Kit dịch từng từ nên cụm cố định như "school of fish" dễ thành
     * "ngôi trường cá". Khi sheet đã biết nghĩa của cụm, dịch lại cả đoạn với
     * từng cụm được thay bằng một token rồi gắn nghĩa tiếng Việt vào đúng chỗ.
     */
    private void correctPhraseTranslation(int start, int end, String meaning) {
        if (meaning == null || meaning.isEmpty() || content == null) {
            return;
        }
        String text = content.toString();
        if (start < 0 || end > text.length() || start >= end) {
            return;
        }
        for (PhraseFix fix : phraseFixes) {
            if (fix.start == start && fix.end == end) {
                if (!meaning.equals(fix.meaning)) {
                    fix.meaning = meaning;
                    retranslateWithPhraseFixes();
                }
                return;
            }
            if (start < fix.end && end > fix.start) {
                // Hai cụm chồng nhau thì giữ cụm đã sửa trước.
                return;
            }
        }
        if (phraseFixes.size() >= 26) {
            return;
        }

        PhraseFix fix = new PhraseFix();
        fix.start = start;
        fix.end = end;
        fix.meaning = meaning;
        fix.token = "ZQXQ" + (char) ('A' + phraseFixes.size());
        phraseFixes.add(fix);
        retranslateWithPhraseFixes();
    }

    private void retranslateWithPhraseFixes() {
        String marked = content.toString();
        // Thay từ cuối lên để offset của các cụm phía trước không đổi.
        List<PhraseFix> descending = new ArrayList<>(phraseFixes);
        descending.sort((left, right) -> Integer.compare(right.start, left.start));
        for (PhraseFix fix : descending) {
            marked = marked.substring(0, fix.start) + fix.token + marked.substring(fix.end);
        }
        marked = marked.replaceAll("\\s+", " ").trim();

        final int requestId = ++translationId;
        if (translationHelper == null) translationHelper = new TranslationHelper(this);
        translationHelper.translate(marked, new TranslationHelper.Callback() {
            @Override
            public void onDownloadingModel() {
                // Bản dịch cũ vẫn dùng được, không cần đổi trạng thái.
            }

            @Override
            public void onSuccess(String translated) {
                if (requestId != translationId || isFinishing() || isDestroyed()) {
                    return;
                }
                String corrected = translated;
                for (PhraseFix fix : phraseFixes) {
                    corrected = TranslationTokens.replace(corrected, fix.token, fix.meaning);
                }
                translationView.setText(corrected);
                recordHistory(content == null ? "" : content.toString(), corrected);
            }

            @Override
            public void onError(String message, boolean modelMissing) {
                // Giữ bản dịch cũ nếu lần dịch lại thất bại.
            }
        });
    }

    private void recordTextHistory(String source, String translated) {
        if (source == null || source.trim().isEmpty()) return;
        HistoryEntry entry = new HistoryEntry();
        entry.type = HistoryEntry.TYPE_TEXT;
        entry.title = source.trim();
        entry.context = entry.title;
        entry.detail = translated == null ? "" : translated.trim();
        entry.translation = entry.detail;
        HistoryStore.record(this, entry);
    }

    /** Gọi khi ML Kit không trả kết quả trong {@link #OCR_TIMEOUT_MS} (driver NNAPI lỗi). */
    private void onOcrTimeout() {
        if (!processing) return;
        processing = false;
        // Vô hiệu hoá lần nhận diện đang chạy: nếu ML Kit trả về muộn, kết quả bị bỏ.
        ocrId++;
        sourceView.setText("Nhận diện quá lâu");
        translationView.setText("Máy chưa trả về kết quả. Hãy thử lại.");
        askRetry();
    }

    private void onImageError(Exception error) {
        mainHandler.removeCallbacks(ocrTimeout);
        processing = false;
        logLifecycle("Cannot read scan image: " + error.getMessage());
        if (isFinishing() || isDestroyed()) return;
        sourceView.setText("Không đọc được ảnh");
        translationView.setText("Hãy chọn ảnh khác từ màn quét.");
        askRetry();
    }

    private void askRetry() {
        AppDialog.show(this, "Chưa nhận diện được",
                "Ảnh có thể bị mờ, thiếu sáng hoặc không có chữ. Hãy thử lại.",
                "Thử lại", this::recognise,
                "Chụp lại ảnh", () -> ScreenNavigator.switchTab(this, NhanDienVanBan.class),
                false);
    }

    /**
     * Bấm vào một từ trong văn bản đã nhận diện để mở màn từ vựng. Cũng bắt được
     * phạm vi của cụm từ (thành ngữ, tục ngữ, phrasal verb) để highlight cả cụm.
     */
    private void handleTap(float rawX, float rawY) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        if (getSupportFragmentManager().isStateSaved()) {
            // Activity đã lưu state (ví dụ vừa bị đưa xuống nền); không mở sheet nữa
            // để tránh IllegalStateException của FragmentManager.
            return;
        }
        if (sourceView.getLayout() == null) {
            return;
        }
        Layout layout = sourceView.getLayout();
        int x = (int) (rawX - sourceView.getTotalPaddingLeft());
        int y = (int) (rawY - sourceView.getTotalPaddingTop());
        if (x < 0 || y < 0 || x >= layout.getWidth() || y >= layout.getHeight()) {
            return;
        }

        int line = layout.getLineForVertical(y);
        if (line < 0 || line >= layout.getLineCount()) {
            return;
        }
        if (y < layout.getLineTop(line) || y > layout.getLineBottom(line)) {
            return;
        }
        float lineLeft = layout.getLineLeft(line);
        float lineRight = layout.getLineRight(line);
        if (x < lineLeft - 8f || x > lineRight + 8f) {
            return;
        }

        int lineStart = layout.getLineStart(line);
        int lineEnd = layout.getLineEnd(line);
        int offset = layout.getOffsetForHorizontal(line, x);
        offset = Math.max(lineStart, Math.min(offset, Math.max(lineStart, lineEnd - 1)));

        WordTokenizer.Word word = WordTokenizer.findWordAt(words, offset);
        if (word == null && offset > 0) {
            // Taps gần mép phải của một từ resolve về offset ngay sau nó.
            word = WordTokenizer.findWordAt(words, offset - 1);
        }
        if (word == null) {
            return;
        }

        String sentence = word.getSentence();
        int sentenceStart = word.getSentenceStart();

        String phrase = "";
        int phraseStart = -1;
        int phraseEnd = -1;
        PhraseMatcher.Match match = null;
        if (sentence != null && sentenceStart >= 0) {
            match = PhraseIndex.get().findIn(sentence, word.getStart() - sentenceStart);
        }
        if (match != null) {
            phrase = match.getText();
            phraseStart = sentenceStart + match.getStart();
            phraseEnd = sentenceStart + match.getEnd();
            highlight(phraseStart, phraseEnd);
        } else {
            highlight(word.getStart(), word.getEnd());
        }

        WordSheetFragment.newInstance(word.getText(), sentence, sentenceStart, phrase)
                .show(getSupportFragmentManager(), "word_sheet");
    }

    /** Vẽ highlight mờ phía sau từ / cụm từ đang được chạm. */
    private void highlight(int start, int end) {
        if (content == null || start < 0 || end <= start) {
            return;
        }
        if (highlight != null) {
            content.removeSpan(highlight);
        }
        highlight = new BackgroundColorSpan(ContextCompat.getColor(this, R.color.word_highlight));
        content.setSpan(highlight, start, end, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE);
        sourceView.invalidate();
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();

        // Figma: arrow-left -> back.
        buttonConfigs.put(R.id.r934xhbio7qt, () -> {
            logLifecycle("Closing text translation");
            finish();
        });

        // Figma: "Chụp lại ảnh" -> Nhận diện văn bản.
        buttonConfigs.put(R.id.rx01by3e3d7, () -> {
            logLifecycle("Returning to text scanner");
            ScreenNavigator.switchTab(this, NhanDienVanBan.class);
        });

        // Sao chép bản dịch đang hiển thị.
        buttonConfigs.put(R.id.r6djr8dmoc2u, this::copyTranslation);

        // Tuỳ chọn mở rộng & chỉnh sửa văn bản gốc.
        buttonConfigs.put(R.id.r7l0ym6m9s6y, this::showMoreMenu);
        buttonConfigs.put(R.id.rd0qh0r94q1j, this::editSourceText);

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void editSourceText() {
        View view = getLayoutInflater().inflate(R.layout.dialog_typed_text, null);
        TextInputEditText input = view.findViewById(R.id.typedText);
        if (content != null && textReady) {
            input.setText(content.toString());
            input.setSelection(content.length());
        }

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle("Chỉnh sửa văn bản gốc")
                .setView(view)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.translate, null)
                .create();

        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
                String edited = input.getText() == null ? "" : input.getText().toString().trim();
                if (edited.isEmpty()) {
                    input.setError(getString(R.string.typed_text_empty));
                    input.requestFocus();
                    return;
                }
                dialog.dismiss();
                showText(edited);
            });
            input.requestFocus();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });
        dialog.show();
    }

    private void showMoreMenu() {
        View anchor = findViewById(R.id.r7l0ym6m9s6y);
        PopupMenu menu = new PopupMenu(this, anchor);
        menu.getMenu().add("Hỏi AI về đoạn văn này");
        menu.getMenu().add("Sao chép văn bản gốc");
        menu.getMenu().add("Chia sẻ bản dịch");
        menu.setOnMenuItemClickListener(item -> {
            CharSequence title = item.getTitle();
            if ("Hỏi AI về đoạn văn này".contentEquals(title)) {
                openDocumentChat();
            } else if ("Sao chép văn bản gốc".contentEquals(title)) {
                copySourceText();
            } else if ("Chia sẻ bản dịch".contentEquals(title)) {
                shareTranslation();
            }
            return true;
        });
        menu.show();
    }

    private void openDocumentChat() {
        if (!textReady || content == null || content.length() == 0) {
            Toast.makeText(this, "Chưa có văn bản để hỏi AI", Toast.LENGTH_SHORT).show();
            return;
        }
        Intent intent = new Intent(this, ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_TEXT, content.toString());
        startActivity(intent);
    }

    private void copySourceText() {
        if (!textReady || content == null || content.length() == 0) return;
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("Văn bản gốc", content.toString()));
        Toast.makeText(this, "Đã sao chép văn bản gốc", Toast.LENGTH_SHORT).show();
    }

    private void shareTranslation() {
        CharSequence trans = translationView.getText();
        if (trans == null || trans.length() == 0) return;
        String payload = (textReady && content != null)
                ? content.toString() + "\n\n---\n" + trans.toString()
                : trans.toString();
        Intent share = new Intent(Intent.ACTION_SEND);
        share.setType("text/plain");
        share.putExtra(Intent.EXTRA_TEXT, payload);
        startActivity(Intent.createChooser(share, "Chia sẻ bản dịch"));
    }

    private void copyTranslation() {
        CharSequence text = translationView.getText();
        if (text == null || text.length() == 0) return;
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("Bản dịch", text));
        AppNotice.show(this, "Đã sao chép bản dịch");
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
