package com.menko.building.infrastructure.notification;

import com.menko.building.domain.model.Notification;
import com.menko.building.domain.port.in.NotificationCommandUseCase;
import com.menko.building.domain.port.out.SseSubscriptionPort;
import com.menko.building.domain.valueobject.TypeNotification;
import com.menko.building.infrastructure.persistence.entity.*;
import com.menko.building.infrastructure.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
public class AlertScheduler {

    private final NotificationCommandUseCase notificationUseCase;
    private final SseSubscriptionPort        sseSubscriptionPort;
    private final MateriauJpaRepository      materiauRepo;
    private final PlanningPhaseJpaRepository planningRepo;
    private final DevisJpaRepository         devisRepo;
    private final BonLivraisonJpaRepository  bonLivraisonRepo;
    private final UserJpaRepository          userRepo;

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void checkAlertes() {
        log.info("AlertScheduler — vérification alertes quotidiennes");
        checkMateriauxSeuilBas();
        checkPhasesEnRetard();
        checkDevisEnAttente();
        checkLivraisonsPlanifiees();
    }

    private void checkMateriauxSeuilBas() {
        List<MateriauEntity> alertes = materiauRepo.findMateriauEnAlerte();
        if (alertes.isEmpty()) return;

        List<Long> adminIds = getAdminAndResponsableIds();
        for (MateriauEntity m : alertes) {
            for (Long userId : adminIds) {
                Notification notif = notificationUseCase.creerNotification(
                        new NotificationCommandUseCase.CreateNotificationCommand(
                                userId,
                                TypeNotification.MATERIAU_SEUIL_BAS,
                                "Matériau en rupture imminente",
                                String.format("Le matériau '%s' (réf. %s) est en seuil bas : %.2f restant.",
                                        m.getDescription(), m.getReference(), m.getQuantiteRestante()),
                                m.getProjectId()));
                sseSubscriptionPort.pushToUser(userId, notif);
            }
        }
        log.info("AlertScheduler — {} matériaux en seuil bas notifiés", alertes.size());
    }

    private void checkPhasesEnRetard() {
        List<PlanningPhaseEntity> retards = planningRepo.findPhasesEnRetard(LocalDate.now());
        if (retards.isEmpty()) return;

        List<Long> adminIds = getAdminAndResponsableIds();
        for (PlanningPhaseEntity p : retards) {
            for (Long userId : adminIds) {
                Notification notif = notificationUseCase.creerNotification(
                        new NotificationCommandUseCase.CreateNotificationCommand(
                                userId,
                                TypeNotification.PHASE_RETARD,
                                "Phase en retard",
                                String.format("La phase '%s' est en retard — fin prévue le %s, avancement %d%%.",
                                        p.getNom(), p.getDateFinPrevue(), p.getAvancement()),
                                p.getProjectId()));
                sseSubscriptionPort.pushToUser(userId, notif);
            }
        }
        log.info("AlertScheduler — {} phases en retard notifiées", retards.size());
    }

    private void checkDevisEnAttente() {
        Instant sevenDaysAgo = Instant.now().minus(7, ChronoUnit.DAYS);
        List<DevisEntity> devisEnAttente = devisRepo.findByStatutAndCreatedAtBefore("ENVOYE", sevenDaysAgo);
        if (devisEnAttente.isEmpty()) return;

        List<Long> adminIds = getAdminAndResponsableIds();
        for (DevisEntity d : devisEnAttente) {
            for (Long userId : adminIds) {
                Notification notif = notificationUseCase.creerNotification(
                        new NotificationCommandUseCase.CreateNotificationCommand(
                                userId,
                                TypeNotification.DEVIS_EN_ATTENTE,
                                "Devis en attente de validation",
                                String.format("Le devis %s (%s) est envoyé depuis plus de 7 jours sans réponse.",
                                        d.getDevisNumber(), d.getClientName()),
                                d.getProjectId()));
                sseSubscriptionPort.pushToUser(userId, notif);
            }
        }
        log.info("AlertScheduler — {} devis en attente notifiés", devisEnAttente.size());
    }

    private void checkLivraisonsPlanifiees() {
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        List<BonLivraisonEntity> livraisons = bonLivraisonRepo
                .findByStatutOrderByDateLivraisonPrevueAsc("PLANIFIEE").stream()
                .filter(b -> tomorrow.equals(b.getDateLivraisonPrevue()))
                .toList();
        if (livraisons.isEmpty()) return;

        List<Long> logistiqueIds = getLogistiqueIds();
        for (BonLivraisonEntity b : livraisons) {
            for (Long userId : logistiqueIds) {
                Notification notif = notificationUseCase.creerNotification(
                        new NotificationCommandUseCase.CreateNotificationCommand(
                                userId,
                                TypeNotification.LIVRAISON_PLANIFIEE,
                                "Livraison prévue demain",
                                String.format("Le bon de livraison %s est prévu demain (%s).",
                                        b.getNumero(), b.getDateLivraisonPrevue()),
                                b.getProjectId()));
                sseSubscriptionPort.pushToUser(userId, notif);
            }
        }
        log.info("AlertScheduler — {} livraisons demain notifiées", livraisons.size());
    }

    private List<Long> getAdminAndResponsableIds() {
        return userRepo.findAll().stream()
                .filter(u -> u.isActive()
                        && (u.getLockedUntil() == null || u.getLockedUntil().isBefore(Instant.now())))
                .map(UserEntity::getId)
                .toList();
    }

    private List<Long> getLogistiqueIds() {
        return userRepo.findAll().stream()
                .filter(u -> u.isActive()
                        && (u.getLockedUntil() == null || u.getLockedUntil().isBefore(Instant.now())))
                .map(UserEntity::getId)
                .toList();
    }
}
