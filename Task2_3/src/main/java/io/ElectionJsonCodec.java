package io;

import com.fasterxml.jackson.databind.ObjectMapper;
import model.*;

import java.io.IOException;
import java.util.*;

/**
 * Сериализация/десериализация Election в/из JSON через Jackson.
 * При загрузке Candidate резолвятся по id к объектам из списка candidates,
 * чтобы Ballot содержал те же ссылки, что Election.candidates.
 */
public final class ElectionJsonCodec {

    private final ObjectMapper mapper;

    public ElectionJsonCodec() {
        this.mapper = new ObjectMapper();
    }

    public ElectionJsonCodec(ObjectMapper mapper) {
        if (mapper == null) throw new IllegalArgumentException("mapper is null");
        this.mapper = mapper;
    }

    // ---------- сериализация ----------

    public String toJson(Election election) throws IOException {
        if (election == null) throw new IllegalArgumentException("election is null");
        ElectionJson dto = toDto(election);
        return mapper.writerWithDefaultPrettyPrinter().writeValueAsString(dto);
    }

    public ElectionJson toDto(Election election) {
        List<ElectionJson.CandidateJson> candidates = election.candidates().stream()
                .map(c -> new ElectionJson.CandidateJson(c.id(), c.name()))
                .toList();

        List<ElectionJson.BallotJson> ballots = election.ballots().stream()
                .map(b -> new ElectionJson.BallotJson(
                        b.ranking().stream().map(Candidate::id).toList()))
                .toList();

        return new ElectionJson(candidates, ballots);
    }

    // ---------- десериализация ----------

    public Election fromJson(String json) throws IOException {
        if (json == null || json.isBlank())
            throw new IllegalArgumentException("json is null or blank");
        ElectionJson dto = mapper.readValue(json, ElectionJson.class);
        return fromDto(dto);
    }

    public Election fromDto(ElectionJson dto) {
        if (dto == null) throw new IllegalArgumentException("dto is null");
        if (dto.candidates() == null || dto.candidates().isEmpty())
            throw new IllegalArgumentException("candidates is null or empty");
        if (dto.ballots() == null || dto.ballots().isEmpty())
            throw new IllegalArgumentException("ballots is null or empty");

        // 1. собрать Candidate и карту id -> Candidate
        Map<String, Candidate> byId = new LinkedHashMap<>();
        List<Candidate> candidates = new ArrayList<>();
        for (ElectionJson.CandidateJson cj : dto.candidates()) {
            if (cj == null || cj.id() == null || cj.name() == null)
                throw new IllegalArgumentException("candidate has null field");
            Candidate c = new Candidate(cj.id(), cj.name());
            if (byId.putIfAbsent(c.id(), c) != null)
                throw new IllegalArgumentException("duplicate candidate id: " + c.id());
            candidates.add(c);
        }

        // 2. резолвить id -> Candidate в каждом бюллетене
        List<Ballot> ballots = new ArrayList<>();
        for (ElectionJson.BallotJson bj : dto.ballots()) {
            if (bj == null || bj.ranking() == null || bj.ranking().isEmpty())
                throw new IllegalArgumentException("ballot ranking is null or empty");
            List<Candidate> ranking = new ArrayList<>(bj.ranking().size());
            for (String id : bj.ranking()) {
                Candidate c = byId.get(id);
                if (c == null)
                    throw new IllegalArgumentException("ballot refers to unknown candidate id: " + id);
                ranking.add(c);
            }
            ballots.add(new Ballot(ranking));
        }

        return new Election(candidates, ballots);
    }
}