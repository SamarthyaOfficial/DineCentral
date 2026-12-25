package com.dinecentral.auth;

import com.dinecentral.common.BusinessRuleException;
import com.dinecentral.common.ConflictException;
import com.dinecentral.common.NotFoundException;
import com.dinecentral.common.UnauthorizedException;
import com.dinecentral.user.Role;
import com.dinecentral.user.User;
import com.dinecentral.user.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository users;
    private final PasswordEncoder encoder;
    private final JwtService jwt;

    public AuthService(UserRepository users, PasswordEncoder encoder, JwtService jwt) {
        this.users = users;
        this.encoder = encoder;
        this.jwt = jwt;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ConflictException("An account with this email already exists");
        }
        // Role is decided HERE, never by the client.
        User user = users.save(new User(email, encoder.encode(req.password()), req.fullName().trim(), Role.CUSTOMER));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        // One generic message for "no such user" and "wrong password": telling them apart
        // would let attackers discover which emails have accounts (user enumeration).
        User user = users.findByEmailIgnoreCase(req.email().trim())
                .filter(User::isActive) // deactivated employees get the same generic error
                .filter(u -> encoder.matches(req.password(), u.getPasswordHash()))
                .orElseThrow(() -> new UnauthorizedException("Invalid email or password"));
        return toResponse(user);
    }

    @Transactional(readOnly = true)
    public UserDto me(Long userId) {
        return users.findById(userId).map(UserDto::from)
                .orElseThrow(() -> new NotFoundException("User not found"));
    }

    @Transactional
    public UserDto rename(Long userId, String fullName) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        user.rename(fullName.trim());
        return UserDto.from(user);
    }

    /** Asks for the current password, so someone at an unlocked screen cannot take the account over. */
    @Transactional
    public void changePassword(Long userId, String currentPassword, String newPassword) {
        User user = users.findById(userId).orElseThrow(() -> new NotFoundException("User not found"));
        if (!encoder.matches(currentPassword, user.getPasswordHash())) {
            throw new BusinessRuleException("Your current password is not correct");
        }
        user.changePasswordHash(encoder.encode(newPassword));
    }

    private AuthResponse toResponse(User user) {
        return new AuthResponse(jwt.generate(user), jwt.lifetimeSeconds(), UserDto.from(user));
    }
}
