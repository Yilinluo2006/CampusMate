package cn.campusmate.activity;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.Set;

public record ActivityDraft(
        @NotNull Long categoryId,
        @NotBlank @Size(max = 100) String title,
        @NotBlank @Size(max = 3000) String description,
        @Size(max = 512) String coverUrl,
        @NotBlank @Size(max = 64) String area,
        @NotBlank @Size(max = 160) String location,
        @NotNull @Future Instant signupDeadline,
        @NotNull Instant startsAt,
        @NotNull Instant endsAt,
        @NotNull @Positive Integer capacity,
        @Pattern(regexp = "REVIEW|DIRECT") String joinMode,
        @Size(max = 24) Set<@NotNull Long> tagIds) {}
