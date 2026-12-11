package org.delcom.ifs25023springbootagristock.domain.repository;

/** Port hashing password. Implementasi (BCrypt) ada di adapter agar domain bebas dari library eksternal. */
public interface IPasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String hash);
}
