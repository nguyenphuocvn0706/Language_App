package com.example.language_app.utils;

import android.graphics.Bitmap;

import com.google.android.gms.tasks.Task;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

/**
 * Nhận diện chữ trong ảnh bằng ML Kit Text Recognition (model bundled, chạy ngoại tuyến).
 *
 * <p>Bộ nhận diện Latin đọc được tiếng Anh và tiếng Việt có dấu, phù hợp với phạm vi
 * giai đoạn 1 (dịch Anh → Việt). Mỗi instance giữ một {@link TextRecognizer} dùng lại
 * nhiều lần, nên nhớ gọi {@link #close()} khi màn hình bị hủy.
 */
public final class TextScanner implements AutoCloseable {

    public interface Callback {
        void onSuccess(String text);

        void onError(Exception error);
    }

    private final TextRecognizer recognizer;

    public TextScanner() {
        recognizer = TextRecognition.getClient(new TextRecognizerOptions.Builder().build());
    }

    /**
     * Nhận diện chữ trong {@code bitmap}. Callback chạy trên main thread.
     */
    public void scan(Bitmap bitmap, Callback callback) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        Task<Text> task = recognizer.process(image);
        task.addOnSuccessListener(result -> callback.onSuccess(join(result)))
                .addOnFailureListener(callback::onError);
    }

    /**
     * Ghép các dòng nhận diện được thành một đoạn văn: giữ xuống dòng giữa các dòng,
     * nối các khối bằng dấu cách để câu không bị đứt khi dịch.
     */
    private static String join(Text result) {
        StringBuilder builder = new StringBuilder();
        for (Text.TextBlock block : result.getTextBlocks()) {
            for (Text.Line line : block.getLines()) {
                String value = line.getText().trim();
                if (value.isEmpty()) continue;
                if (builder.length() > 0) builder.append('\n');
                builder.append(value);
            }
        }
        return builder.toString().trim();
    }

    @Override
    public void close() {
        recognizer.close();
    }
}
