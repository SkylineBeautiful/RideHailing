package com.rideplatform.admin.dto;

public record AdminVehicleItem(
        Long id,
        String plateNo,
        String model,
        String color,
        int seats,
        String status
) {
}

