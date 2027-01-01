package com.vistula.kanban.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** JSON body for creating and editing a task. Wrong values are answered with 400. */
public record TaskRequest(
        @NotBlank @Size(max = 150) String title,
        @Size(max = 1000) String description,
        @NotNull @Pattern(regexp = "LOW|MEDIUM|HIGH") String priority,
        LocalDate dueDate) {
}
