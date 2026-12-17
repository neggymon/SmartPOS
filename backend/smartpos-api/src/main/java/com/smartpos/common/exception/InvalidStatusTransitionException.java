package com.smartpos.common.exception;

public class InvalidStatusTransitionException extends RuntimeException  {
    public InvalidStatusTransitionException(String message) {
        super(message);
    }
}
