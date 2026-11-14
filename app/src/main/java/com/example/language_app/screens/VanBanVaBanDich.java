package com.example.language_app.screens;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.AppDialog;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ScanImage;
import com.example.language_app.utils.ScreenNavigator;
import com.example.language_app.utils.TextScanner;
import com.example.language_app.utils.TranslationHelper;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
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
 *
 * <p>Ba thẻ từ gợi ý và nút "Lưu vào lịch sử" vẫn giữ nguyên hành vi tạm thời của giai đoạn 1.
 */
public class VanBanVaBanDich extends BaseActivity {

    /** Chặn trường hợp OCR không bao giờ trả về (driver NNAPI lỗi trên một số máy/emulator). */
    private static final long OCR_TIMEOUT_MS = 30_000L;

    private final ExecutorService imageExecutor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private Runnable ocrTimeout;
    private TextView sourceView;
    private TextView translationView;
    private TextScanner scanner;
    private TranslationHelper translationHelper;
    private String imageLocation;
    private String imageSource;
    private boolean processing;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_van_ban_va_ban_dich);
    }

    @Override
    protected void setupUI() {
        sourceView = findViewById(R.id.r5pix3wgtto);
        translationView = findViewById(R.id.rzaik44bcrk);
        ocrTimeout = this::onOcrTimeout;

        readImage();
        setupAllButtons();
        showTimestamp();

        if (imageLocation == null) {
            sourceView.setText("Chưa có ảnh để nhận diện");
            translationView.setText("Hãy quay lại màn quét và chọn một ảnh.");
            return;
        }
        recognise();
    }

    @Override
    protected void onDestroy() {
        mainHandler.removeCallbacks(ocrTimeout);
        if (scanner != null) scanner.close();
        if (translationHelper != null) translationHelper.close();
        imageExecutor.shutdownNow();
        super.onDestroy();
    }

    private void readImage() {
        Intent intent = getIntent();
        imageLocation = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_IMAGE);
        imageSource = intent == null ? null : intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE);
        if (imageSource == null) imageSource = NhanDienVanBan.SOURCE_CAMERA;
    }

    private void showTimestamp() {
        TextView subtitle = findViewById(R.id.rhzn5hvj7xc);
        String time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        String origin = NhanDienVanBan.SOURCE_GALLERY.equals(imageSource)
                ? "Ảnh từ thư viện"
                : "Ảnh từ máy ảnh";
        subtitle.setText(origin + " · Hôm nay, " + time);
    }

    /** Đọc ảnh trên luồng nền (ảnh máy ảnh có thể rất lớn), rồi chạy OCR. */
    private void recognise() {
        if (processing) return;
        processing = true;
        sourceView.setText("Đang nhận diện văn bản…");
        translationView.setText("Đang chờ kết quả nhận diện");
        mainHandler.postDelayed(ocrTimeout, OCR_TIMEOUT_MS);

        String location = imageLocation;
        imageExecutor.execute(() -> {
            Bitmap bitmap;
            try {
                bitmap = ScanImage.decode(this, location);
            } catch (Exception error) {
                runOnUiThread(() -> onImageError(error));
                return;
            }
            runOnUiThread(() -> runOcr(bitmap));
        });
    }

    private void runOcr(Bitmap bitmap) {
        if (isFinishing() || isDestroyed()) {
            bitmap.recycle();
            return;
        }
        if (scanner == null) scanner = new TextScanner();

        scanner.scan(bitmap, new TextScanner.Callback() {
            @Override
            public void onSuccess(String text) {
                mainHandler.removeCallbacks(ocrTimeout);
                bitmap.recycle();
                processing = false;
                String cleaned = text == null ? "" : text.trim();
                if (cleaned.isEmpty()) {
                    sourceView.setText("Không tìm thấy văn bản trong ảnh");
                    translationView.setText("Hãy chụp lại với ánh sáng tốt hơn.");
                    askRetry();
                    return;
                }
                sourceView.setText(cleaned);
                translate(cleaned);
            }

            @Override
            public void onError(Exception error) {
                mainHandler.removeCallbacks(ocrTimeout);
                bitmap.recycle();
                processing = false;
                logLifecycle("OCR failed: " + error.getMessage());
                sourceView.setText("Không nhận diện được văn bản");
                translationView.setText("Hãy thử lại với ảnh rõ hơn.");
                askRetry();
            }
        });
    }

    private void translate(String text) {
        translationView.setText("Đang dịch sang tiếng Việt…");
        if (translationHelper == null) translationHelper = new TranslationHelper(this);

        // ML Kit dịch tốt nhất với đoạn văn liền mạch, nên gộp các dòng lại.
        String paragraph = text.replaceAll("\\s+", " ").trim();
        translationHelper.translate(paragraph, new TranslationHelper.Callback() {
            @Override
            public void onDownloadingModel() {
                translationView.setText("Đang tải gói dịch Anh → Việt…");
            }

            @Override
            public void onSuccess(String translated) {
                translationView.setText(translated);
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
        });
    }

    /** Gọi khi ML Kit không trả kết quả trong {@link #OCR_TIMEOUT_MS} (driver NNAPI lỗi). */
    private void onOcrTimeout() {
        if (!processing) return;
        processing = false;
        sourceView.setText("Nhận diện quá lâu");
        translationView.setText("Máy chưa trả về kết quả. Hãy thử lại.");
        askRetry();
    }

    private void onImageError(Exception error) {        mainHandler.removeCallbacks(ocrTimeout);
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

        // Figma: Word initial -> Chi tiết từ vựng.
        buttonConfigs.put(R.id.rz397oudk83, () -> openVocabularyDetail("curiosity"));
        buttonConfigs.put(R.id.rdsavihv821m, () -> openVocabularyDetail("adventure"));
        buttonConfigs.put(R.id.rfhk0ik622vh, () -> openVocabularyDetail("notice"));

        // Sao chép bản dịch đang hiển thị.
        buttonConfigs.put(R.id.r6djr8dmoc2u, this::copyTranslation);

        // Figma chưa định nghĩa đích cho các điều khiển này.
        buttonConfigs.put(R.id.r7l0ym6m9s6y, () -> onButtonPressed("More options"));
        buttonConfigs.put(R.id.rd0qh0r94q1j, () -> onButtonPressed("Edit source text"));
        buttonConfigs.put(R.id.rlqtufh9uf6, () -> onButtonPressed("Listen to curiosity"));
        buttonConfigs.put(R.id.r2wa0pwtowlx, () -> onButtonPressed("Save adventure"));
        buttonConfigs.put(R.id.rhhh905pc6z, () -> onButtonPressed("Listen to notice"));
        buttonConfigs.put(R.id.rgg7tntxd1d9, () -> {
            Toast.makeText(this, "Đã lưu đoạn văn vào lịch sử", Toast.LENGTH_SHORT).show();
            onButtonPressed("Save text to history");
        });

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    private void copyTranslation() {
        CharSequence text = translationView.getText();
        if (text == null || text.length() == 0) return;
        ClipboardManager clipboard =
                (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard == null) return;
        clipboard.setPrimaryClip(ClipData.newPlainText("Bản dịch", text));
        Toast.makeText(this, "Đã sao chép bản dịch", Toast.LENGTH_SHORT).show();
    }

    private void openVocabularyDetail(String word) {
        logLifecycle("Opening vocabulary detail for " + word);
        ScreenNavigator.open(this, ChiTietTuVung.class);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
