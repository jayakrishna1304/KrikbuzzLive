package org.example.krikbuzzlive.prediction;

import java.util.List;

/** WebSocket push: {"type":"leaderboard", ...} after every scored over. */
public record LeaderboardMessage(String type, String matchId, List<LeaderboardEntry> leaderboard) {}
