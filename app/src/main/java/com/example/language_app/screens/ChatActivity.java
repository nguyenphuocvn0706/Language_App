package com.example.language_app.screens;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.appcompat.widget.Toolbar;
import com.google.android.material.textfield.TextInputEditText;

import com.example.language_app.R;
import com.example.language_app.utils.BaseActivity;
import com.example.language_app.utils.ChatMessage;
import com.example.language_app.utils.LlmClient;

import java.util.ArrayList;
import java.util.List;

/**
 * Chat grounded on the text that is currently being read (scanned document).
 */
public class ChatActivity extends BaseActivity {

    public static final String EXTRA_TEXT = "com.example.language_app.extra.CHAT_TEXT";
    public static final String EXTRA_QUESTION = "com.example.language_app.extra.CHAT_QUESTION";

    private static final String STATE_TEXTS = "chat_texts";
    private static final String STATE_ROLES = "chat_roles";

    private List<ChatMessage> messages = new ArrayList<>();
    private boolean restored;
    private ChatAdapter adapter;
    private boolean waiting;
    private String document = "";
    private String initialQuestion = "";

    private Toolbar toolbar;
    private TextView configWarning;
    private RecyclerView messageList;
    private View suggestionChips;
    private com.google.android.material.button.MaterialButton sendButton;
    private TextInputEditText inputMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        restoreMessages(savedInstanceState);
        setContentView(R.layout.activity_chat);
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        ArrayList<String> texts = new ArrayList<>();
        ArrayList<Integer> roles = new ArrayList<>();
        for (ChatMessage message : messages) {
            texts.add(message.text);
            roles.add(message.role == ChatMessage.Role.USER ? 0 : 1);
        }
        outState.putStringArrayList(STATE_TEXTS, texts);
        outState.putIntegerArrayList(STATE_ROLES, roles);
    }

    private void restoreMessages(Bundle savedInstanceState) {
        if (savedInstanceState == null) {
            return;
        }
        ArrayList<String> texts = savedInstanceState.getStringArrayList(STATE_TEXTS);
        ArrayList<Integer> roles = savedInstanceState.getIntegerArrayList(STATE_ROLES);
        if (texts == null || roles == null) {
            return;
        }
        int count = Math.min(texts.size(), roles.size());
        for (int i = 0; i < count; i++) {
            messages.add(new ChatMessage(
                    roles.get(i) == 0 ? ChatMessage.Role.USER : ChatMessage.Role.AI,
                    texts.get(i)));
        }
        // Bỏ câu trả lời đang chờ dở: tiến trình mạng đã chết cùng activity cũ.
        if (!messages.isEmpty()) {
            ChatMessage last = messages.get(messages.size() - 1);
            if (last.role == ChatMessage.Role.AI
                    && last.text.equals(getString(R.string.chat_typing))) {
                messages.remove(messages.size() - 1);
            }
        }
        restored = true;
    }

    @Override
    protected void setupUI() {
        toolbar = findViewById(R.id.toolbar);
        initialQuestion = getIntent().getStringExtra(EXTRA_QUESTION);
        toolbar.setTitle(getString(R.string.chat_title));
        toolbar.setNavigationOnClickListener(view -> finish());
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        configWarning = findViewById(R.id.configWarning);
        messageList = findViewById(R.id.messageList);
        suggestionChips = findViewById(R.id.suggestionChips);
        sendButton = findViewById(R.id.sendButton);
        inputMessage = findViewById(R.id.inputMessage);

        adapter = new ChatAdapter(messages);
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        messageList.setLayoutManager(layoutManager);
        messageList.setAdapter(adapter);

        sendButton.setOnClickListener(view -> sendInput());
        inputMessage.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendInput();
                return true;
            }
            return false;
        });
        findViewById(R.id.chipSummarize).setOnClickListener(
                view -> send(getString(R.string.question_summarize)));
        findViewById(R.id.chipMainIdea).setOnClickListener(
                view -> send(getString(R.string.question_main_idea)));
        findViewById(R.id.chipTranslateAll).setOnClickListener(
                view -> send(getString(R.string.question_translate_all)));

        document = getIntent().getStringExtra(EXTRA_TEXT);
        if (document == null) {
            document = "";
        }

        if (!LlmClient.isConfigured()) {
            configWarning.setVisibility(View.VISIBLE);
        } else if (document.isEmpty()) {
            configWarning.setText(R.string.chat_document_missing);
            configWarning.setVisibility(View.VISIBLE);
        }

        if (!messages.isEmpty()) {
            suggestionChips.setVisibility(View.GONE);
        }

        if (!restored && initialQuestion != null && !initialQuestion.trim().isEmpty()) {
            send(initialQuestion);
        }
        scrollToBottom();
    }

    private void sendInput() {
        CharSequence text = inputMessage.getText();
        String question = text == null ? "" : text.toString().trim();
        if (question.isEmpty()) {
            return;
        }
        inputMessage.setText("");
        send(question);
    }

    private void send(String question) {
        if (waiting) {
            return;
        }
        if (!LlmClient.isConfigured()) {
            configWarning.setVisibility(View.VISIBLE);
            return;
        }

        if (document.isEmpty()) {
            configWarning.setText(R.string.chat_document_missing);
            configWarning.setVisibility(View.VISIBLE);
            return;
        }

        waiting = true;
        suggestionChips.setVisibility(View.GONE);
        configWarning.setVisibility(View.GONE);

        ChatMessage userMessage = new ChatMessage(ChatMessage.Role.USER, question);
        ChatMessage placeholder = new ChatMessage(ChatMessage.Role.AI, getString(R.string.chat_typing));
        messages.add(userMessage);
        messages.add(placeholder);
        adapter.notifyItemRangeInserted(messages.size() - 2, 2);
        scrollToBottom();

        List<ChatMessage> history = new ArrayList<>(messages.subList(0, messages.size() - 2));

        LlmClient.get().askAboutDocument(document, history, question, new LlmClient.Callback() {
            @Override
            public void onSuccess(String text) {
                waiting = false;
                placeholder.text = text;
                refreshMessage(placeholder);
            }

            @Override
            public void onError(String message) {
                waiting = false;
                placeholder.text = getString(R.string.chat_error_prefix, message);
                refreshMessage(placeholder);
            }
        });
    }

    private void refreshMessage(ChatMessage message) {
        if (isFinishing() || isDestroyed() || adapter == null) {
            return;
        }
        int index = messages.indexOf(message);
        if (index >= 0) {
            adapter.notifyItemChanged(index);
        }
        scrollToBottom();
    }

    private void scrollToBottom() {
        if (adapter == null) {
            return;
        }
        messageList.post(() -> {
            if (adapter.getItemCount() > 0) {
                messageList.smoothScrollToPosition(adapter.getItemCount() - 1);
            }
        });
    }
}
