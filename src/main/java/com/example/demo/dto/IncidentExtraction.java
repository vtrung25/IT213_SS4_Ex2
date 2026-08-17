package com.example.demo.dto;

public record IncidentExtraction(
    String orderCode,
    String licensePlate,
    String incidentType,
    String urgency,
    String description,
    String timestamp
) {}
