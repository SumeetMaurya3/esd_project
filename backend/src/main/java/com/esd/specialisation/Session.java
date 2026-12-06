package com.esd.specialisation;

import java.time.Instant;

public record Session(String email, String name, String role, Instant expires) {}
