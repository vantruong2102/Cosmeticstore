package com.cosmeticstore.exception;

public class DuplicateBrandException extends RuntimeException {
    private final String field;
    public DuplicateBrandException(String field, String message) { super(message); this.field = field; }
    public String getField() { return field; }
}