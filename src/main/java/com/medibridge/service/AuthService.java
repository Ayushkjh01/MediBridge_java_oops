package com.medibridge.service;

import com.medibridge.model.clinical.MediBridgeState;
import com.medibridge.model.enums.UserRole;
import com.medibridge.model.users.Doctor;
import com.medibridge.model.users.Patient;

import java.util.Optional;

/**
 * Handles role-separated authentication for Doctors and Patients.
 */
public class AuthService {

    public Optional<Doctor> loginDoctor(MediBridgeState state, String emailOrPhone, String password) {
        return state.getDoctors().stream()
                .filter(d -> d.authenticateByPassword(emailOrPhone, password))
                .findFirst();
    }

    public Optional<Patient> loginPatientByPassword(MediBridgeState state, String emailOrPhone, String password) {
        return state.getPatients().stream()
                .filter(p -> p.authenticateByPassword(emailOrPhone, password))
                .findFirst();
    }

    public Optional<Patient> loginPatientByOtp(MediBridgeState state, String phone, String otpCode) {
        return state.getPatients().stream()
                .filter(p -> p.authenticateByOtp(phone, otpCode))
                .findFirst();
    }

    public boolean canAccessRoleRoute(UserRole sessionRole, UserRole requiredRole) {
        return sessionRole != null && sessionRole == requiredRole;
    }
}
