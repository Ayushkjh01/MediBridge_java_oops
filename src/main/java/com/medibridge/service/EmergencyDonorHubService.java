package com.medibridge.service;

import com.medibridge.model.donor.*;
import com.medibridge.model.enums.BloodGroup;
import com.medibridge.model.enums.EligibilityStatus;
import com.medibridge.model.enums.RequestStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.*;
import java.util.regex.Pattern;

/**
 * Business logic for the Emergency Blood & Organ Donor Hub.
 */
public class EmergencyDonorHubService {
    private static final Pattern AADHAAR_PATTERN = Pattern.compile("\\b\\d{4}\\s?\\d{4}\\s?\\d{4}\\b");

    public String normalizeMobile(String mobile) {
        if (mobile == null) return "";
        String digits = mobile.replaceAll("[^0-9]", "");
        return digits.length() > 10 ? digits.substring(digits.length() - 10) : digits;
    }

    public String maskPhoneNumber(String mobile) {
        String digits = normalizeMobile(mobile);
        if (digits.length() < 4) return "+91 ***** ****";
        return "+91 " + digits.substring(0, 2) + "*** **" + digits.substring(digits.length() - 3);
    }

    public boolean canDonateBlood(BloodGroup donorGroup, BloodGroup needed) {
        return donorGroup.canDonateTo(needed);
    }

    public EligibilityResult evaluateDonorEligibility(int age, String sex, double weightKg,
                                                      String lastDonationDate, EligibilityQuestions questions,
                                                      DonationRulesConfig config, LocalDate todayUtc) {
        List<String> reasons = new ArrayList<>();
        String nextEligibleDate = null;
        DonationRulesConfig cfg = config != null ? config : DonationRulesConfig.defaultRules();
        LocalDate today = todayUtc != null ? todayUtc : LocalDate.now(ZoneOffset.UTC);

        if (age < cfg.getMinAgeYears()) {
            reasons.add("Minimum age for blood donation is " + cfg.getMinAgeYears() + " years.");
        } else if (age > cfg.getMaxAgeYears()) {
            reasons.add("Maximum age for routine blood donation is " + cfg.getMaxAgeYears() + " years.");
        }

        if (weightKg < cfg.getMinWeightKg()) {
            reasons.add("Minimum weight required is " + cfg.getMinWeightKg() + " kg.");
        }

        if (!questions.isNoFeverOrInfection()) {
            reasons.add("Wait until any fever or active infection has fully recovered.");
        }
        if (!questions.isNotPregnantOrBreastfeeding()) {
            reasons.add("Not eligible during pregnancy or active breastfeeding.");
        }
        if (!questions.isNoRecentProcedure6Months()) {
            reasons.add("Must wait at least " + cfg.getRecentProcedureMonths() + " months after surgery, tattoo, or piercing.");
        }

        if (lastDonationDate != null && lastDonationDate.matches("\\d{4}-\\d{2}-\\d{2}")) {
            int gapMonths = switch (sex == null ? "other" : sex.toLowerCase(Locale.ROOT)) {
                case "male" -> cfg.getWholeBloodGapMonthsMen();
                case "female" -> cfg.getWholeBloodGapMonthsWomen();
                default -> cfg.getWholeBloodGapMonthsOther();
            };
            LocalDate last = LocalDate.parse(lastDonationDate);
            LocalDate eligibleAfter = last.plusMonths(gapMonths);
            if (eligibleAfter.isAfter(today)) {
                reasons.add("Donation gap of " + gapMonths + " months not yet complete since " + lastDonationDate + ".");
                nextEligibleDate = eligibleAfter.toString();
            }
        }

        if (!reasons.isEmpty()) {
            return new EligibilityResult(EligibilityStatus.NOT_ELIGIBLE, reasons, nextEligibleDate);
        }

        if (!questions.isNoOngoingDisqualifyingTreatment() || questions.isUnsureMedicalCondition()) {
            return new EligibilityResult(
                    EligibilityStatus.ASK_DOCTOR,
                    List.of("Ongoing medication or medical treatment should be reviewed by a blood bank medical officer before donating."),
                    null
            );
        }

        return new EligibilityResult(EligibilityStatus.ELIGIBLE, List.of(), null);
    }

