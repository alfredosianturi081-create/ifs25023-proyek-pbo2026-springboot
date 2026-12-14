package org.delcom.ifs25023springbootagristock.domain.exception;

/** Exception dasar seluruh kesalahan bisnis (checked). */
public class DomainException extends Exception {
    private static final long serialVersionUID = 1L;

    public DomainException(String message) {
        super(message);
    }
}