package com.minimal.streaming.core.mediator;

public interface Mediator {

    <T> T send(Command<T> command);

    <T> void sendAsync(Command<T> command);

}
