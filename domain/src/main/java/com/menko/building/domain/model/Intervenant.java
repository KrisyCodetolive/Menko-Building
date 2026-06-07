package com.menko.building.domain.model;

import com.menko.building.domain.valueobject.IntervenantRole;
import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder(toBuilder = true)
public class Intervenant {

    private Long            id;
    private Long            projectId;
    private String          firstName;
    private String          lastName;
    private IntervenantRole role;
    private String          company;
    private String          email;
    private String          phone;
    private Instant         createdAt;
    private Instant         updatedAt;

    public String getFullName() {
        return firstName + " " + lastName;
    }
}
