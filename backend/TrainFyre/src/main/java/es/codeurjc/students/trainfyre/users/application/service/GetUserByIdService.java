package es.codeurjc.students.trainfyre.users.application.service;

import es.codeurjc.students.trainfyre.users.application.port.in.GetUserByIdUseCase;
import es.codeurjc.students.trainfyre.users.application.port.in.query.GetUserByIdQuery;
import es.codeurjc.students.trainfyre.users.application.port.out.UserPort;
import es.codeurjc.students.trainfyre.users.domain.User;
import es.codeurjc.students.trainfyre.users.domain.UserAccessPolicy;
import es.codeurjc.students.trainfyre.users.domain.UserDetails;
import lombok.AllArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
@AllArgsConstructor
public class GetUserByIdService implements GetUserByIdUseCase {

    private final UserPort userPort;
    private final Clock clock;

    @Override
    public UserDetails execute(GetUserByIdQuery input) {

        UserAccessPolicy.assertCanManage(input.requester(), input.id());

        User user = userPort.findById(input.id(), User.class);

        return new UserDetails(user.getEmail(), user.getAlertSubscriptions(), user.getRoles(),
                user.canReceiveAlerts(), user.getVerification().pendingChange(clock.instant()).orElse(null));

    }

}
