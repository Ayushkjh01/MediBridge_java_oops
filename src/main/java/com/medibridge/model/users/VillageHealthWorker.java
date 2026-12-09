package com.medibridge.model.users;

import com.medibridge.model.enums.ChannelType;
import com.medibridge.model.enums.Language;
import com.medibridge.model.enums.UserRole;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Village Health Worker / ASHA Coordinator extending Person.
 */
public class VillageHealthWorker extends Person {
    private String roleTitle;
    private String villageCluster;
    private final List<String> assignedPatientIds;

    public VillageHealthWorker(String id, String name, String roleTitle, String villageCluster,
                               String phone, String photoUrl, List<String> assignedPatientIds) {
        super(id, name, phone, photoUrl, Language.KN, ChannelType.WHATSAPP, true);
        this.roleTitle = roleTitle;
        this.villageCluster = villageCluster;
        this.assignedPatientIds = new ArrayList<>(assignedPatientIds != null ? assignedPatientIds : List.of());
    }

    @Override
    public UserRole getRole() {
        return UserRole.VILLAGE_HEALTH_WORKER;
    }

    public String getRoleTitle() {
        return roleTitle;
    }

    public void setRoleTitle(String roleTitle) {
        this.roleTitle = roleTitle;
    }

    public String getVillageCluster() {
        return villageCluster;
    }

    public void setVillageCluster(String villageCluster) {
        this.villageCluster = villageCluster;
    }

    public List<String> getAssignedPatientIds() {
        return Collections.unmodifiableList(assignedPatientIds);
    }

    @Override
    public String getSummaryLine() {
        return String.format("%s — %s (%s)", getName(), roleTitle, villageCluster);
    }
}
