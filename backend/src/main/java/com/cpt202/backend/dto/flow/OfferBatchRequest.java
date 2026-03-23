package com.cpt202.backend.dto.flow;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import lombok.Data;

@Data
public class OfferBatchRequest {

    @NotBlank
    private String projectCode;

    private List<Long> offerApplicationIds;
    private List<Long> waitlistApplicationIds;
    private List<Long> rejectApplicationIds;
}
