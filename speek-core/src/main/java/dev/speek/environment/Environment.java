package dev.speek.environment;

import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;

public class Environment<V> {

    private final Map<String, V> variables = new HashMap<>();
    private final Environment<V> parent;

    public Environment() {
        this(null);
    }

    public Environment(Environment<V> parent) {
        this.parent = parent;
    }

    public void set(String name, V value) {
        for (Environment<V> scope = this; scope != null; scope = scope.parent) {
            if (scope.variables.containsKey(name)) {
                scope.variables.put(name, value);
                return;
            }
        }
        variables.put(name, value);
    }

    public void declare(String name, V value) {
        variables.put(name, value);
    }

    public V get(String name) {
        for (Environment<V> scope = this; scope != null; scope = scope.parent) {
            if (scope.variables.containsKey(name)) {
                return scope.variables.get(name);
            }
        }
        throw new NoSuchElementException(name);
    }

    public boolean contains(String name) {
        for (Environment<V> scope = this; scope != null; scope = scope.parent) {
            if (scope.variables.containsKey(name)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public String toString() {
        return "Environment" + variables;
    }
}
