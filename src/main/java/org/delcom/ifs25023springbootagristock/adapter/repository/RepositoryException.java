package org.delcom.ifs25023springbootagristock.adapter.repository;

/** Kegagalan teknis penyimpanan (mis. SQLException) yang dibungkus agar domain tetap bersih. */
public class RepositoryException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public RepositoryException(String message, Throwable cause) {
        super(message, cause);
    }
}