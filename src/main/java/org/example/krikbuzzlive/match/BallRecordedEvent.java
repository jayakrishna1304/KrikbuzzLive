package org.example.krikbuzzlive.match;

/**
 * Published after a ball is saved. Next steps plug in here:
 * WebSocket broadcast, prediction scoring, AI commentary. The simulator knows none of them.
 */
public record BallRecordedEvent(BallDto ball, boolean overCompleted) {}
