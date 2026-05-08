package com.utkarsh.order_processing_system.exception;

import com.utkarsh.order_processing_system.entity.OrderStatus;

public class InvalidOrderStateException extends RuntimeException {

    public InvalidOrderStateException(String message) {
        super(message);
    }

    public InvalidOrderStateException(OrderStatus from ,OrderStatus to) {
        super("Invalid Order State from "+from+" to "+to);
    }

}
