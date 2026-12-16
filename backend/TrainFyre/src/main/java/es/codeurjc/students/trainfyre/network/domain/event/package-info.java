/**
 * What the network module tells the others when a map changes. The events {@link
 * es.codeurjc.students.trainfyre.network.domain.event.TransportMapSynchronized} and {@link
 * es.codeurjc.students.trainfyre.network.domain.event.TransportMapRemoved} and the values they carry are the only
 * thing of this module that the others may use.
 */
@NamedInterface("events")
package es.codeurjc.students.trainfyre.network.domain.event;

import org.springframework.modulith.NamedInterface;
