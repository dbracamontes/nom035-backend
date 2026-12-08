package com.example.nom035.service;

import com.example.nom035.entity.PasswordResetToken;
import com.example.nom035.entity.User;
import com.example.nom035.repository.CompanyRepository;
import com.example.nom035.repository.EmployeeRepository;
import com.example.nom035.repository.PasswordResetTokenRepository;
import com.example.nom035.repository.RoleRepository;
import com.example.nom035.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private RoleRepository roleRepository;
    @Mock
    private CompanyRepository companyRepository;
    @Mock
    private PasswordEncoder passwordEncoder;
    @Mock
    private PasswordResetTokenRepository passwordResetTokenRepository;
    @Mock
    private EmployeeRepository employeeRepository;
    @Mock
    private EmployeeService employeeService;
    @Mock
    private PasswordResetMailService passwordResetMailService;
    @InjectMocks
    private UserService service;

    @Test
    void deletesLinkedEmployeeAndUserAccount() {
        User user = new User();
        user.setId(12L);
        user.setEmployeeId(34L);
        when(userRepository.findById(12L)).thenReturn(Optional.of(user));

        service.deleteUser(12L);

        verify(passwordResetTokenRepository).deleteByUserIn(List.of(user));
        verify(employeeService).deleteEmployee(34L);
        verify(userRepository).deleteById(12L);
    }

    @Test
    void deletesUserAccountWithoutDeletingAnUnlinkedEmployee() {
        User user = new User();
        user.setId(12L);
        when(userRepository.findById(12L)).thenReturn(Optional.of(user));

        service.deleteUser(12L);

        verify(passwordResetTokenRepository).deleteByUserIn(List.of(user));
        verify(employeeService, never()).deleteEmployee(anyLong());
        verify(userRepository).deleteById(12L);
    }

    @Test
    void passwordResetRequestUsesGenericResponseForUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("missing@example.com"))
                .thenReturn(Optional.empty());

        var response = service.createPasswordResetToken("missing@example.com");

        assertThat(response.getMessage()).contains("Si la cuenta existe");
        verify(passwordResetTokenRepository, never()).save(any());
        verify(passwordResetMailService, never()).sendResetLink(anyString(), anyString(), any());
    }

    @Test
    void passwordResetTokenIsHashedBeforeStorageAndOnlyRawValueIsEmailed() {
        User user = new User();
        user.setId(7L);
        user.setEmail("person@example.com");
        when(userRepository.findByEmailIgnoreCase(user.getEmail())).thenReturn(Optional.of(user));
        when(passwordResetTokenRepository.findByUserAndUsedFalse(user)).thenReturn(List.of());
        when(passwordResetTokenRepository.save(any(PasswordResetToken.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        service.createPasswordResetToken(user.getEmail());

        ArgumentCaptor<PasswordResetToken> tokenCaptor =
                ArgumentCaptor.forClass(PasswordResetToken.class);
        ArgumentCaptor<String> emailedTokenCaptor = ArgumentCaptor.forClass(String.class);
        verify(passwordResetTokenRepository).save(tokenCaptor.capture());
        verify(passwordResetMailService).sendResetLink(
                anyString(), emailedTokenCaptor.capture(), any(LocalDateTime.class));

        assertThat(tokenCaptor.getValue().getToken())
                .hasSize(64)
                .matches("[0-9a-f]{64}")
                .isNotEqualTo(emailedTokenCaptor.getValue());
        assertThat(tokenCaptor.getValue().getExpiresAt())
                .isBeforeOrEqualTo(LocalDateTime.now().plusMinutes(30));
    }

    @Test
    void passwordResetConsumesAllActiveTokens() {
        String rawToken = "raw-reset-token";
        User user = new User();
        PasswordResetToken token = new PasswordResetToken();
        token.setUser(user);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(10));
        token.setUsed(false);
        when(passwordResetTokenRepository.findByToken(anyString())).thenReturn(Optional.of(token));
        when(passwordResetTokenRepository.findByUserAndUsedFalse(user)).thenReturn(List.of(token));
        when(passwordEncoder.encode("NuevaClaveSegura123")).thenReturn("bcrypt-hash");

        service.resetPassword(rawToken, "NuevaClaveSegura123");

        assertThat(user.getPassword()).isEqualTo("bcrypt-hash");
        assertThat(token.isUsed()).isTrue();
        verify(userRepository).save(user);
        verify(passwordResetTokenRepository).saveAll(List.of(token));
    }
}
