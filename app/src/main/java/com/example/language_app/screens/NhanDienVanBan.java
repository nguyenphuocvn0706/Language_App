package com.example.language_app.screens;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.Preview;
import androidx.camera.core.UseCaseGroup;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.language_app.AppDialog;
import com.example.language_app.AppNotice;
import com.example.language_app.HomeActivity;
import com.example.language_app.LanguagePackStore;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ScreenNavigator;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateRemoteModel;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Nhận Diện Văn Bản (Text Recognition) Activity.
 *
 * <p>Màn quét văn bản theo flow Figma, nay dùng camera thật:
 * <ul>
 *     <li>CameraX hiển thị preview trực tiếp trong khung ngắm của Figma.</li>
 *     <li>Nút chụp lưu ảnh vào cache rồi mở màn Văn bản và bản dịch để OCR + dịch.</li>
 *     <li>Nút "Thư viện" chọn ảnh có sẵn và đi qua cùng pipeline.</li>
 *     <li>Đèn flash và đổi camera trước/sau dùng được khi camera đã sẵn sàng.</li>
 * </ul>
 *
 * <p>Nếu người dùng từ chối quyền camera, màn hình vẫn dùng được thư viện ảnh.
 */
public class NhanDienVanBan extends BaseActivity {

    /** Đường dẫn tệp hoặc URI ảnh cần nhận diện. */
    public static final String EXTRA_IMAGE = "com.example.language_app.extra.IMAGE";
    /** Nguồn ảnh: {@link #SOURCE_CAMERA} hoặc {@link #SOURCE_GALLERY}. */
    public static final String EXTRA_SOURCE = "com.example.language_app.extra.SOURCE";
    /**
     * Vùng khung ngắm cần cắt, dạng {@code float[6]}: left, top, right, bottom (pixel so với
     * preview) và chiều rộng, chiều cao preview. Chỉ có khi ảnh chụp từ camera.
     */
    public static final String EXTRA_CROP = "com.example.language_app.extra.CROP";
    /** Ảnh chụp từ camera trước bị lật ngang so với preview. */
    public static final String EXTRA_MIRRORED = "com.example.language_app.extra.MIRRORED";

    public static final String SOURCE_CAMERA = "camera";
    public static final String SOURCE_GALLERY = "gallery";
    public static final String SOURCE_TYPED = "typed";
    public static final String EXTRA_OBJECT_MODE = "com.example.language_app.extra.OBJECT_MODE";
    public static final String EXTRA_SOURCE_LANG = "com.example.language_app.extra.SOURCE_LANG";
    private static final String STATE_OBJECT_MODE = "com.example.language_app.state.OBJECT_MODE";

    private static final int COLOR_TAB_ACTIVE = Color.parseColor("#347454");
    private static final int COLOR_TAB_INACTIVE = Color.parseColor("#758078");

    /** Ảnh quét cũ hơn mốc này được coi là rác (ứng dụng từng bị kill giữa chừng). */
    private static final long STALE_SCAN_MS = TimeUnit.HOURS.toMillis(1);

