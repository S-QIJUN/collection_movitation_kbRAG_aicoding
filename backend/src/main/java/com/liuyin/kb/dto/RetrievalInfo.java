package com.liuyin.kb.dto;

public record RetrievalInfo(
        String mode,
        boolean semanticUsed,
        String model,
        int semanticCandidates,
        int lexicalCandidates,
        int candidateCount) {

    public static RetrievalInfo lexical(String model, int lexicalCandidates, int candidateCount) {
        return new RetrievalInfo("lexical", false, model, 0, lexicalCandidates, candidateCount);
    }

    public static RetrievalInfo hybrid(String model,
                                       int semanticCandidates,
                                       int lexicalCandidates,
                                       int candidateCount) {
        return new RetrievalInfo("hybrid", true, model, semanticCandidates, lexicalCandidates, candidateCount);
    }
}
