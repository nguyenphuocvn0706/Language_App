package com.example.language_app.screens;

import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.LinearLayout.LayoutParams;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.language_app.AppDialog;
import com.example.language_app.DeckStore;
import com.example.language_app.R;
import com.example.language_app.data.HistoryEntry;
import com.example.language_app.data.HistoryStore;
import com.example.language_app.data.LocalCardRepository;
import com.example.language_app.data.SavedWord;
import com.example.language_app.data.SavedWords;
import com.example.language_app.utils.DictionaryClient;
import com.example.language_app.utils.LemmaUtils;
import com.example.language_app.utils.LlmClient;
import com.example.language_app.utils.PhraseInsight;
import com.example.language_app.utils.PhraseRepository;
import com.example.language_app.utils.TranslationHelper;
import com.example.language_app.utils.TranslationTokens;
import com.example.language_app.utils.WordInsight;
import com.example.language_app.utils.WordInsightRepository;

import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

import java.util.List;
import java.util.Locale;
import java.util.List;

/**
 * Bottom sheet showing the Vietnamese translation and English dictionary senses for
 * the tapped word, plus the multi-word expression it belongs to when there is one.
 */
public class WordSheetFragment extends BottomSheetDialogFragment {

    public static final String REQUEST_PHRASE_SPAN = "phrase_span";
    public static final String RESULT_START = "start";
    public static final String RESULT_END = "end";
    public static final String RESULT_MEANING = "meaning";

    private static final String ARG_WORD = "arg_word";
    private static final String ARG_SENTENCE = "arg_sentence";
    private static final String ARG_SENTENCE_START = "arg_sentence_start";
    private static final String ARG_PHRASE = "arg_phrase";

    private static final float SHEET_HEIGHT_FRACTION = 0.75f;

    private TextView wordText;
    private TextView phoneticText;
    private TextView posText;
    private View loadingContainer;
    private TextView statusText;
    private View contentContainer;
    private View phraseStatusRow;
    private TextView phraseStatusText;
    private View phraseContainer;
    private TextView phraseTypeText;
    private TextView phraseText;
    private TextView phraseMeaningText;
    private TextView phraseLiteralText;
    private TextView phraseExplanationText;
    private TextView phraseExampleText;
    private TextView phraseExampleTranslationText;
    private TextView translatedWordText;
    private TextView translatedMeaningText;
    private TextView translatedExampleText;
    private TextView vietnameseErrorText;
    private View contextContainer;
    private TextView contextLabel;
    private TextView sentenceText;
    private TextView sentenceTranslationText;
    private TextView definitionsLabel;
    private LinearLayout definitionsContainer;
    private TextView definitionsEmptyText;
    private MaterialButton askAiButton;
    private MaterialButton saveToDeckButton;
    private View errorContainer;
    private TextView errorText;
    private MaterialButton retryButton;

    private String word = "";
    private String sentence = "";
    private int sentenceStart;
    private String phrase = "";
    private int requestId;

    private WordInsight lastInsight;
    private PhraseInsight lastPhrase;
    private String correctedSentence;
    private String correctedSentenceKey;
    private WordInsightRepository repository;

    public static WordSheetFragment newInstance(String word, String sentence, int sentenceStart,
                                                String phrase) {
        WordSheetFragment fragment = new WordSheetFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_WORD, word);
        arguments.putString(ARG_SENTENCE, sentence == null ? "" : sentence);
        arguments.putInt(ARG_SENTENCE_START, sentenceStart);
        arguments.putString(ARG_PHRASE, phrase == null ? "" : phrase);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Bundle arguments = getArguments();
        if (arguments != null) {
            word = arguments.getString(ARG_WORD, "");
            sentence = arguments.getString(ARG_SENTENCE, "");
            sentenceStart = arguments.getInt(ARG_SENTENCE_START, -1);
            phrase = arguments.getString(ARG_PHRASE, "");
        }
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View root = inflater.inflate(R.layout.fragment_word_sheet, container, false);

