package com.MedIA.backend.services;

import com.MedIA.backend.entities.PasswordResetToken;
import com.MedIA.backend.entities.user;
import com.MedIA.backend.repositories.PasswordResetTokenRepository;
import com.MedIA.backend.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PasswordResetService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordResetTokenRepository tokenRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public void demanderResetPassword(String email) {
        user utilisateur = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Aucun compte associé à cet email"));

        tokenRepository.deleteByUtilisateurId(utilisateur.getId());

        String token = UUID.randomUUID().toString();
        LocalDateTime expiration = LocalDateTime.now().plusMinutes(30);

        PasswordResetToken resetToken = new PasswordResetToken(token, utilisateur, expiration);
        tokenRepository.save(resetToken);

        emailService.envoyerEmailResetPassword(email, token);
    }

    public void reinitialiserMotDePasse(String token, String nouveauMotDePasse) {
        PasswordResetToken resetToken = tokenRepository.findByToken(token)
                .orElseThrow(() -> new RuntimeException("Token invalide"));

        if (resetToken.isExpired()) {
            throw new RuntimeException("Ce lien a expiré, veuillez refaire une demande");
        }

        user utilisateur = resetToken.getUtilisateur();
        utilisateur.setPassword(passwordEncoder.encode(nouveauMotDePasse)); // ⚠️ ajustez le nom si besoin
        userRepository.save(utilisateur);

        tokenRepository.delete(resetToken);
    }
}