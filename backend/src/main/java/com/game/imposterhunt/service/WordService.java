package com.game.imposterhunt.service;

import jakarta.annotation.PostConstruct;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class WordService {

    public record WordEntry(String word, String category, String hint) {}

    private static final String DEFAULT_HINT =
            "Pay close attention to the other players' clues.";
    private static final String DEFAULT_CATEGORY = "General";

    private final List<String> words = new ArrayList<>();
    private final Map<String, WordEntry> entries = new LinkedHashMap<>();

    @PostConstruct
    public void loadWords() throws IOException {
        ClassPathResource resource = new ClassPathResource("words.txt");
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(resource.getInputStream(), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] parts = trimmed.split("\\|", 3);
                if (parts.length == 3) {
                    String word = parts[0].trim();
                    String category = parts[1].trim();
                    String hint = parts[2].trim();
                    if (!word.isEmpty() && !category.isEmpty() && !hint.isEmpty()) {
                        words.add(word);
                        entries.put(word, new WordEntry(word, category, hint));
                    }
                }
            }
        }
    }

    public String getRandomWord() {
        if (words.isEmpty()) {
            throw new IllegalStateException("No words loaded from words.txt");
        }
        return words.get(ThreadLocalRandom.current().nextInt(words.size()));
    }

    public String getHint(String word) {
        if (word == null) {
            return DEFAULT_HINT;
        }
        WordEntry entry = entries.get(word);
        return entry != null ? entry.hint() : DEFAULT_HINT;
    }

    public String getCategory(String word) {
        if (word == null) {
            return DEFAULT_CATEGORY;
        }
        WordEntry entry = entries.get(word);
        return entry != null ? entry.category() : DEFAULT_CATEGORY;
    }

    public int getWordCount() {
        return words.size();
    }
}
