package org.example.krikbuzzlive.chat;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** The contract: { text } */
public record ChatRequest(@NotBlank @Size(max = 500) String text) {}