        wordText = root.findViewById(R.id.wordText);
        phoneticText = root.findViewById(R.id.phoneticText);
        posText = root.findViewById(R.id.posText);
        loadingContainer = root.findViewById(R.id.loadingContainer);
        statusText = root.findViewById(R.id.statusText);
        contentContainer = root.findViewById(R.id.contentContainer);
        phraseStatusRow = root.findViewById(R.id.phraseStatusRow);
        phraseStatusText = root.findViewById(R.id.phraseStatusText);
        phraseContainer = root.findViewById(R.id.phraseContainer);
        phraseTypeText = root.findViewById(R.id.phraseTypeText);
        phraseText = root.findViewById(R.id.phraseText);
        phraseMeaningText = root.findViewById(R.id.phraseMeaningText);
        phraseLiteralText = root.findViewById(R.id.phraseLiteralText);
        phraseExplanationText = root.findViewById(R.id.phraseExplanationText);
        phraseExampleText = root.findViewById(R.id.phraseExampleText);
        phraseExampleTranslationText = root.findViewById(R.id.phraseExampleTranslationText);
        translatedWordText = root.findViewById(R.id.translatedWordText);
        translatedMeaningText = root.findViewById(R.id.translatedMeaningText);
        translatedExampleText = root.findViewById(R.id.translatedExampleText);
        vietnameseErrorText = root.findViewById(R.id.vietnameseErrorText);
        contextContainer = root.findViewById(R.id.contextContainer);
        contextLabel = root.findViewById(R.id.contextLabel);
        sentenceText = root.findViewById(R.id.sentenceText);
        sentenceTranslationText = root.findViewById(R.id.sentenceTranslationText);
        definitionsLabel = root.findViewById(R.id.definitionsLabel);
        definitionsContainer = root.findViewById(R.id.definitionsContainer);
        definitionsEmptyText = root.findViewById(R.id.definitionsEmptyText);
        askAiButton = root.findViewById(R.id.askAiButton);
        saveToDeckButton = root.findViewById(R.id.saveToDeckButton);
        errorContainer = root.findViewById(R.id.errorContainer);
        errorText = root.findViewById(R.id.errorText);
        retryButton = root.findViewById(R.id.retryButton);

        askAiButton.setOnClickListener(view -> askAi());
        saveToDeckButton.setOnClickListener(view -> saveWord());
        saveToDeckButton.setEnabled(false);
        retryButton.setOnClickListener(view -> load());

        wordText.setText(word);
        phoneticText.setText("");
        posText.setText("");
        statusText.setText(getString(R.string.status_looking_up));
        contentContainer.setVisibility(View.GONE);
        errorContainer.setVisibility(View.GONE);
        phraseStatusRow.setVisibility(View.GONE);
        phraseContainer.setVisibility(View.GONE);

