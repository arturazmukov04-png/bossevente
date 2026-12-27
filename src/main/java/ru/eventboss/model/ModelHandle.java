package ru.eventboss.model;

public interface ModelHandle {
    ModelHandle NONE = new ModelHandle() {
        @Override public void playAttack() { }
        @Override public void remove() { }
    };

    void playAttack();

    void remove();
}
