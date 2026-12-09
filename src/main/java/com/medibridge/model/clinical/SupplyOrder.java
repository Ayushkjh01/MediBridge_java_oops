package com.medibridge.model.clinical;

import com.medibridge.model.enums.OrderItemType;
import com.medibridge.model.enums.OrderStatus;

public class SupplyOrder {
    private final String id;
    private final String patientId;
    private final String doctorId;
    private final OrderItemType itemType;
    private final String itemName;
    private final String instructions;
    private OrderStatus status;
    private final String createdAt;

    public SupplyOrder(String id, String patientId, String doctorId, OrderItemType itemType,
                       String itemName, String instructions, OrderStatus status, String createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.doctorId = doctorId;
        this.itemType = itemType;
        this.itemName = itemName;
        this.instructions = instructions;
        this.status = status != null ? status : OrderStatus.REQUESTED;
        this.createdAt = createdAt;
    }

    public void advanceStatus() {
        this.status = this.status.next();
    }

    public String getId() { return id; }
    public String getPatientId() { return patientId; }
    public String getDoctorId() { return doctorId; }
    public OrderItemType getItemType() { return itemType; }
    public String getItemName() { return itemName; }
    public String getInstructions() { return instructions; }
    public OrderStatus getStatus() { return status; }
    public String getCreatedAt() { return createdAt; }
}
