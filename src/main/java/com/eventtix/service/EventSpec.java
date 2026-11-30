package com.eventtix.service;

import java.time.Instant;

/** The data an organiser types to create an event. {@code layout} names a venue layout (hall, theatre, arena). */
public record EventSpec(String name, String venue, String description, Instant startsAt, Instant saleOpensAt,
                        Instant saleClosesAt, long basePriceCents, String layout, int maxSeatsPerOrder) { }
