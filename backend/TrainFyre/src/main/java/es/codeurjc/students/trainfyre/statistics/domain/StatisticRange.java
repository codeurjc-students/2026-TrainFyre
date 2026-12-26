package es.codeurjc.students.trainfyre.statistics.domain;

import org.jmolecules.ddd.annotation.ValueObject;

import java.time.LocalDate;

/**
 * The days that a map has statistics of, from the first to the last one, both included.
 *
 * @throws NullPointerException     if a day is {@code null}
 * @throws IllegalArgumentException if the first day is after the last one
 */
@ValueObject
public record StatisticRange(LocalDate firstDay, LocalDate lastDay) { }
