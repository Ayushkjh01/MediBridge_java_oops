package com.medibridge.model.clinical;

public class EscalationAlert {
    private final String id;
    private final String patientId;
    private final String patientName;
    private final String reason;
    private final String severity; // critical or sos
    private final String timestamp;
    private boolean acknowledged;

    public EscalationAlert(String id, String patientId, String patientName, String reason,
                           String severity, String timestamp, boolean acknowledged) {
        this.id = id;
        this.patientId = patientId;
        this.patientName = patientName;
        this.reason = reason;
        this.severity = severity;
        this.timestamp = timestamp;
        this.acknowledged = acknowledged;
    }

    public void acknowledge() {
        this.acknowledged = true;
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getPatientName() { return patientName; }
    public String getReason() { return reason; }
    public String getSeverity() { return severity; }
    public String getTimestamp() { return timestamp; }
    public boolean isAcknowledged() { return acknowledged; }
}
