package com.example.nom035.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.example.nom035.entity.User;
import com.example.nom035.repository.PasswordResetTokenRepository;
import com.example.nom035.repository.UserRepository;

@Component
public class LegacyPasswordMigration implements ApplicationRunner {
    private static final Logger logger = LoggerFactory.getLogger(LegacyPasswordMigration.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final PasswordResetTokenRepository passwordResetTokenRepository;

    public LegacyPasswordMigration(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            PasswordResetTokenRepository passwordResetTokenRepository) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        int migrated = 0;
        for (User user : userRepository.findAll()) {
            if (passwordEncoder.upgradeEncoding(user.getPassword())) {
                user.setPassword(passwordEncoder.encode(user.getPassword()));
                migrated++;
            }
        }
        if (migrated > 0) {
            userRepository.flush();
            logger.info("Se migraron {} contraseñas históricas a BCrypt", migrated);
        }

        var legacyTokens = passwordResetTokenRepository.findAll().stream()
                .filter(token -> !token.getToken().matches("[0-9a-f]{64}"))
                .toList();
        if (!legacyTokens.isEmpty()) {
            passwordResetTokenRepository.deleteAllInBatch(legacyTokens);
            logger.info("Se eliminaron {} tokens de recuperación heredados", legacyTokens.size());
        }
    }
}
