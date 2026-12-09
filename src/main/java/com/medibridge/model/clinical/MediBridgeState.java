package com.medibridge.model.clinical;

import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;
import com.medibridge.model.users.VillageHealthWorker;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Aggregate root holding the shared MediBridge state between Doctors, Patients, and CHWs.
 */
public class MediBridgeState {
    private final List<Doctor> doctors;
    private VillageHealthWorker villageHealthWorker;
    private final List<Patient> patients;
    private final List<Appointment> appointments;
    private final List<SupplyOrder> orders;
    private final List<EscalationAlert> escalations;

    public MediBridgeState(List<Doctor> doctors, VillageHealthWorker villageHealthWorker,
                           List<Patient> patients, List<Appointment> appointments,
                           List<SupplyOrder> orders, List<EscalationAlert> escalations) {
        this.doctors = new ArrayList<>(doctors != null ? doctors : List.of());
        this.villageHealthWorker = villageHealthWorker;
        this.patients = new ArrayList<>(patients != null ? patients : List.of());
        this.appointments = new ArrayList<>(appointments != null ? appointments : List.of());
        this.orders = new ArrayList<>(orders != null ? orders : List.of());
        this.escalations = new ArrayList<>(escalations != null ? escalations : List.of());
    }

    public List<Doctor> getDoctors() { return doctors; }
    public VillageHealthWorker getVillageHealthWorker() { return villageHealthWorker; }
    public void setVillageHealthWorker(VillageHealthWorker vhw) { this.villageHealthWorker = vhw; }
    public List<Patient> getPatients() { return patients; }
    public List<Appointment> getAppointments() { return appointments; }
    public List<SupplyOrder> getOrders() { return orders; }
    public List<EscalationAlert> getEscalations() { return escalations; }

    public Optional<Doctor> findDoctorById(String doctorId) {
        return doctors.stream().filter(d -> d.getId().equals(doctorId)).findFirst();
    }

    public Optional<Patient> findPatientById(String patientId) {
        return patients.stream().filter(p -> p.getId().equals(patientId)).findFirst();
    }

    public Optional<Appointment> findAppointmentById(String appointmentId) {
        return appointments.stream().filter(a -> a.getId().equals(appointmentId)).findFirst();
    }

    public Optional<SupplyOrder> findOrderById(String orderId) {
        return orders.stream().filter(o -> o.getId().equals(orderId)).findFirst();
    }

    public Optional<EscalationAlert> findEscalationById(String escalationId) {
        return escalations.stream().filter(e -> e.getId().equals(escalationId)).findFirst();
    }
}
