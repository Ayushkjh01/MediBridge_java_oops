package com.medibridge.model.donor;

public class DonationRulesConfig {
    private int wholeBloodGapMonthsMen = 3;
    private int wholeBloodGapMonthsWomen = 4;
    private int wholeBloodGapMonthsOther = 4;
    private int plateletGapDays = 14;
    private int plasmaGapDays = 28;
    private int minAgeYears = 18;
    private int maxAgeYears = 65;
    private int minWeightKg = 45;
    private int recentProcedureMonths = 6;
    private int defaultRequestExpiryHours = 24;
    private int maxOpenRequestsPerMobilePerDay = 3;
    private int maxAlertsPerDonorPerDay = 3;
    private int quietStartHour = 22;
    private int quietEndHour = 7;

    public static DonationRulesConfig defaultRules() {
        return new DonationRulesConfig();
    }

    public int getWholeBloodGapMonthsMen() { return wholeBloodGapMonthsMen; }
    public int getWholeBloodGapMonthsWomen() { return wholeBloodGapMonthsWomen; }
    public int getWholeBloodGapMonthsOther() { return wholeBloodGapMonthsOther; }
    public int getPlateletGapDays() { return plateletGapDays; }
    public int getPlasmaGapDays() { return plasmaGapDays; }
    public int getMinAgeYears() { return minAgeYears; }
    public int getMaxAgeYears() { return maxAgeYears; }
    public int getMinWeightKg() { return minWeightKg; }
    public int getRecentProcedureMonths() { return recentProcedureMonths; }
    public int getDefaultRequestExpiryHours() { return defaultRequestExpiryHours; }
    public int getMaxOpenRequestsPerMobilePerDay() { return maxOpenRequestsPerMobilePerDay; }
    public int getMaxAlertsPerDonorPerDay() { return maxAlertsPerDonorPerDay; }
    public int getQuietStartHour() { return quietStartHour; }
    public int getQuietEndHour() { return quietEndHour; }
}
