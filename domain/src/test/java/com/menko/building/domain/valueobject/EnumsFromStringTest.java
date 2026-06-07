package com.menko.building.domain.valueobject;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.*;

class EnumsFromStringTest {

    // ProjectStatus
    @Test
    void projectStatus_fromString_validValue() {
        assertThat(ProjectStatus.fromString("EN_COURS")).isEqualTo(ProjectStatus.EN_COURS);
        assertThat(ProjectStatus.fromString("etude")).isEqualTo(ProjectStatus.ETUDE);
    }

    @Test
    void projectStatus_fromString_invalidValue_throwsException() {
        assertThatThrownBy(() -> ProjectStatus.fromString("INVALID"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("INVALID");
    }

    @Test
    void projectStatus_values_containsAll() {
        assertThat(ProjectStatus.values()).contains(
                ProjectStatus.ETUDE, ProjectStatus.EN_COURS,
                ProjectStatus.SUSPENDU, ProjectStatus.TERMINE, ProjectStatus.ANNULE);
    }

    // DocumentStatus
    @Test
    void documentStatus_fromString_validValue() {
        assertThat(DocumentStatus.fromString("ACTIF")).isEqualTo(DocumentStatus.ACTIF);
    }

    @Test
    void documentStatus_fromString_invalidValue_throwsException() {
        assertThatThrownBy(() -> DocumentStatus.fromString("NOPE"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void documentStatus_values_notEmpty() {
        assertThat(DocumentStatus.values()).isNotEmpty();
    }

    // DocumentType
    @Test
    void documentType_fromString_validValue() {
        assertThat(DocumentType.fromString("PLAN_MISSION")).isEqualTo(DocumentType.PLAN_MISSION);
    }

    @Test
    void documentType_fromString_invalidValue_throwsException() {
        assertThatThrownBy(() -> DocumentType.fromString("UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void documentType_values_notEmpty() {
        assertThat(DocumentType.values()).isNotEmpty();
    }

    // IntervenantRole
    @Test
    void intervenantRole_fromString_validValue() {
        assertThat(IntervenantRole.fromString("CHEF_CHANTIER")).isEqualTo(IntervenantRole.CHEF_CHANTIER);
    }

    @Test
    void intervenantRole_fromString_invalidValue_throwsException() {
        assertThatThrownBy(() -> IntervenantRole.fromString("NOPE"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void intervenantRole_values_notEmpty() {
        assertThat(IntervenantRole.values()).isNotEmpty();
    }

    // RoleName
    @Test
    void roleName_fromString_validValue() {
        assertThat(RoleName.fromString("ADMIN")).isEqualTo(RoleName.ADMIN);
    }

    @Test
    void roleName_fromString_invalidValue_throwsException() {
        assertThatThrownBy(() -> RoleName.fromString("UNKNOWN"))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void roleName_values_notEmpty() {
        assertThat(RoleName.values()).isNotEmpty();
    }

    // Simple enums — exercise values() to ensure bytecode is covered
    @Test
    void simpleEnums_values_notEmpty() {
        assertThat(DevisStatus.values()).isNotEmpty();
        assertThat(FactureStatus.values()).isNotEmpty();
        assertThat(PhaseType.values()).isNotEmpty();
        assertThat(ControleStatut.values()).isNotEmpty();
        assertThat(Unite.values()).isNotEmpty();
        assertThat(StatutLivraison.values()).isNotEmpty();
        assertThat(TypeNotification.values()).isNotEmpty();
    }
}
