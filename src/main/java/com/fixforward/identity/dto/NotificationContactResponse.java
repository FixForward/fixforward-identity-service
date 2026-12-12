package com.fixforward.identity.dto;

import java.util.UUID;

/** Minimal recipient contact returned only to authorized machine clients. */
public record NotificationContactResponse(UUID userId, String email) { }
