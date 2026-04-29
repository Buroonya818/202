package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotNull;

public record PosterPublicationRequest(
    @NotNull Boolean publish
) {}
