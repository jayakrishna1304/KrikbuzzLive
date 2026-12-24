package org.example.krikbuzzlive.chat;

import java.util.List;

public record ChatHistoryResponse(List<ChatMessageDto> messages) {}