    public int estimateDistanceKm(String requestCity, String requestPin, String donorCity, String donorPin) {
        String cleanReqPin = requestPin == null ? "" : requestPin.replaceAll("[^0-9]", "");
        String cleanDonPin = donorPin == null ? "" : donorPin.replaceAll("[^0-9]", "");

        if (cleanReqPin.length() == 6 && cleanDonPin.length() == 6) {
            if (cleanReqPin.equals(cleanDonPin)) return 2;
            if (cleanReqPin.substring(0, 4).equals(cleanDonPin.substring(0, 4))) {
                int diff = Math.abs(Integer.parseInt(cleanReqPin.substring(4)) - Integer.parseInt(cleanDonPin.substring(4)));
                return Math.min(18, Math.max(3, (int) Math.round(diff * 0.4) + 3));
            }
            if (cleanReqPin.substring(0, 3).equals(cleanDonPin.substring(0, 3))) {
                return 12;
            }
        }

        String rCity = requestCity == null ? "" : requestCity.trim().toLowerCase(Locale.ROOT);
        String dCity = donorCity == null ? "" : donorCity.trim().toLowerCase(Locale.ROOT);
        if (!rCity.isEmpty() && !dCity.isEmpty() && (rCity.equals(dCity) || rCity.contains(dCity) || dCity.contains(rCity))) {
            return 8;
        }
        return 35;
    }

    public List<RankedDonorMatch> rankMatchingDonors(BloodRequest request, List<BloodDonor> donors,
                                                     DonationRulesConfig config, LocalDate todayUtc) {
        List<RankedDonorMatch> matches = new ArrayList<>();
        for (BloodDonor donor : donors) {
            if (!canDonateBlood(donor.getBloodGroup(), request.getBloodGroupNeeded())) {
                continue;
            }

            String matchType = request.getBloodGroupNeeded() == BloodGroup.UNSURE
                    ? "universal_helper"
                    : (donor.getBloodGroup() == request.getBloodGroupNeeded() ? "exact" : "compatible");

            int dist = estimateDistanceKm(request.getCity(), request.getPinCode(), donor.getCity(), donor.getPinCode());
            boolean samePin = request.getPinCode() != null && !request.getPinCode().isBlank()
                    && request.getPinCode().equals(donor.getPinCode());
            boolean sameCity = request.getCity() != null && !request.getCity().isBlank()
                    && donor.getCity().trim().equalsIgnoreCase(request.getCity().trim());
            boolean sameCityOrPin = samePin || sameCity;

            EligibilityResult elig = evaluateDonorEligibility(
                    donor.getAge(), donor.getSex(), donor.getWeightKg(),
                    donor.getLastDonationDate(), donor.getEligibilityQuestions(), config, todayUtc);

            int score = 0;
            if ("exact".equals(matchType)) score += 1000;
            else if ("universal_helper".equals(matchType) && donor.getBloodGroup() == BloodGroup.O_NEG) score += 900;
            else score += 500;

            if (samePin) score += 250;
            else if (sameCityOrPin) score += 180;

            if (donor.isAvailableNow() && !donor.isAlertsPaused()) score += 100;
            if (elig.getStatus() == EligibilityStatus.ELIGIBLE) score += 60;
            else if (elig.getStatus() == EligibilityStatus.ASK_DOCTOR) score += 20;

            score -= Math.min(50, dist);
            matches.add(new RankedDonorMatch(donor, matchType, sameCityOrPin, dist, elig, score));
        }

        Collections.sort(matches);
        return matches;
    }

    public boolean canCreateRequestForMobile(List<BloodRequest> requests, String mobile,
                                             DonationRulesConfig config, LocalDate todayUtc) {
        String norm = normalizeMobile(mobile);
        if (norm.isEmpty()) return false;
        String todayStr = (todayUtc != null ? todayUtc : LocalDate.now(ZoneOffset.UTC)).toString();
        long count = requests.stream()
                .filter(r -> normalizeMobile(r.getRequesterMobile()).equals(norm))
                .filter(r -> r.getCreatedAt() != null && r.getCreatedAt().startsWith(todayStr))
                .filter(r -> r.getStatus().isActiveOpen())
                .count();
        return count < config.getMaxOpenRequestsPerMobilePerDay();
    }

    public boolean canAlertDonorToday(List<EmergencyAlertRecord> logs, String donorId,
                                      DonationRulesConfig config, LocalDate todayUtc) {
        String todayStr = (todayUtc != null ? todayUtc : LocalDate.now(ZoneOffset.UTC)).toString();
        long count = logs.stream()
                .filter(a -> a.getDonorId().equals(donorId))
                .filter(a -> a.getTimestamp() != null && a.getTimestamp().startsWith(todayStr))
                .filter(a -> "Sent".equals(a.getStatus()) || "Preview only".equals(a.getStatus()) || "Queued".equals(a.getStatus()))
                .count();
        return count < config.getMaxAlertsPerDonorPerDay();
    }

    public int expireStaleRequests(List<BloodRequest> requests, Instant now) {
        Instant ref = now != null ? now : Instant.now();
        int expired = 0;
        for (BloodRequest req : requests) {
            if ((req.getStatus() == RequestStatus.OPEN || req.getStatus() == RequestStatus.DONORS_NOTIFIED)
                    && req.getExpiresAt() != null) {
                Instant exp = Instant.parse(req.getExpiresAt());
                if (!exp.isAfter(ref)) {
                    req.setStatus(RequestStatus.EXPIRED);
                    expired++;
                }
            }
        }
        return expired;
    }

