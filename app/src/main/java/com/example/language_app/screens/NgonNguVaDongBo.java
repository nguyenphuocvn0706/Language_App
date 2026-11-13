package com.example.language_app.screens;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.language_app.AppDialog;
import com.example.language_app.LanguagePackStore;
import com.example.language_app.LoginActivity;
import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.google.android.gms.tasks.Task;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Ngôn Ngữ Và Đồng Bộ (Language &amp; Sync) Activity.
 *
 * <p>Language packs are real Google ML Kit translation models: downloading a pack
 * pulls the offline model for {@code source -> Vietnamese}, deleting a pack removes
 * the downloaded model only. Account sync is still a placeholder.
 *
 * <p>Account state comes from the {@code auth} preferences written by {@link LoginActivity},
 * so this screen works both for guests and for signed-in users.
 */
public class NgonNguVaDongBo extends BaseActivity {

    private static final String TARGET = LanguagePackStore.TARGET;

    private final List<LanguagePackStore.Pack> packs = new ArrayList<>();
    private final Set<String> downloaded = new HashSet<>();
    private final Set<String> downloading = new HashSet<>();
    private final Set<String> canceled = new HashSet<>();
    private final Set<String> failed = new HashSet<>();
    private final Map<String, Translator> translators = new HashMap<>();

