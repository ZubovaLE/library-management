package com.zubova.library.exception;

public class InvalidSortFieldException extends RuntimeException {

    public InvalidSortFieldException(String field) {
        super("Unsupported sort field: " + field);
    }

}