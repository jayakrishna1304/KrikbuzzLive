package org.example.krikbuzzlive.prediction;

public record LeaderboardEntry(int rank, Long userId, String name, long points, long oversScored, long exactHits) {}
