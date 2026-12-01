package com.liuyin.kb.service;

import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.springframework.stereotype.Component;

@Component
public class LexicalScorer {

    private static final Pattern HAN_SEQUENCE = Pattern.compile("\\p{IsHan}+");
    private static final Pattern LATIN_SEQUENCE = Pattern.compile("[a-z0-9][a-z0-9+#._-]{1,}");
    private static final Set<String> STOP_WORDS = Set.of(
            "什么", "哪个", "哪些", "一下", "怎么", "如何", "有没", "有没有", "可以", "帮我",
            "推荐", "收藏", "我的", "时候", "当时", "应该", "一个", "这个", "那个", "比较",
            "关于", "相关", "用于", "用来", "问题", "需要", "想要", "看看", "找找", "请问",
            "还是", "就是", "到底", "里面", "其中", "the", "and", "for", "with", "what",
            "how", "which", "that", "this", "have", "about", "from");

    public List<SearchCandidate> rank(String query, List<SearchCandidate> candidates, int limit) {
        if (candidates == null || candidates.isEmpty()) {
            return List.of();
        }
        Set<String> tokens = tokenize(query);
        String normalizedQuery = normalize(query);
        Map<Long, Double> scores = candidates.stream().collect(Collectors.toMap(
                SearchCandidate::entryId,
                candidate -> score(candidate, normalizedQuery, tokens)));

        return candidates.stream()
                .sorted(Comparator
                        .comparingDouble((SearchCandidate candidate) ->
                                scores.getOrDefault(candidate.entryId(), 0.0))
                        .reversed())
                .limit(Math.max(1, limit))
                .toList();
    }

    private double score(SearchCandidate candidate, String normalizedQuery, Set<String> tokens) {
        String title = normalize(candidate.title());
        String why = normalize(candidate.whySaved());
        String description = normalize(candidate.description());
        String platform = normalize(candidate.platform());
        String purpose = normalize(candidate.purposeName());
        String combined = String.join(" ", title, why, description, platform, purpose);

        double score = 0;
        for (String token : tokens) {
            int lengthWeight = Math.min(4, token.length());
            score += countOccurrences(title, token) * 3.0 * lengthWeight;
            score += countOccurrences(why, token) * 4.0 * lengthWeight;
            score += countOccurrences(description, token) * 1.0 * lengthWeight;
            score += countOccurrences(platform, token) * 1.0 * lengthWeight;
            score += countOccurrences(purpose, token) * 2.5 * lengthWeight;
        }
        if (!normalizedQuery.isBlank() && combined.contains(normalizedQuery)) {
            score += 18;
        }
        return score;
    }

    Set<String> tokenize(String query) {
        String normalized = normalize(query);
        Set<String> tokens = new LinkedHashSet<>();

        Matcher latin = LATIN_SEQUENCE.matcher(normalized);
        while (latin.find()) {
            String token = latin.group();
            if (token.length() >= 2 && !STOP_WORDS.contains(token)) {
                tokens.add(token);
            }
        }

        Matcher han = HAN_SEQUENCE.matcher(normalized);
        while (han.find()) {
            String sequence = han.group();
            if (sequence.length() >= 2 && !STOP_WORDS.contains(sequence)) {
                tokens.add(sequence);
            }
            for (int size = 2; size <= 4; size++) {
                for (int start = 0; start + size <= sequence.length(); start++) {
                    String token = sequence.substring(start, start + size);
                    if (!STOP_WORDS.contains(token)) {
                        tokens.add(token);
                    }
                }
            }
        }

        if (tokens.isEmpty() && normalized.length() >= 2) {
            tokens.add(normalized);
        }
        return tokens;
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return value.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").strip();
    }

    private int countOccurrences(String haystack, String needle) {
        if (haystack.isEmpty() || needle.isEmpty()) {
            return 0;
        }
        int count = 0;
        int index = 0;
        while ((index = haystack.indexOf(needle, index)) >= 0) {
            count++;
            index += needle.length();
        }
        return count;
    }
}
