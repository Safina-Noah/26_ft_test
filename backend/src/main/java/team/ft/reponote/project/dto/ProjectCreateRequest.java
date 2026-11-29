package team.ft.reponote.project.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

public record ProjectCreateRequest(
    @NotBlank @Size(max = 100) @Pattern(regexp = "[A-Za-z0-9_.-]+")
    @Schema(example = "Safina-Noah") String owner,
    @NotBlank @Size(max = 200) @Pattern(regexp = "[A-Za-z0-9_.-]+")
    @Schema(example = "26_ft_test") String name) {}
