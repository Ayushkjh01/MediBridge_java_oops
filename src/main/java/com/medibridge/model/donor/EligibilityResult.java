package com.medibridge.model.donor;

import com.medibridge.model.enums.EligibilityStatus;

import java.util.List;

public class EligibilityResult {
    private final EligibilityStatus status;
    private final List<String> reasons;
    private final String nextEligibleDate;

    public EligibilityResult(EligibilityStatus status, List<String> reasons, String nextEligibleDate) {
        this.status = status;
        this.reasons = reasons != null ? reasons : List.of();
        this.nextEligibleDate = nextEligibleDate;
    }

    public EligibilityStatus getStatus() { return status; }
    public List<String> getReasons() { return reasons; }
    public String getNextEligibleDate() { return nextEligibleDate; }
}
