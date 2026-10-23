package com.smartfood.domain.exception;

public class InvalidOrderException extends SmartFoodException {
    public InvalidOrderException(String message) {
        super(message);
    }
}