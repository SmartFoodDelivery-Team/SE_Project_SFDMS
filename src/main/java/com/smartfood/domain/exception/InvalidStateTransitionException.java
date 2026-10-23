package com.smartfood.domain.exception;

public class InvalidStateTransitionException extends SmartFoodException {
    public InvalidStateTransitionException(String message) {
        super(message);
    }
}
