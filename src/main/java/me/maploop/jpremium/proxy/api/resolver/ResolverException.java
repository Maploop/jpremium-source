package me.maploop.jpremium.proxy.api.resolver;

public class ResolverException extends RuntimeException {
    public ResolverException(String message) {
        super(message);
    }

    public ResolverException(Throwable cause) {
        super(cause);
    }
}
