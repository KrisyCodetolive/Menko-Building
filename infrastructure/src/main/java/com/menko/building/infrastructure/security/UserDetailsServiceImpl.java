package com.menko.building.infrastructure.security;

import com.menko.building.infrastructure.persistence.entity.UserEntity;
import com.menko.building.infrastructure.persistence.repository.UserJpaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserDetailsServiceImpl implements UserDetailsService {

    private final UserJpaRepository userJpaRepository;

    // Utilisé par JwtAuthenticationFilter (userId extrait du JWT)
    @Transactional(readOnly = true)
    public UserDetails loadUserById(Long userId) {
        UserEntity user = userJpaRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + userId));
        return buildUserDetails(user);
    }

    // Contrat UserDetailsService (username = email)
    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserEntity user = userJpaRepository.findByEmail(email)
                .orElseThrow(() -> new UsernameNotFoundException("Utilisateur introuvable : " + email));
        return buildUserDetails(user);
    }

    private UserDetails buildUserDetails(UserEntity user) {
        List<GrantedAuthority> authorities = new ArrayList<>();

        // Permissions granulaires (PROJECT_READ, MATERIAL_WRITE, …)
        user.getRole().getPermissions().stream()
                .map(p -> new SimpleGrantedAuthority(p.getName()))
                .forEach(authorities::add);

        // Rôle métier (ROLE_CHEF_CHANTIER, …) — utilisé pour l'isolation par projet
        if (user.getRole() != null) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + user.getRole().getName()));
        }

        boolean nonLocked = user.getLockedUntil() == null || Instant.now().isAfter(user.getLockedUntil());

        return new org.springframework.security.core.userdetails.User(
                String.valueOf(user.getId()),
                user.getPasswordHash(),
                user.isActive(),
                true,
                true,
                nonLocked,
                authorities
        );
    }
}
