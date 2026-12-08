package com.codereview.workspace;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties("app.workspace")
public record WorkspaceLimits(
    @DefaultValue("500") @Min(1) @Max(10000) int maxFiles,
    @DefaultValue("262144") @Min(1) @Max(16777216) int maxFileBytes,
    @DefaultValue("8388608") @Min(1) @Max(67108864) int maxTotalBytes,
    @DefaultValue("16777216") @Min(1) @Max(67108864) int maxArchiveBytes,
    @DefaultValue("4000") @Min(1) @Max(50000) int maxArchiveEntries,
    @DefaultValue("8") @Min(1) @Max(64) int maxWorkspaces,
    @DefaultValue("60") @Min(1) int idleMinutes) {}
