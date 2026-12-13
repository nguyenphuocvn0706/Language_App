package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.CropRectMath;
import com.example.language_app.utils.ScanCropView;
import com.example.language_app.utils.ScanImage;

import java.io.File;
import java.io.FileOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Màn hình cắt &amp; điều chỉnh ảnh trước khi quét văn bản hoặc nhận diện đồ vật.
 *
 * <p>Hỗ trợ cả ảnh vừa chụp từ camera lẫn ảnh chọn từ thư viện: người dùng có thể kéo 4 góc/4
 * cạnh, di chuyển khung, chụm 2 ngón phóng/thu, xoay 90°, hoặc chọn nhanh Toàn ảnh / 1:1 / 4:3.
 * Khi xác nhận, vùng đã cắt được lưu thành ảnh tạm trong cache và chuyển tiếp sang
 * {@link VanBanVaBanDich} hoặc {@link NhanDienDoVat}.
 */
public class CropImageActivity extends BaseActivity {

    private static final int CROPPED_JPEG_QUALITY = 92;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();

    private ScanCropView cropView;
    private View loadingOverlay;
    private TextView loadingText;
    private View confirmButton;
    private View rotateButton;

    private String imageLocation;
    private String imageSource;
    private String sourceLang;
    private ScanImage.Crop viewfinderCrop;
    private boolean mirrored;
    private boolean objectMode;