    private RecyclerView packList;
    private TextView packEmpty;
    private PackAdapter packAdapter;
    private ImageView autoToggle;
    private TextView autoHint;
    private boolean autoWifi;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.language_and_sync);
    }

    @Override
    protected void setupUI() {
        packList = findViewById(R.id.pack_list);
        packEmpty = findViewById(R.id.pack_empty);
        packAdapter = new PackAdapter();
        packList.setLayoutManager(new LinearLayoutManager(this));
        packList.setHasFixedSize(true);
        packList.setAdapter(packAdapter);

        autoToggle = findViewById(R.id.pack_auto_toggle);
        autoHint = findViewById(R.id.pack_auto_hint);
        autoWifi = LanguagePackStore.autoWifi(this);
        packs.addAll(LanguagePackStore.load(this));

        findViewById(R.id.lang_back).setOnClickListener(v -> {
            logLifecycle("Closing language settings");
            finish();
        });
        findViewById(R.id.lang_add).setOnClickListener(v -> showAddPack());
        autoToggle.setOnClickListener(v -> {
            autoWifi = !autoWifi;
            LanguagePackStore.setAutoWifi(this, autoWifi);
            bindAutoDownload();
        });
        findViewById(R.id.sync_login).setOnClickListener(v -> onSyncAction());
        findViewById(R.id.sync_auto_toggle).setOnClickListener(v ->
                AppDialog.message(this, "Sắp ra mắt",
                        "Tự động đồng bộ giữa các thiết bị đang được hoàn thiện."));

        bindAutoDownload();
        updateSyncCard();
        render();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (packList == null) return;
        updateSyncCard();
        refreshDownloadedModels();
    }

    @Override
    protected void onDestroy() {
        for (Translator translator : translators.values()) {
            translator.close();
        }
        translators.clear();
        super.onDestroy();
    }

    private void bindAutoDownload() {
        autoToggle.setImageResource(autoWifi
                ? R.drawable.ic_lang_toggle_on
                : R.drawable.ic_lang_toggle_off);
        autoHint.setText(autoWifi
                ? "Chỉ tải qua Wi-Fi để tiết kiệm dữ liệu"
                : "Có thể tải bằng dữ liệu di động");
    }

    private void refreshDownloadedModels() {
        RemoteModelManager.getInstance()
                .getDownloadedModels(TranslateRemoteModel.class)
                .addOnSuccessListener(models -> {
                    downloaded.clear();
                    if (models != null) {
                        for (TranslateRemoteModel model : models) {
                            downloaded.add(model.getLanguage());
                        }
                    }
                    render();
                });
    }

    private void render() {
        boolean empty = packs.isEmpty();
        packEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        packList.setVisibility(empty ? View.GONE : View.VISIBLE);
        packAdapter.notifyDataSetChanged();
    }

    private final class PackAdapter extends RecyclerView.Adapter<PackAdapter.Holder> {

        @NonNull
        @Override
        public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View item = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_language_pack, parent, false);
            return new Holder(item);
        }

        @Override
        public void onBindViewHolder(@NonNull Holder holder, int position) {
            bindPack(holder.itemView, packs.get(position));
        }

        @Override
        public int getItemCount() {
            return packs.size();
        }

        final class Holder extends RecyclerView.ViewHolder {
            Holder(View itemView) {
                super(itemView);
            }
        }
    }

    private void bindPack(View item, LanguagePackStore.Pack pack) {
        TextView badge = item.findViewById(R.id.pack_badge);
        TextView name = item.findViewById(R.id.pack_name);
        TextView status = item.findViewById(R.id.pack_status);
        ImageView action = item.findViewById(R.id.pack_action);
        ImageView cancel = item.findViewById(R.id.pack_cancel);
        View progressTrack = item.findViewById(R.id.pack_progress_track);

        badge.setText(pack.badge);
        name.setText(pack.name + " → Việt");

        boolean isDownloading = downloading.contains(pack.code);
        boolean isDownloaded = !isDownloading
                && downloaded.contains(pack.code)
                && downloaded.contains(TARGET);

        cancel.setVisibility(isDownloading ? View.VISIBLE : View.GONE);
        action.setVisibility(isDownloading ? View.GONE : View.VISIBLE);
        progressTrack.setVisibility(isDownloading ? View.VISIBLE : View.INVISIBLE);

        if (isDownloading) {
            status.setText("Đang tải gói…");
            status.setTextColor(Color.rgb(52, 116, 84));
        } else if (isDownloaded) {
            status.setText("Đã tải · Dùng ngoại tuyến");
            status.setTextColor(Color.rgb(52, 116, 84));
            action.setImageResource(R.drawable.ic_lang_delete);
            action.setContentDescription("Xóa gói đã tải");
        } else if (failed.contains(pack.code)) {
            status.setText("Tải thất bại · Chạm để thử lại");
            status.setTextColor(Color.rgb(185, 75, 75));
            action.setImageResource(R.drawable.ic_lang_download);
            action.setContentDescription("Tải lại gói");
        } else {
            status.setText("Chưa tải · Cần mạng để tải");
            status.setTextColor(Color.rgb(117, 128, 120));
            action.setImageResource(R.drawable.ic_lang_download);
            action.setContentDescription("Tải gói");
        }

        action.setOnClickListener(v -> {
            if (isDownloaded) {
                confirmDeleteModel(pack);
            } else {
                startDownload(pack);
            }
        });
        cancel.setOnClickListener(v -> cancelDownload(pack));
        item.setOnLongClickListener(v -> {
            confirmRemovePack(pack);
            return true;
        });
    }

    private void startDownload(LanguagePackStore.Pack pack) {
        if (downloading.contains(pack.code)) return;
        downloading.add(pack.code);
        canceled.remove(pack.code);
        failed.remove(pack.code);
        render();
        logLifecycle("Downloading language pack " + pack.code);

        TranslatorOptions options = new TranslatorOptions.Builder()
                .setSourceLanguage(pack.code)
                .setTargetLanguage(TARGET)
                .build();
        Translator previous = translators.remove(pack.code);
        if (previous != null) previous.close();
        Translator translator = Translation.getClient(options);
        translators.put(pack.code, translator);

        DownloadConditions.Builder conditions = new DownloadConditions.Builder();
        if (autoWifi) conditions.requireWifi();

        translator.downloadModelIfNeeded(conditions.build())
                .addOnSuccessListener(ignored -> {
                    closeTranslator(pack.code, translator);
                    downloading.remove(pack.code);
                    if (canceled.remove(pack.code)) {
                        // ML Kit cannot abort an in-flight download, so undo it.
                        deleteModelSilently(pack.code);
                        render();
                        return;
                    }
                    if (gone()) return;
                    downloaded.add(pack.code);
                    downloaded.add(TARGET);
                    render();
                    Toast.makeText(this, "Đã tải gói " + pack.name + " → Việt",
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(error -> {
                    closeTranslator(pack.code, translator);
                    downloading.remove(pack.code);
                    if (canceled.remove(pack.code)) {
                        render();
                        return;
                    }
                    failed.add(pack.code);
                    render();
                    if (gone()) return;
                    AppDialog.message(this, "Không tải được gói",
                            autoWifi
                                    ? "Hãy kiểm tra kết nối mạng. Nếu đang dùng dữ liệu di động, "
                                    + "hãy bật Wi-Fi hoặc tắt \"Tự tải gói khi cần\"."
                                    : "Hãy kiểm tra kết nối mạng rồi thử lại.");
                });
    }

    private void cancelDownload(LanguagePackStore.Pack pack) {
        if (!downloading.contains(pack.code)) return;
        canceled.add(pack.code);
        downloading.remove(pack.code);
        render();
        Toast.makeText(this, "Đã hủy tải gói " + pack.name, Toast.LENGTH_SHORT).show();
    }

    private void confirmDeleteModel(LanguagePackStore.Pack pack) {
        AppDialog.show(this, "Xóa gói đã tải?",
                "Dữ liệu dịch của \"" + pack.name + " → Việt\" sẽ bị xóa khỏi thiết bị. "
                        + "Bộ thẻ và tiến độ học vẫn còn.",
                "Xóa", () -> deleteModel(pack), "Hủy", true);
    }

    private void deleteModel(LanguagePackStore.Pack pack) {
        RemoteModelManager.getInstance()
                .deleteDownloadedModel(modelFor(pack.code))
                .addOnSuccessListener(ignored -> {
                    downloaded.remove(pack.code);
                    failed.remove(pack.code);
                    render();
                    if (gone()) return;
                    Toast.makeText(this, "Đã xóa gói " + pack.name,
                            Toast.LENGTH_SHORT).show();
                })
                .addOnFailureListener(error -> {
                    if (!gone()) {
                        AppDialog.message(this, "Không xóa được gói",
                                "Hãy thử lại sau.");
                    }
                });
    }

    private void deleteModelSilently(String code) {
        Task<Void> task = RemoteModelManager.getInstance()
                .deleteDownloadedModel(modelFor(code));
        task.addOnSuccessListener(ignored -> {
            downloaded.remove(code);
            if (!gone()) render();
        });
    }

    private void confirmRemovePack(LanguagePackStore.Pack pack) {
        AppDialog.show(this, "Xóa khỏi danh sách?",
                "Gói \"" + pack.name + " → Việt\" sẽ không còn trong danh sách. "
                        + "Nếu đã tải, dữ liệu dịch cũng bị xóa.",
                "Xóa", () -> {
                    if (downloading.contains(pack.code)) {
                        canceled.add(pack.code);
                        downloading.remove(pack.code);
                    }
                    if (downloaded.contains(pack.code)) {
                        deleteModelSilently(pack.code);
                    }
                    packs.remove(pack);
                    LanguagePackStore.save(this, packs);
                    render();
                }, "Hủy", true);
    }

    private void showAddPack() {
        List<LanguagePackStore.Pack> options = LanguagePackStore.available(packs);
        if (options.isEmpty()) {
            AppDialog.message(this, "Đã có đủ gói",
                    "Tất cả ngôn ngữ hiện có đã nằm trong danh sách của bạn.");
            return;
        }

        String[] labels = new String[options.size()];
        for (int i = 0; i < options.size(); i++) {
            labels[i] = options.get(i).name + " → Việt";
        }

        new AlertDialog.Builder(this)
                .setTitle("Thêm gói ngôn ngữ")
                .setItems(labels, (dialog, which) -> {
                    LanguagePackStore.Pack pack = options.get(which);
                    packs.add(pack);
                    LanguagePackStore.save(this, packs);
                    render();
                    Toast.makeText(this,
                            "Đã thêm gói " + pack.name + ". Nhấn biểu tượng tải để tải về.",
                            Toast.LENGTH_LONG).show();
                })
                .setNegativeButton("Hủy", null)
                .show();
    }

    private void onSyncAction() {
        if (!isSignedIn()) {
            startActivity(new Intent(this, LoginActivity.class));
            return;
        }
        AppDialog.message(this, "Đồng bộ đang được hoàn thiện",
                "Bạn đã đăng nhập. Đồng bộ bộ thẻ giữa các thiết bị sẽ sớm được bật.");
    }

    private void updateSyncCard() {
        boolean signedIn = isSignedIn();
        TextView label = findViewById(R.id.sync_login_label);
        TextView note = findViewById(R.id.sync_note);
        if (signedIn) {
            label.setText("Đồng bộ đang được hoàn thiện");
            note.setText("Bạn đã đăng nhập. Tính năng đồng bộ giữa các thiết bị "
                    + "sẽ sớm được bật.");
        } else {
            label.setText("Đăng nhập để đồng bộ");
            note.setText("Bạn đang dùng ứng dụng không cần tài khoản.\n"
                    + "Bộ thẻ, tiến độ, lịch sử và thống kê lưu trên thiết bị này.");
        }
    }

    private boolean isSignedIn() {
        return !getSharedPreferences("auth", MODE_PRIVATE)
                .getString("token", "")
                .isEmpty();
    }

    private TranslateRemoteModel modelFor(String code) {
        return new TranslateRemoteModel.Builder(code).build();
    }

    private void closeTranslator(String code, Translator translator) {
        translators.remove(code, translator);
        translator.close();
    }

    private boolean gone() {
        return isFinishing() || isDestroyed();
    }
}
