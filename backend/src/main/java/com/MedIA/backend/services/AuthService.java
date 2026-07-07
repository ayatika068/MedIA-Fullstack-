package com.MedIA.backend.services;

import com.MedIA.backend.config.JwtUtil;
import com.MedIA.backend.dto.AuthRequest;
import com.MedIA.backend.dto.AuthResponse;
import com.MedIA.backend.dto.RegisterRequest;
import com.MedIA.backend.entities.user;
import com.MedIA.backend.enums.Role;
import com.MedIA.backend.repositories.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class AuthService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.findByEmail(request.getEmail()).isPresent()) {
            return new AuthResponse("Cet email est déjà utilisé.", false, null, null, null);
        }

        user newUser = new user();
        newUser.setUsername(request.getUsername());
        newUser.setEmail(request.getEmail());
        newUser.setPassword(passwordEncoder.encode(request.getPassword()));

        // Assigner le rôle (ADMIN par défaut)
        Role role = request.getRole() != null ? request.getRole() : Role.ADMIN;
        newUser.setRole(role);
        newUser.setEnabled(true);

        // Champs spécifiques selon le rôle
        if (role == Role.MEDECIN) {
            newUser.setSpecialite(request.getSpecialite());
            newUser.setRpps(request.getRpps());
            newUser.setService(request.getService());
        } else if (role == Role.INFIRMIER) {
            newUser.setService(request.getService());
        }

        userRepository.save(newUser);

        // Génère aussi un token à l'inscription pour connecter l'utilisateur direct
        String token = jwtUtil.generateToken(newUser.getEmail(), newUser.getRole().name(), newUser.getUsername());

        return new AuthResponse("Inscription réussie !", true, newUser.getUsername(), newUser.getRole(), token);
    }

    public AuthResponse login(AuthRequest request) {
        Optional<user> optionalUser = userRepository.findByEmail(request.getEmail());

        if (optionalUser.isPresent()) {
            user u = optionalUser.get();
            if (passwordEncoder.matches(request.getPassword(), u.getPassword())) {
                String token = jwtUtil.generateToken(u.getEmail(), u.getRole().name(), u.getUsername());
                return new AuthResponse("Connexion réussie !", true, u.getUsername(), u.getRole(), token);
            }
        }

        return new AuthResponse("Email ou mot de passe incorrect.", false, null, null, null);
    }
}