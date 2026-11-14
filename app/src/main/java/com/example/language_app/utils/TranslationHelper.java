package com.example.language_app.utils;

import android.content.Context;

import com.example.language_app.LanguagePackStore;
import com.google.mlkit.common.MlKitException;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModel;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.Set;

/**
 * Dịch văn bản Anh → Việt bằng ML Kit Translate.
 *
 * <p>Model dịch là gói ngoại tuyến dùng chung với màn "Ngôn ngữ &amp; đồng bộ": nếu máy
 * đã có cả hai gói (Anh và Việt) thì dịch ngay, nếu thiếu thì tải trước rồi mới dịch.
 * Việc tải tôn trọng tùy chọn "chỉ tải qua Wi-Fi" của {@link LanguagePackStore}.
 *
 * <p>Mỗi instance giữ một {@link Translator} để dùng lại nhiều lần; gọi {@link #close()}
 * khi màn hình bị hủy.
 */
public final class TranslationHelper implements AutoCloseable {

    public interface Callback {
        /** Model chưa có trên máy và đang được tải về. */
        void onDownloadingModel();

        void onSuccess(String translated);

        /**
         * @param modelMissing {@code true} khi lỗi xảy ra lúc tải model (gói dịch chưa sẵn sàng).
         */
        void onError(String message, boolean modelMissing);
    }

    private static final String SOURCE = TranslateLanguage.ENGLISH;
    private static final String TARGET = LanguagePackStore.TARGET;

    private final Translator translator;
    private final boolean requireWifi;

    public TranslationHelper(Context context) {
        requireWifi = LanguagePackStore.autoWifi(context);
        translator = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(SOURCE)
                .setTargetLanguage(TARGET)
                .build());
    }

    public void translate(String source, Callback callback) {
        RemoteModelManager.getInstance()
                .getDownloadedModels(TranslateRemoteModel.class)
                .addOnSuccessListener(models -> {
                    if (hasModel(models, SOURCE) && hasModel(models, TARGET)) {
                        run(source, callback);
                    } else {
                        callback.onDownloadingModel();
                        downloadThenTranslate(source, callback);
                    }
                })
                .addOnFailureListener(error -> {
                    callback.onDownloadingModel();
                    downloadThenTranslate(source, callback);
                });
    }

    private void downloadThenTranslate(String source, Callback callback) {
        DownloadConditions.Builder builder = new DownloadConditions.Builder();
        if (requireWifi) builder.requireWifi();
        translator.downloadModelIfNeeded(builder.build())
                .addOnSuccessListener(ignored -> run(source, callback))
                .addOnFailureListener(error ->
                        callback.onError(downloadMessage(error), true));
    }

    private void run(String source, Callback callback) {
        translator.translate(source)
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(error ->
                        callback.onError("Không dịch được đoạn văn. Hãy thử lại.", false));
    }

    private String downloadMessage(Exception error) {
        if (error instanceof MlKitException) {
            int code = ((MlKitException) error).getErrorCode();
            if (code == MlKitException.NETWORK_ISSUE || code == MlKitException.UNAVAILABLE) {
                return "Không có kết nối mạng để tải gói dịch. Hãy kiểm tra Wi-Fi hoặc dữ liệu di động.";
            }
            if (code == MlKitException.NOT_ENOUGH_SPACE) {
                return "Không đủ dung lượng trống để tải gói dịch.";
            }
        }
        if (requireWifi) {
            return "Gói dịch chưa có trên máy và đang bật chỉ tải qua Wi-Fi. "
                    + "Hãy kết nối Wi-Fi hoặc tắt tùy chọn đó trong Ngôn ngữ & đồng bộ.";
        }
        return "Không tải được gói dịch. Hãy kiểm tra kết nối mạng rồi thử lại.";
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
        translator.close();
    }
}
