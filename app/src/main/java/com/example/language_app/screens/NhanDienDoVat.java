package com.example.language_app.screens;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.graphics.Matrix;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.speech.tts.TextToSpeech;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;

import com.example.language_app.AppDialog;
import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.data.CardRepository;
import com.example.language_app.data.HistoryEntry;
import com.example.language_app.data.HistoryStore;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.DetectedObject;
import com.example.language_app.utils.LlmClient;
import com.example.language_app.utils.ObjectOverlayLayout;
import com.example.language_app.utils.ObjectRecognitionParser;
import com.example.language_app.utils.OnDeviceObjectLabeler;
import com.example.language_app.utils.ScanImage;
import com.example.language_app.utils.ScreenNavigator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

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
 * Nhận Diện Đồ Vật (Object Recognition) Activity.
 *
 * <p>Nhận ảnh đã chụp/chọn từ {@link NhanDienVanBan} ở chế độ Đồ vật, ưu tiên nhận diện bằng
 * Gemini Vision (tên đồ vật, nghĩa tiếng Việt, IPA, CEFR, ví dụ và toạ độ hộp bao), và tự động
 * chuyển sang ML Kit Image Labeling hoàn toàn ngoại tuyến khi mất mạng, lỗi AI hoặc khi người
 * dùng chạm vào thẻ chế độ để chuyển sang "Trên thiết bị".
 */
public class NhanDienDoVat extends BaseActivity {

    private static final String PREFS_OBJECT = "object_recognition_prefs";
    private static final String KEY_LAST_DECK_ID = "last_deck_id";

    private static final long AI_TIMEOUT_MS = 20_000L;
    private static final int GEMINI_MAX_IMAGE_SIDE = 1024;
    private static final int GEMINI_JPEG_QUALITY = 80;

    private static final int COLOR_PRIMARY = Color.parseColor("#347454");
    private static final int COLOR_MUTED = Color.parseColor("#758078");

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final List<DetectedObject> objects = new ArrayList<>();
    private final List<Boolean> selectedFlags = new ArrayList<>();
    private final List<Boolean> savedFlags = new ArrayList<>();
    private final List<RowHolder> rowHolders = new ArrayList<>();
    private final Map<Integer, ChipHolder> chipHolders = new HashMap<>();

    private TextView subtitleView;
    private View modePill;
    private ImageView modeIcon;
    private TextView modeText;
    private TextView countText;
    private View statusBanner;
    private TextView statusText;
    private TextView statusAction;
    private ImageView photoView;
    private FrameLayout overlayContainer;
    private HorizontalScrollView bottomChipsScroll;
    private LinearLayout bottomChipsContainer;
    private View loadingOverlay;
    private TextView loadingText;
    private TextView selectAllView;
    private LinearLayout listContainer;
    private View emptyStateView;
    private TextView emptyTextView;
    private TextView retryButton;
    private View deckRow;
    private TextView deckNameView;
    private View saveButton;
    private TextView saveLabel;

    private String imageLocation;
    private String imageSource;
    private ScanImage.Crop crop;
    private Bitmap photoBitmap;
    private byte[] jpegBytes;

    private boolean usingOnDevice;
    private boolean busy;
    private int analysisId;
    private Runnable aiTimeoutTask;

    private OnDeviceObjectLabeler onDeviceLabeler;
    private CardRepository cardRepository;
    private DeckStore.Deck selectedDeck;
    private int deckCountBeforeCreate;

    private TextToSpeech tts;
    private boolean ttsReady;

