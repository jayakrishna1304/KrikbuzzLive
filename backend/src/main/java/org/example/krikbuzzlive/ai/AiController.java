package org.example.krikbuzzlive.ai;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class AiController {

    private final AiService aiService;

    @PostMapping("/test")
    public ResponseEntity<AiResponse> testAi(
            @Valid @RequestBody AiRequest request) {

        String answer =
                aiService.generateResponse(request.question());

        return ResponseEntity.ok(new AiResponse(answer));
    }

    public record AiRequest(
            @NotBlank String question
    ) {}

    public record AiResponse(
            String answer
    ) {}
}