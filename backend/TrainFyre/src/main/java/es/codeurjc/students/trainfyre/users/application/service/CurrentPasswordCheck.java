package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.WrongCurrentPasswordException;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

/** Checks that whoever has the session of an account also knows its password, for what an open session is not enough. */
@Service
@RequiredArgsConstructor
public class CurrentPasswordCheck {

    private final PasswordEncoder passwordEncoder;
    private final AccountAttemptLimits limits;

    /**
     * @throws WrongCurrentPasswordException if {@code password} is not the one of {@code user}
     * @throws es.codeurjc.students.trainfyre.security.domain.TooManyAttemptsException if there were too many wrong ones
     */
    void assertIsOf(User user, String password) {
        limits.assertCanCheckPassword(user.getId());
        if (passwordEncoder.matches(password, user.getPassword().hash())) return;

        limits.countWrongPassword(user.getId());
        throw new WrongCurrentPasswordException();
    }
}
