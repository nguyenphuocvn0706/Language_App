package com.example.language_app.utils;

import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.List;

public class LemmaUtilsTest {

    @Test
    public void runningFindsRun() {
        List<String> candidates = LemmaUtils.lemmaCandidates("running");
        assertTrue(candidates.contains("running"));
        assertTrue(candidates.contains("run"));
    }

    @Test
    public void studiesFindsStudy() {
        assertTrue(LemmaUtils.lemmaCandidates("studies").contains("study"));
    }

    @Test
    public void boxesFindsBox() {
        assertTrue(LemmaUtils.lemmaCandidates("boxes").contains("box"));
    }

    @Test
    public void possessiveFindsBaseWord() {
        assertTrue(LemmaUtils.lemmaCandidates("keeper's").contains("keeper"));
    }

    @Test
    public void irregularVerbsFindTheirBaseForm() {
        assertTrue(LemmaUtils.lemmaCandidates("gave").contains("give"));
        assertTrue(LemmaUtils.lemmaCandidates("broke").contains("break"));
        assertTrue(LemmaUtils.lemmaCandidates("ran").contains("run"));
        assertTrue(LemmaUtils.lemmaCandidates("stood").contains("stand"));
        assertTrue(LemmaUtils.lemmaCandidates("took").contains("take"));
    }

    @Test
    public void emptyWordHasNoCandidates() {
        assertTrue(LemmaUtils.lemmaCandidates("").isEmpty());
        assertTrue(LemmaUtils.lemmaCandidates(null).isEmpty());
    }
}