    private PreviewView previewView;
    private View viewfinder;
    private View shutter;
    private ImageView flashButton;
    private ImageCapture imageCapture;
    private Camera camera;
    private ProcessCameraProvider cameraProvider;
    private boolean frontCamera;
    private boolean torchOn;
    private boolean cameraStarting;
    private boolean objectMode;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    onPermissionDenied();
                }
            });

    private final ActivityResultLauncher<PickVisualMediaRequest> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) openResult(uri.toString(), SOURCE_GALLERY);
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            objectMode = savedInstanceState.getBoolean(STATE_OBJECT_MODE, false);
        } else if (getIntent() != null) {
            objectMode = getIntent().getBooleanExtra(EXTRA_OBJECT_MODE, false);
        }
        setContentView(R.layout.activity_nhan_dien_van_ban);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putBoolean(STATE_OBJECT_MODE, objectMode);
    }

    @Override
    protected void setupUI() {
        previewView = findViewById(R.id.scan_preview);
        viewfinder = findViewById(R.id.rkwy18749f7e);
        shutter = findViewById(R.id.rlt13qlg8ijj);
        flashButton = findViewById(R.id.r8d2zphbmx4a);
        // Ảnh Figma chỉ lộ ra khi chưa có camera (chưa cấp quyền hoặc máy lỗi camera).
        previewView.setBackgroundResource(R.drawable.figma_rrzea7zk);

        // Clickable để preview nhận trọn cử chỉ chạm; trả false để ScrollView vẫn cuộn được.
        previewView.setClickable(true);
        previewView.setOnTouchListener((view, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_UP) {
                focusAt(event.getX(), event.getY());
            }
            return false;
        });

        deleteStaleScanFiles();
        setupAllButtons();
        applyScanModeUi();
        bindLanguageCard();

        if (hasCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        bindLanguageCard();
        if (previewView != null && hasCameraPermission() && cameraProvider == null) {
            startCamera();
        }
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();

        // Chuyển đổi tại chỗ giữa chế độ "Văn bản" và "Đồ vật".
        buttonConfigs.put(R.id.r2ocp1ydpjfq, () -> setObjectMode(false));
        buttonConfigs.put(R.id.r8zn9a6mdetq, () -> setObjectMode(true));

        // Chụp ảnh -> màn kết quả OCR + dịch hoặc Nhận diện đồ vật.
        buttonConfigs.put(R.id.rlt13qlg8ijj, this::capture);

        // "Thư viện": chọn ảnh có sẵn, dùng chung pipeline.
        buttonConfigs.put(R.id.rks5zgjpq30j, this::openGallery);

        // Đèn flash và đổi camera trước/sau.
        buttonConfigs.put(R.id.r8d2zphbmx4a, this::toggleTorch);
        buttonConfigs.put(R.id.rk1xczzvt7q9, this::switchCamera);

        // "Nhập văn bản": dịch đoạn văn gõ tay, dùng chung màn kết quả (ẩn ở chế độ Đồ vật).
        buttonConfigs.put(R.id.rd3y1m9ba0j, this::enterText);
        buttonConfigs.put(R.id.rmgac1nr08ss, this::showSourceLanguagePicker);
        buttonConfigs.put(R.id.reiprl6ys58i, this::showHelp);
        buttonConfigs.put(R.id.rbwke3xdlq7w, () -> onButtonPressed("Alignment tip"));

        // Bottom navigation.
        buttonConfigs.put(R.id.rrav5yiyw8k,
                () -> ScreenNavigator.switchTab(this, HomeActivity.class));
        buttonConfigs.put(R.id.r8hbxdwoxrdk,
                () -> ScreenNavigator.switchTab(this, ThuVienBoThe.class));
        buttonConfigs.put(R.id.r90livg8tdo6, () -> onButtonPressed("Scan tab (current)"));
        buttonConfigs.put(R.id.r9mrr86ouds,
                () -> ScreenNavigator.switchTab(this, LichSuTraCuu.class));
        buttonConfigs.put(R.id.r7k3z8jzunxg,
                () -> ScreenNavigator.switchTab(this, ProfileActivity.class));

        ButtonManagerUtil.setupButtons(this, buttonConfigs);
    }

    // ---------------------------------------------------------------- camera

    private boolean hasCameraPermission() {
        return ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED;
    }

    private void requestCameraPermission() {
        if (shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)) {
            AppDialog.show(this, "Cần quyền camera",
                    "Ứng dụng dùng camera để chụp văn bản cần dịch. Bạn vẫn có thể chọn ảnh từ thư viện.",
                    "Cho phép", () -> permissionLauncher.launch(Manifest.permission.CAMERA),
                    "Thư viện", this::openGallery, false);
            return;
        }
        permissionLauncher.launch(Manifest.permission.CAMERA);
    }

    private void onPermissionDenied() {
        logLifecycle("Camera permission denied");
        AppDialog.show(this, "Chưa có quyền camera",
                "Bạn có thể bật quyền camera trong Cài đặt, hoặc chọn ảnh có sẵn từ thư viện.",
                "Thử lại", this::requestCameraPermission,
                "Thư viện", this::openGallery, false);
    }

    private void startCamera() {
        if (cameraStarting || cameraProvider != null) return;
        cameraStarting = true;
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            cameraStarting = false;
            try {
                cameraProvider = future.get();
            } catch (Exception error) {
                logLifecycle("Camera unavailable: " + error.getMessage());
                AppNotice.show(this, "Không mở được camera");
                return;
            }
            previewView.post(this::bindCamera);
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCamera() {
        if (cameraProvider == null) return;
        try {
            Preview preview = new Preview.Builder().build();
            preview.setSurfaceProvider(previewView.getSurfaceProvider());

            // Ưu tiên ảnh nét cho OCR thay vì chụp nhanh; văn bản nhỏ vẫn đọc được.
            imageCapture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                    .build();

            CameraSelector selector = frontCamera
                    ? CameraSelector.DEFAULT_FRONT_CAMERA
                    : CameraSelector.DEFAULT_BACK_CAMERA;

            UseCaseGroup.Builder useCases = new UseCaseGroup.Builder()
                    .addUseCase(preview)
                    .addUseCase(imageCapture);
            if (previewView.getViewPort() != null) {
                useCases.setViewPort(previewView.getViewPort());
            }
            cameraProvider.unbindAll();
            camera = cameraProvider.bindToLifecycle(this, selector, useCases.build());
            torchOn = false;
            updateTorchIcon();
            previewView.post(this::updateCaptureRotation);
            logLifecycle("Camera started (" + (frontCamera ? "front" : "back") + ")");
        } catch (Exception error) {
            logLifecycle("Cannot bind camera: " + error.getMessage());
                AppNotice.show(this, "Không mở được camera");
        }
    }

    private void updateCaptureRotation() {
        if (imageCapture == null || previewView.getDisplay() == null) return;
        imageCapture.setTargetRotation(previewView.getDisplay().getRotation());
    }

    /** Chạm vào preview để lấy nét và đo sáng đúng chỗ đặt văn bản. */
    private void focusAt(float x, float y) {
        if (camera == null) return;
        try {
            MeteringPoint point = previewView.getMeteringPointFactory().createPoint(x, y);
            camera.getCameraControl().startFocusAndMetering(
                    new FocusMeteringAction.Builder(
                            point,
                            FocusMeteringAction.FLAG_AF | FocusMeteringAction.FLAG_AE)
                            .setAutoCancelDuration(3, TimeUnit.SECONDS)
                            .build());
        } catch (Exception error) {
            logLifecycle("Focus failed: " + error.getMessage());
        }
    }

    private void toggleTorch() {
        if (camera == null || imageCapture == null) {
            AppNotice.show(this, "Camera chưa sẵn sàng");
            return;
        }
        if (!camera.getCameraInfo().hasFlashUnit()) {
            AppNotice.show(this, "Thiết bị này không có đèn flash");
            return;
        }
        torchOn = !torchOn;
        camera.getCameraControl().enableTorch(torchOn);
        updateTorchIcon();
    }

    private void updateTorchIcon() {
        if (flashButton == null) return;
        int color = torchOn ? Color.rgb(242, 184, 75) : Color.WHITE;
        flashButton.setColorFilter(color, PorterDuff.Mode.SRC_IN);
        flashButton.setContentDescription(torchOn ? "Tắt đèn flash" : "Bật đèn flash");
    }

    private void switchCamera() {
        if (cameraProvider == null) {
            AppNotice.show(this, "Camera chưa sẵn sàng");
            return;
        }
        frontCamera = !frontCamera;
        bindCamera();
    }

    // ---------------------------------------------------------------- capture

    private void capture() {
        if (imageCapture == null) {
            AppDialog.show(this, "Camera chưa sẵn sàng",
                    "Hãy cấp quyền camera để chụp trực tiếp, hoặc chọn ảnh có sẵn từ thư viện.",
                    "Cấp quyền", this::requestCameraPermission,
                    "Thư viện", this::openGallery, false);
            return;
        }

        File file = new File(getCacheDir(), "scan_" + System.currentTimeMillis() + ".jpg");
        ImageCapture.OutputFileOptions options =
                new ImageCapture.OutputFileOptions.Builder(file).build();

        // Đo khung ngắm ngay trước khi chụp: vị trí có thể đổi theo kích thước màn hình.
        float[] crop = viewfinderCrop();
        if (crop == null) {
            AppNotice.show(this, "Khung ngắm chưa sẵn sàng. Hãy thử lại.");
            return;
        }

        shutter.setEnabled(false);
        imageCapture.takePicture(options, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        shutter.setEnabled(true);
                        openResult(file.getAbsolutePath(), SOURCE_CAMERA, crop, frontCamera);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException error) {
                        shutter.setEnabled(true);
                        // Ảnh dở dang không dùng được, xoá luôn khỏi cache.
                        //noinspection ResultOfMethodCallIgnored
                        file.delete();
                        logLifecycle("Capture failed: " + error.getMessage());
                        AppDialog.message(NhanDienVanBan.this, "Không chụp được ảnh",
                                "Hãy thử lại, hoặc chọn ảnh có sẵn từ thư viện.");
                    }
                });
    }

    /**
     * Vị trí khung ngắm so với preview, kèm kích thước preview để màn kết quả quy đổi
     * sang toạ độ ảnh chụp. Trả {@code null} nếu chưa đo được.
     */
    private float[] viewfinderCrop() {
        if (previewView == null || viewfinder == null) return null;
        int previewWidth = previewView.getWidth();
        int previewHeight = previewView.getHeight();
        if (previewWidth <= 0 || previewHeight <= 0
                || viewfinder.getWidth() <= 0 || viewfinder.getHeight() <= 0) {
            return null;
        }

        int[] previewPosition = new int[2];
        int[] framePosition = new int[2];
        previewView.getLocationOnScreen(previewPosition);
        viewfinder.getLocationOnScreen(framePosition);

        float left = framePosition[0] - previewPosition[0];
        float top = framePosition[1] - previewPosition[1];
        return new float[]{
                left,
                top,
                left + viewfinder.getWidth(),
                top + viewfinder.getHeight(),
                previewWidth,
                previewHeight
        };
    }

    /** Xoá ảnh quét bị bỏ lại khi tiến trình trước bị kill giữa chừng. */
    private void deleteStaleScanFiles() {
        File[] files = getCacheDir().listFiles(
                (dir, name) -> name.startsWith("scan_") && name.endsWith(".jpg"));
        if (files == null) return;
        long cutoff = System.currentTimeMillis() - STALE_SCAN_MS;
        for (File file : files) {
            if (file.lastModified() < cutoff) {
                //noinspection ResultOfMethodCallIgnored
                file.delete();
            }
        }
    }

    private void openGallery() {
        galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void openResult(String location, String source) {
        openResult(location, source, null, false);
    }

    private void openResult(String location, String source, float[] crop, boolean mirrored) {
        if (location == null || location.isEmpty()) return;
        Intent intent = new Intent(this, CropImageActivity.class);
        intent.putExtra(EXTRA_IMAGE, location);
        intent.putExtra(EXTRA_SOURCE, source);
        intent.putExtra(EXTRA_OBJECT_MODE, objectMode);
        intent.putExtra(EXTRA_SOURCE_LANG, LanguagePackStore.selectedSourceLanguage(this));
        if (crop != null) {
            intent.putExtra(EXTRA_CROP, crop);
            intent.putExtra(EXTRA_MIRRORED, mirrored);
        }
        startActivity(intent);
    }

    private void bindLanguageCard() {
        String code = LanguagePackStore.selectedSourceLanguage(this);
        LanguagePackStore.Pack pack = LanguagePackStore.packFor(code);
        String name = pack != null ? pack.name : "Anh";
        TextView pairView = findViewById(R.id.rxkx6cegg4n);
        if (pairView != null) {
            pairView.setText("Tiếng " + name + " → Tiếng Việt");
        }
        TextView hintView = findViewById(R.id.rk44cf60co5h);
        ImageView statusIcon = findViewById(R.id.rn8qd3la08cr);
        if (hintView != null) {
            hintView.setText("Đang kiểm tra gói dịch…");
        }
        RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel.class)
                .addOnSuccessListener(models -> {
                    if (isFinishing() || isDestroyed()
                            || !code.equals(LanguagePackStore.selectedSourceLanguage(this))) return;
                    boolean sourceReady = false;
                    boolean targetReady = false;
                    if (models != null) {
                        for (TranslateRemoteModel model : models) {
                            if (code.equals(model.getLanguage())) sourceReady = true;
                            if (LanguagePackStore.TARGET.equals(model.getLanguage())) targetReady = true;
                        }
                    }
                    boolean ready = sourceReady && targetReady;
                    if (hintView != null) hintView.setText(ready
                            ? "Gói dịch đã tải · Dùng ngoại tuyến · Quản lý gói →"
                            : "Gói dịch chưa tải · Cần mạng để tải · Quản lý gói →");
                    if (statusIcon != null) {
                        statusIcon.setImageResource(
                                ready ? R.drawable.ic_check : R.drawable.ic_download_icon);
                        statusIcon.setContentDescription(ready ? "Gói dịch đã tải" : "Gói dịch chưa tải");
                    }
                })
                .addOnFailureListener(error -> {
                    if (isFinishing() || isDestroyed()
                            || !code.equals(LanguagePackStore.selectedSourceLanguage(this))) return;
                    if (hintView != null) hintView.setText(
                            "Chưa kiểm tra được gói dịch · Quản lý gói →");
                    if (statusIcon != null) statusIcon.setImageResource(R.drawable.ic_download_icon);
                });
    }

    private void showSourceLanguagePicker() {
        java.util.List<LanguagePackStore.Pack> packs = LanguagePackStore.load(this);
        String[] options = new String[packs.size() + 1];
        String selected = LanguagePackStore.selectedSourceLanguage(this);
        for (int i = 0; i < packs.size(); i++) {
            LanguagePackStore.Pack pack = packs.get(i);
            options[i] = (pack.code.equals(selected) ? "✓  " : "")
                    + "Tiếng " + pack.name + " → Tiếng Việt (" + pack.badge + ")";
        }
        options[packs.size()] = "Quản lý gói ngôn ngữ…";

        AppDialog.select(this, "Chọn ngôn ngữ nguồn", options, which -> {
            if (which == packs.size()) {
                ScreenNavigator.open(this, NgonNguVaDongBo.class);
            } else if (which >= 0 && which < packs.size()) {
                LanguagePackStore.setSelectedSourceLanguage(this, packs.get(which).code);
                bindLanguageCard();
            }
        });
    }

    private void setObjectMode(boolean enabled) {
        if (objectMode == enabled) return;
        objectMode = enabled;
        logLifecycle("Scan mode switched to: " + (objectMode ? "object" : "text"));
        applyScanModeUi();
    }

    private void applyScanModeUi() {
        View textTab = findViewById(R.id.r2ocp1ydpjfq);
        ImageView textTabIcon = findViewById(R.id.rhg1m4xi6mvt);
        TextView textTabLabel = findViewById(R.id.r9iss44kbzx);

        View objectTab = findViewById(R.id.r8zn9a6mdetq);
        ImageView objectTabIcon = findViewById(R.id.rlch4vxui0m8);
        TextView objectTabLabel = findViewById(R.id.ru4mv523man);

        if (textTab != null) {
            textTab.setBackgroundResource(objectMode
                    ? R.drawable.cr100bf0ebdd : R.drawable.cr100be8f0df);
        }
        if (textTabIcon != null) {
            textTabIcon.setColorFilter(objectMode ? COLOR_TAB_INACTIVE : COLOR_TAB_ACTIVE,
                    PorterDuff.Mode.SRC_IN);
        }
        if (textTabLabel != null) {
            textTabLabel.setTextColor(objectMode ? COLOR_TAB_INACTIVE : COLOR_TAB_ACTIVE);
        }

        if (objectTab != null) {
            objectTab.setBackgroundResource(objectMode
                    ? R.drawable.cr100be8f0df : R.drawable.cr100bf0ebdd);
        }
        if (objectTabIcon != null) {
            objectTabIcon.setColorFilter(objectMode ? COLOR_TAB_ACTIVE : COLOR_TAB_INACTIVE,
                    PorterDuff.Mode.SRC_IN);
        }
        if (objectTabLabel != null) {
            objectTabLabel.setTextColor(objectMode ? COLOR_TAB_ACTIVE : COLOR_TAB_INACTIVE);
        }

        TextView title = findViewById(R.id.rgosmzxxvuzi);
        if (title != null) {
            title.setText(objectMode ? "Quét đồ vật" : "Quét văn bản");
        }

        TextView alignmentHint = findViewById(R.id.rto9sxsu6bwa);
        if (alignmentHint != null) {
            alignmentHint.setText(objectMode
                    ? "Đặt đồ vật trong khung, giữ máy ổn định"
                    : "Đặt văn bản trong khung, giữ máy ổn định");
        }

        // Giữ INVISIBLE thay vì GONE để nút chụp ảnh ở giữa không bị lệch sang phải.
        View typedTextButton = findViewById(R.id.rd3y1m9ba0j);
        if (typedTextButton != null) {
            typedTextButton.setVisibility(objectMode ? View.INVISIBLE : View.VISIBLE);
            typedTextButton.setClickable(!objectMode);
            typedTextButton.setEnabled(!objectMode);
        }

        TextView privacyHint = findViewById(R.id.rwiapdrlk49i);
        if (privacyHint != null) {
            privacyHint.setText(objectMode
                    ? "Nhận diện bằng AI trực tuyến; tự chuyển sang trên thiết bị khi ngoại tuyến."
                    : "Ảnh được xử lý trên thiết bị của bạn.");
        }
    }

    private void showHelp() {
        String message = objectMode
                ? "Đặt đồ vật rõ nét trong khung rồi nhấn chụp, hoặc chọn ảnh từ thư viện. "
                + "Ứng dụng sẽ gắn nhãn tiếng Anh + tiếng Việt để bạn chọn lưu nhanh vào bộ thẻ."
                : "Đặt đoạn văn tiếng Anh trong khung rồi nhấn chụp, chọn ảnh từ thư viện, "
                + "hoặc gõ tay để dịch và chạm từng từ xem nghĩa.";
        AppDialog.message(this, objectMode ? "Hướng dẫn quét đồ vật" : "Hướng dẫn quét văn bản",
                message);
    }

    /**
     * Mở hộp thoại để dán/gõ văn bản. Nội dung được đưa sang màn kết quả với chế độ
     * văn bản gõ tay, nên vẫn dịch, chạm từ và lưu thẻ như luồng OCR.
     */
    private void enterText() {
        AppDialog.multiline(this, getString(R.string.typed_text_title),
                getString(R.string.typed_text_hint), 5000,
                getString(R.string.translate), this::openTypedResult);
    }

    private void openTypedResult(String text) {
        Intent intent = new Intent(this, VanBanVaBanDich.class);
        intent.putExtra(VanBanVaBanDich.EXTRA_TYPED_TEXT, text);
        intent.putExtra(EXTRA_SOURCE, SOURCE_TYPED);
        intent.putExtra(EXTRA_SOURCE_LANG, LanguagePackStore.selectedSourceLanguage(this));
        startActivity(intent);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
