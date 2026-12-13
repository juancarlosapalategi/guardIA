package com.guardia.backend.exception;

// El recurso pedido no existe: ApiErrores la convierte en un 404
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
