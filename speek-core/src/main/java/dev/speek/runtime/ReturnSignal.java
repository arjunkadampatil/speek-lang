package dev.speek.runtime;

public final class ReturnSignal extends RuntimeException {

    private final transient Object value;

    public ReturnSignal(Object value) {
        super(null, null, false, false);
        this.value = value;
    }

    public Object value() {
        return value;
    }
}
