package ru.igornikitin.studynotes.service.auth;

/** Логин уже принадлежит зарегистрированному пользователю. */
public class LoginAlreadyTakenException extends RuntimeException {

    /** Сообщает о попытке зарегистрировать занятый логин. */
    public LoginAlreadyTakenException() {
        super("Login is already taken");
    }
}
