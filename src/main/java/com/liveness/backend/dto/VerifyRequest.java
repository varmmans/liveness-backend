package com.liveness.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class VerifyRequest {

    @NotBlank(message = "Session ID is required")
    private String sessionId;

    @NotNull(message = "Completed gestures are required")
    @Size(min = 3, max = 3, message = "Exactly 3 gestures must be provided")
    private List<String> completedGestures;

    @NotNull(message = "Confidence score is required")
    @DecimalMin(value = "0.0", message = "Confidence score must be positive")
    private Double confidenceScore;

    @NotNull(message = "Timestamp is required")
    private Long timestamp;
}
