package com.example.language_app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.RectF;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.language_app.LanguagePackStore;
import com.google.mediapipe.framework.image.BitmapImageBuilder;
import com.google.mediapipe.framework.image.MPImage;
import com.google.mediapipe.tasks.components.containers.Category;
import com.google.mediapipe.tasks.components.containers.Classifications;
import com.google.mediapipe.tasks.components.containers.Detection;
import com.google.mediapipe.tasks.core.BaseOptions;
import com.google.mediapipe.tasks.vision.core.RunningMode;
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifier;
import com.google.mediapipe.tasks.vision.imageclassifier.ImageClassifierResult;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetector;
import com.google.mediapipe.tasks.vision.objectdetector.ObjectDetectorResult;
import com.google.mlkit.common.model.RemoteModel;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Nhận diện đồ vật hoàn toàn trên thiết bị bằng MediaPipe Tasks Vision:
 * <ul>
 *     <li>{@code efficientdet_lite2.tflite} (COCO) để phát hiện nhiều đồ vật kèm toạ độ hộp bao.</li>
 *     <li>{@code efficientnet_lite2.tflite} (ImageNet 1000 lớp) để bổ sung các đồ vật cụ thể
 *     mà COCO không có (như quạt điện, chuột máy tính, đèn bàn, bút, kính...).</li>
 * </ul>
 * Sau đó dịch Anh → Việt hoàn toàn ngoại tuyến bằng gói ML Kit đã tải sẵn trên máy (không gọi mạng).
 */
public final class OnDeviceObjectLabeler implements AutoCloseable {

    public interface Callback {
        /**
         * @param objects          danh sách đồ vật đã hợp nhất, chuẩn hoá &amp; giới hạn
         * @param offlinePackReady {@code true} nếu gói dịch Anh/Việt đã có sẵn trên máy
         */
        void onSuccess(List<DetectedObject> objects, boolean offlinePackReady);

        void onError(String message);
    }

    private static final String TAG = "OnDeviceObjectLabeler";
    private static final String DETECTOR_MODEL = "efficientdet_lite2.tflite";
    private static final String CLASSIFIER_MODEL = "efficientnet_lite2.tflite";
    private static final float DETECTOR_THRESHOLD = 0.35f;
    private static final float CLASSIFIER_THRESHOLD = 0.15f;

    private final Context appContext;
    private final Translator translator;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private ObjectDetector objectDetector;
    private ImageClassifier imageClassifier;
    private volatile boolean closed;

