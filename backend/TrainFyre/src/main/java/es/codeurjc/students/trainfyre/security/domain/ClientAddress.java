package es.codeurjc.students.trainfyre.security.domain;

import org.jmolecules.ddd.annotation.ValueObject;

/**
 * The network that a request comes from. For IPv6 it is its first 64 bits, the part that a provider gives to each
 * customer, who can change the rest at will.
 *
 * @param network what tells this network from others
 * @param identifiable whether the address tells who asks. The ones that are not public, such as those of the internal
 *         network of the containers, can hide any number of clients.
 */
@ValueObject
public record ClientAddress(String network, boolean identifiable) {

    public static ClientAddress of(String address) {
        throw new UnsupportedOperationException();
    }
}
