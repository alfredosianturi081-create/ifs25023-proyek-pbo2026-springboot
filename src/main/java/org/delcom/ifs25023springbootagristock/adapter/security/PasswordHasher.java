package org.delcom.ifs25023springbootagristock.adapter.security;

import org.delcom.ifs25023springbootagristock.domain.repository.IPasswordHasher;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

/** Hash password dengan BCrypt (salted & adaptive) lewat {@link BCryptPasswordEncoder}. */
public class PasswordHasher implements IPasswordHasher {
    static final int DEFAULT_STRENGTH = 10;

    private final BCryptPasswordEncoder encoder;

    public PasswordHasher() {
        this(DEFAULT_STRENGTH);
    }

    /** Strength rendah hanya dipakai di unit test agar cepat. */
    public PasswordHasher(int strength) {
        this.encoder = new BCryptPasswordEncoder(strength);
    }

    @Override
    public String hash(String rawPassword) {
        return encoder.encode(rawPassword);
    }

    @Override
    public boolean matches(String rawPassword, String hash) {
        return encoder.matches(rawPassword, hash);
    }
}
