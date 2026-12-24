package org.example.krikbuzzlive.prediction;

import java.util.List;

/** { "leaderboard": [ ... ] } */
public record LeaderboardResponse(List<LeaderboardEntry> leaderboard) {}
