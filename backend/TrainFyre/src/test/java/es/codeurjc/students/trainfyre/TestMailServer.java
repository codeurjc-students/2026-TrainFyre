package es.codeurjc.students.trainfyre;

import com.icegreen.greenmail.util.ServerSetup;

/**
 * Where the fake mail server of the tests listens. Each process of the suite has its own port, because several run at
 * the same time.
 */
public final class TestMailServer {

    private static final int FIRST_PORT = 3025;

    /** The number that Surefire gives to each process, from 1; there is none when a test is run from the IDE. */
    public static final int PORT = FIRST_PORT + Integer.getInteger("surefire.forkNumber", 0);

    public static final ServerSetup SMTP = new ServerSetup(PORT, "127.0.0.1", ServerSetup.PROTOCOL_SMTP);

    private TestMailServer() {
    }
}
