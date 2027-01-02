/**
 * What the other modules can ask to this one. An event tells that an account was deleted, but who keeps something of an
 * account also has to know whether it still exists at the moment of keeping it.
 *
 * <p>It is not in the input ports because those are for the adapters of this module: for the module that asks, this one
 * is outside, so it asks through one of its own output ports.
 */
@NamedInterface("api")
package es.codeurjc.students.trainfyre.users.api;

import org.springframework.modulith.NamedInterface;