    private final ActivityResultLauncher<Intent> createDeckLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                List<DeckStore.Deck> decks = DeckStore.load(this);
                if (decks.isEmpty()) return;
                if (decks.size() > deckCountBeforeCreate) {
                    setSelectedDeck(decks.get(decks.size() - 1), true);
                } else {
                    ensureSelectedDeck();
                }
            });

    private final FragmentManager.FragmentLifecycleCallbacks sheetLifecycleCallback =
            new FragmentManager.FragmentLifecycleCallbacks() {
                @Override
                public void onFragmentDestroyed(@NonNull FragmentManager fm, @NonNull Fragment f) {
                    if (f instanceof WordSheetFragment && !isFinishing() && !isDestroyed()) {
                        refreshSavedStates(false);
                    }
                }
            };

    private static final class RowHolder {
        final ImageView checkboxIcon;
        final TextView savedBadge;

        RowHolder(ImageView checkboxIcon, TextView savedBadge) {
            this.checkboxIcon = checkboxIcon;
            this.savedBadge = savedBadge;
        }
    }

    private static final class ChipHolder {
        final View container;
        final TextView word;
        final TextView meaning;

        ChipHolder(View container, TextView word, TextView meaning) {
            this.container = container;
            this.word = word;
            this.meaning = meaning;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nhan_dien_do_vat);
    }

    @Override
    protected void setupUI() {
        bindViews();
        cardRepository = new LocalCardRepository(this);
        onDeviceLabeler = new OnDeviceObjectLabeler(this);
        initTts();
        getSupportFragmentManager().registerFragmentLifecycleCallbacks(sheetLifecycleCallback, false);

        readIntentExtras();
        bindSubtitle();
        ensureSelectedDeck();
        bindActions();
        updateSaveControls();

        if (imageLocation == null || imageLocation.isEmpty()) {
            showEmptyState("Chưa có ảnh để nhận diện. Hãy quay lại màn quét để chụp hoặc chọn ảnh.",
                    false);
            countText.setText("Anh → Việt · Chưa có ảnh");
            return;
        }

        decodeAndAnalyze();
    }

    @Override
    protected void onDestroy() {
        analysisId++;
        cancelAiTimeout();
        getSupportFragmentManager().unregisterFragmentLifecycleCallbacks(sheetLifecycleCallback);
        if (onDeviceLabeler != null) {
            onDeviceLabeler.close();
        }
        if (tts != null) {
            tts.stop();
            tts.shutdown();
            tts = null;
        }
        imageExecutor.shutdownNow();
        if (photoBitmap != null && !photoBitmap.isRecycled()) {
            photoView.setImageDrawable(null);
            photoBitmap.recycle();
            photoBitmap = null;
        }
        if (isFinishing()) {
            deleteScanCache();
        }
        super.onDestroy();
    }

    private void bindViews() {
        subtitleView = findViewById(R.id.rbjya2eamkbc);
        modePill = findViewById(R.id.ri3y5oh9dua);
        modeIcon = findViewById(R.id.rw5luj1d7h8);
        modeText = findViewById(R.id.rawzvvxx5jfd);
        countText = findViewById(R.id.rgwhj07srpwc);
        statusBanner = findViewById(R.id.object_status_banner);
        statusText = findViewById(R.id.object_status_text);
        statusAction = findViewById(R.id.object_status_action);
        photoView = findViewById(R.id.r6a79xiqqdpo);
        overlayContainer = findViewById(R.id.object_overlay_container);
        bottomChipsScroll = findViewById(R.id.object_bottom_chips_scroll);
        bottomChipsContainer = findViewById(R.id.object_bottom_chips_container);
        loadingOverlay = findViewById(R.id.object_loading_overlay);
        loadingText = findViewById(R.id.object_loading_text);
        selectAllView = findViewById(R.id.rd2hsoyxb6q);
        listContainer = findViewById(R.id.object_list_container);
        emptyStateView = findViewById(R.id.object_empty_state);
        emptyTextView = findViewById(R.id.object_empty_text);
        retryButton = findViewById(R.id.object_retry_button);
        deckRow = findViewById(R.id.rcsk1i9zruze);
        deckNameView = findViewById(R.id.r6o35kiqoxxa);
        saveButton = findViewById(R.id.rd6krxv48s);
        saveLabel = findViewById(R.id.rt0ruouwsrc);

        photoView.addOnLayoutChangeListener((v, left, top, right, bottom,
                                             oldLeft, oldTop, oldRight, oldBottom) -> {
            if ((right - left) != (oldRight - oldLeft) || (bottom - top) != (oldBottom - oldTop)) {
                if (!objects.isEmpty()) {
                    renderPhotoChips();
                }
            }
        });
    }

    private void bindActions() {
        findViewById(R.id.rf4sbqyf1foe).setOnClickListener(v -> finish());
        findViewById(R.id.r9izgpt2sdiu).setOnClickListener(v -> AppDialog.message(
                this,
                "Nhận diện đồ vật",
                "• Chạm vào nhãn trên ảnh hoặc ô vuông để chọn/bỏ chọn từ.\n"
                        + "• Chạm vào từ tiếng Anh để xem nghĩa chi tiết, ví dụ và hỏi AI.\n"
                        + "• Chạm biểu tượng loa để nghe phát âm (hoạt động cả ngoại tuyến).\n"
                        + "• Chạm vào thẻ chế độ để chuyển giữa AI trực tuyến và Trên thiết bị."
        ));

        modePill.setOnClickListener(v -> toggleEngine());
        selectAllView.setOnClickListener(v -> toggleSelectAll());
        retryButton.setOnClickListener(v -> retryCurrentMode());
        deckRow.setOnClickListener(v -> showDeckPicker());
        saveButton.setOnClickListener(v -> saveSelectedWords());
        findViewById(R.id.rdpmcra6mqbt).setOnClickListener(v -> finish());
    }

    private void readIntentExtras() {
        Intent intent = getIntent();
        imageLocation = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_IMAGE);
        imageSource = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE);
        if (imageSource == null) {
            imageSource = NhanDienVanBan.SOURCE_CAMERA;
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

    private void bindSubtitle() {
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String origin = NhanDienVanBan.SOURCE_GALLERY.equals(imageSource)
                ? "Ảnh từ thư viện"
                : "Ảnh từ máy ảnh";
        subtitleView.setText(origin + " · Hôm nay, " + time);
    }

    // ---------------------------------------------------------------- image & detection

    private void decodeAndAnalyze() {
        setLoading(true, "Đang đọc ảnh…");
        hideStatusBanner();
        updateModePill(false);

        final int requestId = ++analysisId;
        final String location = imageLocation;
        final ScanImage.Crop targetCrop = crop;

        imageExecutor.execute(() -> {
            Bitmap decoded;
            byte[] encoded;
            try {
                decoded = ScanImage.decode(this, location, targetCrop);
                encoded = ScanImage.encodeJpeg(decoded, GEMINI_MAX_IMAGE_SIDE, GEMINI_JPEG_QUALITY);
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (requestId != analysisId || isFinishing() || isDestroyed()) return;
                    setLoading(false, "");
                    countText.setText("Anh → Việt · Lỗi đọc ảnh");
                    showEmptyState("Không đọc được ảnh này. Hãy thử chụp hoặc chọn ảnh khác.", false);
                });
                return;
            }

            runOnUiThread(() -> {
                if (requestId != analysisId || isFinishing() || isDestroyed()) {
                    decoded.recycle();
                    return;
                }
                photoBitmap = decoded;
                jpegBytes = encoded;
                photoView.setImageBitmap(photoBitmap);
                runGeminiDetection();
            });
        });
    }

    private void toggleEngine() {
        if (photoBitmap == null || photoBitmap.isRecycled()) {
            Toast.makeText(this, "Chưa có ảnh để phân tích", Toast.LENGTH_SHORT).show();
            return;
        }
        if (usingOnDevice) {
            if (!LlmClient.isConfigured()) {
                Toast.makeText(this, "Đang dùng mô hình trên thiết bị (chưa cấu hình GEMINI_API_KEY).",
                        Toast.LENGTH_SHORT).show();
                return;
            }
            runGeminiDetection();
        } else {
            runOnDeviceDetection("Đang dùng chế độ trên thiết bị (hoàn toàn ngoại tuyến). "
                    + "Chạm vào thẻ Trên thiết bị để chuyển lại AI.", false);
        }
    }

    private void retryCurrentMode() {
        if (photoBitmap == null || photoBitmap.isRecycled()) {
            finish();
            return;
        }
        if (usingOnDevice) {
            runOnDeviceDetection(null, false);
        } else {
            runGeminiDetection();
        }
    }

    private void runGeminiDetection() {
        if (!LlmClient.isConfigured()) {
            // Không cấu hình Gemini key -> chạy thẳng mô hình trên thiết bị, giữ giao diện gọn sạch.
            runOnDeviceDetection(null, false);
            return;
        }
        if (jpegBytes == null || jpegBytes.length == 0) {
            runOnDeviceDetection(
                    "Không chuẩn bị được ảnh cho AI — đang dùng nhận diện trên thiết bị.", true);
            return;
        }

        usingOnDevice = false;
        updateModePill(false);
        hideStatusBanner();
        clearResultsUi();
        setLoading(true, "AI đang nhận diện đồ vật…");
        countText.setText("Anh → Việt · Đang phân tích…");

        final int requestId = ++analysisId;
        scheduleAiTimeout(requestId);

        LlmClient.get().detectObjects(jpegBytes, new LlmClient.JsonCallback() {
            @Override
            public void onSuccess(String json) {
                if (requestId != analysisId || isFinishing() || isDestroyed()) return;
                cancelAiTimeout();
                List<DetectedObject> parsed;
                try {
                    parsed = ObjectRecognitionParser.parseGeminiJson(json);
                } catch (Exception error) {
                    logLifecycle("Gemini object parse error: " + error.getMessage());
                    runOnDeviceDetection(
                            "AI trả dữ liệu không hợp lệ — đang dùng nhận diện trên thiết bị. "
                                    + "Chạm vào thẻ Trên thiết bị để thử lại AI.", true);
                    return;
                }
                setLoading(false, "");
                applyDetectedObjects(parsed, false, true);
            }

            @Override
            public void onError(String message) {
                if (requestId != analysisId || isFinishing() || isDestroyed()) return;
                cancelAiTimeout();
                logLifecycle("Gemini object detection failed: " + message);
                String reason = friendlyFallbackReason(message);
                runOnDeviceDetection(reason, true);
            }
        });
    }

    private void scheduleAiTimeout(int requestId) {
        cancelAiTimeout();
        aiTimeoutTask = () -> {
            if (requestId != analysisId || isFinishing() || isDestroyed()) return;
            logLifecycle("Gemini object detection timed out");
            runOnDeviceDetection(
                    "AI phản hồi quá lâu — đang dùng nhận diện trên thiết bị. "
                            + "Chạm vào thẻ Trên thiết bị để thử lại AI.", true);
        };
        mainHandler.postDelayed(aiTimeoutTask, AI_TIMEOUT_MS);
    }

    private void cancelAiTimeout() {
        if (aiTimeoutTask != null) {
            mainHandler.removeCallbacks(aiTimeoutTask);
            aiTimeoutTask = null;
        }
    }

    private String friendlyFallbackReason(String rawError) {
        String lower = rawError == null ? "" : rawError.toLowerCase(Locale.ROOT);
        if (lower.contains("network") || lower.contains("unable to resolve")
                || lower.contains("failed to connect") || lower.contains("timeout")) {
            return "Không có kết nối mạng — đang dùng nhận diện trên thiết bị. "
                    + "Chạm vào thẻ Trên thiết bị để thử lại AI.";
        }
        if (lower.contains("rate limit") || lower.contains("429") || lower.contains("quota")) {
            return "AI đang quá tải — đang dùng nhận diện trên thiết bị. "
                    + "Chạm vào thẻ Trên thiết bị để thử lại AI.";
        }
        if (lower.contains("api key")) {
            return "Khóa AI chưa hợp lệ — đang dùng nhận diện trên thiết bị.";
        }
        return "Không kết nối được AI — đang dùng nhận diện trên thiết bị. "
                + "Chạm vào thẻ Trên thiết bị để thử lại AI.";
    }

    private void runOnDeviceDetection(String bannerMessage, boolean isFallback) {
        if (photoBitmap == null || photoBitmap.isRecycled()) return;
        cancelAiTimeout();

        usingOnDevice = true;
        updateModePill(true);
        clearResultsUi();
        setLoading(true, "Đang nhận diện trên thiết bị…");
        countText.setText("Anh → Việt · Trên thiết bị…");

        if (bannerMessage != null && !bannerMessage.isEmpty()) {
            showStatusBanner(bannerMessage, isFallback ? "Thử lại AI" : null,
                    isFallback ? this::runGeminiDetection : null);
        } else {
            hideStatusBanner();
        }

        final int requestId = ++analysisId;
        onDeviceLabeler.label(photoBitmap, new OnDeviceObjectLabeler.Callback() {
            @Override
            public void onSuccess(List<DetectedObject> detected, boolean offlinePackReady) {
                if (requestId != analysisId || isFinishing() || isDestroyed()) return;
                setLoading(false, "");
                if (!offlinePackReady && !detected.isEmpty()) {
                    String prefix = (bannerMessage != null && !bannerMessage.isEmpty())
                            ? bannerMessage + "\n" : "";
                    showStatusBanner(
                            prefix + "Chưa có gói dịch ngoại tuyến Anh → Việt trên máy nên tạm hiển thị từ tiếng Anh.",
                            "Gói ngôn ngữ",
                            () -> ScreenNavigator.open(NhanDienDoVat.this, NgonNguVaDongBo.class));
                }
                applyDetectedObjects(detected, true, offlinePackReady);
            }

            @Override
            public void onError(String message) {
                if (requestId != analysisId || isFinishing() || isDestroyed()) return;
                setLoading(false, "");
                countText.setText("Anh → Việt · 0 đồ vật");
                showEmptyState(message, true);
            }
        });
    }

    // ---------------------------------------------------------------- UI rendering

    private void applyDetectedObjects(List<DetectedObject> detected,
                                      boolean onDevice,
                                      boolean offlinePackReady) {
        objects.clear();
        selectedFlags.clear();
        savedFlags.clear();
        objects.addAll(detected);

        if (objects.isEmpty()) {
            countText.setText("Anh → Việt · 0 đồ vật");
            String msg = onDevice
                    ? "Không nhận diện được đồ vật rõ nét trên thiết bị. Hãy thử chụp gần và đủ sáng hơn."
                    : "Không nhận diện được đồ vật rõ nét trong ảnh. Hãy thử chụp gần hơn hoặc chuyển sang chế độ Trên thiết bị.";
            showEmptyState(msg, true);
            updateSaveControls();
            return;
        }

        emptyStateView.setVisibility(View.GONE);
        String countSuffix = objects.size() + " đồ vật";
        countText.setText(offlinePackReady
                ? "Anh → Việt · " + countSuffix
                : "Tiếng Anh · " + countSuffix);

        String deckId = selectedDeck == null ? null : selectedDeck.id;
        for (DetectedObject item : objects) {
            boolean alreadySaved = deckId != null && cardRepository.contains(deckId, item.word);
            savedFlags.add(alreadySaved);
            // Tự chọn các từ chưa lưu; từ đã có trong bộ thẻ để bỏ chọn mặc định (có thể tích lại để cập nhật).
            selectedFlags.add(!alreadySaved);
        }

        renderWordList();
        photoView.post(this::renderPhotoChips);
        updateSaveControls();
        recordObjectHistory(objects);
    }

    /** Lưu danh sách đồ vật vừa nhận diện vào lịch sử tra cứu trên thiết bị. */
    private void recordObjectHistory(List<DetectedObject> detected) {
        if (detected == null || detected.isEmpty()) {
            return;
        }
        StringBuilder words = new StringBuilder();
        StringBuilder meanings = new StringBuilder();
        StringBuilder detail = new StringBuilder();
        for (DetectedObject item : detected) {
            if (words.length() > 0) {
                words.append(" · ");
            }
            words.append(item.word);
            if (!item.meaningVi.isEmpty()) {
                if (meanings.length() > 0) {
                    meanings.append(" · ");
                }
                meanings.append(item.meaningVi);
            }
            if (detail.length() > 0) {
                detail.append('\n');
            }
            detail.append(item.word);
            if (!item.meaningVi.isEmpty()) {
                detail.append(": ").append(item.meaningVi);
            }
        }

        HistoryEntry entry = new HistoryEntry();
        entry.type = HistoryEntry.TYPE_OBJECT;
        entry.title = words.toString();
        entry.subtitle = meanings.toString();
        entry.detail = detail.toString();
        entry.context = NhanDienVanBan.SOURCE_GALLERY.equals(imageSource)
                ? "Ảnh từ thư viện" : "Ảnh từ máy ảnh";
        HistoryStore.record(this, entry);
    }

    private void renderWordList() {
        listContainer.removeAllViews();
        rowHolders.clear();

        LayoutInflater inflater = LayoutInflater.from(this);
        int rowSpacing = dp(14);
        for (int i = 0; i < objects.size(); i++) {
            final int index = i;
            final DetectedObject item = objects.get(i);

            View row = inflater.inflate(R.layout.item_detected_object, listContainer, false);
            if (i < objects.size() - 1) {
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.bottomMargin = rowSpacing;
                row.setLayoutParams(params);
            }

            ImageView checkboxIcon = row.findViewById(R.id.object_checkbox_icon);
            View wordArea = row.findViewById(R.id.object_word_area);
            TextView wordText = row.findViewById(R.id.object_word);
            TextView phoneticText = row.findViewById(R.id.object_phonetic);
            TextView savedBadge = row.findViewById(R.id.object_saved_badge);
            TextView subtitleText = row.findViewById(R.id.object_subtitle);
            View speakButton = row.findViewById(R.id.object_speak);

            wordText.setText(item.word);
            if (item.phonetic.isEmpty()) {
                phoneticText.setVisibility(View.GONE);
            } else {
                phoneticText.setVisibility(View.VISIBLE);
                phoneticText.setText(item.phonetic);
            }

            String sub = item.subtitleText();
            if (sub.isEmpty()) {
                subtitleText.setVisibility(View.GONE);
            } else {
                subtitleText.setVisibility(View.VISIBLE);
                subtitleText.setText(sub);
            }

            RowHolder holder = new RowHolder(checkboxIcon, savedBadge);
            rowHolders.add(holder);
            bindRowSelectionState(index);

            checkboxIcon.setOnClickListener(v -> toggleItemSelection(index));
            wordArea.setOnClickListener(v -> openWordSheet(item));
            speakButton.setOnClickListener(v -> speakWord(item.word));

            listContainer.addView(row);
        }
    }

    private void renderPhotoChips() {
        overlayContainer.removeAllViews();
        bottomChipsContainer.removeAllViews();
        chipHolders.clear();

        if (objects.isEmpty()) {
            bottomChipsScroll.setVisibility(View.GONE);
            return;
        }

        List<Integer> boxedIndices = new ArrayList<>();
        List<Integer> unboxedIndices = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            if (objects.get(i).hasBox()) {
                boxedIndices.add(i);
            } else {
                unboxedIndices.add(i);
            }
        }

        RectF imageRect = displayedImageRect();
        int imgW = Math.round(imageRect.width());
        int imgH = Math.round(imageRect.height());

        if (!boxedIndices.isEmpty() && imgW > 0 && imgH > 0) {
            LayoutInflater inflater = LayoutInflater.from(this);
            int margin = dp(8);
            int gap = dp(6);
            int maxChipWidth = Math.max(dp(80), imgW - margin * 2);

            List<View> chipViews = new ArrayList<>(boxedIndices.size());
            List<ObjectOverlayLayout.ChipSpec> specs = new ArrayList<>(boxedIndices.size());

            for (int idx : boxedIndices) {
                DetectedObject item = objects.get(idx);
                View chip = inflater.inflate(R.layout.item_object_chip, overlayContainer, false);
                chipHolders.put(idx, bindChipView(chip, item, idx));
                chipViews.add(chip);

                chip.measure(
                        View.MeasureSpec.makeMeasureSpec(maxChipWidth, View.MeasureSpec.AT_MOST),
                        View.MeasureSpec.makeMeasureSpec(imgH, View.MeasureSpec.AT_MOST));
                specs.add(new ObjectOverlayLayout.ChipSpec(
                        item.box2d, chip.getMeasuredWidth(), chip.getMeasuredHeight()));
            }

            List<ObjectOverlayLayout.ChipPosition> positions =
                    ObjectOverlayLayout.placeChips(specs, imgW, imgH, margin, gap);

            int offsetX = Math.round(imageRect.left);
            int offsetY = Math.round(imageRect.top);
            for (int i = 0; i < chipViews.size() && i < positions.size(); i++) {
                ObjectOverlayLayout.ChipPosition pos = positions.get(i);
                FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                        ViewGroup.LayoutParams.WRAP_CONTENT,
                        ViewGroup.LayoutParams.WRAP_CONTENT);
                params.leftMargin = offsetX + pos.x;
                params.topMargin = offsetY + pos.y;
                overlayContainer.addView(chipViews.get(i), params);
            }
        } else if (!boxedIndices.isEmpty()) {
            // Chưa có kích thước ảnh: đặt tạm vào thanh dưới đáy ảnh.
            unboxedIndices.addAll(0, boxedIndices);
        }

        if (unboxedIndices.isEmpty()) {
            bottomChipsScroll.setVisibility(View.GONE);
            return;
        }

        bottomChipsScroll.setVisibility(View.VISIBLE);
        LayoutInflater inflater = LayoutInflater.from(this);
        int endMargin = dp(8);
        for (int i = 0; i < unboxedIndices.size(); i++) {
            int idx = unboxedIndices.get(i);
            DetectedObject item = objects.get(idx);
            View chip = inflater.inflate(R.layout.item_object_chip, bottomChipsContainer, false);
            chipHolders.put(idx, bindChipView(chip, item, idx));

            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            if (i < unboxedIndices.size() - 1) {
                params.setMarginEnd(endMargin);
            }
            bottomChipsContainer.addView(chip, params);
        }
    }

    private ChipHolder bindChipView(View chip, DetectedObject item, int index) {
        TextView wordView = chip.findViewById(R.id.chip_word);
        TextView meaningView = chip.findViewById(R.id.chip_meaning);

        wordView.setText(item.word);
        if (item.meaningVi.isEmpty()) {
            meaningView.setVisibility(View.GONE);
        } else {
            meaningView.setVisibility(View.VISIBLE);
            meaningView.setText(item.meaningVi);
        }

        ChipHolder holder = new ChipHolder(chip, wordView, meaningView);
        applyChipSelectionStyle(holder, index < selectedFlags.size() && selectedFlags.get(index));
        chip.setOnClickListener(v -> toggleItemSelection(index));
        return holder;
    }

    private RectF displayedImageRect() {
        Drawable drawable = photoView.getDrawable();
        if (drawable == null || drawable.getIntrinsicWidth() <= 0 || drawable.getIntrinsicHeight() <= 0) {
            return new RectF(0, 0, photoView.getWidth(), photoView.getHeight());
        }
        RectF rect = new RectF(0, 0, drawable.getIntrinsicWidth(), drawable.getIntrinsicHeight());
        Matrix matrix = photoView.getImageMatrix();
        matrix.mapRect(rect);
        rect.offset(photoView.getPaddingLeft(), photoView.getPaddingTop());
        return rect;
    }

    // ---------------------------------------------------------------- selection & saved states

    private void toggleItemSelection(int index) {
        if (index < 0 || index >= selectedFlags.size()) return;
        selectedFlags.set(index, !selectedFlags.get(index));
        bindRowSelectionState(index);
        ChipHolder chipHolder = chipHolders.get(index);
        if (chipHolder != null) {
            applyChipSelectionStyle(chipHolder, selectedFlags.get(index));
        }
        updateSaveControls();
    }

    private void toggleSelectAll() {
        if (objects.isEmpty()) return;
        boolean allSelected = selectedCount() == objects.size();
        boolean next = !allSelected;
        for (int i = 0; i < selectedFlags.size(); i++) {
            selectedFlags.set(i, next);
            bindRowSelectionState(i);
            ChipHolder chipHolder = chipHolders.get(i);
            if (chipHolder != null) {
                applyChipSelectionStyle(chipHolder, next);
            }
        }
        updateSaveControls();
    }

    private void refreshSavedStates(boolean resetSelectionToUnsaved) {
        if (objects.isEmpty()) return;
        String deckId = selectedDeck == null ? null : selectedDeck.id;
        for (int i = 0; i < objects.size(); i++) {
            boolean alreadySaved = deckId != null
                    && cardRepository.contains(deckId, objects.get(i).word);
            savedFlags.set(i, alreadySaved);
            if (resetSelectionToUnsaved) {
                selectedFlags.set(i, !alreadySaved);
            } else if (alreadySaved) {
                selectedFlags.set(i, false);
            }
            bindRowSelectionState(i);
            ChipHolder chipHolder = chipHolders.get(i);
            if (chipHolder != null) {
                applyChipSelectionStyle(chipHolder, selectedFlags.get(i));
            }
        }
        updateSaveControls();
    }

    private void bindRowSelectionState(int index) {
        if (index < 0 || index >= rowHolders.size()) return;
        RowHolder holder = rowHolders.get(index);
        boolean isSelected = selectedFlags.get(index);
        boolean isSaved = savedFlags.get(index);

        holder.checkboxIcon.setImageResource(isSelected
                ? R.drawable.figma_xfhfceko
                : R.drawable.bg_object_checkbox_unchecked);
        holder.savedBadge.setVisibility(isSaved ? View.VISIBLE : View.GONE);
    }

    private void applyChipSelectionStyle(ChipHolder holder, boolean isSelected) {
        holder.container.setBackgroundResource(isSelected
                ? R.drawable.s347454sw1cr100bffffff
                : R.drawable.bg_object_chip_unselected);
        holder.word.setTextColor(isSelected ? COLOR_PRIMARY : COLOR_MUTED);
        holder.meaning.setTextColor(COLOR_MUTED);
        holder.container.setAlpha(isSelected ? 1f : 0.78f);
    }

    private int selectedCount() {
        int count = 0;
        for (Boolean flag : selectedFlags) {
            if (Boolean.TRUE.equals(flag)) count++;
        }
        return count;
    }

    private void updateSaveControls() {
        int total = objects.size();
        int selected = selectedCount();

        if (total == 0) {
            selectAllView.setVisibility(View.INVISIBLE);
        } else {
            selectAllView.setVisibility(View.VISIBLE);
            selectAllView.setText(selected == total ? "Bỏ chọn tất cả" : "Chọn tất cả");
        }

        boolean enabled = !busy && selected > 0 && selectedDeck != null;
        saveButton.setEnabled(enabled);
        saveButton.setAlpha(enabled ? 1f : 0.45f);
        saveLabel.setText(selected > 0
                ? "Lưu " + selected + " từ vào bộ thẻ"
                : "Chọn từ để lưu vào bộ thẻ");
    }

    // ---------------------------------------------------------------- word sheet & TTS

    private void openWordSheet(DetectedObject item) {
        String sentence = !item.exampleEn.isEmpty() ? item.exampleEn : item.word;
        String phrase = item.word.contains(" ") ? item.word : "";
        WordSheetFragment sheet = WordSheetFragment.newInstance(item.word, sentence, 0, phrase);
        sheet.show(getSupportFragmentManager(), "object_word_sheet");
    }

    private void initTts() {
        tts = new TextToSpeech(this, status -> {
            if (status != TextToSpeech.SUCCESS || tts == null) {
                ttsReady = false;
                return;
            }
            int result = tts.setLanguage(Locale.US);
            if (result == TextToSpeech.LANG_MISSING_DATA
                    || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                result = tts.setLanguage(Locale.ENGLISH);
            }
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA
                    && result != TextToSpeech.LANG_NOT_SUPPORTED;
        });
    }

    private void speakWord(String word) {
        if (word == null || word.trim().isEmpty()) return;
        if (!ttsReady || tts == null) {
            Toast.makeText(this, "Thiết bị chưa sẵn sàng phát âm tiếng Anh",
                    Toast.LENGTH_SHORT).show();
            return;
        }
        tts.speak(word, TextToSpeech.QUEUE_FLUSH, null, "obj_" + System.currentTimeMillis());
    }

    // ---------------------------------------------------------------- deck picker & batch save

    private void ensureSelectedDeck() {
        List<DeckStore.Deck> decks = DeckStore.load(this);
        if (decks.isEmpty()) {
            selectedDeck = null;
            deckNameView.setText("Chưa có bộ thẻ");
            return;
        }
        SharedPreferences prefs = getSharedPreferences(PREFS_OBJECT, Context.MODE_PRIVATE);
        String lastId = prefs.getString(KEY_LAST_DECK_ID, null);
        DeckStore.Deck chosen = decks.get(0);
        if (lastId != null) {
            for (DeckStore.Deck deck : decks) {
                if (lastId.equals(deck.id)) {
                    chosen = deck;
                    break;
                }
            }
        }
        setSelectedDeck(chosen, false);
    }

    private void setSelectedDeck(DeckStore.Deck deck, boolean refreshSelection) {
        selectedDeck = deck;
        deckNameView.setText(deck.name);
        getSharedPreferences(PREFS_OBJECT, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LAST_DECK_ID, deck.id)
                .apply();
        if (refreshSelection) {
            refreshSavedStates(true);
        } else {
            updateSaveControls();
        }
    }

    private void showDeckPicker() {
        List<DeckStore.Deck> decks = DeckStore.load(this);
        String[] options = new String[decks.size() + 1];
        for (int i = 0; i < decks.size(); i++) {
            options[i] = decks.get(i).name;
        }
        options[decks.size()] = "+ Tạo bộ thẻ mới";

        new MaterialAlertDialogBuilder(this)
                .setTitle("Lưu vào bộ thẻ")
                .setItems(options, (dialog, which) -> {
                    if (which == decks.size()) {
                        deckCountBeforeCreate = decks.size();
                        createDeckLauncher.launch(new Intent(this, ThuVienTaoBoTheMoi.class));
                    } else if (which >= 0 && which < decks.size()) {
                        setSelectedDeck(decks.get(which), true);
                    }
                })
                .setNegativeButton(R.string.cancel, null)
                .show();
    }

    private void saveSelectedWords() {
        if (selectedDeck == null) {
            showDeckPicker();
            return;
        }

        List<DetectedObject> toSave = new ArrayList<>();
        for (int i = 0; i < objects.size(); i++) {
            if (Boolean.TRUE.equals(selectedFlags.get(i))) {
                toSave.add(objects.get(i));
            }
        }
        if (toSave.isEmpty()) return;

        ArrayList<String> savedWordNames = new ArrayList<>();
        int failedCount = 0;

        for (DetectedObject item : toSave) {
            SavedWord card = new SavedWord(item.word);
            card.deckId = selectedDeck.id;
            card.phonetic = item.phonetic;
            card.meaningVi = item.meaningVi;
            card.definitionEn = item.definitionEn;
            card.exampleEn = item.exampleEn;
            card.sentence = item.exampleEn;

            final boolean[] ok = {false};
            cardRepository.save(card, new CardRepository.Callback() {
                @Override
                public void onSaved(SavedWord stored) {
                    ok[0] = true;
                }

                @Override
                public void onError(Exception error) {
                    logLifecycle("Failed to save object card: " + error.getMessage());
                }
            });
            if (ok[0]) {
                savedWordNames.add(item.word);
            } else {
                failedCount++;
            }
        }

        if (savedWordNames.isEmpty()) {
            Toast.makeText(this, R.string.save_failed, Toast.LENGTH_SHORT).show();
            return;
        }

        refreshSavedStates(false);
        if (failedCount > 0) {
            Toast.makeText(this, "Đã lưu " + savedWordNames.size() + " từ, lỗi "
                    + failedCount + " từ.", Toast.LENGTH_SHORT).show();
        }

        Intent intent = new Intent(this, NhanDienDoVatDaLuuThanhCong.class);
        intent.putStringArrayListExtra(NhanDienDoVatDaLuuThanhCong.EXTRA_SAVED_WORDS,
                savedWordNames);
        intent.putExtra(NhanDienDoVatDaLuuThanhCong.EXTRA_DECK_NAME, selectedDeck.name);
        startActivity(intent);
    }

    // ---------------------------------------------------------------- status & helpers

    private void updateModePill(boolean onDevice) {
        modeIcon.setImageResource(R.drawable.figma_f53eoxyl);
        modeIcon.clearColorFilter();
        if (onDevice) {
            modePill.setBackgroundResource(R.drawable.cr100be8f0df);
            modeText.setText("Trên thiết bị");
            modeText.setTextColor(COLOR_PRIMARY);
        } else {
            modePill.setBackgroundResource(R.drawable.cr100be8f0df);
            modeText.setText("AI trực tuyến");
            modeText.setTextColor(COLOR_PRIMARY);
        }
    }

    private void showStatusBanner(String message, String actionLabel, Runnable action) {
        statusBanner.setVisibility(View.VISIBLE);
        statusText.setText(message);
        if (actionLabel != null && action != null) {
            statusAction.setVisibility(View.VISIBLE);
            statusAction.setText(actionLabel);
            statusAction.setOnClickListener(v -> action.run());
        } else {
            statusAction.setVisibility(View.GONE);
            statusAction.setOnClickListener(null);
        }
    }

    private void hideStatusBanner() {
        statusBanner.setVisibility(View.GONE);
        statusAction.setOnClickListener(null);
    }

    private void setLoading(boolean loading, String message) {
        busy = loading;
        loadingOverlay.setVisibility(loading ? View.VISIBLE : View.GONE);
        if (loading && message != null) {
            loadingText.setText(message);
        }
        updateSaveControls();
    }

    private void clearResultsUi() {
        objects.clear();
        selectedFlags.clear();
        savedFlags.clear();
        rowHolders.clear();
        chipHolders.clear();
        listContainer.removeAllViews();
        overlayContainer.removeAllViews();
        bottomChipsContainer.removeAllViews();
        bottomChipsScroll.setVisibility(View.GONE);
        emptyStateView.setVisibility(View.GONE);
        updateSaveControls();
    }

    private void showEmptyState(String message, boolean showRetry) {
        clearResultsUi();
        emptyStateView.setVisibility(View.VISIBLE);
        emptyTextView.setText(message);
        retryButton.setVisibility(showRetry ? View.VISIBLE : View.GONE);
    }

    private void deleteScanCache() {
        if (imageLocation == null) return;
        String path = imageLocation.startsWith("file:")
                ? imageLocation.substring("file:".length())
                : imageLocation;
        File file = new File(path);
        File parent = file.getParentFile();
        if (file.getName().startsWith("scan_") && file.getName().endsWith(".jpg")
                && parent != null && parent.equals(getCacheDir()) && file.exists()) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }
}