    public OnDeviceObjectLabeler(Context context) {
        appContext = context.getApplicationContext();
        translator = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(TranslateLanguage.ENGLISH)
                .setTargetLanguage(LanguagePackStore.TARGET)
                .build());
    }

    public void label(Bitmap bitmap, Callback callback) {
        if (closed) return;
        if (bitmap == null || bitmap.isRecycled()) {
            callback.onError("Không có ảnh hợp lệ để nhận diện.");
            return;
        }

        // Tạo bản sao ARGB_8888 an toàn cho luồng nền để không xung đột với ImageView nếu đóng màn.
        final Bitmap inputCopy;
        try {
            inputCopy = bitmap.copy(Bitmap.Config.ARGB_8888, false);
        } catch (Exception error) {
            callback.onError("Không chuẩn bị được ảnh để nhận diện.");
            return;
        }

        executor.execute(() -> {
            try {
                if (closed) return;
                List<DetectedObject> detected = runObjectDetector(inputCopy);
                List<DetectedObject> classified = runImageClassifier(inputCopy);
                List<DetectedObject> merged = ObjectOverlayLayout.mergeOnDeviceResults(
                        detected, classified, ObjectOverlayLayout.MAX_OBJECTS);

                if (closed) return;
                mainHandler.post(() -> {
                    if (closed) return;
                    if (merged.isEmpty()) {
                        callback.onSuccess(merged, true);
                    } else {
                        translateStrictlyOffline(merged, callback);
                    }
                });
            } catch (Exception error) {
                Log.w(TAG, "On-device MediaPipe inference failed", error);
                if (!closed) {
                    mainHandler.post(() -> {
                        if (!closed) {
                            callback.onError("Không nhận diện được đồ vật trên thiết bị.");
                        }
                    });
                }
            } finally {
                if (!inputCopy.isRecycled()) {
                    inputCopy.recycle();
                }
            }
        });
    }

    private List<DetectedObject> runObjectDetector(Bitmap bitmap) {
        List<DetectedObject> results = new ArrayList<>();
        try {
            ObjectDetector detector = getOrCreateDetector();
            if (detector == null) return results;

            MPImage mpImage = new BitmapImageBuilder(bitmap).build();
            ObjectDetectorResult detectionResult = detector.detect(mpImage);
            if (detectionResult == null) return results;

            int imgW = Math.max(1, bitmap.getWidth());
            int imgH = Math.max(1, bitmap.getHeight());
            for (Detection detection : detectionResult.detections()) {
                if (detection.categories().isEmpty()) continue;
                Category best = detection.categories().get(0);
                String name = best.categoryName();
                if (name == null || name.trim().isEmpty()) continue;

                RectF rect = detection.boundingBox();
                int[] box2d = toNormalizedBox(rect, imgW, imgH);
                results.add(new DetectedObject(
                        name, "", "", "", "", "", best.score(), box2d, true));
            }
        } catch (Exception error) {
            Log.w(TAG, "ObjectDetector failed", error);
        }
        return results;
    }

    private List<DetectedObject> runImageClassifier(Bitmap bitmap) {
        List<DetectedObject> results = new ArrayList<>();
        try {
            ImageClassifier classifier = getOrCreateClassifier();
            if (classifier == null) return results;

            MPImage mpImage = new BitmapImageBuilder(bitmap).build();
            ImageClassifierResult clsResult = classifier.classify(mpImage);
            if (clsResult == null || clsResult.classificationResult() == null) return results;

            List<Classifications> heads = clsResult.classificationResult().classifications();
            if (heads.isEmpty()) return results;
            for (Category category : heads.get(0).categories()) {
                String name = category.categoryName();
                if (name == null || name.trim().isEmpty()) continue;
                results.add(new DetectedObject(
                        name, "", "", "", "", "", category.score(), null, true));
            }
        } catch (Exception error) {
            Log.w(TAG, "ImageClassifier failed", error);
        }
        return results;
    }

    private ObjectDetector getOrCreateDetector() {
        if (objectDetector != null || closed) return objectDetector;
        BaseOptions baseOptions = BaseOptions.builder()
                .setModelAssetPath(DETECTOR_MODEL)
                .build();
        ObjectDetector.ObjectDetectorOptions options =
                ObjectDetector.ObjectDetectorOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setRunningMode(RunningMode.IMAGE)
                        .setMaxResults(8)
                        .setScoreThreshold(DETECTOR_THRESHOLD)
                        .build();
        objectDetector = ObjectDetector.createFromOptions(appContext, options);
        return objectDetector;
    }

    private ImageClassifier getOrCreateClassifier() {
        if (imageClassifier != null || closed) return imageClassifier;
        BaseOptions baseOptions = BaseOptions.builder()
                .setModelAssetPath(CLASSIFIER_MODEL)
                .build();
        ImageClassifier.ImageClassifierOptions options =
                ImageClassifier.ImageClassifierOptions.builder()
                        .setBaseOptions(baseOptions)
                        .setRunningMode(RunningMode.IMAGE)
                        .setMaxResults(6)
                        .setScoreThreshold(CLASSIFIER_THRESHOLD)
                        .build();
        imageClassifier = ImageClassifier.createFromOptions(appContext, options);
        return imageClassifier;
    }

    private static int[] toNormalizedBox(RectF rect, int imgW, int imgH) {
        if (rect == null) return null;
        int ymin = clampCoord(Math.round(rect.top / imgH * 1000f));
        int xmin = clampCoord(Math.round(rect.left / imgW * 1000f));
        int ymax = clampCoord(Math.round(rect.bottom / imgH * 1000f));
        int xmax = clampCoord(Math.round(rect.right / imgW * 1000f));
        if (ymax <= ymin || xmax <= xmin) return null;
        return new int[]{ymin, xmin, ymax, xmax};
    }

    private static int clampCoord(int value) {
        return Math.max(0, Math.min(value, 1000));
    }

    /**
     * Kiểm tra gói dịch Anh &amp; Việt đã có sẵn trên máy hay chưa.
     * Tuyệt đối không tải model từ mạng để giữ chế độ "Trên thiết bị" hoàn toàn ngoại tuyến.
     */
    private void translateStrictlyOffline(List<DetectedObject> items, Callback callback) {
        RemoteModelManager.getInstance()
                .getDownloadedModels(TranslateRemoteModel.class)
                .addOnSuccessListener(models -> {
                    if (closed) return;
                    boolean ready = hasModel(models, TranslateLanguage.ENGLISH)
                            && hasModel(models, LanguagePackStore.TARGET);
                    if (!ready) {
                        callback.onSuccess(items, false);
                        return;
                    }
                    translateAll(items, callback);
                })
                .addOnFailureListener(error -> {
                    if (closed) return;
                    callback.onSuccess(items, false);
                });
    }

    private void translateAll(List<DetectedObject> items, Callback callback) {
        int total = items.size();
        DetectedObject[] results = new DetectedObject[total];
        AtomicInteger remaining = new AtomicInteger(total);

        for (int i = 0; i < total; i++) {
            final int index = i;
            final DetectedObject item = items.get(i);
            results[index] = item;

            translator.translate(item.word)
                    .addOnSuccessListener(translated -> {
                        if (closed) return;
                        String meaning = translated == null ? "" : translated.trim();
                        if (!meaning.isEmpty()) {
                            results[index] = item.withMeaningVi(
                                    meaning.toLowerCase(Locale.getDefault()));
                        }
                        if (remaining.decrementAndGet() == 0) {
                            callback.onSuccess(asList(results), true);
                        }
                    })
                    .addOnFailureListener(ignored -> {
                        if (closed) return;
                        if (remaining.decrementAndGet() == 0) {
                            callback.onSuccess(asList(results), true);
                        }
                    });
        }
    }

    private static List<DetectedObject> asList(DetectedObject[] array) {
        List<DetectedObject> list = new ArrayList<>(array.length);
        for (DetectedObject item : array) {
            if (item != null) list.add(item);
        }
        return list;
    }

    private static boolean hasModel(Set<TranslateRemoteModel> models, String language) {
        if (models == null) return false;
        for (RemoteModel model : models) {
            if (model instanceof TranslateRemoteModel
                    && language.equals(((TranslateRemoteModel) model).getLanguage())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void close() {
        closed = true;
        mainHandler.removeCallbacksAndMessages(null);
        executor.execute(() -> {
            if (objectDetector != null) {
                try {
                    objectDetector.close();
                } catch (Exception ignored) {
                }
                objectDetector = null;
            }
            if (imageClassifier != null) {
                try {
                    imageClassifier.close();
                } catch (Exception ignored) {
                }
                imageClassifier = null;
            }
        });
        executor.shutdown();
        translator.close();
    }
}
