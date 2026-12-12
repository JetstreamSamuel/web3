package com.app.model;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record Point(
    @NotNull @Min(-5) @Max(3) Integer x,
    @NotNull @DecimalMin(value = "-3", inclusive = false)
    @DecimalMax(value = "5", inclusive = false) BigDecimal y,
    @NotNull @DecimalMin(value = "1", inclusive = false)
    @DecimalMax(value = "4", inclusive = false) BigDecimal r
) {}
