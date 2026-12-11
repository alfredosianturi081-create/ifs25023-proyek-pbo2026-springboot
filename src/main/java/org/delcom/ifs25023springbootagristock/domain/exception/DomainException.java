package org.delcom.ifs25023springbootagristock.domain.exception;

/** Exception dasar seluruh kesalahan bisnis (checked). */
public class DomainException extends Exception {
    public DomainException(String message) {
        super(message);
    }
}
