package com.example.language_app;

import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.activity.OnBackPressedCallback;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;

import java.io.IOException;
import com.google.firebase.auth.FirebaseAuth;

public class AvatarActivity extends AppCompatActivity {
    private final ActivityResultLauncher<PickVisualMediaRequest> photoPicker =
            registerForActivityResult(new ActivityResultContracts.PickVisualMedia(), uri -> {
                if (uri != null) openCrop(uri);
            });

    private AvatarCropView cropView;
    private boolean cropping;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            startActivity(new Intent(this, LoginActivity.class));
            finish();
            return;
        }
        setContentView(R.layout.screen_avatar);

        cropView = findViewById(R.id.avatar_crop_view);
        SeekBar zoom = findViewById(R.id.avatar_zoom);
        zoom.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser) cropView.setZoom(1f + progress / 100f);
            }
            @Override public void onStartTrackingTouch(SeekBar bar) { }
            @Override public void onStopTrackingTouch(SeekBar bar) { }
        });
        cropView.setZoomListener(value -> zoom.setProgress(Math.round((value - 1f) * 100f)));

        findViewById(R.id.avatar_back).setOnClickListener(v -> goBack());
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() { goBack(); }
        });
        findViewById(R.id.avatar_change).setOnClickListener(v -> photoPicker.launch(
                new PickVisualMediaRequest.Builder()
                        .setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE)
                        .build()));
        findViewById(R.id.avatar_save).setOnClickListener(v -> saveAvatar());
        showViewer();
    }

    private void openCrop(Uri uri) {
        try {
            ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
            Bitmap image = ImageDecoder.decodeBitmap(source, (decoder, info, ignored) -> {
                int width = info.getSize().getWidth();
                int height = info.getSize().getHeight();
                float ratio = Math.min(1f, 2048f / Math.max(width, height));
                decoder.setTargetSize(Math.max(1, Math.round(width * ratio)),
                        Math.max(1, Math.round(height * ratio)));
                decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
            });
            cropView.setImage(image);
            ((SeekBar) findViewById(R.id.avatar_zoom)).setProgress(0);
            cropping = true;
            findViewById(R.id.avatar_viewer_area).setVisibility(View.GONE);
            findViewById(R.id.avatar_viewer_actions).setVisibility(View.GONE);
            findViewById(R.id.avatar_crop_area).setVisibility(View.VISIBLE);
            ((TextView) findViewById(R.id.avatar_title)).setText("Chỉnh ảnh đại diện");
        } catch (IOException | RuntimeException e) {
            AppDialog.message(this, "Không mở được ảnh", "Hãy chọn một ảnh khác.");
        }
    }

    private void saveAvatar() {
        Bitmap image = cropView.crop();
        if (image == null) {
            AppDialog.message(this, "Chưa có ảnh", "Hãy chọn ảnh đại diện trước khi lưu.");
            return;
        }
        try {
            AvatarStore.save(this, image);
            showViewer();
            AppDialog.message(this, "Đã đổi ảnh đại diện", "Ảnh mới đã được lưu trên thiết bị.");
        } catch (IOException e) {
            AppDialog.message(this, "Không lưu được ảnh", "Hãy thử lại.");
        } finally {
            image.recycle();
        }
    }

    private void showViewer() {
        cropping = false;
        findViewById(R.id.avatar_crop_area).setVisibility(View.GONE);
        findViewById(R.id.avatar_viewer_area).setVisibility(View.VISIBLE);
        findViewById(R.id.avatar_viewer_actions).setVisibility(View.VISIBLE);
        ((TextView) findViewById(R.id.avatar_title)).setText("Ảnh đại diện");
        boolean hasImage = AvatarStore.load(this, findViewById(R.id.avatar_preview));
        findViewById(R.id.avatar_empty).setVisibility(hasImage ? View.GONE : View.VISIBLE);
    }

    private void goBack() {
        if (cropping) showViewer();
        else finish();
    }
}
