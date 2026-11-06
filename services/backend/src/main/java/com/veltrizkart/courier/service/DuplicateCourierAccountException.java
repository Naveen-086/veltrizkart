package com.veltrizkart.courier.service;

public class DuplicateCourierAccountException extends RuntimeException {
    public DuplicateCourierAccountException(String message) {
        super(message);
    }
}
