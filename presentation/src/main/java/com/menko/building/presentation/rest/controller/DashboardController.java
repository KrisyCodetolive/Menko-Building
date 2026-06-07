package com.menko.building.presentation.rest.controller;

import com.menko.building.domain.port.in.DashboardUseCase;
import com.menko.building.presentation.rest.dto.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
@SecurityRequirement(name = "Bearer")
@Tag(name = "Dashboard", description = "KPIs globaux, alertes et avancement des projets")
public class DashboardController {

    private final DashboardUseCase dashboardUseCase;

    @GetMapping("/kpis")
    @PreAuthorize("hasAuthority('DASHBOARD_READ')")
    @Operation(summary = "KPIs globaux",
               description = "Projets en cours/terminés/étude, budget total engagé, devis en attente, factures impayées, livraisons planifiées.")
    public ResponseEntity<ApiResponse<DashboardUseCase.KpiDto>> getKpis() {
        return ResponseEntity.ok(ApiResponse.success(dashboardUseCase.getKpis()));
    }

    @GetMapping("/alertes")
    @PreAuthorize("hasAuthority('DASHBOARD_READ')")
    @Operation(summary = "Alertes actives",
               description = "Matériaux en seuil bas, phases en retard, devis non validés depuis > 7 jours, livraisons planifiées.")
    public ResponseEntity<ApiResponse<DashboardUseCase.AlertesDto>> getAlertes() {
        return ResponseEntity.ok(ApiResponse.success(dashboardUseCase.getAlertes()));
    }

    @GetMapping("/projets/{projectId}/avancement")
    @PreAuthorize("hasAnyAuthority('PROJECT_READ', 'ADMIN')")
    @Operation(summary = "Avancement d'un projet",
               description = "Avancement global calculé (moyenne des phases %), nombre de phases terminées et en retard.")
    public ResponseEntity<ApiResponse<DashboardUseCase.AvancementProjetDto>> getAvancement(
            @PathVariable Long projectId) {
        return ResponseEntity.ok(ApiResponse.success(dashboardUseCase.getAvancementProjet(projectId)));
    }
}
