package com.menko.building.domain.model;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Fournisseur {

    private Long    id;
    private String  nom;
    private String  siret;
    private String  email;
    private String  telephone;
    private String  adresse;
    private String  notes;
    private boolean active;
    private Instant createdAt;
    private Instant updatedAt;
}
