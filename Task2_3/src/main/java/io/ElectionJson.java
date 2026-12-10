package io;

import java.util.List;

/** DTO для сериализации Election в JSON. */
public record ElectionJson(
        List<CandidateJson> candidates,
        List<BallotJson> ballots
) {
    public record CandidateJson(String id, String name) {}

    /** Бюллетень как список id кандидатов */
    public record BallotJson(List<String> ranking) {}
}