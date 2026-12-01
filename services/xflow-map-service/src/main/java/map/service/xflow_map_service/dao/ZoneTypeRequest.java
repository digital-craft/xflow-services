package map.service.xflow_map_service.dao;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ZoneTypeRequest(
        @NotBlank(message = "The code is required")
        @Size(max = 100, message = "The code must not exceed 100 characters")
        String code,

        @NotBlank(message = "The label is required")
        @Size(max = 100, message = "The label must not exceed 100 characters")
        String label,

        @NotBlank(message = "The color is required")
        @Size(max = 100, message = "The color must not exceed 100 characters")
        String color
) {}