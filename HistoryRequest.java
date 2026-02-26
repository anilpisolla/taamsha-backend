package com.taamsha.dto.request;

import com.taamsha.model.enums.HistoryEra;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public final class HistoryRequest {

    private HistoryRequest() {}

    public record CreateOrUpdate(

            @NotNull(message = "Era is required")
            HistoryEra era,

            short sortOrder,

            @NotBlank(message = "Telugu title is required")
            @Size(max = 255)
            String titleTe,

            @Size(max = 255)
            String titleEn,

            @NotBlank(message = "Telugu summary is required")
            String summaryTe,

            String summaryEn,

            @NotBlank(message = "Telugu body is required")
            String bodyTe,

            String bodyEn,

            String featuredImage,
            String imageCaption,
            String approximateYear,
            String sources,
            List<String> tags,
            boolean featured
    ) {}
}