    private Bitmap currentBitmap;
    private boolean busy;
    private boolean forwarded;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_crop_image);
    }

    @Override
    protected void setupUI() {
        cropView = findViewById(R.id.scan_crop_view);
        loadingOverlay = findViewById(R.id.crop_loading);
        loadingText = findViewById(R.id.crop_loading_text);
        confirmButton = findViewById(R.id.crop_confirm);
        rotateButton = findViewById(R.id.crop_rotate);

        readExtras();
        bindTexts();
        bindActions();

        if (imageLocation == null || imageLocation.isEmpty()) {
            Toast.makeText(this, "Không có ảnh để cắt", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }
        loadImage();
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        if (currentBitmap != null && !currentBitmap.isRecycled()) {
            cropView.setImage(null, null);
            currentBitmap.recycle();
            currentBitmap = null;
        }
        // Dọn ảnh chụp gốc tạm nếu người dùng huỷ hoặc đã chuyển tiếp ảnh đã cắt.
        if (isFinishing() && (forwarded || NhanDienVanBan.SOURCE_CAMERA.equals(imageSource))) {
            deleteRawCameraCache();
        }
        super.onDestroy();
    }

    private void readExtras() {
        Intent intent = getIntent();
        if (intent == null) return;
        imageLocation = intent.getStringExtra(NhanDienVanBan.EXTRA_IMAGE);
        imageSource = intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE);
        if (imageSource == null) imageSource = NhanDienVanBan.SOURCE_CAMERA;
        sourceLang = intent.getStringExtra(NhanDienVanBan.EXTRA_SOURCE_LANG);
        mirrored = intent.getBooleanExtra(NhanDienVanBan.EXTRA_MIRRORED, false);
        objectMode = intent.getBooleanExtra(NhanDienVanBan.EXTRA_OBJECT_MODE, false);

        float[] bounds = intent.getFloatArrayExtra(NhanDienVanBan.EXTRA_CROP);
        if (bounds != null && bounds.length == 6) {
            // Ảnh đã được lật ngang sẵn khi decodeForCrop nếu mirrored == true,
            // nên truyền mirrored = false khi đổi vùng khung ngắm sang toạ độ ảnh.
            viewfinderCrop = new ScanImage.Crop(
                    bounds[0], bounds[1], bounds[2], bounds[3], bounds[4], bounds[5], false);
        }
    }

    private void bindTexts() {
        TextView subtitle = findViewById(R.id.crop_subtitle);
        TextView confirm = findViewById(R.id.crop_confirm);
        TextView cancel = findViewById(R.id.crop_cancel);

        subtitle.setText(objectMode
                ? "Kéo góc hoặc cạnh để chọn vùng đồ vật cần nhận diện"
                : "Kéo góc hoặc cạnh để chọn vùng văn bản cần quét");
        confirm.setText(objectMode ? "Nhận diện đồ vật" : "Quét văn bản");
        cancel.setText(NhanDienVanBan.SOURCE_CAMERA.equals(imageSource)
                ? "Chụp lại" : "Chọn ảnh khác");
    }

    private void bindActions() {
        findViewById(R.id.crop_back).setOnClickListener(v -> finish());
        findViewById(R.id.crop_cancel).setOnClickListener(v -> finish());
        confirmButton.setOnClickListener(v -> confirmCrop());
        rotateButton.setOnClickListener(v -> rotate90());
        findViewById(R.id.crop_full).setOnClickListener(v -> {
            if (!busy && currentBitmap != null) cropView.resetToFull();
        });
        findViewById(R.id.crop_ratio_1_1).setOnClickListener(v -> {
            if (!busy && currentBitmap != null) cropView.applyAspectRatio(1f);
        });
        findViewById(R.id.crop_ratio_4_3).setOnClickListener(v -> {
            if (!busy && currentBitmap != null) cropView.applyAspectRatio(4f / 3f);
        });
    }

    private void loadImage() {
        setBusy(true, "Đang mở ảnh…");
        final String location = imageLocation;
        final boolean flip = mirrored;
        final ScanImage.Crop initialViewfinder = viewfinderCrop;

        executor.execute(() -> {
            Bitmap loaded = null;
            try {
                loaded = ScanImage.decodeForCrop(this, location, flip);
                if (NhanDienVanBan.SOURCE_CAMERA.equals(imageSource)) {
                    if (initialViewfinder == null) throw new IllegalArgumentException("Thiếu khung ngắm");
                    int[] bounds = ScanImage.cropBounds(
                            loaded.getWidth(), loaded.getHeight(), initialViewfinder);
                    if (bounds == null) throw new IllegalArgumentException("Khung ngắm không hợp lệ");
                    Bitmap framed = Bitmap.createBitmap(loaded, bounds[0], bounds[1],
                            bounds[2] - bounds[0], bounds[3] - bounds[1]);
                    if (framed != loaded) loaded.recycle();
                    loaded = framed;
                }
            } catch (Exception error) {
                if (loaded != null && !loaded.isRecycled()) loaded.recycle();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false, "");
                    Toast.makeText(this, "Không đọc được ảnh này", Toast.LENGTH_SHORT).show();
                    finish();
                });
                return;
            }

            final Bitmap decoded = loaded;
            CropRectMath.Rect initialRect = NhanDienVanBan.SOURCE_CAMERA.equals(imageSource)
                    ? CropRectMath.fullRect() : CropRectMath.defaultGalleryRect();

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    decoded.recycle();
                    return;
                }
                currentBitmap = decoded;
                cropView.setImage(currentBitmap, initialRect);
                setBusy(false, "");
            });
        });
    }

    private void rotate90() {
        if (busy || currentBitmap == null || currentBitmap.isRecycled()) return;
        setBusy(true, "Đang xoay ảnh…");
        final Bitmap source = currentBitmap;
        final CropRectMath.Rect prevRect = cropView.getCropRect();

        executor.execute(() -> {
            Bitmap rotated;
            try {
                rotated = ScanImage.rotate90(source);
            } catch (Exception error) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false, "");
                    Toast.makeText(this, "Không xoay được ảnh", Toast.LENGTH_SHORT).show();
                });
                return;
            }
            CropRectMath.Rect nextRect = CropRectMath.rotate90Clockwise(prevRect);

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    if (rotated != source && !rotated.isRecycled()) rotated.recycle();
                    return;
                }
                currentBitmap = rotated;
                cropView.setImage(currentBitmap, nextRect);
                if (source != rotated && !source.isRecycled()) {
                    source.recycle();
                }
                setBusy(false, "");
            });
        });
    }

    private void confirmCrop() {
        if (busy || currentBitmap == null || currentBitmap.isRecycled()) return;
        setBusy(true, "Đang cắt ảnh…");

        final Bitmap source = currentBitmap;
        final CropRectMath.Rect rect = cropView.getCropRect();

        executor.execute(() -> {
            File output = new File(getCacheDir(), "scan_crop_" + System.currentTimeMillis() + ".jpg");
            Bitmap cropped = null;
            try {
                cropped = ScanImage.cropNormalized(source, rect);
                try (FileOutputStream stream = new FileOutputStream(output)) {
                    cropped.compress(Bitmap.CompressFormat.JPEG, CROPPED_JPEG_QUALITY, stream);
                }
            } catch (Exception error) {
                //noinspection ResultOfMethodCallIgnored
                output.delete();
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    setBusy(false, "");
                    Toast.makeText(this, "Không cắt được ảnh. Hãy thử lại.",
                            Toast.LENGTH_SHORT).show();
                });
                return;
            } finally {
                if (cropped != null && cropped != source && !cropped.isRecycled()) {
                    cropped.recycle();
                }
            }

            runOnUiThread(() -> {
                if (isFinishing() || isDestroyed()) {
                    //noinspection ResultOfMethodCallIgnored
                    output.delete();
                    return;
                }
                forwarded = true;
                Class<?> target = objectMode ? NhanDienDoVat.class : VanBanVaBanDich.class;
                Intent next = new Intent(this, target);
                next.putExtra(NhanDienVanBan.EXTRA_IMAGE, output.getAbsolutePath());
                next.putExtra(NhanDienVanBan.EXTRA_SOURCE, imageSource);
                if (sourceLang != null && !sourceLang.isEmpty()) {
                    next.putExtra(NhanDienVanBan.EXTRA_SOURCE_LANG, sourceLang);
                }
                startActivity(next);
                finish();
            });
        });
    }

    private void setBusy(boolean isBusy, String message) {
        busy = isBusy;
        loadingOverlay.setVisibility(isBusy ? View.VISIBLE : View.GONE);
        if (isBusy && message != null) {
            loadingText.setText(message);
        }
        confirmButton.setEnabled(!isBusy);
        confirmButton.setAlpha(isBusy ? 0.5f : 1f);
        rotateButton.setEnabled(!isBusy);
    }

    private void deleteRawCameraCache() {
        if (imageLocation == null) return;
        File file = new File(imageLocation);
        File cacheDir = getCacheDir();
        if (file.exists() && file.getName().startsWith("scan_")
                && file.getParentFile() != null && file.getParentFile().equals(cacheDir)) {
            //noinspection ResultOfMethodCallIgnored
            file.delete();
        }
    }
}
