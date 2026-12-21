package es.codeurjc.students.trainfyre.users.infrastructure.adapter.in.web.request;

final class UserConstraints {

    static final int EMAIL_MAX_LENGTH = 254;
    static final int TOKEN_MAX_LENGTH = 128;
    static final int PASSWORD_MIN_LENGTH = 12;
    static final int PASSWORD_MAX_LENGTH = 128;

    private UserConstraints() {
    }
}
