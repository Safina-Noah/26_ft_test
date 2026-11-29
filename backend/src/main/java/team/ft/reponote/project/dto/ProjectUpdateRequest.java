package team.ft.reponote.project.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import io.swagger.v3.oas.annotations.media.Schema;

// GitHub identity/branch are synchronized metadata; users edit their local description.
public record ProjectUpdateRequest(
    @NotNull @Size(max = 2000)
    @Schema(example = "코드와 기여 내역을 정리하는 면접 준비 프로젝트") String description) {}
