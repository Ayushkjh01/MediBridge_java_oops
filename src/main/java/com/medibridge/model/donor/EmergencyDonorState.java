package com.medibridge.model.donor;

import java.util.ArrayList;
import java.util.List;

public class EmergencyDonorState {
    private final List<BloodDonor> donors = new ArrayList<>();
    private final List<BloodRequest> requests = new ArrayList<>();
    private final List<OrganPledge> organPledges = new ArrayList<>();
    private final List<EmergencyAlertRecord> alertLogs = new ArrayList<>();

    public List<BloodDonor> getDonors() { return donors; }
    public List<BloodRequest> getRequests() { return requests; }
    public List<OrganPledge> getOrganPledges() { return organPledges; }
    public List<EmergencyAlertRecord> getAlertLogs() { return alertLogs; }
}