    public List<String> validateOrganPledge(String fullName, int age, String city, String mobile,
                                            boolean allSuitableOrgans, List<String> organs,
                                            String nextOfKinName, String nextOfKinRelationship,
                                            String nextOfKinMobile, boolean familyInformedConfirmed,
                                            boolean consentChecked, String typedSignature, String medicalNotes) {
        List<String> errors = new ArrayList<>();
        if (fullName == null || fullName.isBlank()) errors.add("Full name is required.");
        if (age < 18) errors.add("You must be 18 years or older to register an organ donor pledge.");
        if (city == null || city.isBlank()) errors.add("City is required.");
        if (normalizeMobile(mobile).length() < 10) errors.add("A valid 10-digit mobile number is required.");
        if (!allSuitableOrgans && (organs == null || organs.isEmpty())) {
            errors.add("Select at least one organ/tissue or choose 'All suitable organs and tissues'.");
        }
        if (nextOfKinName == null || nextOfKinName.isBlank()
                || nextOfKinRelationship == null || nextOfKinRelationship.isBlank()
                || normalizeMobile(nextOfKinMobile).length() < 10) {
            errors.add("Next of kin / witness name, relationship, and valid 10-digit mobile number are required.");
        }
        if (!familyInformedConfirmed) errors.add("Please confirm that you have informed your family about your wish.");
        if (!consentChecked) errors.add("Please check the voluntary pledge consent box.");
        if (typedSignature == null || typedSignature.isBlank()) errors.add("Please type your name as your signature.");
        if (medicalNotes != null && AADHAAR_PATTERN.matcher(medicalNotes).find()) {
            errors.add("Do not enter Aadhaar or government ID numbers in the notes field.");
        }
        return errors;
    }

    public String generatePledgeCode(int existingCount, Instant now) {
        Instant ts = now != null ? now : Instant.now();
        int year = ts.atZone(ZoneOffset.UTC).getYear();
        long mod = Math.abs((existingCount * 733L + ts.toEpochMilli() % 8999L) % 8999L);
        int suffix = (int) (1000 + mod);
        return String.format("MB-ODP-%d-%04d", year, suffix);
    }

    public List<BloodRequest> filterAndSortRequests(List<BloodRequest> requests, String statusFilter,
                                                    BloodGroup bloodGroupFilter, String cityQuery,
                                                    String urgencyFilter, String sortBy,
                                                    String refCity, String refPin) {
        String search = cityQuery == null ? "" : cityQuery.trim().toLowerCase(Locale.ROOT);
        List<BloodRequest> filtered = new ArrayList<>();

        for (BloodRequest r : requests) {
            if ("open".equalsIgnoreCase(statusFilter) && !r.getStatus().isActiveOpen()) continue;
            if ("fulfilled".equalsIgnoreCase(statusFilter) && r.getStatus() != RequestStatus.FULFILLED) continue;
            if ("expired".equalsIgnoreCase(statusFilter)
                    && r.getStatus() != RequestStatus.EXPIRED && r.getStatus() != RequestStatus.CANCELLED) continue;

            if (bloodGroupFilter != null && bloodGroupFilter != BloodGroup.UNSURE
                    && r.getBloodGroupNeeded() != bloodGroupFilter) continue;

            if (urgencyFilter != null && !urgencyFilter.isBlank() && !"all".equalsIgnoreCase(urgencyFilter)
                    && !r.getUrgency().getCode().equalsIgnoreCase(urgencyFilter)) continue;

            if (!search.isEmpty()) {
                String hay = (r.getCity() + " " + r.getPinCode() + " " + r.getHospitalName()).toLowerCase(Locale.ROOT);
                if (!hay.contains(search)) continue;
            }
            filtered.add(r);
        }

        filtered.sort((a, b) -> {
            if ("nearest".equalsIgnoreCase(sortBy)) {
                int dA = estimateDistanceKm(a.getCity(), a.getPinCode(),
                        refCity != null ? refCity : "Bengaluru", refPin != null ? refPin : "560038");
                int dB = estimateDistanceKm(b.getCity(), b.getPinCode(),
                        refCity != null ? refCity : "Bengaluru", refPin != null ? refPin : "560038");
                if (dA != dB) return Integer.compare(dA, dB);
            }
            int uDiff = Integer.compare(b.getUrgency().getWeight(), a.getUrgency().getWeight());
            if (uDiff != 0) return uDiff;
            return b.getCreatedAt().compareTo(a.getCreatedAt());
        });

        return filtered;
    }
}
