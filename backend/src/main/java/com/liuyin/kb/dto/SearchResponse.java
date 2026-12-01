package com.liuyin.kb.dto;

public record SearchResponse(
        boolean matched,
        SearchHit hit,
        String message,
        RetrievalInfo retrieval) {

    public static SearchResponse found(SearchHit hit, RetrievalInfo retrieval) {
        return new SearchResponse(true, hit, null, retrieval);
    }

    public static SearchResponse notFound(String message) {
        return new SearchResponse(false, null, message, null);
    }

    public static SearchResponse notFound(String message, RetrievalInfo retrieval) {
        return new SearchResponse(false, null, message, retrieval);
    }
}
