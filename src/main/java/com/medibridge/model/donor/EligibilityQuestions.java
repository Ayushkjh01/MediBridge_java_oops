package com.medibridge.model.donor;

public class EligibilityQuestions {
    private final boolean noFeverOrInfection;
    private final boolean notPregnantOrBreastfeeding;
    private final boolean noRecentProcedure6Months;
    private final boolean noOngoingDisqualifyingTreatment;
    private final boolean unsureMedicalCondition;

    public EligibilityQuestions(boolean noFeverOrInfection, boolean notPregnantOrBreastfeeding,
                                boolean noRecentProcedure6Months, boolean noOngoingDisqualifyingTreatment,
                                boolean unsureMedicalCondition) {
        this.noFeverOrInfection = noFeverOrInfection;
        this.notPregnantOrBreastfeeding = notPregnantOrBreastfeeding;
        this.noRecentProcedure6Months = noRecentProcedure6Months;
        this.noOngoingDisqualifyingTreatment = noOngoingDisqualifyingTreatment;
        this.unsureMedicalCondition = unsureMedicalCondition;
    }

    public static EligibilityQuestions allEligible() {
        return new EligibilityQuestions(true, true, true, true, false);
    }

    public boolean isNoFeverOrInfection() { return noFeverOrInfection; }
    public boolean isNotPregnantOrBreastfeeding() { return notPregnantOrBreastfeeding; }
    public boolean isNoRecentProcedure6Months() { return noRecentProcedure6Months; }
    public boolean isNoOngoingDisqualifyingTreatment() { return noOngoingDisqualifyingTreatment; }
    public boolean isUnsureMedicalCondition() { return unsureMedicalCondition; }
}
