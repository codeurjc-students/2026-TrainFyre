package es.codeurjc.students.trainfyre;

import com.icegreen.greenmail.util.ServerSetup;

/**
 * Where the fake mail server of the tests listens. Each process of the suite has its own port, because several run at
 * the same time.
 */
public final class TestMailServer {

    /** It comes from pom.xml; there is none when a test is run from the IDE. */
    public static final int PORT = Integer.getInteger("test.mail.port", 3020);

    public static final ServerSetup SMTP = new ServerSetup(PORT, "127.0.0.1", ServerSetup.PROTOCOL_SMTP);

    private TestMailServer() {
    }
}
