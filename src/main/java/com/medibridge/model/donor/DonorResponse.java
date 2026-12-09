package com.medibridge.model.donor;

import com.medibridge.model.enums.BloodGroup;

public class DonorResponse {
    private final String id;
    private final String donorId;
    private final String donorFirstName;
    private final BloodGroup donorBloodGroup;
    private final String donorArea;
    private final String donorMobile; // revealed ONLY after donor accepts
    private final int approximateDistanceKm;
    private final String confirmedTime;
    private final String confirmedPlace;
    private final String respondedAt;
    private final boolean contactRevealed;

    public DonorResponse(String id, String donorId, String donorFirstName, BloodGroup donorBloodGroup,
                         String donorArea, String donorMobile, int approximateDistanceKm,
                         String confirmedTime, String confirmedPlace, String respondedAt,
                         boolean contactRevealed) {
        this.id = id;
        this.donorId = donorId;
        this.donorFirstName = donorFirstName;
        this.donorBloodGroup = donorBloodGroup;
        this.donorArea = donorArea;
        this.donorMobile = donorMobile;
        this.approximateDistanceKm = approximateDistanceKm;
        this.confirmedTime = confirmedTime;
        this.confirmedPlace = confirmedPlace;
        this.respondedAt = respondedAt;
        this.contactRevealed = contactRevealed;
    }

    public String getId() { return id; }
    public String getDonorId() { return donorId; }
    public String getDonorFirstName() { return donorFirstName; }
    public BloodGroup getDonorBloodGroup() { return donorBloodGroup; }
    public String getDonorArea() { return donorArea; }
    public String getDonorMobile() { return donorMobile; }
    public int getApproximateDistanceKm() { return approximateDistanceKm; }
    public String getConfirmedTime() { return confirmedTime; }
    public String getConfirmedPlace() { return confirmedPlace; }
    public String getRespondedAt() { return respondedAt; }
    public boolean isContactRevealed() { return contactRevealed; }
}