        return root;
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        // getView() chỉ có giá trị từ đây, nên nạp dữ liệu sau khi view đã gắn.
        repository = new WordInsightRepository(requireContext());
        load();
        loadPhrase();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog instanceof BottomSheetDialog) {
            FrameLayout sheet = dialog.findViewById(com.google.android.material.R.id.design_bottom_sheet);
            if (sheet != null) {
                int height = (int) (getResources().getDisplayMetrics().heightPixels
                        * SHEET_HEIGHT_FRACTION);
                ViewGroup.LayoutParams params = sheet.getLayoutParams();
                params.height = height;
                sheet.setLayoutParams(params);
                BottomSheetBehavior<FrameLayout> behavior = BottomSheetBehavior.from(sheet);
                behavior.setSkipCollapsed(true);
                behavior.setState(BottomSheetBehavior.STATE_EXPANDED);
            }
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (repository != null) {
            repository.close();
            repository = null;
        }
    }

    private void load() {
        final int id = ++requestId;
        showLoading(getString(R.string.status_looking_up));

        repository.load(word, sentence, new WordInsightRepository.Listener() {
            @Override
            public void onStatus(String message) {
                if (isAdded() && id == requestId) {
                    statusText.setText(message);
                }
            }

            @Override
            public void onResult(WordInsight insight) {
                if (!isAdded() || id != requestId) {
                    return;
                }
                bind(insight);
            }

            @Override
            public void onError(Exception error) {
                if (!isAdded() || id != requestId) {
                    return;
                }
                showError(error.getMessage());
            }
        });
    }

    private void loadPhrase() {
        final boolean fromIndex = phrase != null && !phrase.isEmpty();
        if (!fromIndex && !LlmClient.isConfigured()) {
            return;
        }
        if (fromIndex && !LlmClient.isConfigured()) {
            // Không có AI thì vẫn cho người học biết đây là một cụm từ cố định,
            // nhưng chưa có bản giải nghĩa tiếng Việt.
            renderPhrase(new PhraseInsight(phrase, "", "", getString(R.string.phrase_offline_only),
                    "", "", ""));
            return;
        }

        phraseStatusRow.setVisibility(View.VISIBLE);

        PhraseRepository.Listener listener = new PhraseRepository.Listener() {
            @Override
            public void onPhrase(PhraseInsight insight) {
                if (getView() == null) {
                    return;
                }
                renderPhrase(insight);
                notifyPhraseSpan(insight);
            }

            @Override
            public void onNoPhrase() {
                if (getView() != null) {
                    phraseStatusRow.setVisibility(View.GONE);
                }
            }

            @Override
            public void onError(String message) {
                // The word card is still useful, so phrase errors stay silent.
                if (getView() != null) {
                    phraseStatusRow.setVisibility(View.GONE);
                }
            }
        };

        if (fromIndex) {
            PhraseRepository.get().explain(word, phrase, sentence, listener);
        } else {
            PhraseRepository.get().detect(word, sentence, listener);
        }
    }

    private void renderPhrase(PhraseInsight insight) {
        if (getView() == null) {
            return;
        }
        lastPhrase = insight;
        phraseStatusRow.setVisibility(View.GONE);
        phraseContainer.setVisibility(View.VISIBLE);

        String type = insight.type == null || insight.type.isEmpty()
                ? getString(R.string.section_expression)
                : insight.type.replace('_', ' ').toUpperCase(Locale.ROOT);
        phraseTypeText.setText(type);
        phraseText.setText(insight.phrase);
        phraseMeaningText.setText(insight.meaningVi);
        phraseLiteralText.setText(getString(R.string.phrase_literal, insight.literalVi));
        phraseLiteralText.setVisibility(insight.literalVi.isEmpty() ? View.GONE : View.VISIBLE);
        phraseExplanationText.setText(insight.explanationVi);
        phraseExplanationText.setVisibility(insight.explanationVi.isEmpty() ? View.GONE : View.VISIBLE);
        phraseExampleText.setText(getString(R.string.phrase_example, insight.exampleEn));
        phraseExampleText.setVisibility(insight.exampleEn.isEmpty() ? View.GONE : View.VISIBLE);
        phraseExampleTranslationText.setText(insight.exampleVi);
        phraseExampleTranslationText.setVisibility(insight.exampleVi.isEmpty() ? View.GONE : View.VISIBLE);

        applyPhraseMeaning(insight);
        correctSentenceTranslation(insight);
    }

    /**
     * Khi từ được chạm là từ đầu của một cụm cố định ("school of fish"), nghĩa của
     * cả cụm mới là nghĩa đúng trong câu. Dùng nghĩa đó cho phần "Vietnamese" và
     * cho thẻ được lưu, thay vì bản dịch từ đứng một mình ("trường học").
     */
    private void applyPhraseMeaning(PhraseInsight phraseInsight) {
        if (lastInsight == null || phraseInsight == null
                || phraseInsight.meaningVi == null || phraseInsight.meaningVi.isEmpty()
                || !phraseHeadsWord(phraseInsight.phrase, lastInsight.word)) {
            return;
        }
        lastInsight.translatedWord = phraseInsight.meaningVi;
        if (translatedWordText != null) {
            translatedWordText.setText(phraseInsight.meaningVi);
            translatedWordText.setVisibility(View.VISIBLE);
        }
    }

    /** True khi {@code word} là từ chính mở đầu cụm (bỏ qua mạo từ a/an/the). */
    private static boolean phraseHeadsWord(String phrase, String word) {
        if (phrase == null || word == null) {
            return false;
        }
        String[] tokens = phrase.trim().toLowerCase(Locale.ROOT).split("\\s+");
        int start = 0;
        if (tokens.length > 1 && (tokens[0].equals("a") || tokens[0].equals("an")
                || tokens[0].equals("the"))) {
            start = 1;
        }
        if (start >= tokens.length) {
            return false;
        }
        String head = tokens[start].replaceAll("[^a-z']", "");
        return LemmaUtils.lemmaCandidates(word).contains(head);
    }

    /**
     * Dịch lại câu hiển thị trong sheet với cụm được thay bằng một token, để cụm
     * giữ đúng nghĩa đã biết thay vì bản dịch từng từ của ML Kit.
     */
    private void correctSentenceTranslation(PhraseInsight phraseInsight) {
        if (repository == null || phraseInsight == null || sentence.isEmpty()
                || phraseInsight.meaningVi == null || phraseInsight.meaningVi.isEmpty()) {
            return;
        }
        String phraseText = phraseInsight.phrase == null ? "" : phraseInsight.phrase;
        if (phraseText.isEmpty()) {
            return;
        }
        int index = sentence.toLowerCase(Locale.ROOT)
                .indexOf(phraseText.toLowerCase(Locale.ROOT));
        if (index < 0) {
            return;
        }
        final String key = index + ":" + phraseText + ":" + phraseInsight.meaningVi;
        if (key.equals(correctedSentenceKey)) {
            return;
        }
        correctedSentenceKey = key;

        final String meaning = phraseInsight.meaningVi;
        final String token = "ZQXZQX";
        String marked = (sentence.substring(0, index) + token
                + sentence.substring(index + phraseText.length()))
                .replaceAll("\\s+", " ").trim();
        repository.translateText(marked, new TranslationHelper.Callback() {
            @Override
            public void onDownloadingModel() {
                // Bản dịch hiện tại vẫn dùng được.
            }

            @Override
            public void onSuccess(String translated) {
                if (getView() == null) {
                    return;
                }
                String corrected = TranslationTokens.replace(translated, token, meaning);
                correctedSentence = corrected;
                if (lastInsight != null) {
                    lastInsight.translatedSentence = corrected;
                }
                sentenceTranslationText.setText(corrected);
                sentenceTranslationText.setVisibility(View.VISIBLE);
                recordHistory();
            }

            @Override
            public void onError(String message, boolean modelMissing) {
                // Giữ bản dịch từng từ nếu không dịch lại được.
            }
        });
    }

    private void notifyPhraseSpan(PhraseInsight insight) {
        if (!isAdded() || sentence.isEmpty() || sentenceStart < 0) {
            return;
        }
        String phraseText = insight.phrase == null ? "" : insight.phrase;
        int index = sentence.toLowerCase(Locale.ROOT).indexOf(phraseText.toLowerCase(Locale.ROOT));
        if (index < 0) {
            return;
        }
        Bundle result = new Bundle();
        result.putInt(RESULT_START, sentenceStart + index);
        result.putInt(RESULT_END, sentenceStart + index + phraseText.length());
        result.putString(RESULT_MEANING, insight.meaningVi == null ? "" : insight.meaningVi);
        getParentFragmentManager().setFragmentResult(REQUEST_PHRASE_SPAN, result);
    }

    private void showLoading(String status) {
        loadingContainer.setVisibility(View.VISIBLE);
        contentContainer.setVisibility(View.GONE);
        errorContainer.setVisibility(View.GONE);
        statusText.setText(status);
    }

    private void showError(String message) {
        loadingContainer.setVisibility(View.GONE);
        contentContainer.setVisibility(View.GONE);
        errorContainer.setVisibility(View.VISIBLE);
        errorText.setText(getString(R.string.error_generic, message == null || message.isEmpty()
                ? "Unknown error" : message));
    }

    private void bind(WordInsight insight) {
        if (getView() == null) {
            return;
        }
        loadingContainer.setVisibility(View.GONE);
        errorContainer.setVisibility(View.GONE);
        contentContainer.setVisibility(View.VISIBLE);

        phoneticText.setText(insight.phonetic);
        phoneticText.setVisibility(insight.phonetic.isEmpty() ? View.GONE : View.VISIBLE);

        String partOfSpeech = insight.primaryPartOfSpeech();
        posText.setText(partOfSpeech);
        posText.setVisibility(partOfSpeech.isEmpty() ? View.GONE : View.VISIBLE);

        translatedWordText.setText(insight.translatedWord);
        translatedWordText.setVisibility(insight.translatedWord.isEmpty()
                ? View.GONE : View.VISIBLE);

        translatedMeaningText.setText(insight.translatedMeaning);
        translatedMeaningText.setVisibility(insight.translatedMeaning.isEmpty()
                ? View.GONE : View.VISIBLE);

        translatedExampleText.setText(insight.translatedExample.isEmpty()
                ? ""
                : getString(R.string.example_prefix, insight.translatedExample));
        translatedExampleText.setVisibility(
                insight.translatedExample.isEmpty() ? View.GONE : View.VISIBLE);

        vietnameseErrorText.setVisibility(
                insight.translationFailed ? View.VISIBLE : View.GONE);

        boolean hasSentence = !insight.sentence.isEmpty();
        if (contextContainer != null) {
            contextContainer.setVisibility(hasSentence ? View.VISIBLE : View.GONE);
        }
        contextLabel.setVisibility(hasSentence ? View.VISIBLE : View.GONE);
        sentenceText.setVisibility(hasSentence ? View.VISIBLE : View.GONE);
        sentenceText.setText(insight.sentence);
        String sentenceTranslation = correctedSentence != null
                ? correctedSentence : insight.translatedSentence;
        sentenceTranslationText.setText(sentenceTranslation);
        sentenceTranslationText.setVisibility(
                sentenceTranslation.isEmpty() ? View.GONE : View.VISIBLE);
        bindDefinitions(insight);

        lastInsight = insight;
        // Cụm từ có thể về trước hoặc sau phần tra từ, nên áp dụng lại sau khi đã
        // có cả hai để phần "Vietnamese" và thẻ lưu dùng đúng nghĩa trong câu.
        applyPhraseMeaning(lastPhrase);
        correctSentenceTranslation(lastPhrase);
        updateSaveButton();
        recordHistory();
    }

    /**
     * Ghi lượt tra vào lịch sử trên thiết bị. Bản dịch câu có thể được sửa lại
     * sau khi biết nghĩa cụm, nên hàm này còn được gọi lại lúc bản dịch đổi.
     */
    private void recordHistory() {
        if (lastInsight == null || !isAdded() || getContext() == null) {
            return;
        }
        HistoryEntry entry = new HistoryEntry();
        entry.type = HistoryEntry.TYPE_WORD;
        entry.title = lastInsight.word;
        entry.subtitle = lastInsight.phonetic;
        entry.detail = lastInsight.translatedWord;
        entry.context = lastInsight.sentence;
        entry.translation = correctedSentence != null
                ? correctedSentence : lastInsight.translatedSentence;
        HistoryStore.record(requireContext(), entry);
    }

    /** Luôn cho phép chọn bộ thẻ, kể cả khi từ đã có trong một bộ khác. */
    private void updateSaveButton() {
        if (saveToDeckButton == null) {
            return;
        }
        if (lastInsight == null) {
            saveToDeckButton.setEnabled(false);
            saveToDeckButton.setText(R.string.save_to_deck);
            return;
        }
        boolean saved = false;
        LocalCardRepository cards = new LocalCardRepository(requireContext());
        for (DeckStore.Deck deck : DeckStore.load(requireContext())) {
            if (cards.contains(deck.id, lastInsight.word)) {
                saved = true;
                break;
            }
        }
        saveToDeckButton.setEnabled(true);
        saveToDeckButton.setText(saved ? "Đã lưu · Chọn bộ thẻ khác" : "Chọn bộ thẻ để lưu");
    }

    private boolean isWordSaved(String word) {
        String key = word == null ? "" : word.trim().toLowerCase(Locale.ROOT);
        for (SavedWord card : new LocalCardRepository(requireContext()).activeCards(null)) {
            String stored = card.word == null ? "" : card.word.trim().toLowerCase(Locale.ROOT);
            if (stored.equals(key)) return true;
        }
        return false;
    }

    private void saveWord() {
        if (lastInsight == null) {
            return;
        }
        List<DeckStore.Deck> decks = DeckStore.load(requireContext());
        if (decks.isEmpty()) {
            AppDialog.message(requireActivity(), "Chưa có bộ thẻ",
                    "Hãy tạo bộ thẻ trong Thư viện trước khi lưu từ.");
            return;
        }
        LocalCardRepository cards = new LocalCardRepository(requireContext());
        String[] options = new String[decks.size()];
        for (int i = 0; i < decks.size(); i++) {
            DeckStore.Deck deck = decks.get(i);
            options[i] = deck.name + (cards.contains(deck.id, lastInsight.word)
                    ? " · Đã có từ này" : "");
        }
        AppDialog.select(requireActivity(), "Lưu vào bộ thẻ", options,
                index -> saveWordToDeck(decks.get(index)));
    }

    private void saveWordToDeck(DeckStore.Deck deck) {
        if (lastInsight == null) return;
        SavedWord card = new SavedWord(lastInsight.word);
        card.deckId = deck.id;
        card.phonetic = lastInsight.phonetic;
        card.meaningVi = lastInsight.translatedWord;
        card.definitionEn = lastInsight.primaryDefinition();
        card.exampleEn = lastInsight.primaryExample();
        card.exampleVi = lastInsight.translatedExample;
        card.sentence = lastInsight.sentence;

        chooseDeck(card);
    }

    /** Cho người dùng chọn bộ thẻ khi có nhiều hơn một bộ. */
    private void chooseDeck(SavedWord card) {
        List<DeckStore.Deck> decks = SavedWords.decksWithCounts(requireContext());
        if (decks.size() <= 1) {
            saveToDeck(card, decks.isEmpty() ? null : decks.get(0).id);
            return;
        }

        String[] labels = new String[decks.size()];
        for (int i = 0; i < decks.size(); i++) {
            DeckStore.Deck deck = decks.get(i);
            labels[i] = deck.name + " · " + deck.total + " từ";
        }

        new MaterialAlertDialogBuilder(requireContext())
                .setTitle("Lưu vào bộ thẻ nào?")
                .setSingleChoiceItems(labels, 0, (dialog, which) -> {
                    dialog.dismiss();
                    saveToDeck(card, decks.get(which).id);
                })
                .setNegativeButton("Huỷ", null)
                .show();
    }

    private void saveToDeck(SavedWord card, String deckId) {
        if (deckId != null) card.deckId = deckId;
        saveToDeckButton.setEnabled(false);
        SavedWords.save(requireActivity(), card, new com.example.language_app.data.CardRepository.Callback() {
            @Override
            public void onSaved(SavedWord saved) {
                if (getView() == null) {
                    return;
                }
                updateSaveButton();
                AppDialog.message(requireActivity(), "Đã lưu từ",
                        "\"" + saved.word + "\" đã được lưu vào bộ thẻ " + deck.name + ".");
            }

            @Override
            public void onError(Exception error) {
                if (getView() == null) {
                    return;
                }
                saveToDeckButton.setEnabled(true);
                AppDialog.message(requireActivity(), "Chưa lưu được từ",
                        "Hãy thử lại sau.");
            }
        });
    }

    private void bindDefinitions(WordInsight insight) {
        definitionsContainer.removeAllViews();
        if (insight.senses.isEmpty()) {
            definitionsEmptyText.setVisibility(View.VISIBLE);
            definitionsEmptyText.setText(insight.dictionaryUnavailable
                    ? R.string.dictionary_unavailable
                    : R.string.definitions_empty);
            return;
        }

        definitionsEmptyText.setVisibility(View.GONE);
        ViewGroup parent = definitionsContainer;
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        int index = 1;
        for (DictionaryClient.Sense sense : insight.senses) {
            View item = inflater.inflate(R.layout.item_definition, parent, false);
            TextView definitionText = item.findViewById(R.id.definitionText);
            TextView exampleText = item.findViewById(R.id.exampleText);
            if (sense.partOfSpeech == null || sense.partOfSpeech.isEmpty()) {
                definitionText.setText(getString(R.string.definition_without_pos, index, sense.definition));
            } else {
                definitionText.setText(getString(R.string.definition_with_pos, index, sense.partOfSpeech, sense.definition));
            }
            if (sense.example != null && !sense.example.isEmpty()) {
                exampleText.setText(getString(R.string.quoted_text, sense.example));
                exampleText.setVisibility(View.VISIBLE);
            }
            parent.addView(item, new LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT));
            index++;
        }
    }

    private void askAi() {
        String question;
        if (sentence == null || sentence.isEmpty()) {
            question = "Explain the word \"" + word + "\" in Vietnamese. Give the part of speech, the meaning, and one example sentence with a Vietnamese translation.";
        } else {
            question = getString(R.string.word_ai_question, word, sentence);
        }

        Intent intent = new Intent(requireContext(), ChatActivity.class);
        intent.putExtra(ChatActivity.EXTRA_TEXT, sentence == null ? "" : sentence);
        intent.putExtra(ChatActivity.EXTRA_QUESTION, question);
        startActivity(intent);
        dismiss();
    }
}
