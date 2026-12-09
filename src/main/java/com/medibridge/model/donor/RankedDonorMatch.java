package com.medibridge.model.donor;

public class RankedDonorMatch implements Comparable<RankedDonorMatch> {
    private final BloodDonor donor;
    private final String matchType; // exact, compatible, universal_helper
    private final boolean sameCityOrPin;
    private final int approximateDistanceKm;
    private final EligibilityResult eligibility;
    private final int score;

    public RankedDonorMatch(BloodDonor donor, String matchType, boolean sameCityOrPin,
                            int approximateDistanceKm, EligibilityResult eligibility, int score) {
        this.donor = donor;
        this.matchType = matchType;
        this.sameCityOrPin = sameCityOrPin;
        this.approximateDistanceKm = approximateDistanceKm;
        this.eligibility = eligibility;
        this.score = score;
    }

    @Override
    public int compareTo(RankedDonorMatch other) {
        return Integer.compare(other.score, this.score);
    }

    public BloodDonor getDonor() { return donor; }
    public String getMatchType() { return matchType; }
    public boolean isSameCityOrPin() { return sameCityOrPin; }
    public int getApproximateDistanceKm() { return approximateDistanceKm; }
    public EligibilityResult getEligibility() { return eligibility; }
    public int getScore() { return score; }
}
