package com.example.language_app.screens;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.Preview;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;

import com.example.language_app.AppDialog;
import com.example.language_app.HomeActivity;
import com.example.language_app.ProfileActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ButtonManagerUtil;
import com.example.language_app.utils.ScreenNavigator;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.common.util.concurrent.ListenableFuture;

import java.io.File;
import java.util.HashMap;
import java.util.Map;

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

    public static final String SOURCE_CAMERA = "camera";
    public static final String SOURCE_GALLERY = "gallery";
    public static final String SOURCE_TYPED = "typed";

    private PreviewView previewView;
    private View shutter;
    private ImageView flashButton;
    private ImageCapture imageCapture;
    private Camera camera;
    private ProcessCameraProvider cameraProvider;
    private boolean frontCamera;
    private boolean torchOn;
    private boolean cameraStarting;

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
        setContentView(R.layout.activity_nhan_dien_van_ban);
    }

    @Override
    protected void setupUI() {
        previewView = findViewById(R.id.scan_preview);
        shutter = findViewById(R.id.rlt13qlg8ijj);
        flashButton = findViewById(R.id.r8d2zphbmx4a);
        // Ảnh Figma chỉ lộ ra khi chưa có camera (chưa cấp quyền hoặc máy lỗi camera).
        previewView.setBackgroundResource(R.drawable.figma_rrzea7zk);

        setupAllButtons();

        if (hasCameraPermission()) {
            startCamera();
        } else {
            requestCameraPermission();
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (previewView != null && hasCameraPermission() && cameraProvider == null) {
            startCamera();
        }
    }

    private void setupAllButtons() {
        Map<Integer, Runnable> buttonConfigs = new HashMap<>();

        // Tab "Văn bản" đang active.
        buttonConfigs.put(R.id.r2ocp1ydpjfq, () -> onButtonPressed("Text tab"));

        // Figma: Tag "Đồ vật" -> Nhận diện đồ vật.
        buttonConfigs.put(R.id.r8zn9a6mdetq, () -> {
            logLifecycle("Switching to object recognition");
            ScreenNavigator.open(this, NhanDienDoVat.class);
        });

        // Chụp ảnh -> màn kết quả OCR + dịch.
        buttonConfigs.put(R.id.rlt13qlg8ijj, this::capture);

        // "Thư viện": chọn ảnh có sẵn, dùng chung pipeline.
        buttonConfigs.put(R.id.rks5zgjpq30j, this::openGallery);

        // Đèn flash và đổi camera trước/sau.
        buttonConfigs.put(R.id.r8d2zphbmx4a, this::toggleTorch);
        buttonConfigs.put(R.id.rk1xczzvt7q9, this::switchCamera);

        // Các điều khiển chưa có đích trong Figma.
        // "Nhập văn bản": dịch đoạn văn gõ tay, dùng chung màn kết quả.
        buttonConfigs.put(R.id.rd3y1m9ba0j, this::enterText);
        buttonConfigs.put(R.id.reiprl6ys58i, () -> onButtonPressed("Help"));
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
                Toast.makeText(this, "Không mở được camera", Toast.LENGTH_SHORT).show();
                return;
            }
            bindCamera();
        }, ContextCompat.getMainExecutor(this));
    }

    private void bindCamera() {
        if (cameraProvider == null) return;
        try {
            Preview preview = new Preview.Builder().build();
            preview.setSurfaceProvider(previewView.getSurfaceProvider());

            imageCapture = new ImageCapture.Builder()
                    .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                    .build();

            CameraSelector selector = frontCamera
                    ? CameraSelector.DEFAULT_FRONT_CAMERA
                    : CameraSelector.DEFAULT_BACK_CAMERA;

            cameraProvider.unbindAll();
            camera = cameraProvider.bindToLifecycle(this, selector, preview, imageCapture);
            torchOn = false;
            updateTorchIcon();
            previewView.post(this::updateCaptureRotation);
            logLifecycle("Camera started (" + (frontCamera ? "front" : "back") + ")");
        } catch (Exception error) {
            logLifecycle("Cannot bind camera: " + error.getMessage());
            Toast.makeText(this, "Không mở được camera", Toast.LENGTH_SHORT).show();
        }
    }

    private void updateCaptureRotation() {
        if (imageCapture == null || previewView.getDisplay() == null) return;
        imageCapture.setTargetRotation(previewView.getDisplay().getRotation());
    }

    private void toggleTorch() {
        if (camera == null || imageCapture == null) {
            Toast.makeText(this, "Camera chưa sẵn sàng", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!camera.getCameraInfo().hasFlashUnit()) {
            Toast.makeText(this, "Thiết bị này không có đèn flash", Toast.LENGTH_SHORT).show();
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
            Toast.makeText(this, "Camera chưa sẵn sàng", Toast.LENGTH_SHORT).show();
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

        shutter.setEnabled(false);
        imageCapture.takePicture(options, ContextCompat.getMainExecutor(this),
                new ImageCapture.OnImageSavedCallback() {
                    @Override
                    public void onImageSaved(@NonNull ImageCapture.OutputFileResults results) {
                        shutter.setEnabled(true);
                        openResult(file.getAbsolutePath(), SOURCE_CAMERA);
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException error) {
                        shutter.setEnabled(true);
                        logLifecycle("Capture failed: " + error.getMessage());
                        AppDialog.message(NhanDienVanBan.this, "Không chụp được ảnh",
                                "Hãy thử lại, hoặc chọn ảnh có sẵn từ thư viện.");
                    }
                });
    }

    private void openGallery() {
        galleryLauncher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }

    private void openResult(String location, String source) {
        if (location == null || location.isEmpty()) return;
        Intent intent = new Intent(this, VanBanVaBanDich.class);
        intent.putExtra(EXTRA_IMAGE, location);
        intent.putExtra(EXTRA_SOURCE, source);
        startActivity(intent);
    }

    /**
     * Mở hộp thoại để dán/gõ văn bản. Nội dung được đưa sang màn kết quả với chế độ
     * văn bản gõ tay, nên vẫn dịch, chạm từ và lưu thẻ như luồng OCR.
     */
    private void enterText() {
        View content = getLayoutInflater().inflate(R.layout.dialog_typed_text, null);
        TextInputEditText input = content.findViewById(R.id.typedText);

        AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.typed_text_title)
                .setView(content)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.translate, null)
                .create();

        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(view -> {
                String text = input.getText() == null ? "" : input.getText().toString().trim();
                if (text.isEmpty()) {
                    input.setError(getString(R.string.typed_text_empty));
                    input.requestFocus();
                    return;
                }
                dialog.dismiss();
                openTypedResult(text);
            });
            input.requestFocus();
            if (dialog.getWindow() != null) {
                dialog.getWindow().setSoftInputMode(
                        WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_VISIBLE);
            }
        });

        dialog.show();
    }

    private void openTypedResult(String text) {
        Intent intent = new Intent(this, VanBanVaBanDich.class);
        intent.putExtra(VanBanVaBanDich.EXTRA_TYPED_TEXT, text);
        intent.putExtra(EXTRA_SOURCE, SOURCE_TYPED);
        startActivity(intent);
    }

    private void onButtonPressed(String buttonName) {
        logLifecycle(buttonName + " pressed");
    }
}
