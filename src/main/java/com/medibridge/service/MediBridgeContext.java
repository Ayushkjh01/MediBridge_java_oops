package com.medibridge.service;

import com.medibridge.model.clinical.MediBridgeState;
import com.medibridge.model.donor.DonationRulesConfig;
import com.medibridge.model.donor.EmergencyDonorState;
import com.medibridge.model.messaging.AddonStoreState;
import com.medibridge.repository.InMemoryStateRepository;
import com.medibridge.repository.SeedDataFactory;
import com.medibridge.repository.StateRepository;

/**
 * Application service container / Facade uniting all MediBridge OOP services and repositories.
 */
public class MediBridgeContext {
    private final StateRepository<MediBridgeState> clinicalRepo;
    private final StateRepository<AddonStoreState> addonRepo;
    private final StateRepository<EmergencyDonorState> donorRepo;

    private final AuthService authService;
    private final ClinicalDecisionService clinicalService;
    private final HealthParameterEvaluator healthEvaluator;
    private final MessagingService messagingService;
    private final EmergencyDonorHubService donorService;
    private final GeminiAiClient aiService;
    private final DonationRulesConfig donationRules;

    public MediBridgeContext() {
        this.clinicalRepo = new InMemoryStateRepository<>(SeedDataFactory::createInitialMediBridgeState);
        this.addonRepo = new InMemoryStateRepository<>(() -> SeedDataFactory.createInitialAddonState(clinicalRepo.load()));
        this.donorRepo = new InMemoryStateRepository<>(SeedDataFactory::createInitialDonorState);

        this.authService = new AuthService();
        this.clinicalService = new ClinicalDecisionService();
        this.healthEvaluator = new HealthParameterEvaluator();
        this.messagingService = new MessagingService();
        this.donorService = new EmergencyDonorHubService();
        this.aiService = new GeminiAiClient(this.healthEvaluator);
        this.donationRules = DonationRulesConfig.defaultRules();
    }

    public MediBridgeState getState() { return clinicalRepo.load(); }
    public AddonStoreState getAddonState() { return addonRepo.load(); }
    public EmergencyDonorState getDonorState() { return donorRepo.load(); }

    public void resetAllSeedData() {
        MediBridgeState fresh = SeedDataFactory.createInitialMediBridgeState();
        clinicalRepo.save(fresh);
        addonRepo.save(SeedDataFactory.createInitialAddonState(fresh));
        donorRepo.save(SeedDataFactory.createInitialDonorState());
    }

    public AuthService getAuthService() { return authService; }
    public ClinicalDecisionService getClinicalService() { return clinicalService; }
    public HealthParameterEvaluator getHealthEvaluator() { return healthEvaluator; }
    public MessagingService getMessagingService() { return messagingService; }
    public EmergencyDonorHubService getDonorService() { return donorService; }
    public GeminiAiClient getAiService() { return aiService; }
    public DonationRulesConfig getDonationRules() { return donationRules; }
}
